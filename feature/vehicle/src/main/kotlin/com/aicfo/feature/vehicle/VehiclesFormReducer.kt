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
            is VehiclesEvent.ToggleLog ->
                clearCorrection(state).copy(
                    openVehicleId = if (state.openVehicleId == event.vehicleId) null else event.vehicleId,
                )
            is VehiclesEvent.SelectLogTab -> clearCorrection(state).copy(logTab = event.tab)
            is VehiclesEvent.EditRecord -> prefill(state.copy(openVehicleId = event.vehicleId), event.record)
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
            is VehiclesEvent.OdometerKmChanged -> state.copy(odometerKm = digits(event.km))
            is VehiclesEvent.OdometerDateChanged -> state.copy(odometerDate = event.isoDate)
            is VehiclesEvent.ServiceCostChanged -> state.copy(serviceCostRupees = digits(event.rupees))
            is VehiclesEvent.ServiceOdometerChanged -> state.copy(serviceOdometerKm = digits(event.km))
            is VehiclesEvent.ServiceDateChanged -> state.copy(serviceDate = event.isoDate)
            is VehiclesEvent.RenewalItemChanged -> state.copy(renewalItem = event.item)
            is VehiclesEvent.RenewalDateChanged -> state.copy(renewalDate = event.isoDate)
            is VehiclesEvent.RenewalCostChanged -> state.copy(renewalCostRupees = digits(event.rupees))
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
        }

    /**
     * Result: no correction in progress, and the figures it had filled in cleared, so a new entry
     *         does not start from the old row's numbers. Dates stay. Input: [state].
     */
    private fun clearCorrection(state: VehiclesUiState): VehiclesUiState =
        if (state.editingRecordId == null) {
            state
        } else {
            state.copy(editingRecordId = null, odometerKm = "", serviceCostRupees = "", serviceOdometerKm = "")
        }
}

/** Result: the digits of what was typed — a distance or an amount field holds a number or nothing. */
internal fun digits(typed: String): String = typed.filter(Char::isDigit)

/** One rupee is a hundred paise (MNY-001). */
internal const val PAISE_PER_RUPEE = 100L
