package com.aicfo.feature.dashboard

import androidx.compose.runtime.Immutable
import com.aicfo.core.model.Money
import com.aicfo.data.repository.CashFlowSummary
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.data.repository.CategoryBudgetAlert
import com.aicfo.data.repository.FeedInsight
import com.aicfo.data.repository.FilteredTransaction
import com.aicfo.domain.engines.forecast.CashFlowForecast
import com.aicfo.domain.engines.healthscore.HealthScore
import com.aicfo.domain.engines.insight.InsightType
import com.aicfo.domain.engines.nature.NatureBreakdown
import com.aicfo.domain.engines.orderofoperations.OrderOfOperations
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.stream.StreamProfile

/**
 * Everything the dashboard renders, as one value (ARC-004).
 *
 * Why:  §21.2 requires UI state to be **one immutable data class per screen**, exposed as a
 *       `StateFlow`. One value rather than several means a screen can never render a half-updated
 *       mix — a new balance beside a stale spending split — and it makes every state the screen can
 *       be in nameable in a test. `@Immutable` also lets Compose skip recomposition when nothing
 *       changed, which matters on a screen that observes several flows.
 * What: the loading flag, the figures, and any error to surface.
 * Result: the reference shape every other screen in this app copies.
 * Changelog: 2026-07-25 — Created for issue 1.10 as the ARC-004 reference implementation.
 *
 * **Every figure here is now engine-derived (issue 5.2).** [spendSplit] comes from the budget
 * envelopes quick setup persisted (FR-ONB-002), [netWorth] from the daily snapshot (FR-ACC-005), and
 * [safeToSpend] — the last literal on this screen, a hardcoded ₹12,500 from issue 1.10 until now —
 * from `SafeToSpendEngine` (§5.2, AI-STS). Amounts are [Money] (`Long` paise, MNY-001) throughout,
 * because a screen that renders a `Double` teaches the wrong pattern to everything that copies it.
 *
 * Input:  [isLoading]; [safeToSpend] — **`null` until the first emission, and for a profile with no
 *         income basis at all** (see `SafeToSpendRepository.observeSafeToSpend`), which the screen
 *         renders as an absence rather than ₹0; [netWorth]; [spendSplit] — **`null` when the user
 *         skipped quick setup**, which the screen renders as an empty state. Deliberately not a
 *         zeroed `SpendSplit`: a bar of three zeroes is indistinguishable from a real budget of
 *         nothing, and showing one to a user who has no budget is a number the app made up (P-03).
 *         [errorCode].
 * Output: an immutable snapshot for the composable.
 */
@Immutable
data class DashboardUiState(
    val isLoading: Boolean = true,
    /**
     * What is still safe to spend this month, with the breakdown that explains it (issue 5.2;
     * §5.2, AI-STS).
     *
     * Carried whole rather than as a bare [Money], because §5.2's acceptance criterion is that the
     * card shows "the breakdown/rule that produced it; never a black-box number" — and the only way
     * the lines can be guaranteed to add up to the headline is for both to arrive from the engine
     * together. A state holding only the amount would force the screen to re-derive the terms, and
     * the two could then disagree.
     *
     * `null` before the first emission **and** for a profile with no income basis, which are
     * rendered identically and deliberately: neither is a ₹0 anyone told this app about (P-03), the
     * same rule [netWorth] follows.
     */
    val safeToSpend: SafeToSpend? = null,
    /**
     * The latest stored snapshot's net worth, or **`null` before the first one is taken** (2.6).
     *
     * Nullable rather than zeroed for the same reason [spendSplit] is: a user who onboarded a minute
     * ago has no snapshot, and ₹0 is both a figure the app made up (P-03) and indistinguishable from
     * a real net worth of nothing. The screen renders the absence.
     */
    val netWorth: Money? = null,
    val spendSplit: SpendSplit? = null,
    /**
     * What this month's money actually became (issue 4.3; SRS §8.3).
     *
     * **Not the same number as [spendSplit], and the difference is the point.** That is the *budget*
     * — what the user planned, from the quick-setup envelopes. This is what happened, classified by
     * §8.3.1 from the ledger. A dashboard that showed only the plan would be a dashboard that never
     * disagreed with the user.
     *
     * `null` until the first emission, and `NatureBreakdown.isEmpty` for a month with nothing in it
     * — the screen renders an empty state for both rather than a row of zeroes, which is a figure
     * the app made up (P-03), the same rule [spendSplit] follows.
     */
    val natureBreakdown: NatureBreakdown? = null,
    /**
     * What recurs and what is budgetable, over the last six closed months (issue 9.1; §8.2 AI-CLS
     * Stage 2).
     *
     * `null` until the first emission and when the classification fails; a profile with no expense
     * streams renders nothing either — "fixed ₹0.00" would be a claim about commitments nobody has
     * recorded (P-03).
     */
    val streamProfile: StreamProfile? = null,
    /**
     * The next ninety days (issue 9.2; §9 AI-FCT).
     *
     * `null` until the first emission and when the forecast fails — a stale forecast shown as current
     * would be worse than none.
     */
    val forecast: CashFlowForecast? = null,
    /**
     * The Financial Health Score (issue 9.4; §14 AI-FHS).
     *
     * `null` until the first emission and when scoring fails. A profile with no data at all has a
     * score object whose total is `null` — the card then says so rather than showing "0".
     */
    val health: HealthScore? = null,
    /**
     * What needs attention (issue 9.5; §7.2 AI-ORCH, FR-HOME-001's "top 3").
     *
     * Empty until the first read, and empty when nothing needs attention — the feed says nothing
     * rather than saying "all good", which would be a claim the orchestrator did not make.
     */
    val insights: List<FeedInsight> = emptyList(),
    /**
     * This month's income, expense and net (issue 5.1; FR-DASH-*).
     *
     * `null` until the first emission — the same rule [netWorth] follows, and for the same reason:
     * a zeroed card before the read has actually happened would be a figure the app made up (P-03).
     */
    val cashFlow: CashFlowSummary? = null,
    /**
     * Every category with its live status this month (issue 5.1; FR-DASH-*).
     *
     * `null` until the first emission; **not the same absence as "nothing budgeted"**, which is an
     * empty list once [BudgetTotals] filters out the unbudgeted rows — see [budgetTotals]. Kept as
     * the raw rows, not a total, so the getter is the one place that sums them (P-03: the state
     * itself computes nothing, [BudgetsUiState] in `:feature:budgets` makes the same choice).
     */
    val budgets: List<CategoryBudget>? = null,
    /**
     * Budgets currently sitting in an alert band, for the "needs attention" line (issue 5.1;
     * FR-DASH-*; FR-BUD-004).
     *
     * Empty by default rather than nullable: unlike [budgets], a bare list is never ambiguous here —
     * "no alerts yet" and "genuinely nothing to warn about" render identically. Derived from
     * [budgets] in the same update, via `BudgetRepository.alertFor` — not its own read, and not its
     * own failure mode: a broken budgets read surfaces through [errorCode] exactly once, not once
     * per figure it happens to affect.
     */
    val budgetAlerts: List<CategoryBudgetAlert> = emptyList(),
    /**
     * The newest few transactions, for the recent-activity preview (issue 5.1; FR-DASH-*).
     *
     * `null` until the first emission, for the reason [budgets] gives — the empty list is a real
     * state (a brand-new profile) and must read differently from "not read yet".
     */
    val recentActivity: List<FilteredTransaction>? = null,
    /**
     * The Financial Order of Operations — the card leads with its top action (issue 7.5; §36,
     * FOO-002).
     *
     * Carried whole, for the reason [safeToSpend] is: the card shows the stage, its reason, its
     * amount and its rule together, and all four must come from one engine result or they could
     * disagree. `null` until the first emission, which the card renders as "working it out" — **not**
     * as "nothing to do", a different finding with its own state on the result.
     */
    val orderOfOperations: OrderOfOperations? = null,
    /**
     * Where the export/import feature is right now (issue 5.4; §5.10).
     *
     * One field rather than four booleans, because the states are mutually exclusive and a screen
     * showing a confirmation dialog *and* a success message at once would be a bug the type system
     * should refuse. Absent by default — this is a thing the user does occasionally, not a
     * permanent section of the dashboard.
     */
    val archive: ArchiveUiState = ArchiveUiState.Idle,
    /**
     * An `AppError.code` when something failed, else `null`.
     * The **code**, not a message: the wording belongs in this feature's `strings.xml` (§21.6), so
     * the state stays free of user-visible copy and the screen can localise it.
     */
    val errorCode: String? = null,
) {
    /**
     * The month's budgeted and spent totals across every **budgeted** category (issue 5.1).
     *
     * Why:    unbudgeted categories carry `budgeted = Money.ZERO` by construction (`CategoryBudget`'s
     *         own doc comment) but real spend, and folding their spend into this total would make
     *         "spent" exceed "budgeted" by exactly the amount nobody planned for — a card that reads
     *         as a blown budget when nothing was ever budgeted. Excluding them is what
     *         `:feature:budgets`' own `PlannedSection` does for the same reason.
     * Result: the totals, or `null` when [budgets] has not loaded yet **or** nothing has been
     *         budgeted this month — both render the same empty state, matching how the screen
     *         already treats "not loaded" and "genuinely nothing" for [spendSplit].
     * Input:  none — reads [budgets]. Output: `BudgetTotals?`.
     */
    val budgetTotals: BudgetTotals?
        get() {
            val planned = budgets?.filterNot { it.isUnbudgeted }
            if (planned.isNullOrEmpty()) return null
            return BudgetTotals(
                budgeted = planned.fold(Money.ZERO) { running, row -> running + row.status.budgeted },
                spent = planned.fold(Money.ZERO) { running, row -> running + row.status.spent },
            )
        }

    /**
     * The budget alerts Home still needs to mention, once the insight feed has spoken.
     * Why:    the fourth Home review (ADR-0085, rule E) found "Dining is over its budget" as an
     *         insight card and again, a few lines down, as "1 category needs attention". An alert
     *         whose category already has a BUDGET_OVERSPENT insight in [insights] is that same
     *         warning said twice; the insight is the fuller of the two, so it stays.
     * Result: [budgetAlerts] minus those whose category is the subject of an overspent insight
     *         (the insight engine puts the category id in `subject`). Order is kept.
     * Input:  none — reads [budgetAlerts] and [insights]. Output: `List<CategoryBudgetAlert>`.
     * Changelog: 2026-12-19 — Created for the fourth Home review.
     */
    val budgetAlertsNotInFeed: List<CategoryBudgetAlert>
        get() {
            val covered =
                insights
                    .filter { it.insight.type == InsightType.BUDGET_OVERSPENT }
                    .mapNotNull { it.insight.subject }
                    .toSet()
            return budgetAlerts.filterNot { it.category.id in covered }
        }
}

/**
 * Where the export/import archive feature is (issue 5.4; §5.10, §34).
 *
 * Why:  a sealed hierarchy rather than flags, because the interesting state — "an archive is
 *       waiting to be applied and will destroy what is on this device" — carries data and must not
 *       coexist with any other. [PendingImport] holding the JSON is what makes the confirmation
 *       real: the file has been read and parsed nowhere yet, so backing out costs nothing and
 *       confirming needs no second trip to the picker.
 * Result: what the dashboard renders below the actions.
 * Changelog: 2026-08-16 — Created for issue 5.4.
 */
@Immutable
sealed interface ArchiveUiState {
    /** Nothing to say — the ordinary state. */
    data object Idle : ArchiveUiState

    /** An export or import is in flight. Both can take a moment on a large ledger. */
    data object Working : ArchiveUiState

    /**
     * The archive is ready and the screen must write it to the picked destination.
     *
     * Why: the ViewModel cannot write a file — that needs a `Uri` and a `ContentResolver`, which are
     *      Android types the screen owns (ARC-004). So the text comes back up as state and the
     *      screen does the writing, mirroring how `ReceiptCapture` hands bytes *down*.
     */
    data class ReadyToWrite(val json: String) : ArchiveUiState

    /**
     * A file has been picked and **nothing has been changed yet**.
     * The screen shows the confirmation; only `ImportConfirmed` applies it.
     */
    data class PendingImport(val json: String) : ArchiveUiState

    /** The export was written to the file the user named. */
    data object Exported : ArchiveUiState

    /** The import finished. [rows] and [exportedAtUtcMillis] say *what* was restored. */
    data class Imported(val rows: Int, val exportedAtUtcMillis: Long) : ArchiveUiState

    /**
     * The archive was refused, or a read or write failed.
     * [code] is an `AppError.code` or one of `ArchiveRepository`'s field codes — never a message,
     * because the wording belongs in `strings.xml` (§21.6).
     */
    data class Failed(val code: String) : ArchiveUiState
}

/**
 * The budget summary card's two figures, already folded (issue 5.1).
 * Why:    the arithmetic lives in one place — [DashboardUiState.budgetTotals]'s getter — rather than
 *         in the composable, so a screenshot test and a ViewModel test agree on what "the total" means.
 * Result: what the card renders. Input: [budgeted]; [spent]. Output: an immutable value.
 * Changelog: 2026-08-15 — Created for issue 5.1.
 */
@Immutable
data class BudgetTotals(
    val budgeted: Money,
    val spent: Money,
) {
    /**
     * How full Home's budget bar is drawn.
     * Why:    a drawing proportion, not a figure anyone reads (P-03) — the card prints the two
     *         amounts. Worked on `Long` paise; only the final ratio is a float, because a layout
     *         weight is one. `:feature:budgets`' `fillFraction` makes the same choice per row.
     * Result: spent ÷ budgeted, clamped to 0..1; nothing budgeted is drawn full once anything is
     *         spent, empty otherwise.
     * Input:  none. Output: [Float].
     * Changelog: 2026-12-19 — Created for the fourth Home review (rule F).
     */
    fun fillFraction(): Float {
        if (budgeted.minor <= 0L) return if (spent.minor > 0L) 1f else 0f
        return (spent.minor.toDouble() / budgeted.minor).toFloat().coerceIn(0f, 1f)
    }

    /** Whether more has been spent than was budgeted. Output: [Boolean]. Changelog: 2026-12-19 — Created. */
    val isOver: Boolean get() = spent > budgeted
}

/**
 * The needs/wants/savings split behind the dashboard's proportion bar.
 * Why:    the three figures always change together, so they travel together.
 * Result: input for `CfoProportionBar` (issue 1.8).
 * Input:  the three weights in `Long` paise (MNY-001). Output: an immutable value.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-07-27 — Issue 2.3: populated from the persisted budget envelopes.
 */
@Immutable
data class SpendSplit(
    val needsMinor: Long = 0L,
    val wantsMinor: Long = 0L,
    val savingsMinor: Long = 0L,
)

/**
 * Everything the user can do on the dashboard (ARC-004).
 *
 * Why:    events flow **up** through a sealed interface, so the composable stays a function of
 *         state with no logic of its own, and the compiler lists every interaction the ViewModel
 *         must handle. A lambda-per-action would let a new interaction be added without anyone
 *         noticing the ViewModel never handled it.
 * Result: the screen's complete input surface.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 */
sealed interface DashboardEvent {
    /** The user asked for a refresh. */
    data object Refresh : DashboardEvent

    /** The user dismissed the error banner. */
    data object DismissError : DashboardEvent

    /**
     * The user put one insight away (issue 9.5; §7.2, FR-AI-001's "dismiss / snooze").
     *
     * [id] — the stored row. Both verdicts suppress the card for RULE-INS-DEDUP's window; they are
     * two events rather than one with a flag because they are two different things to have said,
     * and the stored status is what a later issue's notification policy will read.
     */
    data class InsightDismissed(val id: String) : DashboardEvent

    /** The user asked to be reminded later (issue 9.5). [id] — the stored row. */
    data class InsightSnoozed(val id: String) : DashboardEvent

    /**
     * The user picked where to write their archive (issue 5.4; §5.10).
     *
     * The screen has already resolved the system file picker's `Uri`; this carries only the fact
     * that a destination exists, and the ViewModel answers with the text to write. A `Uri` would be
     * an Android type in a ViewModel event, and its grant does not survive process death — the
     * argument `ReceiptCapture.readBytes` already records for photos.
     */
    data object ExportRequested : DashboardEvent

    /**
     * The user picked an archive to restore (issue 5.4).
     * [json] — the file's text, read by the screen. **Not applied yet**: this opens the confirmation,
     * because the import replaces everything on the device.
     */
    data class ImportPicked(val json: String) : DashboardEvent

    /** The chosen file could not be read at all (2027-01-02); it used to be met with silence. */
    data object ImportUnreadable : DashboardEvent

    /** The user confirmed the replace, having been told what it does. */
    data object ImportConfirmed : DashboardEvent

    /** The user backed out of the import. */
    data object ImportCancelled : DashboardEvent

    /**
     * The screen finished writing the archive to the destination the user picked.
     * [written] — false when the write failed or the user backed out of the picker. The screen
     * reports this because it, not the ViewModel, owns the `Uri` and the `ContentResolver`.
     */
    data class ExportWritten(val written: Boolean) : DashboardEvent

    /** The user dismissed the "exported"/"imported" confirmation. */
    data object ArchiveMessageDismissed : DashboardEvent
}
