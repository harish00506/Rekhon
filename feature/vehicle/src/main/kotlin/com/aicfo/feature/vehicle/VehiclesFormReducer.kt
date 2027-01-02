package com.aicfo.feature.vehicle

import com.aicfo.data.repository.VehicleRecord

/**
 * The events that only move the screen's state, as one pure function (issue 10.4; ARC-004).
 *
 * Why:  the view model grew to twenty-odd events once vehicles and records became editable
 *       (screen review 2026-12-08). Keeping the ones that write in the view model and the ones
 *       that only type, open or prefill here keeps each `when` short enough to read, and lets the
 *       prefill rules be tested without a coroutine.
 * What: `state + event → state`, for every event that touches no repository.
 * Result: the next state; an event this object does not own returns [VehiclesUiState] unchanged.
 * Changelog: 2026-12-08 — Created; the field updates moved out of `VehiclesViewModel.typed`.
 *            2027-01-02 — A form goes back to today, belongs to one vehicle, and opens on what is on file.
 */
internal object VehiclesFormReducer {
    /**
     * Result: the state after [event]. Input: [state]; [event]. Output: the next state.
     * Changelog: 2026-12-08 — Created.
     */
    fun reduce(
        state: VehiclesUiState,
        event: VehiclesEvent,
    ): VehiclesUiState = vehicleForms(state, event) ?: logNavigation(state, event) ?: logFields(state, event) ?: state

    /**
     * The add form and the vehicle edit.
     * Result: the next state, or `null` when [event] is not one of these. Input: [state]; [event].
     */
    private fun vehicleForms(
        state: VehiclesUiState,
        event: VehiclesEvent,
    ): VehiclesUiState? =
        when (event) {
            is VehiclesEvent.LabelChanged -> state.copy(newLabel = event.label)
            is VehiclesEvent.ClassChanged -> state.copy(newClass = event.vehicleClass)
            is VehiclesEvent.EditVehicle -> startVehicleEdit(state, event.vehicleId)
            is VehiclesEvent.EditLabelChanged -> state.copy(editLabel = event.label)
            is VehiclesEvent.EditClassChanged -> state.copy(editClass = event.vehicleClass)
            VehiclesEvent.CancelVehicleEdit -> state.copy(editingVehicleId = null)
            else -> null
        }

    /**
     * Opening the log, changing its tab, and starting or stopping a correction.
     * Why:    changing tab or vehicle drops the correction, so a reading's id can never be sent
     *         as the row a *service* replaces.
     * Result: the next state, or `null`. Input: [state]; [event].
     */
    private fun logNavigation(
        state: VehiclesUiState,
        event: VehiclesEvent,
    ): VehiclesUiState? =
        when (event) {
            is VehiclesEvent.ToggleLog -> toggleLog(state, event.vehicleId)
            is VehiclesEvent.SelectLogTab -> clearCorrection(state).copy(logTab = event.tab)
            is VehiclesEvent.EditRecord ->
                prefill(
                    clearCorrection(state).copy(openVehicleId = event.vehicleId, draftVehicleId = event.vehicleId),
                    event.record,
                )
            VehiclesEvent.CancelRecordEdit -> clearCorrection(state)
            else -> null
        }

    /**
     * The fields of the three log forms. A distance or an amount holds digits or nothing.
     * Result: the next state, or `null`. Input: [state]; [event].
     */
    private fun logFields(
        state: VehiclesUiState,
        event: VehiclesEvent,
    ): VehiclesUiState? =
        when (event) {
            is VehiclesEvent.OdometerKmChanged -> state.copy(odometerKm = digits(event.km, KM_DIGITS))
            is VehiclesEvent.OdometerDateChanged -> state.copy(odometerDate = event.isoDate)
            is VehiclesEvent.ServiceCostChanged -> state.copy(serviceCostRupees = digits(event.rupees, RUPEE_DIGITS))
            is VehiclesEvent.ServiceOdometerChanged -> state.copy(serviceOdometerKm = digits(event.km, KM_DIGITS))
            is VehiclesEvent.ServiceDateChanged -> state.copy(serviceDate = event.isoDate)
            is VehiclesEvent.RenewalItemChanged ->
                if (event.item == state.renewalItem) {
                    state
                } else {
                    VehicleLogForms.renewalOnFile(
                        state.copy(renewalItem = event.item),
                    )
                }
            is VehiclesEvent.RenewalDateChanged -> state.copy(renewalDate = event.isoDate)
            is VehiclesEvent.RenewalCostChanged -> state.copy(renewalCostRupees = digits(event.rupees, RUPEE_DIGITS))
            else -> null
        }

    /**
     * Result: the edit form filled with what is on file for [vehicleId]; unchanged when that
     *         vehicle is no longer listed. Input: [state]; [vehicleId].
     */
    private fun startVehicleEdit(
        state: VehiclesUiState,
        vehicleId: String,
    ): VehiclesUiState {
        val vehicle = state.vehicles.firstOrNull { it.vehicle.id == vehicleId }?.vehicle ?: return state
        return state.copy(editingVehicleId = vehicle.id, editLabel = vehicle.label, editClass = vehicle.vehicleClass)
    }

    /**
     * Result: the form for [record]'s kind, on its tab, filled with its figures and marked as a
     *         correction. Input: [state]; [record].
     */
    private fun prefill(
        state: VehiclesUiState,
        record: VehicleRecord,
    ): VehiclesUiState =
        when (record) {
            is VehicleRecord.Reading ->
                state.copy(
                    logTab = VehicleLogTab.READING,
                    editingRecordId = record.id,
                    odometerKm = record.km.toString(),
                    odometerDate = record.isoDate,
                )
            is VehicleRecord.Service ->
                state.copy(
                    logTab = VehicleLogTab.SERVICE,
                    editingRecordId = record.id,
                    // The form only ever writes whole rupees, so a stored service divides exactly.
                    serviceCostRupees = (record.cost.minor / PAISE_PER_RUPEE).toString(),
                    serviceOdometerKm = record.odometerKm.toString(),
                    serviceDate = record.isoDate,
                )
            // One row per item, so saving the form is the correction; there is no row id to carry.
            is VehicleRecord.Renewal -> VehicleLogForms.withRenewal(state, record).copy(logTab = VehicleLogTab.RENEWAL)
        }

    /**
     * Opens [vehicleId]'s log, or closes it when it is the open one.
     * Why:    the three forms are shared by every card, so what was typed for one vehicle could be saved
     *         to the next. Result: another vehicle starts blank; the same one keeps what was typed.
     * Input:  [state]; [vehicleId]. Output: the next state. Changelog: 2027-01-02 — Created.
     */
    private fun toggleLog(
        state: VehiclesUiState,
        vehicleId: String,
    ): VehiclesUiState {
        val settled = clearCorrection(state)
        return when {
            state.openVehicleId == vehicleId -> settled.copy(openVehicleId = null)
            state.draftVehicleId == vehicleId -> settled.copy(openVehicleId = vehicleId)
            else -> {
                val blank = VehicleLogForms.blankService(VehicleLogForms.blankReading(settled))
                VehicleLogForms.renewalOnFile(blank.copy(openVehicleId = vehicleId, draftVehicleId = vehicleId))
            }
        }
    }

    /** Result: no correction in progress and its form blank; unchanged without one. Input: [state]. */
    private fun clearCorrection(state: VehiclesUiState): VehiclesUiState =
        if (state.editingRecordId == null) state else VehicleLogForms.blankService(VehicleLogForms.blankReading(state))
}

/**
 * Result: the digits of what was typed, and no more of them than a real figure has. A longer run is a slip, and
 *         overflowed into a crash or a cost of nothing. Input: [typed]; [limit]. Output: [String].
 * Changelog: 2027-01-02 — [limit].
 */
internal fun digits(
    typed: String,
    limit: Int,
): String = typed.filter(Char::isDigit).take(limit)

/** 99,99,999 km: further than any odometer on the road. */
internal const val KM_DIGITS = 7

/** ₹99,99,99,999: above any service or premium. */
internal const val RUPEE_DIGITS = 9

/** One rupee is a hundred paise (MNY-001). */
internal const val PAISE_PER_RUPEE = 100L
