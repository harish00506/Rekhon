package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.getOrNull
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.goals.GoalProjection
import com.aicfo.domain.engines.quicksetup.BudgetEnvelope
import com.aicfo.domain.engines.quicksetup.BudgetNature
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.safetospend.SafeToSpendEngine
import com.aicfo.domain.engines.safetospend.SafeToSpendInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn

/**
 * Assembles what Safe-to-Spend is computed from (issue 5.2; §5.2, §14, ARC-005).
 *
 * Why:  `RULE-STS`'s formula is a subtraction, and [SafeToSpendEngine] owns it. What it cannot own
 *       is **which rows belong in each term** — that is five different storage questions, and every
 *       one of them is a place the figure can go quietly wrong:
 *
 *       - *Where does income come from?* `RULE-STS.income_basis` says the quick-setup envelopes,
 *         falling back to the ledger. A month-to-date figure alone would read deeply negative for
 *         twenty-seven days and jump on payday — it would measure the salary calendar, not the user.
 *       - *What has the month already claimed?* Bills, SIPs and EMIs each belong in one term only;
 *         [MonthCommitmentsSource] decides which (ADR-0097).
 *       - *Is there an income basis at all?* A profile with neither declares nothing, and the answer
 *         is an absence, not a confident ₹0 (P-03).
 * What: one observed read, folding five existing reads into one engine call.
 * Result: the home screen's headline figure, with the breakdown that explains it.
 * Changelog: 2026-08-16 — Created for issue 5.2.
 *            2026-12-30 — ADR-0097: bills every month, EMIs, and one place that decides each payment's term.
 *
 * **It computes nothing itself (P-03).** Every rupee of arithmetic is [SafeToSpendEngine]'s; this
 * class only sums the rows it decided belong in each term, and folding a set of rows is the same
 * work `BudgetRepository` does before calling its own engine.
 */
fun interface SafeToSpendRepository {
    /**
     * Observes what is still safe to spend this month, for whichever profile is active.
     *
     * Why:    a Flow rather than a one-off read, because every term moves under the screen — an
     *         expense added, a bill scheduled, a budget edited. The same `activeProfileId` seam the
     *         repositories beside it use, so the demo gets its own figure and the dashboard follows
     *         without knowing demo mode exists (issue 2.4).
     * Result: emits on every change to the budget, the ledger or the user's recurring rules.
     *         **`null` when the profile has no income basis at all** — no quick-setup envelopes and
     *         nothing credited this month — which the screen renders as "not worked out yet" rather
     *         than as ₹0. A confident zero would be a figure the app made up (P-03), and it is
     *         indistinguishable from a real month with nothing left. `null` again if the engine
     *         cannot compute (arithmetic that will not fit a `Long`), for the same reason
     *         `RecurringRepository` degrades a detector failure to an empty list: one card showing an
     *         absence beats the whole home screen showing an error.
     * Input:  none (the month comes from the injected `Clock`, TIM-001).
     * Output: `Flow<SafeToSpend?>`.
     */
    fun observeSafeToSpend(): Flow<SafeToSpend?>
}

/**
 * The Room-backed [SafeToSpendRepository].
 * Why:    ARC-003 — one public interface, an internal implementation, assembled by the DI graph.
 * Result: the implementation injected into the dashboard ViewModel.
 * Changelog: 2026-08-16 — Created for issue 5.2.
 *
 * **Mostly built on other repositories, deliberately.** Three of its five terms are already exposed
 * by [TransactionRepository] and [QuickSetupRepository], and `observeNatureBreakdown()` in
 * particular is a five-way join plus a per-transaction engine call (issue 4.3). Re-deriving that
 * here to keep every read a direct DAO call would be a second definition of "what this month's money
 * became", and the two would drift. The seam is not new — `RoomReceiptRepository` (3.8) and
 * `RoomSmsRepository` (3.9) both take a [TransactionRepository] for the same reason. ARC-005 is
 * untouched: every DAO read still happens inside a repository, and no entity escapes this file.
 *
 * Input:  [commitments] — bills, SIPs and EMIs;
 *         [transactions] — cash flow and the nature breakdown;
 *         [quickSetup] — the persisted budget envelopes; [engine] — computes every figure (P-03);
 *         [clock] — supplies the month, never a wall-clock read (TIM-001); [dispatchers];
 *         [activeProfileId] — which profile the recurring read resolves to.
 * Output: a working repository.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // Seven collaborators, each the one legitimate source of one term.
internal class RoomSafeToSpendRepository(
    private val commitments: MonthCommitmentsSource,
    private val transactions: TransactionRepository,
    private val quickSetup: QuickSetupRepository,
    private val goals: GoalRepository,
    private val engine: SafeToSpendEngine,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
) : SafeToSpendRepository {
    override fun observeSafeToSpend(): Flow<SafeToSpend?> =
        // flatMapLatest, not map: entering or leaving the demo must *switch* which queries are being
        // observed, cancelling the previous ones — as the repositories beside it do.
        activeProfileId
            .flatMapLatest { profileId ->
                // Inside the lambda, not captured outside: the flow may outlive midnight, and
                // re-reading is what makes the window roll over with the profile's day (TIM-001).
                val month = MonthWindow.current(clock.today())
                combine(
                    combine(
                        quickSetup.observeLatestEnvelopes(profileId),
                        transactions.observeMonthCashFlow(),
                        transactions.observeNatureBreakdown(),
                    ) { envelopes, cashFlow, nature ->
                        MonthTerms(
                            incomeBasis(envelopes, cashFlow.income),
                            nature.trueSpend,
                            envelopes.savingsPlanned(),
                        )
                    },
                    commitments.observe(flowOf(profileId)),
                    goals.observeGoals(),
                ) { terms, claimed, goalProjections ->
                    terms.income?.let { figure(month, it, terms, claimed, goalProjections.requiredMonthly()) }
                }
            }.flowOn(dispatchers.io)

    /**
     * Hands the resolved terms to the engine.
     * Why:    planned savings are the **largest** of the savings envelope, what the goals need and the
     *         SIPs of the month: a SIP is how the plan is carried out, not a further claim (ADR-0097).
     * Result: the figure, or `null` when the arithmetic will not fit a `Long`.
     * Input:  [month]; [income]; [terms]; [claimed]; [goalsRequired]. Output: `SafeToSpend?`.
     * Changelog: 2026-08-16 — Created for issue 5.2.
     *            2026-12-30 — ADR-0097: loan payments, and SIPs inside the planned savings.
     */
    private fun figure(
        month: MonthWindow,
        income: Money,
        terms: MonthTerms,
        claimed: MonthCommitments,
        goalsRequired: Money,
    ): SafeToSpend? =
        engine.compute(
            SafeToSpendInput(
                income = income,
                spentToDate = terms.spent,
                scheduled = claimed.scheduled,
                recurringDue = claimed.billsDue,
                loanPayments = claimed.loans,
                goalContributionsRemaining = maxOf(terms.savingsPlanned, goalsRequired, claimed.investments),
                inputWindow = "${month.startIsoDate}..${month.endIsoDate}",
                nowUtcMillis = clock.nowUtcMillis(),
            ),
        ).getOrNull()
}

/** The terms read from the plan and the month so far. Input: [income]; [spent]; [savingsPlanned]. */
private data class MonthTerms(
    val income: Money?,
    val spent: Money,
    val savingsPlanned: Money,
)

/**
 * What the user's goals need each month (issue 7.1; §15, AI-GOAL).
 *
 * Why:    the real version of the term ADR-0021 stood in for. The engine already computes each
 *         goal's required monthly; this only adds them up.
 * Result: the sum, or `Money.ZERO` when there are no goals.
 * Input:  the receiver — the projected goals. Output: [Money].
 * Changelog: 2026-08-30 — Created for issue 7.1.
 */
private fun List<GoalProjection>.requiredMonthly(): Money = map { it.requiredMonthly }.sum()

/**
 * Resolves `RULE-STS.income_basis` — the declared budget, else the ledger (issue 5.2).
 *
 * Why:    the envelopes are what quick setup split the user's stated monthly income into, so their
 *         total *is* that income and it is stable from the 1st. The ledger's month-to-date income is
 *         the fallback for a profile that skipped quick setup — less stable, but true, and better
 *         than nothing. **Neither being positive is an absence, not a zero**: a figure computed from
 *         no income at all would be a confident negative number built on a fact nobody supplied
 *         (P-03), so the card shows its pending state instead.
 * Result: the income to use, or `null` when there is no basis.
 * Input:  [envelopes] — the persisted budget; [actualIncome] — this month's posted income, a
 *         non-negative magnitude. Output: `Money?`.
 * Changelog: 2026-08-16 — Created for issue 5.2.
 */
private fun incomeBasis(
    envelopes: List<BudgetEnvelope>,
    actualIncome: Money,
): Money? {
    val declared = envelopes.fold(Money.ZERO) { running, envelope -> running + envelope.amount }
    val income = if (declared > Money.ZERO) declared else actualIncome
    return income.takeIf { it > Money.ZERO }
}

/**
 * The month's savings envelope, in full (issue 5.2; §5.2).
 *
 * Why:    §5.2 names "goal contributions" as a term. Since issue 7.1 the goals engine supplies the
 *         real figure, and this is no longer a stand-in for it — it is the **other** half of a
 *         `maxOf`. A user's declared monthly saving does not stop being planned saving because they
 *         have not named a goal for it, and dropping it the day goals shipped would have made
 *         Safe-to-Spend jump *upwards* for every existing user with an INVEST envelope and no goals
 *         — optimistic in exactly the way §5.2 exists to prevent. Taking the greater of the two
 *         counts each planned rupee once and can only ever hold the figure down. See ADR-0033.
 *
 *         **In full, deliberately — not netted against what has already been saved.** Netting looks
 *         obviously right and is wrong, because §8.3's `trueSpend` is `NEED + WANT` and therefore
 *         *already excludes* every conversion. Money that went into an SIP is in neither
 *         `spentToDate` nor here-minus-what-was-saved, so netting would leave it deducted from
 *         nothing at all — Safe-to-Spend would rise by exactly the amount the user had just saved,
 *         which is the opposite of the truth. Taking the envelope whole counts each planned rupee
 *         exactly once, whether it has moved yet or not, and keeps the figure steady across the
 *         month instead of stepping up on the day the SIP debits.
 *
 *         It also makes the conversion's *mechanism* irrelevant: an SIP booked as an expense row and
 *         one booked as a transfer to a mutual-fund account are both excluded from `trueSpend` by
 *         §8.3, so both are covered here once.
 * Result: the envelope, or `Money.ZERO` when the user has no savings envelope at all.
 * Input:  the receiver — the persisted envelopes. Output: [Money].
 * Changelog: 2026-08-16 — Created for issue 5.2.
 */
private fun List<BudgetEnvelope>.savingsPlanned(): Money =
    firstOrNull { it.nature == BudgetNature.INVEST }?.amount ?: Money.ZERO
