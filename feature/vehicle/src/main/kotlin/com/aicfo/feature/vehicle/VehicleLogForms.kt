package com.aicfo.feature.vehicle

import com.aicfo.data.repository.VehicleRecord

/**
 * What each of the log's three forms starts from (§12; ARC-004).
 * Why:    both the reducer and the view model put a form back: on a cancel, and once a save is accepted.
 * Result: the state with one form blank for today, or filled with what is on file.
 * Changelog: 2027-01-02 — Created.
 */
internal object VehicleLogForms {
    /**
     * Result: an empty reading for today.
     * Why:    the date used to stay on the row just corrected, and there is one reading per day, so the
     *         next reading typed replaced that row. Input: [state]. Output: the next state.
     * Changelog: 2027-01-02 — Created.
     */
    fun blankReading(state: VehiclesUiState): VehiclesUiState =
        state.copy(editingRecordId = null, odometerKm = "", odometerDate = state.today)

    /** Result: an empty service for today. Input: [state]. Changelog: 2027-01-02 — Created. */
    fun blankService(state: VehiclesUiState): VehiclesUiState =
        state.copy(
            editingRecordId = null,
            serviceCostRupees = "",
            serviceOdometerKm = "",
            serviceDate = state.today,
        )

    /**
     * Fills the renewal form with what is on file for the open vehicle and the chosen item.
     * Why:    the form always opened empty, so a saved renewal looked lost, and saving again without the
     *         price erased it. Result: the last date and price, or today and no price.
     * Input:  [state]. Output: the next state. Changelog: 2027-01-02 — Created.
     */
    fun renewalOnFile(state: VehiclesUiState): VehiclesUiState {
        val records = state.vehicles.firstOrNull { it.vehicle.id == state.openVehicleId }?.records.orEmpty()
        val onFile = records.filterIsInstance<VehicleRecord.Renewal>().firstOrNull { it.item == state.renewalItem }
        return if (onFile == null) blankRenewal(state) else withRenewal(state, onFile)
    }

    /** Result: a renewal done today with no price. Input: [state]. Changelog: 2027-01-02 — Created. */
    fun blankRenewal(state: VehiclesUiState): VehiclesUiState =
        state.copy(renewalDate = state.today, renewalCostRupees = "")

    /** Result: the form filled with [record]. Input: [state]; [record]. Changelog: 2027-01-02 — Created. */
    fun withRenewal(
        state: VehiclesUiState,
        record: VehicleRecord.Renewal,
    ): VehiclesUiState =
        state.copy(
            renewalItem = record.item,
            renewalDate = record.isoDate,
            renewalCostRupees = record.cost?.let { (it.minor / PAISE_PER_RUPEE).toString() }.orEmpty(),
        )
}
