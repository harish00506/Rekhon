package com.aicfo.feature.vehicle

import com.aicfo.data.repository.VehicleEntry
import com.aicfo.data.repository.VehicleRecord
import com.aicfo.domain.engines.vehicle.RenewalItem
import com.aicfo.domain.engines.vehicle.VehicleClass

/**
 * What §12's vehicle screen shows (issue 10.4; ARC-004).
 *
 * Why:  one immutable data class per screen as a `StateFlow`, so the screen is a pure function of
 *       it and a test can assert the whole sequence including loading and error.
 * What: the vehicles with their predictions, the add form, the vehicle being edited, which
 *       vehicle's log is open and on which tab, the record being corrected, and the last refusal.
 * Result: the screen renders this and nothing else.
 * Changelog: 2026-09-26 — Created for issue 10.4.
 *            2026-12-08 — Edit a vehicle, edit or delete a record, a tab per log form, and a
 *                         renewal form with a date and a price (screen review 2026-12-08).
 *            2027-01-02 — [today], [draftVehicleId] and [errorField], so no saved or typed figure is lost.
 *
 * Input:  [vehicles] — each with the prediction as of today; [isLoaded] — false until the first
 *         emission, so an empty list is not mistaken for "nothing recorded"; [newLabel] and
 *         [newClass] — the add form; [editingVehicleId], [editLabel] and [editClass] — the vehicle
 *         being renamed or reclassed, or `null`; [openVehicleId] — whose log is expanded, or
 *         `null`; [logTab] — which form it shows; [editingRecordId] — the reading or service being
 *         corrected, or `null` for a new one; [odometerKm] and [odometerDate] — the reading;
 *         [serviceCostRupees], [serviceOdometerKm] and [serviceDate] — the service;
 *         [renewalItem], [renewalDate] and [renewalCostRupees] — the renewal; [errorCode] — the
 *         kind of the last refusal, or `null`; [errorField] — the field it named; [today] — the profile's,
 *         which a form goes back to and no record may pass; [draftVehicleId] — whose figures are typed.
 * Output: an immutable value.
 */
data class VehiclesUiState(
    val vehicles: List<VehicleEntry> = emptyList(),
    val isLoaded: Boolean = false,
    val newLabel: String = "",
    val newClass: VehicleClass = VehicleClass.HATCHBACK,
    val editingVehicleId: String? = null,
    val editLabel: String = "",
    val editClass: VehicleClass = VehicleClass.HATCHBACK,
    val openVehicleId: String? = null,
    val logTab: VehicleLogTab = VehicleLogTab.READING,
    val editingRecordId: String? = null,
    val odometerKm: String = "",
    val odometerDate: String = "",
    val serviceCostRupees: String = "",
    val serviceOdometerKm: String = "",
    val serviceDate: String = "",
    val renewalItem: RenewalItem = RenewalItem.INSURANCE,
    val renewalDate: String = "",
    val renewalCostRupees: String = "",
    val errorCode: String? = null,
    val errorField: String? = null,
    val today: String = "",
    val draftVehicleId: String? = null,
) {
    /** Whether the add button does anything: a vehicle needs a name. */
    val canAdd: Boolean get() = newLabel.isNotBlank()

    /** Whether an edited vehicle can be saved: it still needs a name. */
    val canSaveVehicle: Boolean get() = editLabel.isNotBlank()

    /** Whether a reading can be recorded: a distance and a date. */
    val canLogOdometer: Boolean get() = odometerKm.isNotBlank() && odometerDate.isNotBlank()

    /** Whether a service can be recorded: a cost, a reading and a date. */
    val canLogService: Boolean
        get() = serviceCostRupees.isNotBlank() && serviceOdometerKm.isNotBlank() && serviceDate.isNotBlank()

    /** Whether a service is half typed: Save is off until both figures are there, and the form says so. */
    val isServiceHalfTyped: Boolean get() = serviceCostRupees.isBlank() != serviceOdometerKm.isBlank()

    /** Whether a renewal can be recorded: a date; the price is optional (the KB has none, P-03). */
    val canLogRenewal: Boolean get() = renewalDate.isNotBlank()
}

/**
 * Everything the user can do on this screen (ARC-004: events flow up a sealed interface).
 * Changelog: 2026-09-26 — Created for issue 10.4.
 *            2026-12-08 — Vehicle edit, record edit and delete, log tabs, renewal fields.
 */
sealed interface VehiclesEvent {
    /** The name of a vehicle being added. */
    data class LabelChanged(val label: String) : VehiclesEvent

    /** The class of a vehicle being added — it selects every interval and price in the KB. */
    data class ClassChanged(val vehicleClass: VehicleClass) : VehiclesEvent

    /** Record the vehicle. */
    data object AddVehicle : VehiclesEvent

    /** Open a vehicle's name and class for editing, filled with what is on file. */
    data class EditVehicle(val vehicleId: String) : VehiclesEvent

    /** The name being edited. */
    data class EditLabelChanged(val label: String) : VehiclesEvent

    /** The class being edited. */
    data class EditClassChanged(val vehicleClass: VehicleClass) : VehiclesEvent

    /** Save the edited name and class. */
    data object SaveVehicle : VehiclesEvent

    /** Close the vehicle edit without saving. */
    data object CancelVehicleEdit : VehiclesEvent

    /** Open or close one vehicle's log. */
    data class ToggleLog(val vehicleId: String) : VehiclesEvent

    /** Show one of the log's forms. */
    data class SelectLogTab(val tab: VehicleLogTab) : VehiclesEvent

    /** Fill the matching form with a recorded row, so saving corrects it in place. */
    data class EditRecord(
        val vehicleId: String,
        val record: VehicleRecord,
    ) : VehiclesEvent

    /** Stop correcting a row; the form goes back to recording a new one. */
    data object CancelRecordEdit : VehiclesEvent

    /** Take back one reading, service or renewal; it is kept for the archive (DB-002). */
    data class RemoveRecord(val record: VehicleRecord) : VehiclesEvent

    /** The odometer reading being entered. */
    data class OdometerKmChanged(val km: String) : VehiclesEvent

    /** The day that reading was taken. */
    data class OdometerDateChanged(val isoDate: String) : VehiclesEvent

    /** Record the reading. */
    data class LogOdometer(val vehicleId: String) : VehiclesEvent

    /** What the service cost, in rupees as typed. */
    data class ServiceCostChanged(val rupees: String) : VehiclesEvent

    /** The odometer at the time of the service. */
    data class ServiceOdometerChanged(val km: String) : VehiclesEvent

    /** The day of the service. */
    data class ServiceDateChanged(val isoDate: String) : VehiclesEvent

    /** Record the service — which moves both the next date and the expected price. */
    data class LogService(val vehicleId: String) : VehiclesEvent

    /** Which renewal is being recorded. */
    data class RenewalItemChanged(val item: RenewalItem) : VehiclesEvent

    /** The day it was renewed. */
    data class RenewalDateChanged(val isoDate: String) : VehiclesEvent

    /** What the renewal cost, in rupees as typed; may stay empty. */
    data class RenewalCostChanged(val rupees: String) : VehiclesEvent

    /** Record when a policy or certificate was last renewed, and what it cost. */
    data class SetRenewal(
        val vehicleId: String,
        val item: RenewalItem,
        val isoDate: String,
        val costRupees: String,
    ) : VehiclesEvent

    /** Take a vehicle off the list; its history is kept (DB-002). */
    data class Remove(val vehicleId: String) : VehiclesEvent
}
