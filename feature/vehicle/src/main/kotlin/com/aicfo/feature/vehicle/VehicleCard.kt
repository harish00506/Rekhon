package com.aicfo.feature.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoStatusPill
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.data.repository.VehicleEntry
import com.aicfo.domain.engines.vehicle.VehicleAlert
import com.aicfo.domain.engines.vehicle.VehicleAlertKind

// One vehicle's card, and the log that opens under it (issue 10.4; §12, P-02).
//
// Why:  the card has two halves that change for different reasons — what the engine concluded, and
//       the forms that feed it — so they live in their own files, away from the screen's scaffolding.
// What: the name and kind with a ⋮ menu, the due date and why it is that date, the cost to expect,
//       the alerts, the working, and the log.
// Result: a figure a user can disagree with by pointing at the step they disagree with — and,
//         since 2026-12-08, correct by editing the row behind it.
// Changelog: 2026-09-26 — Created for issue 10.4.
//            2026-12-08 — Edit and Remove move to a ⋮ menu (Remove asks first); alerts become
//                         pills; the log is one form at a time with the history under it.

/**
 * One vehicle: its prediction, its alerts, and the log.
 * Result: the card. Input: [entry]; [uiState]; [onEvent]; [confirm] — asks before a destructive
 * event is sent, with the question to ask. Output: none.
 */
@Composable
internal fun VehicleCard(
    entry: VehicleEntry,
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
    confirm: (RemovalQuestion) -> Unit,
) {
    val id = entry.vehicle.id
    val logOpen = uiState.openVehicleId == id
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            if (uiState.editingVehicleId == id) {
                VehicleEditForm(uiState, onEvent)
            } else {
                VehicleHeader(entry, onEvent, confirm)
            }
            VehiclePrediction(entry)
            CfoSecondaryButton(
                text = stringResource(if (logOpen) R.string.vehicles_log_hide else R.string.vehicles_log_action),
                onClick = { onEvent(VehiclesEvent.ToggleLog(id)) },
            )
            if (logOpen) VehicleLog(entry, uiState, onEvent, confirm)
        }
    }
}

/**
 * The name, the kind, and a ⋮ menu holding Edit and Remove.
 * Why:    Remove was a full-width button as large as the log's own buttons, and there was no Edit
 *         at all (screen review 2026-12-08; Von Restorff, Jakob). The ⋮ menu is where Accounts,
 *         Holdings and Goals keep theirs.
 * Result: the header row. Input: [entry]; [onEvent]; [confirm]. Output: none.
 */
@Composable
private fun VehicleHeader(
    entry: VehicleEntry,
    onEvent: (VehiclesEvent) -> Unit,
    confirm: (RemovalQuestion) -> Unit,
) {
    val vehicle = entry.vehicle
    val removeTitle = stringResource(R.string.vehicles_remove_title, vehicle.label)
    val removeBody = stringResource(R.string.vehicles_remove_body)
    val removeLabel = stringResource(R.string.vehicles_confirm_remove)
    val items =
        listOf(
            CfoMenuItem(stringResource(R.string.vehicles_edit)) { onEvent(VehiclesEvent.EditVehicle(vehicle.id)) },
            CfoMenuItem(stringResource(R.string.vehicles_remove)) {
                confirm(RemovalQuestion(removeTitle, removeBody, removeLabel, VehiclesEvent.Remove(vehicle.id)))
            },
        )
    CfoListRow(
        title = vehicle.label,
        supporting = stringResource(labelFor(vehicle.vehicleClass)),
        leadingIcon = CfoIcons.Vehicle,
        menu = {
            CfoOverflowMenu(
                items = items,
                contentDescription = stringResource(R.string.vehicles_more_actions, vehicle.label),
            )
        },
    )
}

/**
 * The name and kind, open for editing, with Save and Cancel.
 * Result: the form. Input: [uiState]; [onEvent]. Output: none. Changelog: 2026-12-08 — Created.
 *            2026-12-27 — The buttons wrap instead of squeezing Cancel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleEditForm(
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
) {
    VehicleDetailsFields(
        label = uiState.editLabel,
        vehicleClass = uiState.editClass,
        onLabel = { onEvent(VehiclesEvent.EditLabelChanged(it)) },
        onClass = { onEvent(VehiclesEvent.EditClassChanged(it)) },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CfoButton(
            text = stringResource(R.string.vehicles_edit_save),
            onClick = { onEvent(VehiclesEvent.SaveVehicle) },
            enabled = uiState.canSaveVehicle,
        )
        CfoSecondaryButton(
            text = stringResource(R.string.vehicles_cancel),
            onClick = { onEvent(VehiclesEvent.CancelVehicleEdit) },
        )
    }
}

/**
 * What the engine concluded, the date first because it is what the card is for.
 * Result: the prediction's sentences, the alerts as pills, and the working (P-02).
 * Input: [entry]. Output: none. Changelog: 2026-12-08 — Split out of the card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehiclePrediction(entry: VehicleEntry) {
    val prediction = entry.prediction
    Text(dueSentence(entry), style = MaterialTheme.typography.bodyLarge)
    costSentence(entry)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    if (prediction.alerts.isNotEmpty()) {
        // A pill, not another line of grey text: an overdue service has to stand out (Von Restorff).
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        ) {
            prediction.alerts.forEach { alert -> CfoStatusPill(alertSentence(alert), toneOf(alert)) }
        }
    }
    Text(
        text = "${rateSentence(entry)} ${historySentence(entry)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CfoWorking {
        Text(
            stringResource(
                R.string.vehicles_evidence,
                prediction.provenance.engineId,
                prediction.provenance.engineVersion,
                prediction.provenance.evidence.joinToString(", ") { it.ruleId },
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Result: red for what is already late, amber for what is coming. Input: [alert]. */
private fun toneOf(alert: VehicleAlert): CfoTone =
    when (alert.kind) {
        VehicleAlertKind.SERVICE_OVERDUE, VehicleAlertKind.RENEWAL_EXPIRED -> CfoTone.NEGATIVE
        VehicleAlertKind.SERVICE_DUE, VehicleAlertKind.RENEWAL_DUE -> CfoTone.WARNING
    }
