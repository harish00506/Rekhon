package com.aicfo.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.fold
import com.aicfo.core.common.toAppError
import com.aicfo.data.repository.ArchiveRepository
import com.aicfo.data.repository.BudgetRepository
import com.aicfo.data.repository.ForecastRepository
import com.aicfo.data.repository.HealthScoreRepository
import com.aicfo.data.repository.InsightRepository
import com.aicfo.data.repository.NetWorthRepository
import com.aicfo.data.repository.OrderOfOperationsRepository
import com.aicfo.data.repository.QuickSetupRepository
import com.aicfo.data.repository.SafeToSpendRepository
import com.aicfo.data.repository.StreamRepository
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.domain.engines.quicksetup.BudgetEnvelope
import com.aicfo.domain.engines.quicksetup.BudgetNature
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the dashboard's state (ARC-004, ARC-003).
 *
 * Why:  the reference implementation of the pattern every screen in this app will copy — one
 *       `StateFlow<UiState>` out, one `onEvent(Event)` in, and no other public surface. Keeping it
 *       to exactly that shape is what stops screens from growing ad-hoc callbacks and mutable
 *       state that nothing can test.
 * What: exposes [uiState] and handles [DashboardEvent]s.
 * Result: a screen whose every state is reachable and assertable in a unit test.
 * Changelog: 2026-07-25 — Created for issue 1.10 as the ARC-004 reference implementation.
 *
 * Changelog: 2026-07-27 — Issue 2.3: the spending split is real, read from the persisted budget.
 *            2026-08-01 — Issue 2.6: net worth is real, read from the daily snapshot (FR-ACC-005).
 *            2026-08-16 — Issue 5.2: Safe-to-Spend is real, and this ViewModel now computes nothing.
 *            2026-09-17 — Issue 7.5: the next best rupee, FOO-002's single top action.
 *
 * **Nothing on this screen is a placeholder any more.** Safe-to-Spend was the last one — a literal
 * `Money(12_500_00L + today.dayOfMonth)` that had been on the app's home screen since issue 1.10, in
 * plain breach of P-03. It now arrives from `SafeToSpendEngine` through `SafeToSpendRepository` like
 * every other figure here, observed as a Flow so it updates the moment the ledger, the budget or a
 * recurring rule changes. What was *never* placeholder is the shape: state in one immutable value,
 * events in through one function, and work on `viewModelScope` so it is cancelled with the screen
 * (ARC-006).
 *
 * Input:  [quickSetupRepository] — the persisted budget envelopes; [netWorthRepository] — the stored
 *         daily snapshot (issue 2.6); [budgetRepository] — per-category status and alerts (issue
 *         5.1); [safeToSpendRepository] — the headline figure and its breakdown (issue 5.2).
 *         Output: an observable screen state.
 *
 * **No `Clock` any more** (issue 5.2). It was injected in 1.10 for the placeholder to vary by day,
 * and kept in 2.6 and 5.1 so the injected clock stayed genuinely on this path rather than
 * decorative. With the placeholder gone this ViewModel has no calendar question left to ask: every
 * window is resolved inside the repository that owns the query (TIM-001), which is where it always
 * belonged.
 */
@HiltViewModel
// One private collector per figure the dashboard shows, plus issue 5.4's two archive actions. The
// count is the number of things on the screen, not a design choice — splitting it would mean two
// ViewModels for one screen and two StateFlows for one UiState, which ARC-004 exists to prevent.
// LongParameterList for the same reason (issue 7.5): Hilt reads the constructor, and each argument is
// one repository behind one figure on the screen — the next-best-rupee card brought the seventh, and
// issue 9.1's fixed/flexible split the eighth, issue 9.2's forecast the ninth, issue 9.4's health
// score the tenth, and issue 9.5's insight feed the eleventh.
@Suppress("TooManyFunctions", "LongParameterList")
class DashboardViewModel
    @Inject
    constructor(
        private val quickSetupRepository: QuickSetupRepository,
        private val netWorthRepository: NetWorthRepository,
        private val transactionRepository: TransactionRepository,
        private val budgetRepository: BudgetRepository,
        private val safeToSpendRepository: SafeToSpendRepository,
        private val archiveRepository: ArchiveRepository,
        private val orderOfOperationsRepository: OrderOfOperationsRepository,
        private val streamRepository: StreamRepository,
        private val forecastRepository: ForecastRepository,
        private val healthScoreRepository: HealthScoreRepository,
        private val insightRepository: InsightRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DashboardUiState())

        /**
         * The screen's state.
         * Result: emits the current [DashboardUiState] and every update. Read-only to callers —
         *         `asStateFlow()` prevents a composable from writing to it (ARC-004).
         */
        val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

        init {
            load()
            observeSafeToSpend()
            observeBudget()
            observeNetWorth()
            observeNature()
            observeCashFlow()
            observeBudgetStatus()
            observeRecentActivity()
            observeOrderOfOperations()
            observeStreams()
            observeForecast()
            observeHealthScore()
            observeInsights()
            refreshInsights()
        }

        /**
         * Keeps the next-best-rupee card in step with the whole household (issue 7.5; §36,
         * FOO-002).
         *
         * Why:    §36 says the ranking is "recomputed monthly and on any surplus change", and the
         *         surplus, the runway and every debt move under this screen — so a snapshot at
         *         construction would name a top action that stopped being true the first time the
         *         user paid a card.
         *
         *         A failure raises the error banner, as [observeSafeToSpend] does: this card is the
         *         answer to "what should I do next?", and a silent blank where it used to be would
         *         read as "nothing" — a finding the card has its own state for. The repository
         *         already falls back rather than failing on bad arithmetic, so what reaches this
         *         `catch` is a storage failure worth telling the user about.
         * Result: [uiState] carries the ranking; it stays `null` until the first emission.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-09-17 — Created for issue 7.5.
         */
        private fun observeOrderOfOperations() {
            orderOfOperationsRepository.observe()
                .onEach { ranking -> _uiState.update { it.copy(orderOfOperations = ranking) } }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure.toAppError().code) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the headline figure in step with everything that claims the month (issue 5.2;
         * §5.2, §14, AI-STS).
         *
         * Why:    **the collector that ends the placeholder.** Every term moves under this screen —
         *         an expense added, a bill scheduled, a budget edited, a recurring rule confirmed —
         *         so a snapshot taken at construction would show a figure that was true when the app
         *         opened, which for the number the user is expected to act on is worse than showing
         *         none.
         *
         *         A failure raises the error banner rather than clearing the section, following
         *         [observeNetWorth] and not [observeCashFlow]. This is the screen's headline figure:
         *         if it cannot be read, the user needs to know, not to be shown a quiet blank where
         *         the most important number on the app used to be.
         * Result: [uiState] carries the figure and its breakdown, or `null` — which the screen
         *         renders as "not worked out yet" rather than as ₹0, because a profile with no
         *         income basis has told the app nothing to compute from (P-03).
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-08-16 — Created for issue 5.2.
         */
        private fun observeSafeToSpend() {
            safeToSpendRepository.observeSafeToSpend()
                .onEach { figure -> _uiState.update { it.copy(safeToSpend = figure) } }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure.toAppError().code) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps net worth in step with the stored snapshot (issue 2.6; FR-ACC-005).
         *
         * Why:    **`observeCurrent`, not `observeLatest`.** The stored daily snapshot is the
         *         historical record issue 6.6 charts; showing it here would leave the headline
         *         figure a day stale, so a user who deleted an account would watch the total not
         *         move. That is what happened the first time this was driven on a device.
         * Result: [uiState] carries the live figure. It stays `null` only until the first emission
         *         arrives, which the screen renders as "not worked out yet" rather than as ₹0 —
         *         a zero the app made up is what P-03 forbids, and it is indistinguishable from a
         *         real net worth of nothing.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-08-01 — Created for issue 2.6.
         */
        private fun observeNetWorth() {
            netWorthRepository.observeCurrent()
                .onEach { current -> _uiState.update { it.copy(netWorth = current.netWorth) } }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure.toAppError().code) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the spending split in step with the stored budget (issue 2.3; FR-ONB-002).
         *
         * Why:    a Flow rather than a one-off read inside [load], because the budget can change
         *         while this screen is on top — the user finishes onboarding and lands straight
         *         here, and later the budgets editor (issue 4.4) will edit it behind them. A
         *         snapshot taken at construction would show the old figures until a manual refresh.
         * What:   collects the persisted envelopes on `viewModelScope` (ARC-006, so it dies with
         *         the screen) and folds them into the state.
         * Result: [uiState] carries the split, or `null` when the user has no budget — the screen
         *         then shows an empty state rather than a bar of zeroes (P-03). A read failure
         *         sets `errorCode` and leaves the split absent, because a dashboard that cannot
         *         read the budget must not imply there is none.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-07-27 — Created for issue 2.3.
         */
        private fun observeBudget() {
            quickSetupRepository.observeLatestEnvelopes()
                .onEach { envelopes -> _uiState.update { it.copy(spendSplit = envelopes.toSpendSplit()) } }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure.toAppError().code) } }
                .launchIn(viewModelScope)
        }

        /**
         * Observes what this month's money actually became (issue 4.3; SRS §8.3).
         *
         * Why:    a **second** stream beside [observeBudget], not a replacement for it. The budget is
         *         the plan and this is the outcome, and putting them on one screen is the only way
         *         the user finds out they disagree — which is the entire reason §8.3 separates
         *         "spent" from "converted".
         *
         *         A failure clears the section rather than raising a banner. The dashboard's other
         *         figures are still true, and a month's classification is the newest and least
         *         load-bearing thing on the screen.
         * Result: [uiState] carries the breakdown, or `null`.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-08-10 — Created for issue 4.3.
         */
        private fun observeNature() {
            transactionRepository.observeNatureBreakdown()
                .onEach { breakdown -> _uiState.update { it.copy(natureBreakdown = breakdown) } }
                .catch { _uiState.update { it.copy(natureBreakdown = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the feed on screen in step with the stored rows (issue 9.5; §7.2, AI-ARC-005).
         * Why:    the UI reads persisted insights and never waits for the pipeline; a read failure
         *         empties the feed rather than raising a banner, as the other collectors do.
         * Result: [uiState] carries the dashboard's few.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-09-20 — Created for issue 9.5.
         */
        private fun observeInsights() {
            insightRepository.observeDashboard()
                .onEach { insights -> _uiState.update { it.copy(insights = insights) } }
                .catch { _uiState.update { it.copy(insights = emptyList()) } }
                .launchIn(viewModelScope)
        }

        /**
         * Runs the orchestrator once when the screen opens (§7.2's manual trigger).
         * Why:    the daily job keeps the feed true between visits; opening the dashboard is when a
         *         stale card would be seen, so the pipeline runs then too. A refusal is left to the
         *         stored rows — showing yesterday's feed beats showing an error the user cannot act on.
         * Result: the stored feed is recomputed. Input: none. Output: none (launches a job).
         * Changelog: 2026-09-20 — Created for issue 9.5.
         */
        private fun refreshInsights() {
            viewModelScope.launch { insightRepository.refresh() }
        }

        /**
         * Records the user's verdict on a card (FR-AI-001's dismiss / snooze).
         * Result: the card leaves the feed for the rulebook's window; a refused write shows the error
         *         banner, or the tap would look ignored. Input: [id]; [snooze] — "later" rather than
         *         "dismissed". Output: none (launches a job).
         * Changelog: 2026-09-20 — Created for issue 9.5.
         *            2026-12-24 — A failure is reported.
         */
        private fun onInsightVerdict(
            id: String,
            snooze: Boolean,
        ) {
            viewModelScope.launch {
                val outcome = if (snooze) insightRepository.snooze(id) else insightRepository.dismiss(id)
                if (outcome is Err) _uiState.update { it.copy(errorCode = outcome.error.code) }
            }
        }

        /**
         * Keeps the Financial Health Score in step with its sources (issue 9.4; §14).
         * Why:    a failure clears the card rather than raising a banner, as [observeForecast] does —
         *         a stale score shown as current would be a number the app no longer stands behind.
         * Result: [uiState] carries the score, or `null`.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-09-19 — Created for issue 9.4.
         */
        private fun observeHealthScore() {
            healthScoreRepository.observeHealthScore()
                .onEach { result -> _uiState.update { it.copy(health = (result as? Ok)?.value) } }
                .catch { _uiState.update { it.copy(health = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the 90-day forecast in step with the ledger (issue 9.2; §9).
         * Why:    a failure clears the card rather than raising a banner, as [observeStreams] does.
         * Result: [uiState] carries the forecast, or `null`.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-09-19 — Created for issue 9.2.
         */
        private fun observeForecast() {
            forecastRepository.observeForecast()
                .onEach { result -> _uiState.update { it.copy(forecast = (result as? Ok)?.value) } }
                .catch { _uiState.update { it.copy(forecast = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the fixed / semi-fixed / flexible split in step with the ledger (issue 9.1; §8.2).
         * Why:    a failure clears the section rather than raising a banner, as [observeNature] does —
         *         the other figures on the screen are still true, and a stale classification shown
         *         as current would be worse than none.
         * Result: [uiState] carries the stream profile, or `null`.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-09-19 — Created for issue 9.1.
         */
        private fun observeStreams() {
            streamRepository.observeStreams()
                .onEach { result -> _uiState.update { it.copy(streamProfile = (result as? Ok)?.value) } }
                .catch { _uiState.update { it.copy(streamProfile = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps this month's cash flow in step with the ledger (issue 5.1; FR-DASH-*).
         *
         * Why:    a raw ledger aggregation, not an engine result — see
         *         [TransactionRepository.observeMonthCashFlow]'s own doc comment for why it carries
         *         no provenance to show.
         * Result: [uiState] carries the figure, or `null`, following [natureBreakdown]'s rule: a
         *         failed read clears the section rather than raising a banner, because the newest
         *         card on the screen must not be able to obscure the others.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-08-15 — Created for issue 5.1.
         */
        private fun observeCashFlow() {
            transactionRepository.observeMonthCashFlow()
                .onEach { summary -> _uiState.update { it.copy(cashFlow = summary) } }
                .catch { _uiState.update { it.copy(cashFlow = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the budget summary and its alert line in step with the stored budgets (issue 5.1;
         * FR-DASH-*, FR-BUD-004).
         *
         * Why:    **one collector, not two.** An earlier version ran a second, independent
         *         subscription to `BudgetRepository.observeAlerts()` beside this one — but
         *         `observeAlerts()` is itself `observeBudgets().map { ... }`, so the dashboard was
         *         opening `BudgetRepository`'s three-Room-query `combine()` twice per load for data
         *         that comes from the same read. It also meant one failure could show two different
         *         faces: an error banner from this collector and a silently-emptied alert line from
         *         the other, for the same underlying cause. [BudgetRepository.alertFor] derives the
         *         alert for each row **synchronously, from rows this collector already has** — no
         *         second subscription, and one `.catch` now covers both figures honestly.
         * Result: [uiState] carries the rows [DashboardUiState.budgetTotals] folds and the alerts
         *         (each with the rule that fired, P-02) in the same update; a read failure sets
         *         [DashboardUiState.errorCode], matching how `:feature:budgets` treats its own
         *         budgets stream.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-08-15 — Created for issue 5.1.
         *            2026-08-16 — Merged with the separate alerts collector this issue also added,
         *            after a review found the double subscription and the failure-handling split.
         */
        private fun observeBudgetStatus() {
            budgetRepository.observeBudgets()
                .onEach { rows ->
                    val alerts = rows.mapNotNull(budgetRepository::alertFor)
                    _uiState.update { it.copy(budgets = rows, budgetAlerts = alerts) }
                }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure.toAppError().code) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the recent-activity preview in step with the ledger (issue 5.1; FR-DASH-*).
         *
         * Why:    bounded to [RECENT_ACTIVITY_LIMIT] rows — a preview, not the list. The full ledger
         *         is one tap away through `DashboardActions.onNavigateToTransactions`, which is the
         *         same "view all" the reason [TransactionRepository.observeRecent]'s own doc comment
         *         gives for why this is not a re-run of the window issue 3.6 removed.
         * Result: [uiState] carries the rows, or a failure clears the section — the same choice
         *         [observeCashFlow] makes, since this too is advisory beside the figures above it.
         * Input:  none. Output: none (launches a collector).
         * Changelog: 2026-08-15 — Created for issue 5.1.
         */
        private fun observeRecentActivity() {
            transactionRepository.observeRecent(RECENT_ACTIVITY_LIMIT)
                .onEach { rows -> _uiState.update { it.copy(recentActivity = rows) } }
                .catch { _uiState.update { it.copy(recentActivity = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Handles something the user did.
         * Why:    one entry point, so the sealed interface's exhaustiveness guarantees no
         *         interaction is silently unhandled.
         * Result: applies the event. Input: [event]. Output: none.
         */
        fun onEvent(event: DashboardEvent) {
            when (event) {
                DashboardEvent.Refresh -> load()
                DashboardEvent.DismissError -> _uiState.update { it.copy(errorCode = null) }
                DashboardEvent.ExportRequested -> export()
                // Deliberately does NOT import — it only opens the confirmation. The file has been
                // read and nothing has been touched, so backing out here costs the user nothing.
                is DashboardEvent.ImportPicked -> startArchive(ArchiveUiState.PendingImport(event.json))
                DashboardEvent.ImportUnreadable -> startArchive(ArchiveUiState.Failed(UNREADABLE))
                DashboardEvent.ImportConfirmed -> confirmImport()
                DashboardEvent.ImportCancelled -> setArchive(ArchiveUiState.Idle)
                // The write happened in the screen, which owns the Uri; this only records how it
                // went, so the user is told rather than left looking at a picker that closed.
                is DashboardEvent.ExportWritten ->
                    setArchive(
                        if (event.written) ArchiveUiState.Exported else ArchiveUiState.Failed(EXPORT_WRITE_FAILED),
                    )
                DashboardEvent.ArchiveMessageDismissed -> setArchive(ArchiveUiState.Idle)
                is DashboardEvent.InsightDismissed -> onInsightVerdict(event.id, snooze = false)
                is DashboardEvent.InsightSnoozed -> onInsightVerdict(event.id, snooze = true)
            }
        }

        /**
         * Serialises the profile so the screen can write it (issue 5.4; §5.10).
         *
         * Why:    the text comes back as **state** rather than being written here, because writing
         *         needs the `Uri` the system picker returned and a `ContentResolver` — Android types
         *         a ViewModel must not hold (ARC-004). The screen owns the file; this owns the data.
         * Result: [ArchiveUiState.ReadyToWrite] with the JSON, or [ArchiveUiState.Failed].
         * Input:  none. Output: none (launches on `viewModelScope`).
         * Changelog: 2026-08-16 — Created for issue 5.4.
         */
        private fun export() {
            if (!startArchive(ArchiveUiState.Working)) return
            viewModelScope.launch {
                setArchive(
                    archiveRepository.export().fold(
                        onOk = { ArchiveUiState.ReadyToWrite(it) },
                        onErr = { ArchiveUiState.Failed(it.archiveCode()) },
                    ),
                )
            }
        }

        /**
         * Applies the archive the user confirmed (issue 5.4).
         *
         * Why:    reached only from [DashboardEvent.ImportConfirmed], never from picking a file —
         *         this replaces every row on the device, and a one-tap path to that would be
         *         indefensible however clearly the button was labelled.
         * Result: [ArchiveUiState.Imported] with what was restored, or [ArchiveUiState.Failed]. The
         *         dashboard's own figures need no refresh: every section observes the database, so
         *         they re-emit as the import commits.
         * Input:  none — the pending archive. Output: none (launches on `viewModelScope`).
         * Changelog: 2026-08-16 — Created for issue 5.4.
         */
        private fun confirmImport() {
            val pending = _uiState.value.archive as? ArchiveUiState.PendingImport ?: return
            setArchive(ArchiveUiState.Working)
            viewModelScope.launch {
                setArchive(
                    archiveRepository.import(pending.json).fold(
                        onOk = { ArchiveUiState.Imported(it.rowsImported, it.exportedAtUtcMillis) },
                        onErr = { ArchiveUiState.Failed(it.archiveCode()) },
                    ),
                )
            }
        }

        /**
         * Result: [uiState] carries [state]. Input: [state]. Output: none.
         * Why: one writer, so no path can leave two archive states visible at once.
         */
        private fun setArchive(state: ArchiveUiState) {
            _uiState.update { it.copy(archive = state) }
        }

        /**
         * Begins an export or an import, unless one is already running.
         * Why:    a second tap opened two file pickers, and the second answer replaced "saved" with
         *         nothing; an export beside a restore would copy half of it.
         * Result: `true` when [state] was shown. Input: [state]. Output: [Boolean].
         * Changelog: 2027-01-02 — Created.
         */
        private fun startArchive(state: ArchiveUiState): Boolean {
            val isFree = _uiState.value.archive != ArchiveUiState.Working
            if (isFree) setArchive(state)
            return isFree
        }

        /**
         * Opens the screen, and clears any stale error.
         *
         * Why:    **it computes nothing** (issue 5.2). Until this issue it minted Safe-to-Spend from
         *         a literal inside a coroutine; every figure now arrives through its own collector,
         *         so all that is left here is the transition out of loading — which is also exactly
         *         what `DashboardEvent.Refresh` should do, since the collectors are already live and
         *         there is nothing to re-fetch.
         *
         *         **`isLoading` is not gated on any one stream, deliberately.** An earlier draft of
         *         this issue cleared the flag from [observeSafeToSpend]'s first emission, so the
         *         "loading" state would be genuinely observable. That is worse behaviour and it
         *         broke `CfoSmokeTest`: `DashboardContent` returns early while loading, so the whole
         *         screen — net worth, budgets, recent activity, **and every navigation button** —
         *         stayed hidden until five Room flows had each emitted, and anything that reasonably
         *         treats the visible "Dashboard" title as "the screen is up" found no buttons to
         *         press. Every section already renders its own absence, including the Safe-to-Spend
         *         card, so there is nothing for the screen-wide flag to protect.
         * Result: updates [uiState]. Input: none. Output: none.
         * Changelog: 2026-08-16 — Issue 5.2: the last computed figure left this function.
         */
        private fun load() {
            _uiState.update { it.copy(isLoading = false, errorCode = null) }
        }

        /**
         * The code the screen looks a message up by (issue 5.4).
         *
         * Why:    `AppError.Validation`'s own `code` is the constant `"validation"`, the same for
         *         every rejected field in the app — so mapping it straight through meant the two
         *         archive-specific messages ("that isn't a backup", "that backup is from another
         *         version") could never be reached, and every refusal showed the generic line.
         *         **Found by running it, not by a test**: the test asserted only that a failure
         *         surfaced, which it did, wearing the wrong words.
         * Result: the field for a validation failure, the error's code otherwise.
         * Input:  the receiver. Output: [String].
         * Changelog: 2026-08-16 — Created for issue 5.4.
         */
        private fun AppError.archiveCode(): String = if (this is AppError.Validation) field else code

        private companion object {
            /**
             * The file could not be written where the user pointed.
             * Not an `AppError`: nothing failed inside the app — the destination did, which is a
             * different thing to tell someone and a different thing for them to do about it.
             */
            const val EXPORT_WRITE_FAILED = "archive.writeFailed"
            const val UNREADABLE = "archive.unreadable"

            /**
             * How many rows [observeRecentActivity] shows (issue 5.1).
             *
             * Not a financial threshold, so §29's data-not-code rule does not reach it — it is the
             * size of a preview. Small enough to read at a glance on the screen the app opens to;
             * the Transactions screen is where "how many" stops being a question.
             */
            const val RECENT_ACTIVITY_LIMIT = 5
        }
    }

/**
 * Folds the persisted envelopes into the bar's three weights.
 * Why:    the chart takes three figures in a fixed order, and the stored rows are a list that may
 *         be missing a nature — a per-category budget from issue 4.4 carries none, and an old row
 *         may name one this build does not know. Missing means zero **weight in the bar**, which is
 *         not the same as the whole split being absent: that case is the `null` returned here.
 * Result: a [SpendSplit], or `null` when there are no envelopes at all — the empty state.
 * Input:  the receiver — the persisted envelopes. Output: `SpendSplit?`.
 * Changelog: 2026-07-27 — Created for issue 2.3.
 */
private fun List<BudgetEnvelope>.toSpendSplit(): SpendSplit? {
    if (isEmpty()) return null

    fun minorOf(nature: BudgetNature) = firstOrNull { it.nature == nature }?.amount?.minor ?: 0L

    return SpendSplit(
        needsMinor = minorOf(BudgetNature.NEED),
        wantsMinor = minorOf(BudgetNature.WANT),
        savingsMinor = minorOf(BudgetNature.INVEST),
    )
}
