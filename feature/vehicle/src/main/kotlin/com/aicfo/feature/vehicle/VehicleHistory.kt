package com.aicfo.feature.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.VehicleEntry
import com.aicfo.data.repository.VehicleRecord

/**
 * The readings and services behind a prediction, each one correctable.
 * Why:    the card said "1 reading, 1 service recorded" and nothing more, so a mistyped odometer
 *         figure steered every prediction afterwards with no way to reach it (screen review
 *         2026-12-08). A list with a ⋮ per row is how every other list in the app is edited
 *         (Jakob). It shows the newest few and folds the rest (Miller: chunking), since the one a
 *         person wants is almost always the one just typed.
 * Result: a titled list of rows, newest first, or a line saying there is nothing yet.
 * Input:  [entry]; [uiState]; [onEvent]; [confirm]. Output: none.
 * Changelog: 2026-12-08 — Created. 2026-12-27 — The title is a heading for TalkBack.
 */
@Composable
internal fun VehicleHistory(
    entry: VehicleEntry,
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
    confirm: (RemovalQuestion) -> Unit,
) {
    var showAll by rememberSaveable(entry.vehicle.id) { mutableStateOf(false) }
    val records = entry.records
    val shown = if (showAll) records else records.take(FOLDED_COUNT)
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        Text(
            stringResource(R.string.vehicles_history_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (records.isEmpty()) {
            Text(stringResource(R.string.vehicles_history_empty), style = MaterialTheme.typography.bodySmall)
        }
        shown.forEach { record ->
            RecordRow(entry.vehicle.id, record, record.id == uiState.editingRecordId, onEvent, confirm)
        }
        if (!showAll && records.size > FOLDED_COUNT) {
            CfoSecondaryButton(
                text = pluralStringResource(R.plurals.vehicles_history_show_all, records.size, records.size),
                onClick = { showAll = true },
            )
        }
    }
}

/**
 * One history row: what it was, the day, and a ⋮ menu holding Edit and Delete.
 * Result: the row. Input: [vehicleId]; [record]; [beingEdited] — marks the row the form is
 * correcting; [onEvent]; [confirm]. Output: none.
 */
@Composable
private fun RecordRow(
    vehicleId: String,
    record: VehicleRecord,
    beingEdited: Boolean,
    onEvent: (VehiclesEvent) -> Unit,
    confirm: (RemovalQuestion) -> Unit,
) {
    val day = DateFormatter.day(record.isoDate)
    val deleteTitle = stringResource(R.string.vehicles_record_delete_title)
    val deleteBody = stringResource(R.string.vehicles_record_delete_body)
    val deleteLabel = stringResource(R.string.vehicles_record_delete)
    val items =
        listOf(
            CfoMenuItem(stringResource(R.string.vehicles_record_edit)) {
                onEvent(VehiclesEvent.EditRecord(vehicleId, record))
            },
            CfoMenuItem(stringResource(R.string.vehicles_record_delete)) {
                confirm(RemovalQuestion(deleteTitle, deleteBody, deleteLabel, VehiclesEvent.RemoveRecord(record)))
            },
        )
    CfoListRow(
        title = recordSentence(record),
        supporting = if (beingEdited) stringResource(R.string.vehicles_record_being_edited, day) else day,
        menu = {
            CfoOverflowMenu(items = items, contentDescription = stringResource(R.string.vehicles_record_more, day))
        },
    )
}

/** How many rows show before "Show all": enough for the last few entries, not a wall of them. */
private const val FOLDED_COUNT = 3
