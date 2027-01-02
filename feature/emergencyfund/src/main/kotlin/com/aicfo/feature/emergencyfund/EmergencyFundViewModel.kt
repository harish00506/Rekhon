package com.aicfo.feature.emergencyfund

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.data.repository.BillRepository
import com.aicfo.data.repository.EmergencyFundRepository
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.MonthlyBill
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Drives the emergency-fund screen (issue 7.2; §10.1, ARC-004).
 *
 * Why:  **this class does no arithmetic at all**, and that is the whole design. Every figure the
 *       screen shows — the runway, the target, the multiplier, the top-up — arrives already
 *       computed by `EmergencyFundEngine` through `EmergencyFundRepository` (P-03). A ViewModel that
 *       divided a balance by a spend here would be a second definition of the runway, and the two
 *       would disagree the first time either changed.
 * What: observes the assessment, the bills waiting for an answer and the ones stopped; stops a bill or
 *       counts it again; and opens or closes the evidence drawer.
 * Result: one immutable [EmergencyFundUiState] as a `StateFlow`.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *            2026-12-29 — Bills can be stopped and put back (ADR-0094).
 */
@HiltViewModel
class EmergencyFundViewModel
    @Inject
    constructor(
        private val repository: EmergencyFundRepository,
        private val bills: BillRepository,
    ) : ViewModel() {
        /** Lets one stop or resume be written at a time, in the order they were tapped. */
        private val billChanges = Mutex()

        private val _uiState = MutableStateFlow(EmergencyFundUiState())
        val uiState: StateFlow<EmergencyFundUiState> = _uiState.asStateFlow()

        init {
            observeFund()
            observeWaiting()
            observeStopped()
        }

        /**
         * Handles one event.
         * Why:    a `when` over a sealed interface, so adding an event without handling it will not
         *         compile.
         * Result: the state moves. Input: [event]. Output: none.
         */
        fun onEvent(event: EmergencyFundEvent) {
            when (event) {
                EmergencyFundEvent.ToggleEvidence ->
                    _uiState.update { it.copy(isEvidenceOpen = !it.isEvidenceOpen) }
                is EmergencyFundEvent.CountPart -> countPart(event.part, event.counted)
                is EmergencyFundEvent.StopBill -> stopBill(event.bill)
                is EmergencyFundEvent.ResumeBill -> changeBill { bills.resume(event.billId) }
                EmergencyFundEvent.DismissError -> _uiState.update { it.copy(errorCode = null) }
            }
        }

        /**
         * Saves which parts a month of cover counts.
         * Why:    the state is not touched on success: the subscription brings back the fund the engine
         *         worked out, so the switch can never show a choice that was not saved.
         * Result: the fund re-emits, or an error banner. Input: [part]; [counted]. Output: none.
         * Changelog: 2026-12-28 — Created for ADR-0094.
         *            2027-01-02 — One part at a time; a quick second switch undid the first.
         */
        private fun countPart(
            part: CoverPart,
            counted: Boolean,
        ) {
            viewModelScope.launch {
                if (repository.countPart(part, counted) is Err) _uiState.update { it.copy(errorCode = ERROR_STORAGE) }
            }
        }

        /**
         * Stops counting a bill the user no longer pays.
         * Why:    one tap with a way back rather than a question first (ADR-0091). The way back is the
         *         store's own list, so it is never offered for a stop that did not reach disk.
         * Result: the list of stopped bills opens with this one in it, or the failure shows.
         * Input:  [bill]. Output: none. Changelog: 2026-12-29 — Created for ADR-0094.
         */
        private fun stopBill(bill: MonthlyBill) =
            changeBill(onDone = { it.copy(stopsMade = it.stopsMade + 1) }) { bills.stop(bill.id) }

        /**
         * Runs one change to a bill after any still being written.
         * Why:    taps on two bills in a row both count, in the order they were made. A second tap on the
         *         same bill finds nothing left to change (`NotFound`), which is what it asked for.
         * Result: the bills and the fund re-emit, or the failure shows. Input: [onDone] — what a change that
         *         was made does to the state; [write]. Output: none.
         * Changelog: 2026-12-29 — Created; a tap during a write used to be dropped.
         */
        private fun changeBill(
            onDone: (EmergencyFundUiState) -> EmergencyFundUiState = { it },
            write: suspend () -> Result<Unit, AppError>,
        ) {
            viewModelScope.launch {
                val outcome = billChanges.withLock { write() }
                _uiState.update { state ->
                    when {
                        outcome is Ok -> onDone(state).copy(hasBillFailed = false)
                        outcome == Err(AppError.NotFound) -> state.copy(hasBillFailed = false)
                        else -> state.copy(hasBillFailed = true)
                    }
                }
            }
        }

        /**
         * Subscribes to the bills that were stopped, on this visit or any earlier one.
         * Result: the list follows the store; a failed read shows the error banner. Input: none.
         * Output: none. Changelog: 2026-12-29 — Created for ADR-0094.
         */
        private fun observeStopped() {
            bills.observeStopped()
                .onEach { stopped -> _uiState.update { it.copy(stoppedBills = stopped) } }
                .catch { _uiState.update { it.copy(errorCode = ERROR_STORAGE) } }
                .launchIn(viewModelScope)
        }

        /**
         * Subscribes to how many payments wait to be confirmed.
         * Result: the count follows the store; a failed read shows the error banner. Input: none.
         * Output: none. Changelog: 2026-12-29 — Created for ADR-0094.
         */
        private fun observeWaiting() {
            bills.observeUnconfirmedCount()
                .onEach { waiting -> _uiState.update { it.copy(billsWaiting = waiting) } }
                .catch { _uiState.update { it.copy(errorCode = ERROR_STORAGE) } }
                .launchIn(viewModelScope)
        }

        /**
         * Subscribes to the assessment.
         * Why:    a `catch` rather than a `try`, because the flow outlives any single call: a storage
         *         failure three emissions in must land as an error banner over the last good figures
         *         rather than tearing down the subscription (§21.6, no exceptions across boundaries).
         *
         *         **`isLoading` is cleared on the error path too.** Leaving it set would spin
         *         forever under a message explaining why nothing was coming — the shape of hang a
         *         user reads as the app being broken rather than the data being missing.
         * Result: the state follows the repository. Input: none. Output: none.
         */
        private fun observeFund() {
            repository.observeEmergencyFund()
                .onEach { plan -> _uiState.update { it.copy(plan = plan, isLoading = false, errorCode = null) } }
                .catch { _uiState.update { it.copy(isLoading = false, errorCode = ERROR_STORAGE) } }
                .launchIn(viewModelScope)
        }

        private companion object {
            /** A key, not a message — the wording is `strings.xml`'s (§21.6). */
            const val ERROR_STORAGE = "emergency_fund.storage"
        }
    }
