package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.model.Account
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.EmergencyCover
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngine
import com.aicfo.domain.engines.emergencyfund.EmergencyFundInput
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyFundRules
import com.aicfo.domain.engines.emergencyfund.EmergencyWhatIf
import com.aicfo.domain.engines.emergencyfund.EmergencyWhatIfInput
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import com.aicfo.domain.engines.quicksetup.BudgetEnvelope
import com.aicfo.domain.engines.quicksetup.BudgetNature
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Resolves what `EmergencyFundEngine` needs, and hands back its answer (issue 7.2; §10.1, ARC-005).
 *
 * Why:  the engine is pure arithmetic over three figures somebody has to decide — what a month of
 *       essentials costs, what the income has been doing, and what could actually be spent today.
 *       **Each of those is a judgement, and all three are storage questions**, so they belong on
 *       this side of the boundary and not in the engine or a ViewModel.
 * What: watch the assessment, recomputed on every change to the ledger, the accounts or the
 *       onboarding envelopes.
 * Result: a ViewModel sees an [EmergencyFundPlan] and nothing else — no Room types, no DAOs.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *
 * **Nothing derived is stored**, for the reason `GoalRepository` gives: a target written to the
 * database would outlive the spending that produced it, and would go stale simply because a month
 * closed — the one input the user never edits.
 */
interface EmergencyFundRepository {
    /**
     * Watches the active profile's emergency-fund assessment.
     * Why:    every term of it moves on its own schedule — a transaction changes the essentials, a
     *         reconciliation changes the liquid balance — so a one-shot read would be stale before
     *         the user finished reading it.
     * Result: re-emitted on every relevant change. **Never null and never an error**: a profile the
     *         app has never watched spend yields an `UNKNOWN` assessment, which the screen renders
     *         as "we cannot size this yet" rather than an error state (P-04).
     * Input:  none — the active profile. Output: `Flow<EmergencyFundPlan>`.
     */
    fun observeEmergencyFund(): Flow<EmergencyFundPlan>

    /**
     * Stores which optional parts of a month the fund covers (ADR-0094).
     * Why:    the health score, the goals and the purchase advisor read the same fund, so the choice
     *         is saved in one place and all of them move together.
     *         While the demo is on, the settings store keeps it as the demo's own (ADR-0006).
     * Result: `Ok` and [observeEmergencyFund] re-emits; `Err(Storage)` with nothing changed.
     * Input:  [choice]. Output: `Result<Unit, AppError>`. Changelog: 2026-12-28 — Created.
     */
    suspend fun saveChoice(choice: EmergencyCoverChoice): Result<Unit, AppError>

    /**
     * Counts one optional part of a month in the fund, or leaves it out.
     * Why:    the fund takes a moment to be worked out again. A screen that saved all three parts as it
     *         showed them undid a switch moved just before. This changes one part of what is stored.
     * Result: as [saveChoice]; `Err` with nothing changed when the stored choice cannot be read.
     * Input:  [part] — needs are always counted, so they change nothing; [counted].
     * Output: `Result<Unit, AppError>`. Changelog: 2027-01-02 — Created.
     */
    suspend fun countPart(
        part: CoverPart,
        counted: Boolean,
    ): Result<Unit, AppError>

    /**
     * Answers a what-if without saving anything (ADR-0094; P-07).
     * Result: the engine's own answer. Input: [plan] — the fund as observed; [choice]; [months] — how
     *         many to hold; [setAsideSteps] — how far along the monthly slider.
     * Output: `Result<EmergencyWhatIf, AppError>`. Changelog: 2026-12-28 — Created.
     */
    fun tryOut(
        plan: EmergencyFundPlan,
        choice: EmergencyCoverChoice,
        months: Int,
        setAsideSteps: Int,
    ): Result<EmergencyWhatIf, AppError>
}

/**
 * What the emergency fund is worked out from (ADR-0094).
 * Why:  five sources that always travel together; bundled so the repository's constructor stays
 *       readable. Input: [ledger] — closed months, classified; [cover] — the bills and the months
 *       without them; [accounts]; [envelopes] — the setup budget; [settings] — holds the choice.
 * Output: immutable. Changelog: 2026-12-28 — Created.
 */
internal data class EmergencyFundSources(
    val ledger: Flow<List<MonthlyLedger>>,
    val cover: Flow<CoverLedger>,
    val accounts: Flow<List<Account>>,
    val envelopes: Flow<List<BudgetEnvelope>>,
    val settings: SettingsStore,
)

/**
 * The Room-backed [EmergencyFundRepository] (issue 7.2).
 *
 * Why:  `internal`, reached through [RepositoryFactory], like every other repository here.
 * What: combines three sources, resolves the three judgements, calls the engine once per emission.
 * Result: an [EmergencyFundPlan] per emission.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *
 *            2026-12-28 — Bills, wants and investments join needs, by the user's choice (ADR-0094).
 *            2026-12-29 — A stopped bill's payments leave needs and wants with bills on or off.
 *
 * **Five flows**, which is as many as `combine` has a typed overload for, so no term can be
 * transposed — the trap `SafeToSpendRepository` had to nest around when it reached a sixth source.
 */
internal class RoomEmergencyFundRepository(
    private val sources: EmergencyFundSources,
    private val engine: EmergencyFundEngine,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val rules: EmergencyFundRules = EmergencyFundRules(),
) : EmergencyFundRepository {
    /** One switch at a time: each reads the stored choice and writes it back. */
    private val choiceChanges = Mutex()

    override fun observeEmergencyFund(): Flow<EmergencyFundPlan> =
        combine(
            sources.ledger,
            sources.cover,
            sources.accounts,
            sources.envelopes,
            choice(),
        ) { history, cover, allAccounts, envelopes, choice ->
            // Read once per emission (TIM-001). The engine reads no clock of its own.
            val today = clock.today()
            val liquid = allAccounts.liquid()
            val lived = livedMonths(history, cover)
            val essentials = essentialsFrom(lived, envelopes)
            val result =
                engine.assess(
                    EmergencyFundInput(
                        monthlyEssentials = essentials.amount,
                        essentialsBasis = essentials.basis,
                        monthlyIncomes = history.map { it.income },
                        liquidFunds = liquid.fold(Money.ZERO) { running, account -> running + account.balance },
                        liquidAccountNames = liquid.map { it.name },
                        essentialCategoryNames = ESSENTIAL_NATURE_LABEL,
                        cover = coverFrom(lived, cover, essentials.basis),
                        choice = choice,
                        today = today,
                        nowUtcMillis = clock.nowUtcMillis(),
                        rules = rules,
                    ),
                )
            // An `Err` here means an amount that will not fit in a `Long` (MNY-001) — absurd data,
            // not a broken app. Reporting UNKNOWN keeps the screen renderable, which is what the
            // engine's own null-essentials branch exists to say.
            (result as? Ok)?.value ?: unknownFor(today)
        }.flowOn(dispatchers.io)

    override suspend fun saveChoice(choice: EmergencyCoverChoice): Result<Unit, AppError> =
        sources.settings.setEmergencyCover(choice)

    override suspend fun countPart(
        part: CoverPart,
        counted: Boolean,
    ): Result<Unit, AppError> =
        choiceChanges.withLock {
            sources.settings.observe().first().flatMap { saveChoice(it.emergencyCover.with(part, counted)) }
        }

    override fun tryOut(
        plan: EmergencyFundPlan,
        choice: EmergencyCoverChoice,
        months: Int,
        setAsideSteps: Int,
    ): Result<EmergencyWhatIf, AppError> =
        engine.tryOut(EmergencyWhatIfInput(plan, choice, months, setAsideSteps, clock.today()))

    /** The stored choice, or the rule's defaults while settings cannot be read. Output: a flow. */
    private fun choice(): Flow<EmergencyCoverChoice> =
        sources.settings.observe()
            .map { (it as? Ok)?.value?.emergencyCover ?: EmergencyCoverChoice() }
            .distinctUntilChanged()

    /**
     * The closed months somebody recorded needs in, without the bills that have ended.
     * Why:    a month with no needs is a month nobody recorded. That is decided on what was really paid,
     *         so stopping a bill never makes a recorded month look empty; then the ended bill's payments
     *         leave needs and wants, whether or not bills are counted (ADR-0094).
     * Result: the months. Input: [history]; [cover]. Output: `List<MonthlyLedger>`.
     * Changelog: 2026-12-29 — Created.
     */
    private fun livedMonths(
        history: List<MonthlyLedger>,
        cover: CoverLedger,
    ): List<MonthlyLedger> =
        history
            .filter { it.nature.needs > Money.ZERO }
            .map { month -> month.copy(nature = cover.withoutEnded[month.monthKey] ?: month.nature) }

    /**
     * The typical month beyond needs: bills, wants and investments (ADR-0094).
     * Why:    wants and investments keep their zero months, unlike needs. A month with no needs is a
     *         month nobody recorded; a month with no investment is a real answer, and dropping it would
     *         turn one investment into a monthly habit.
     * Result: the measurements; nothing beyond the bills while there is too little history.
     * Input:  [lived] — see [livedMonths]; [cover]; [basis] — an estimate from income cannot be told apart
     *         from the bills inside it, so the bills are listed but not added on top.
     *         Output: [EmergencyCover].
     * Changelog: 2026-12-28 — Created.
     */
    private fun coverFrom(
        lived: List<MonthlyLedger>,
        cover: CoverLedger,
        basis: EssentialsBasis,
    ): EmergencyCover {
        if (basis != EssentialsBasis.OBSERVED_MEDIAN) return EmergencyCover(bills = cover.bills)
        val besides = lived.mapNotNull { cover.besidesBills[it.monthKey] }.ifEmpty { lived.map { it.nature } }
        return EmergencyCover(
            needsBesidesBills = besides.map { it.needs }.lowerMedian(),
            bills = cover.bills,
            wants = lived.map { it.nature.wants }.lowerMedian(),
            wantsBesidesBills = besides.map { it.wants }.lowerMedian(),
            investments = lived.map { it.nature.invested }.lowerMedian(),
        )
    }

    /**
     * What a month of essential living costs, and where that figure came from.
     *
     * Why:    §10.1 wants `FixedLoad + median(SemiFixed) + essentialShare(Variable)`. This app
     *         already separates essential from discretionary at the point of classification (§8.3
     *         `NEED`), so the three terms are one query, and the **median** is what turns a stack of
     *         months into a typical one. The mean would not: a single annual insurance premium in
     *         one month of six lifts a mean by a sixth of the premium and lifts a median by nothing.
     *
     *         **The envelope is a fallback, not an equal.** It is what the user typed at onboarding
     *         and never revisits, so it is the answer only while there is nothing better — the same
     *         standing `QuickSetupEngine` gave it, now demoted rather than removed, because a
     *         day-one user still deserves a target.
     * Result: the amount and its [EssentialsBasis]. **`null` with `NONE` when neither is available**
     *         — never a zero, which would read as "you spend nothing" and size a target of ₹0.
     *         A median of zero is not an answer either: it is what is left when the only need on
     *         record was a bill that has ended (2026-12-29).
     * Input:  [lived] — the closed months with needs; [envelopes] — the onboarding envelopes.
     * Output: [Essentials].
     */
    private fun essentialsFrom(
        lived: List<MonthlyLedger>,
        envelopes: List<BudgetEnvelope>,
    ): Essentials {
        val observed = lived.map { it.nature.needs }.takeIf { it.size >= rules.minMonthsObserved }?.lowerMedian()
        if (observed != null && observed > Money.ZERO) {
            return Essentials(observed, EssentialsBasis.OBSERVED_MEDIAN)
        }
        val declared = envelopes.firstOrNull { it.nature == BudgetNature.NEED }?.amount
        return if (declared != null && declared > Money.ZERO) {
            Essentials(declared, EssentialsBasis.DECLARED_ENVELOPE)
        } else {
            Essentials(null, EssentialsBasis.NONE)
        }
    }

    /**
     * The accounts whose balance could be spent today.
     *
     * Why:    §10.1 defines liquid funds as "savings + cash + FDs breakable without major penalty +
     *         liquid MF", mapped by a per-account liquidity tier that "is stored per account and
     *         user-editable". **No such column exists.** Guessing a tier from [AccountType] would
     *         silently decide that every FD is breakable, or that none is, and both are wrong for
     *         somebody. So only the unambiguous types count.
     *
     *         This **understates** the runway, which fails in the safe direction, and the names are
     *         carried onto the assessment so the user can see exactly what was counted rather than
     *         wondering where their fixed deposit went (P-02). ADR-0034 records the deferral.
     * Result: the live, positive-balance bank and cash accounts. A negative balance is dropped
     *         rather than netted: an overdrawn account is a liability, and subtracting it here would
     *         understate a runway the user could genuinely spend.
     * Input:  the receiver — the profile's accounts. Output: the liquid ones.
     */
    private fun List<Account>.liquid(): List<Account> =
        filter { it.type in LIQUID_TYPES && it.includeInNetWorth && it.balance > Money.ZERO }

    /**
     * The assessment for a profile whose figures could not be resolved.
     * Why:    the engine's own `UNKNOWN` branch, reached without it — used only when `assess`
     *         returns an `Err`, which means an overflow rather than missing data.
     * Result: an [EmergencyFundPlan] the screen can render. Input: [today]. Output: the plan.
     */
    private fun unknownFor(today: java.time.LocalDate): EmergencyFundPlan =
        (
            engine.assess(
                EmergencyFundInput(
                    monthlyEssentials = null,
                    essentialsBasis = EssentialsBasis.NONE,
                    today = today,
                    nowUtcMillis = clock.nowUtcMillis(),
                    rules = rules,
                ),
            ) as Ok
        ).value

    /** The amount and its provenance, returned together so the two cannot be mismatched. */
    private data class Essentials(
        val amount: Money?,
        val basis: EssentialsBasis,
    )

    private companion object {
        /**
         * The account types whose balance is unambiguously spendable today.
         *
         * Deliberately short. Every other type needs the liquidity tier §10.1 describes and this
         * schema does not have — an `INVESTMENT` row is an FD or an equity fund or a PPF lock-in,
         * and the column that would tell them apart is a future issue (ADR-0034).
         */
        val LIQUID_TYPES = LIQUID_ACCOUNT_TYPES // shared with the forecast (issue 9.2)

        /**
         * What counted as essential, for the evidence §10.1 requires.
         *
         * A nature, not a list of categories: the essentials figure is the `NEED` total from §8.3's
         * fold, so naming the individual categories would imply a per-category breakdown the figure
         * was not built from. The categories editor is where a user changes which of theirs is a
         * need.
         */
        val ESSENTIAL_NATURE_LABEL = listOf("NEED")
    }
}

/** Result: the choice with [part] counted or not. Input: [part]; [counted]. Changelog: 2027-01-02 — Moved here. */
private fun EmergencyCoverChoice.with(
    part: CoverPart,
    counted: Boolean,
): EmergencyCoverChoice =
    when (part) {
        CoverPart.NEEDS -> this
        CoverPart.SUBSCRIPTIONS -> copy(subscriptions = counted)
        CoverPart.WANTS -> copy(wants = counted)
        CoverPart.INVESTMENTS -> copy(investments = counted)
    }
