package com.aicfo.feature.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.data.repository.VehicleRecord
import com.aicfo.data.repository.VehicleRepository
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
 * The vehicle screen's state holder (issue 10.4; §12, ARC-004, ARC-005).
 *
 * Why:  the screen collects three kinds of history and shows one prediction over them. Every figure
 *       it displays was computed by AI-VEH in `:domain:engines:vehicle`; this class does exactly
 *       one arithmetic thing — rupees typed by a person become paise (MNY-001) — and nothing else.
 *       No date arithmetic, no interval, no cost: those are the engine's, and duplicating one here
 *       would be the second definition this project keeps removing.
 * What: subscribes to the vehicles, forwards writes, and hands every other event to
 *       [VehiclesFormReducer].
 * Result: a `StateFlow<VehiclesUiState>` the screen renders. A form clears only once its write is
 *         accepted, so a refusal leaves what was typed in place to be fixed.
 * Changelog: 2026-09-26 — Created for issue 10.4.
 *            2026-12-08 — Edit a vehicle; correct or remove a record; a renewal with a date and a
 *                         price; field updates moved to [VehiclesFormReducer].
 *            2027-01-02 — Writes run one at a time, and a saved renewal stays on its form.
 *
 * Input:  [repository]; [clock] — only to default a date field to today (TIM-001).
 * Output: the view model.
 */
@HiltViewModel
class VehiclesViewModel
    @Inject
    constructor(
        private val repository: VehicleRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState =
            MutableStateFlow(
                today().let { VehiclesUiState(odometerDate = it, serviceDate = it, renewalDate = it, today = it) },
            )

        /** Held by the write in progress, so a second tap waits for it. */
        private val writing = Mutex()

        /** The screen's state. Input: none. Output: `StateFlow<VehiclesUiState>`. */
        val uiState: StateFlow<VehiclesUiState> = _uiState.asStateFlow()

        init {
            observeVehicles()
        }

        /**
         * Handles one event from the screen.
         * Result: a write runs and the subscription re-emits, or the state moves.
         * Input: [event]. Output: none.
         */
        fun onEvent(event: VehiclesEvent) {
            when (event) {
                VehiclesEvent.AddVehicle -> addVehicle()
                VehiclesEvent.SaveVehicle -> saveVehicle()
                is VehiclesEvent.LogOdometer -> logOdometer(event.vehicleId)
                is VehiclesEvent.LogService -> logService(event.vehicleId)
                is VehiclesEvent.SetRenewal -> setRenewal(event)
                is VehiclesEvent.Remove -> write({ repository.removeVehicle(event.vehicleId) })
                is VehiclesEvent.RemoveRecord -> removeRecord(event.record)
                else -> _uiState.update { VehiclesFormReducer.reduce(it, event) }
            }
        }

        /** Records the vehicle and clears the form. Input: none. Output: none. */
        private fun addVehicle() =
            write({ state -> if (state.canAdd) repository.addVehicle(state.newLabel, state.newClass) else null }) {
                it.copy(newLabel = "")
            }

        /** Saves the edited name and class, and closes the edit. Input: none. Output: none. */
        private fun saveVehicle() =
            write({ state ->
                state.editingVehicleId?.takeIf { state.canSaveVehicle }?.let { id ->
                    repository.updateVehicle(id, state.editLabel, state.editClass)
                }
            }) { it.copy(editingVehicleId = null) }

        /** Records or corrects a reading, then clears it. Input: [vehicleId]. Output: none. */
        private fun logOdometer(vehicleId: String) =
            write({ state ->
                if (state.canLogOdometer) {
                    repository.logOdometer(
                        vehicleId = vehicleId,
                        isoDate = state.odometerDate,
                        km = state.odometerKm.toLong(),
                        replacingId = state.editingRecordId,
                    )
                } else {
                    null
                }
            }, VehicleLogForms::blankReading)

        /** Records or corrects a service, then clears it. Input: [vehicleId]. Output: none. */
        private fun logService(vehicleId: String) =
            write({ state ->
                if (state.canLogService) {
                    repository.logService(
                        vehicleId = vehicleId,
                        isoDate = state.serviceDate,
                        odometerKm = state.serviceOdometerKm.toLong(),
                        cost = rupees(state.serviceCostRupees),
                        replacingId = state.editingRecordId,
                    )
                } else {
                    null
                }
            }, VehicleLogForms::blankService)

        /** Records a renewal date and its price, which stay on the form. Input: [event]. Output: none. */
        private fun setRenewal(event: VehiclesEvent.SetRenewal) {
            if (event.isoDate.isBlank()) return
            val cost = digits(event.costRupees, RUPEE_DIGITS).takeIf { it.isNotEmpty() }?.let(::rupees)
            write({ repository.setRenewal(event.vehicleId, event.item, event.isoDate, cost) })
        }

        /**
         * Takes back a record; if a form was showing it, the form goes back to a new entry.
         * Input: [record]. Output: none.
         */
        private fun removeRecord(record: VehicleRecord) {
            write({ repository.removeRecord(record) }) {
                when {
                    it.editingRecordId == record.id -> VehiclesFormReducer.reduce(it, VehiclesEvent.CancelRecordEdit)
                    record is VehicleRecord.Renewal && record.item == it.renewalItem ->
                        VehicleLogForms.blankRenewal(it)
                    else -> it
                }
            }
        }

        /**
         * Runs one write at a time; on success applies [onSuccess], and either way reports the refusal.
         * Why:    a second tap used to save the same service or vehicle twice. It now waits for the first,
         *         finds the form already cleared, and does nothing.
         * Input:  [block] — the write over the state as it is then, or `null` for nothing to save;
         *         [onSuccess] — what the state becomes once it is accepted. Output: none.
         * Changelog: 2027-01-02 — One at a time.
         */
        private fun write(
            block: suspend (VehiclesUiState) -> Result<*, AppError>?,
            onSuccess: (VehiclesUiState) -> VehiclesUiState = { it },
        ) {
            viewModelScope.launch {
                writing.withLock {
                    val result = block(_uiState.value) ?: return@withLock
                    val error = (result as? Err)?.error
                    _uiState.update { state ->
                        val next = if (result is Ok) onSuccess(state) else state
                        next.copy(errorCode = error?.code, errorField = (error as? AppError.Validation)?.field)
                    }
                }
            }
        }

        /** Subscribes to the vehicles; a failure is a banner over the last good list. */
        private fun observeVehicles() {
            repository.observeVehicles()
                .onEach { vehicles -> _uiState.update { it.copy(vehicles = vehicles, isLoaded = true) } }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure::class.simpleName) } }
                .launchIn(viewModelScope)
        }

        /** Result: today in the profile's own zone, as an ISO date (TIM-001/TIM-002). */
        private fun today(): String = clock.today().toString()
    }

/** Result: whole rupees as paise (MNY-001). Input: [typed] — digits only. Output: [Money]. */
private fun rupees(typed: String): Money = Money((typed.toLongOrNull() ?: 0L) * PAISE_PER_RUPEE)
