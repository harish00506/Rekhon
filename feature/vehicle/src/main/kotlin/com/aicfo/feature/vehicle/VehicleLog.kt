package com.aicfo.feature.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoSegmentedTabs
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.VehicleEntry
import com.aicfo.domain.engines.vehicle.RenewalItem

// The log under an opened vehicle card (issue 10.4; screen review 2026-12-08).
//
// Why:  the log showed a reading form, a service form and three renewal buttons at once — eight
//       controls for what is always one task — and the renewal buttons could only say "today",
//       with no price (Hick's law; P-03: a renewal enters the forecast only with a price).
// What: three tabs, one form each with its own save button, then the history it adds to.
// Result: one decision at a time; the form a person is correcting says so and can be cancelled.
// Changelog: 2026-12-08 — Created; replaces VehicleCard's stacked log.

/**
 * The tabs, the chosen form, and the history.
 * Result: the log. Input: [entry]; [uiState]; [onEvent]; [confirm]. Output: none.
 */
@Composable
internal fun VehicleLog(
    entry: VehicleEntry,
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
    confirm: (RemovalQuestion) -> Unit,
) {
    val id = entry.vehicle.id
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CfoSegmentedTabs(
            labels = VehicleLogTab.entries.map { stringResource(tabLabel(it)) },
            selectedIndex = uiState.logTab.ordinal,
            onSelect = { onEvent(VehiclesEvent.SelectLogTab(VehicleLogTab.entries[it])) },
        )
        CorrectionNote(entry, uiState)
        when (uiState.logTab) {
            VehicleLogTab.READING -> ReadingForm(id, uiState, onEvent)
            VehicleLogTab.SERVICE -> ServiceForm(id, uiState, onEvent)
            VehicleLogTab.RENEWAL -> RenewalForm(id, uiState, onEvent)
        }
        VehicleHistory(entry, uiState, onEvent, confirm)
    }
}

/**
 * Says which row is being corrected, so "Update" is never a surprise.
 * Result: a line, or nothing when no correction is in progress. Input: [entry]; [uiState].
 */
@Composable
private fun CorrectionNote(
    entry: VehicleEntry,
    uiState: VehiclesUiState,
) {
    val record = entry.records.firstOrNull { it.id == uiState.editingRecordId } ?: return
    Text(
        stringResource(R.string.vehicles_editing_note, DateFormatter.day(record.isoDate)),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** The reading form. Input: [id]; [uiState]; [onEvent]. Output: none. */
@Composable
private fun ReadingForm(
    id: String,
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
) {
    NumberField(uiState.odometerKm, R.string.vehicles_odometer_km) { onEvent(VehiclesEvent.OdometerKmChanged(it)) }
    PastDateField(uiState.odometerDate, R.string.vehicles_odometer_date, uiState.today) {
        onEvent(VehiclesEvent.OdometerDateChanged(it))
    }
    SaveRow(
        textRes = saveLabel(uiState, R.string.vehicles_odometer_action, R.string.vehicles_odometer_update),
        enabled = uiState.canLogOdometer,
        editing = uiState.editingRecordId != null,
        onSave = { onEvent(VehiclesEvent.LogOdometer(id)) },
        onCancel = { onEvent(VehiclesEvent.CancelRecordEdit) },
    )
}

/**
 * The service form.
 * Why:    a service moves both the next date and the expected price, so it is the one form worth
 *         its own three fields rather than a single amount.
 * Input:  [id]; [uiState]; [onEvent]. Output: none.
 */
@Composable
private fun ServiceForm(
    id: String,
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
) {
    RupeeField(uiState.serviceCostRupees, R.string.vehicles_service_cost) {
        onEvent(VehiclesEvent.ServiceCostChanged(it))
    }
    NumberField(uiState.serviceOdometerKm, R.string.vehicles_service_km) {
        onEvent(VehiclesEvent.ServiceOdometerChanged(it))
    }
    PastDateField(uiState.serviceDate, R.string.vehicles_service_date, uiState.today) {
        onEvent(VehiclesEvent.ServiceDateChanged(it))
    }
    if (uiState.isServiceHalfTyped) {
        Text(stringResource(R.string.vehicles_service_needs_both), style = MaterialTheme.typography.bodySmall)
    }
    SaveRow(
        textRes = saveLabel(uiState, R.string.vehicles_service_action, R.string.vehicles_service_update),
        enabled = uiState.canLogService,
        editing = uiState.editingRecordId != null,
        onSave = { onEvent(VehiclesEvent.LogService(id)) },
        onCancel = { onEvent(VehiclesEvent.CancelRecordEdit) },
    )
}

/**
 * The renewal form: which one, when, and — optionally — what it cost.
 * Why:    without a price a renewal is chased but cannot be forecast (P-03), and the old buttons
 *         could not take one. Recording it again replaces the last one (one row per item).
 * Input:  [id]; [uiState]; [onEvent]. Output: none.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RenewalForm(
    id: String,
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        RenewalItem.entries.forEach { item ->
            FilterChip(
                selected = uiState.renewalItem == item,
                onClick = { onEvent(VehiclesEvent.RenewalItemChanged(item)) },
                label = { CfoChipLabel(stringResource(renewalLabel(item))) },
            )
        }
    }
    PastDateField(uiState.renewalDate, R.string.vehicles_renewal_date, uiState.today) {
        onEvent(VehiclesEvent.RenewalDateChanged(it))
    }
    RupeeField(uiState.renewalCostRupees, R.string.vehicles_renewal_cost) {
        onEvent(VehiclesEvent.RenewalCostChanged(it))
    }
    CfoButton(
        text = stringResource(R.string.vehicles_renewal_action),
        enabled = uiState.canLogRenewal,
        onClick = {
            onEvent(VehiclesEvent.SetRenewal(id, uiState.renewalItem, uiState.renewalDate, uiState.renewalCostRupees))
        },
    )
}

/**
 * Save, and — while correcting a row — Cancel beside it.
 * Input: [textRes]; [enabled]; [editing]; [onSave]; [onCancel]. Output: none.
 * Changelog: 2026-12-27 — The buttons wrap: at 200% font on a 320dp phone Cancel had no room at all.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveRow(
    textRes: Int,
    enabled: Boolean,
    editing: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CfoButton(text = stringResource(textRes), onClick = onSave, enabled = enabled)
        if (editing) CfoSecondaryButton(text = stringResource(R.string.vehicles_cancel), onClick = onCancel)
    }
}

/** Result: [updateRes] while a row is being corrected, else [saveRes]. Input: [uiState]; both ids. */
private fun saveLabel(
    uiState: VehiclesUiState,
    saveRes: Int,
    updateRes: Int,
): Int = if (uiState.editingRecordId == null) saveRes else updateRes

/** Result: the tab's label. Input: [tab]. Output: a string resource id. */
private fun tabLabel(tab: VehicleLogTab): Int =
    when (tab) {
        VehicleLogTab.READING -> R.string.vehicles_tab_reading
        VehicleLogTab.SERVICE -> R.string.vehicles_tab_service
        VehicleLogTab.RENEWAL -> R.string.vehicles_tab_renewal
    }

/** Result: the renewal's name. Input: [item]. Output: a string resource id. */
internal fun renewalLabel(item: RenewalItem): Int =
    when (item) {
        RenewalItem.INSURANCE -> R.string.vehicles_renewal_insurance
        RenewalItem.PUC -> R.string.vehicles_renewal_puc
    }
