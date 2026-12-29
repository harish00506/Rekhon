package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.getOrNull
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.dao.DecidedRuleRow
import com.aicfo.core.database.dao.RecurringCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.recurring.RecurringCandidate
import com.aicfo.domain.engines.recurring.RecurringEngine
import com.aicfo.domain.engines.recurring.RecurringInput
import com.aicfo.domain.engines.recurring.RecurringSeries
import com.aicfo.domain.engines.recurring.isAnsweredBy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Proposes recurring series, and records what the user decided (issue 3.7; FR-TXN-006, ARC-005).
 *
 * Why:  FR-TXN-006 has two halves and this class is the second one. The engine finds the pattern;
 *       this decides **which rows it may look at** and **which proposals the user has already
 *       answered**. That second half is the load-bearing one: a detector that re-proposes a series
 *       the user rejected last week is the app arguing with them, and the acceptance criterion
 *       *"decisions feed back as data, not code"* is satisfied here — by a row in `recurring_rule`,
 *       read back on the next emission — rather than by a flag somewhere in the UI.
 * What: one observed read for the proposals, and two writes for confirm and dismiss.
 * Result: the transactions list can offer a series and never offer it twice.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *
 * **The only class in this issue allowed to touch a DAO (ARC-005).** The engine above it is pure
 * Kotlin and never sees Room; the ViewModel below it sees [RecurringSeries] and never sees an entity.
 *
 * **It detects nothing itself (P-03)** and **creates nothing on its own (P-07)**: every proposal
 * comes from [RecurringEngine], and a `recurring_rule` row is written only from [confirm] or
 * [dismiss] — both of which are user actions.
 */
interface RecurringRepository {
    /**
     * Observes the series worth proposing to whichever profile is active.
     *
     * Why:    re-run on every ledger change, because the whole point is that the *second* rent
     *         payment turns a one-off into a proposal — a snapshot taken at app start would show
     *         nothing until the next launch. Cheap enough to re-run: the query is four columns over
     *         a bounded window and the detector is a group-and-sort.
     * Result: emits on every change to the ledger **or** to the user's decisions. Empty for a new
     *         profile, and empty when a read fails — a screen section that renders nothing is the
     *         right degradation for a feature the user did not ask for (P-04).
     * Input:  none (the window comes from the injected `Clock`, TIM-001).
     * Output: `Flow<List<RecurringSeries>>`, ordered by merchant.
     */
    fun observeSuggestions(): Flow<List<RecurringSeries>>

    /**
     * Records that the user accepted a proposal (FR-TXN-006's "user confirms").
     * Why:    a confirmed rule is what issue 9.2's forecast projects from, so it stores the amount,
     *         the cadence and the next due date the engine derived rather than re-deriving them —
     *         AI-ARC-006's point exactly: the figure and the engine version that produced it are
     *         stored together, so the rule stays explainable after the detector is rewritten.
     * Result: `Ok(Unit)` and the series leaves [observeSuggestions] — **it does not post a
     *         transaction** (P-07); a rule predicts, it does not move money. `Err(Storage)` on a
     *         write failure, with nothing written.
     * Input:  [series] — one proposal, as emitted. Output: `Result<Unit, AppError>`.
     */
    suspend fun confirm(series: RecurringSeries): Result<Unit, AppError>

    /**
     * Records that the user rejected a proposal.
     * Why:    P-07 — "no" has to be as durable as "yes". A dismissal writes the same row as
     *         [confirm] with `dismissed_at_utc_millis` stamped, so the merchant is remembered as
     *         *decided* while the rule itself stays inactive and out of every read.
     * Result: `Ok` and the series leaves [observeSuggestions] **and does not come back**.
     *         `Err(Storage)` on a write failure. Changelog: 2026-12-24 — returns the id, so the
     *         rejection can be undone (ADR-0091).
     * Input:  [series] — one proposal, as emitted.
     * Output: `Result<String, AppError>` — the id of the row that records the rejection.
     */
    suspend fun dismiss(series: RecurringSeries): Result<String, AppError>

    companion object {
        /**
         * How far back the detector reads, in days.
         *
         * Why: **two years, because that is the shortest window a yearly cadence can be seen in.**
         *      FR-TXN-006 needs two occurrences, and two yearly occurrences span a year plus a
         *      tolerance — anything shorter would make the yearly branch dead code. It is also a
         *      cap, not an ideal: a window that grew without bound would make the detector's cost
         *      grow with the age of the profile, on a query that re-runs on every ledger change.
         */
        const val LOOKBACK_DAYS = 730L
    }
}

/**
 * The Room-backed [RecurringRepository].
 * Why:    ARC-003 — one public interface, an internal implementation, assembled by the DI graph.
 * Result: the implementation injected into the transactions ViewModel.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — Proposals carry tagged plans; decisions match on name and amount;
 *            rules are keyed by tier and store the full cadence code.
 *
 * Input:  [database] — taken whole because the read spans `transactions` and `recurring_rule`;
 *         [engine] — finds every pattern (P-03); [clock] — supplies the window and every stamped
 *         instant, never a wall-clock read (TIM-001); [dispatchers]; [activeProfileId] — which
 *         profile to read and write, so the demo gets its own proposals.
 * Output: a working repository.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomRecurringRepository(
    private val database: CfoDatabase,
    private val engine: RecurringEngine,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
) : RecurringRepository {
    override fun observeSuggestions(): Flow<List<RecurringSeries>> =
        // flatMapLatest, not map: entering or leaving the demo must *switch* which queries are
        // being observed, cancelling the previous ones — as the repositories beside it do.
        activeProfileId
            .flatMapLatest { profileId ->
                // clock.today() inside the lambda, not captured outside: the flow may outlive
                // midnight, and re-reading is what makes the window roll over with the profile's day.
                val today = clock.today()
                val from = today.minusDays(RecurringRepository.LOOKBACK_DAYS).toString()
                combine(
                    database.transactionDao().observeRecurringCandidates(profileId, from, today.toString()),
                    database.recurringRuleDao().observeDecidedRules(profileId),
                    database.recurringRuleDao().observeStopped(profileId),
                ) { rows, decided, stopped -> suggest(rows, decided, stopped) }
            }
            .flowOn(dispatchers.io)

    override suspend fun confirm(series: RecurringSeries): Result<Unit, AppError> =
        save(series, dismissed = false).flatMap { Ok(Unit) }

    override suspend fun dismiss(series: RecurringSeries): Result<String, AppError> = save(series, dismissed = true)

    /**
     * Runs the detector and drops anything the user has already answered.
     * Why:    the exclusion is applied **after** detection rather than by filtering the candidate
     *         rows before it. Filtering first would be cheaper and wrong: the rows behind a decided
     *         merchant are still part of the ledger, and removing them could change the cadence the
     *         detector reads for a *different* merchant if the two ever shared a normalised name.
     *         Doing it here also keeps the engine free of any notion of a "decision" at all.
     *
     *         **A detector failure yields an empty list, not a crash.** The realistic cause is a
     *         malformed date on one row, and a proposal section that quietly renders nothing is the
     *         right degradation for a feature nobody asked for — losing the whole transactions
     *         screen to it would not be.
     * Result: the series to propose.
     *
     *         2026-12-20: matched on name **and** amount (`isAnsweredBy`), because one payee can now
     *         hold several series — answering Jio's ₹299 plan must not hide its ₹719 plan.
     * Input:  [rows] — the candidate projection, with each row's tagged plan; [decided] — every rule
     *         the user has confirmed, dismissed or deleted, by name and amount; [stopped] — the bills
     *         they ended. Those answer only up to the day of the stop, by dropping the payments they
     *         covered; what was paid after it can be proposed again.
     * Output: `List<RecurringSeries>`. Changelog: 2026-12-29 — [stopped] (ADR-0094).
     */
    private fun suggest(
        rows: List<RecurringCandidateRow>,
        decided: List<DecidedRuleRow>,
        stopped: List<RecurringRuleEntity>,
    ): List<RecurringSeries> {
        val ended = stopped.map { merchantKey(it.name) to it.amountMinor }
        val candidates =
            rows.withoutEnded(stopped.mapNotNull { it.endedBill(clock) }).map { row ->
                RecurringCandidate(
                    transactionId = row.id,
                    // Non-null by the query's WHERE; the column is nullable, so Kotlin needs the fallback.
                    merchant = row.merchant.orEmpty(),
                    amount = Money(row.amountMinor),
                    bookedOn = row.bookedOnIsoDate,
                    plan = row.recurringPlan,
                )
            }
        val detected = engine.detect(RecurringInput(candidates, nowUtcMillis = clock.nowUtcMillis())).getOrNull()
        return detected.orEmpty().filterNot { series ->
            decided.any { rule ->
                (merchantKey(rule.name) to rule.amountMinor) !in ended &&
                    series.isAnsweredBy(rule.name, Money(rule.amountMinor))
            }
        }
    }

    /**
     * Writes the user's decision as a `recurring_rule` row.
     * Why:    one function for both answers, because confirm and dismiss differ in exactly two
     *         fields. Writing them separately would be two nearly identical bodies whose drift
     *         nobody would notice — and the field that must not drift is `name`, which is what
     *         `observeDecidedNames` matches on to stop the proposal coming back.
     * Result: `Ok(id)` once the row is present, or `Err(Storage)` with nothing written.
     * Input:  [series] — the proposal; [dismissed] — `true` when the user said "not recurring".
     * Output: `Result<String, AppError>` — the row's id.
     */
    private suspend fun save(
        series: RecurringSeries,
        dismissed: Boolean,
    ): Result<String, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult {
                val now = clock.nowUtcMillis()
                val profileId = activeProfileId.first()
                // The label, so Jio's plans are "Jio" (a price tier, keyed by amount
                // too) or "Jio · Unlimited 28d" (a tagged plan) and never collide.
                val id = recurringRuleId(profileId, series.label, series.tierAmount())
                database.recurringRuleDao().upsertAll(
                    listOf(
                        RecurringRuleEntity(
                            id = id,
                            profileId = profileId,
                            name = series.label,
                            amountMinor = series.medianAmount.minor,
                            // Lower-cased: the column holds a code, not copy. The UI maps it to a
                            // word through `TransactionLabels`, so a translation never reaches here.
                            // `every_84_days` for an N-day plan (CadenceCode); the 1.1 code still reads.
                            cadence = series.cadenceCode,
                            nextDueIsoDate = series.nextDueIsoDate,
                            // FR-TXN-009 provenance: this rule came from the detector, not from
                            // quick setup and not from the user typing it in.
                            source = SOURCE_DETECTED,
                            isConfirmed = !dismissed,
                            dismissedAtUtcMillis = now.takeIf { dismissed },
                            createdAtUtcMillis = now,
                            updatedAtUtcMillis = now,
                        ),
                    ),
                )
                id
            }
        }

    /**
     * The candidates without the payments of bills the user stopped.
     * Why:    a tagged plan is one series whatever it cost, so its older prices go with the stopped one;
     *         only what came after the last payment at that price can be a new bill.
     * Result: the rows. Input: the receiver; [ended]. Output: the rows. Changelog: 2026-12-29 — Created.
     */
    private fun List<RecurringCandidateRow>.withoutEnded(ended: List<EndedBill>): List<RecurringCandidateRow> =
        ended.fold(this) { rows, bill ->
            val covered = rows.filter { row -> row.price()?.let { bill.covers(it, row.bookedOnIsoDate) } == true }
            val last = covered.maxOfOrNull { it.bookedOnIsoDate }
            val older = rows.filter { last != null && it.bookedOnIsoDate <= last && it.isOfPlan(bill.price) }
            rows - (covered + older).toSet()
        }

    /** Whether a candidate carries the bill's own plan tag, at any price. Output: [Boolean]. */
    private fun RecurringCandidateRow.isOfPlan(bill: BillPrice): Boolean =
        bill.plan != null && merchantKey(merchant) == bill.payee && merchantKey(recurringPlan) == bill.plan

    /** What a candidate paid, to whom. Output: [BillPrice], or `null` for money in. */
    private fun RecurringCandidateRow.price(): BillPrice? =
        merchantKey(merchant)?.takeIf { amountMinor < 0L }
            ?.let { BillPrice(it, merchantKey(recurringPlan), Money(-amountMinor)) }

    private companion object {
        /** `recurring_rule.source` for a row the detector proposed (FR-TXN-009). */
        const val SOURCE_DETECTED = "detected"
    }
}

/**
 * The id of the rule one profile holds for one merchant (issue 3.7).
 *
 * Why:    **derived, not minted** — the mechanism `netWorthSnapshotId` already uses. It makes the
 *         write idempotent under `REPLACE`: a user who confirms a proposal, deletes the rule and is
 *         proposed it again updates one row rather than accumulating three rules for one landlord.
 *         It also removes an `IdGenerator` from the repository — a derived key is reproducible in a
 *         test by construction (P-08), with nothing to inject.
 * Result: a stable id. Input: [profileId]; [merchant] — normalised to the same lower-cased key
 *         `observeDecidedNames` matches on, so case alone cannot mint a second rule;
 *         [tierAmount] — for an automatic price tier, its amount, so Jio's ₹299 and ₹719 plans get
 *         two rules; `null` for a tagged plan, whose name already says which plan it is.
 * Output: [String].
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — [tierAmount]: one payee can hold several series.
 */
internal fun recurringRuleId(
    profileId: String,
    merchant: String,
    tierAmount: Money? = null,
): String = "$profileId:recurring:${merchant.trim().lowercase()}" + tierAmount?.let { ":${abs(it.minor)}" }.orEmpty()

/**
 * The amount a proposal's rule id is keyed by: its median for an automatic price tier, none for a
 * tagged plan (whose label already names it).
 * Result: the amount, or `null`. Input: the receiver. Output: [Money]?.
 * Changelog: 2026-12-20 — Created.
 */
internal fun RecurringSeries.tierAmount(): Money? = medianAmount.takeIf { plan == null }
