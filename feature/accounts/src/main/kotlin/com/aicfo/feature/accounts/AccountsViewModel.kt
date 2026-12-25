package com.aicfo.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.onOk
import com.aicfo.core.common.toAppError
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.CreditCardRepository
import com.aicfo.data.repository.DeletedItem
import com.aicfo.data.repository.DeletedItemKind
import com.aicfo.data.repository.InvestmentRepository
import com.aicfo.data.repository.LoanRepository
import com.aicfo.data.repository.NetWorthRepository
import com.aicfo.data.repository.RecentDeletes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the accounts list's state (issue 2.5; ARC-003, ARC-004, FR-ACC-001, FR-ACC-007).
 *
 * Why:  the list is the one screen in the app whose contents change from underneath it for three
 *       different reasons — the user edits an account, a transaction lands and moves a balance
 *       (DB-001), or the demo is entered or left and the whole profile switches. A one-off read at
 *       construction would be stale after any of them, so everything here is a `Flow` collected on
 *       `viewModelScope` (ARC-006, so it dies with the screen).
 * What: exposes [uiState] and handles [AccountsEvent]s.
 * Result: a screen whose every state is reachable and assertable in a unit test.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *
 * **The ViewModel sees `Account`, never a Room entity** (ARC-005) — the repository is the only DAO
 * toucher, and this class holds only what `:core:model` defines.
 *
 * Input:  [repository] — the accounts store; [recentDeletes] — offers Undo (ADR-0091).
 * Output: an observable screen state.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountsViewModel
    @Inject
    constructor(
        private val repository: AccountRepository,
        private val cards: CreditCardRepository,
        private val loans: LoanRepository,
        private val investments: InvestmentRepository,
        private val netWorthRepository: NetWorthRepository,
        private val recentDeletes: RecentDeletes,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AccountsUiState())

        /**
         * The screen's state.
         * Result: emits the current [AccountsUiState] and every update. Read-only to callers —
         *         `asStateFlow()` prevents a composable from writing to it (ARC-004).
         */
        val uiState: StateFlow<AccountsUiState> = _uiState.asStateFlow()

        init {
            observeAccounts()
            observeCards()
            observeLoans()
            observeInvestments()
            observeNetWorth()
        }

        /**
         * Keeps the Money tab's net-worth hero current (Rekhon redesign; ADR-0083).
         * Why:    the design leads the Money tab with net worth, own and owe. The figure is the
         *         net-worth engine's, read from the same repository the dashboard reads, so the two
         *         screens cannot disagree. A read failure leaves the hero out rather than raising a
         *         banner over an accounts list that is fine.
         * Result: `netWorth` follows every snapshot. Input: none. Output: none.
         * Changelog: 2026-11-25 — Created.
         */
        private fun observeNetWorth() {
            netWorthRepository.observeCurrent()
                .onEach { current -> _uiState.update { it.copy(netWorth = current) } }
                .catch { _uiState.update { it.copy(netWorth = null) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps each loan's next instalment on screen (issue 6.2; FR-ACC-003).
         *
         * Why:    a **third** collector rather than a `combine`, for the reason [observeCards]
         *         gives one line down: the three streams answer different questions and fail
         *         differently, and a loan whose terms will not read must not blank the accounts
         *         list. It is the cheapest correct arrangement too — a loan's split changes when
         *         its terms change or the month turns, neither of which is a transaction.
         * Result: `loans` follows every edit. A read failure empties the map and the loan rows fall
         *         back to their prompt, rather than raising a banner over a list that is fine.
         * Input:  none. Output: none (collects on `viewModelScope`, so it dies with the screen —
         *         ARC-006).
         * Changelog: 2026-08-20 — Created for issue 6.2.
         */
        private fun observeLoans() {
            loans.observeNextInstalments()
                .onEach { instalments -> _uiState.update { it.copy(loans = instalments) } }
                .catch { _uiState.update { it.copy(loans = emptyMap()) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps each investment account's holdings priced on screen (issue 6.3; §11).
         *
         * Why:    a **fourth** collector rather than a `combine`, for the reason [observeLoans] and
         *         [observeCards] give: the streams answer different questions and fail differently,
         *         and holdings that will not read must not blank the accounts list. It re-emits on
         *         every lot and every price edit, because both change what an account is worth.
         * Result: `investments` follows every edit. A read failure empties the map and the rows
         *         fall back to their prompt, rather than raising a banner over a list that is fine.
         * Input:  none. Output: none (collects on `viewModelScope`, so it dies with the screen —
         *         ARC-006).
         * Changelog: 2026-08-24 — Created for issue 6.3.
         */
        private fun observeInvestments() {
            investments.observeByAccount()
                .onEach { priced -> _uiState.update { it.copy(investments = priced) } }
                .catch { _uiState.update { it.copy(investments = emptyMap()) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps each card's figures in step with its balance (issue 6.1; FR-ACC-002).
         *
         * Why:    a **separate collector** from [observeAccounts], not a `combine`. The two streams
         *         answer different questions and fail differently: a card whose terms cannot be read
         *         must not blank the accounts list, and a list that fails must not be silently
         *         reported as "no cards". Combining them would tie both outcomes together.
         *
         *         It is also not gated on `showArchived` — an archived card is still on screen when
         *         that toggle is on, and it still has a limit.
         * Result: `cards` follows every transaction and every edit. A read failure leaves the map
         *         as it was and the rows fall back to their prompt, rather than raising a banner
         *         over a list that is otherwise fine.
         * Input:  none. Output: none (collects on `viewModelScope`).
         * Changelog: 2026-08-17 — Created for issue 6.1.
         */
        private fun observeCards() {
            cards.observeCardStatuses()
                .onEach { statuses -> _uiState.update { it.copy(cards = statuses) } }
                .catch { _uiState.update { it.copy(cards = emptyMap()) } }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the list in step with the store.
         *
         * Why:    **`flatMapLatest` over the archived toggle**, not two separate collectors: turning
         *         archived accounts on must *switch* which query is observed and cancel the previous
         *         one, or the screen would keep receiving emissions from the list it is no longer
         *         showing. The repository does the same thing one layer down for the demo switch.
         * Result: [uiState] carries the accounts, or an empty list, which the screen renders as an
         *         empty state. A read failure sets `errorCode` and clears loading, because a list
         *         that cannot be read must not look like a user with no accounts.
         * Input:  none. Output: none (launches a collector).
         */
        private fun observeAccounts() {
            _uiState.map { it.showArchived }
                .flatMapLatest { showArchived -> repository.observeAccounts(includeArchived = showArchived) }
                .onEach { accounts -> _uiState.update { it.copy(isLoading = false, accounts = accounts) } }
                .catch { failure ->
                    _uiState.update { it.copy(isLoading = false, errorCode = failure.toAppError().code) }
                }
                .launchIn(viewModelScope)
        }

        /**
         * Handles something the user did.
         * Why:    one entry point, so the sealed interface's exhaustiveness guarantees no
         *         interaction is silently unhandled.
         * Result: applies the event. Input: [event]. Output: none.
         */
        fun onEvent(event: AccountsEvent) {
            when (event) {
                is AccountsEvent.ToggleArchived -> _uiState.update { it.copy(showArchived = event.show) }
                is AccountsEvent.SetArchived -> write { repository.setArchived(event.id, event.archived) }
                is AccountsEvent.Delete -> delete(event.id)
                is AccountsEvent.OpenReconcile -> openReconcile(event.id)
                is AccountsEvent.StatementChanged ->
                    _uiState.update { state ->
                        val edited =
                            state.reconciling?.copy(
                                statementText = event.value,
                                showsProblem = false,
                                errorCode = null,
                            )
                        state.copy(reconciling = edited)
                    }
                AccountsEvent.ConfirmReconcile -> confirmReconcile()
                AccountsEvent.CancelReconcile -> _uiState.update { it.copy(reconciling = null) }
                AccountsEvent.DismissError -> _uiState.update { it.copy(errorCode = null) }
            }
        }

        /**
         * Opens FR-ACC-006's panel on one account (issue 2.7).
         * Why:    the account is taken from the list already in state rather than re-read, because
         *         the list *is* the live read — it re-emits on every change to an account or a
         *         transaction. Fetching again would only add a second source of truth for the same
         *         row, and the figure the panel shows is a preview either way: the repository
         *         re-derives it inside its own transaction before writing anything.
         * Result: sets `reconciling`, or does nothing when the id names no row on screen.
         * Input:  [id] — the account. Output: none.
         * Changelog: 2026-08-02 — Created for issue 2.7.
         */
        private fun openReconcile(id: String) {
            val account = _uiState.value.accounts.firstOrNull { it.id == id } ?: return
            _uiState.update { it.copy(reconciling = ReconcileState(account = account), errorCode = null) }
        }

        /**
         * Posts the adjustment (issue 2.7; FR-ACC-006).
         * Why:    hands the repository the **statement balance**, never the delta the panel
         *         previewed — the subtraction is the store's to do against a freshly derived
         *         balance, so a transaction landing while the panel was open cannot be silently
         *         absorbed into the correction (P-03: the number comes from one place).
         * Result: closes the panel on success and lets the list's `Flow` re-emit the new balance;
         *         on failure keeps it open with its own `errorCode` set, so the user's typing survives
         *         and the reason is in the panel. An amount it cannot read is marked on the field.
         * Input:  none. Output: none (launches on `viewModelScope`).
         * Changelog: 2026-08-02 — Created for issue 2.7.
         */
        private fun confirmReconcile() {
            val reconciling = _uiState.value.reconciling ?: return
            val statement = reconciling.statement
            if (statement == null || reconciling.delta == null) {
                _uiState.update { it.copy(reconciling = reconciling.copy(showsProblem = true)) }
                return
            }
            _uiState.update { it.copy(reconciling = reconciling.copy(isSaving = true, errorCode = null)) }
            viewModelScope.launch {
                when (val outcome = repository.reconcile(reconciling.account.id, statement)) {
                    is Ok -> _uiState.update { it.copy(reconciling = null) }
                    is Err ->
                        _uiState.update { state ->
                            val open = state.reconciling?.copy(isSaving = false, errorCode = outcome.error.code)
                            state.copy(reconciling = open)
                        }
                }
            }
        }

        /**
         * Deletes an account and offers to put it back (ADR-0091).
         * Why:    one tap removed an account with no way back. The offer is announced only once the
         *         store has accepted the delete, so Undo is never shown for something still there.
         * Result: the row leaves the list and "Undo" appears, or `errorCode` is set.
         * Input:  [id]. Output: none (launches on `viewModelScope`).
         * Changelog: 2026-12-24 — Created (ADR-0091).
         */
        private fun delete(id: String) =
            write {
                repository.delete(id).onOk { recentDeletes.announce(DeletedItem(DeletedItemKind.ACCOUNT, id)) }
            }

        /**
         * Runs a write and surfaces its failure.
         * Why:    archive and delete differ only in which repository call they make, and both must
         *         report a failure rather than swallow it — a delete that silently did nothing is
         *         the bug where the row reappears on the next launch. The list itself needs no
         *         refresh: it is a `Flow`, so a successful write re-emits on its own.
         * Result: sets `errorCode` on failure, nothing on success.
         * Input:  [block] — the repository call. Output: none (launches on `viewModelScope`).
         */
        private fun write(block: suspend () -> Result<Unit, AppError>) {
            viewModelScope.launch {
                val outcome = block()
                if (outcome is Err) {
                    _uiState.update { it.copy(errorCode = outcome.error.code) }
                }
            }
        }
    }
