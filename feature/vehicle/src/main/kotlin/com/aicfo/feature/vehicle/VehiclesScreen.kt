package com.aicfo.feature.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.data.repository.VehicleRepository

/**
 * §12's vehicles, on screen (issue 10.4; P-02, P-07).
 *
 * Why:  a vehicle's costs are the ones that arrive as surprises, and they are all predictable from
 *       two things the household already has — the odometer and the last bill. So the screen does
 *       two jobs at once: it collects those two things with as little friction as possible, and it
 *       shows what they imply, with the reason the date is the date.
 * What: the list, each vehicle's prediction and alerts, a log that opens under it, an add form,
 *       and — since 2026-12-08 — editing a vehicle, correcting or deleting a record, and a yes/no
 *       before anything is removed.
 * Result: dates and rupees to plan around. It ends by saying that nothing was booked, because a
 *         screen full of upcoming costs could otherwise read as one that arranges them (P-07).
 * Changelog: 2026-09-26 — Created for issue 10.4.
 *            2026-12-08 — Edit and delete, confirmation, add moved above the list.
 *            2026-12-27 — Fields stay above the keyboard; an error is scrolled to and announced; one
 *            filled button at a time.
 *
 * Input:  [onDone]; [modifier]; [viewModel] — injected. Output: the screen.
 */
@Composable
fun VehiclesScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VehiclesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    VehiclesContent(uiState, viewModel::onEvent, onDone, modifier)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onEvent]; [onDone]; [modifier]. Output: none.
 */
@Composable
internal fun VehiclesContent(
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by remember { mutableStateOf<RemovalQuestion?>(null) }
    Column(
        // Edge-to-edge, so the keyboard covers a field unless its inset is taken before the scroll.
        modifier =
            modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // Rekhon redesign (ADR-0083): the design's top bar replaces the button at the foot.
        CfoTopBar(title = stringResource(R.string.vehicles_title), onBack = onDone)
        Text(
            stringResource(R.string.vehicles_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.errorCode != null) {
            ScrollHereWhen(trigger = Unit) { ErrorLine(uiState.errorField) }
        }
        if (uiState.isLoaded && uiState.vehicles.isEmpty()) {
            Text(stringResource(R.string.vehicles_empty), style = MaterialTheme.typography.bodyMedium)
        }
        // Above the list, not under it: "Add" sat below every card, off the first screen once a
        // vehicle had a few alerts (screen review 2026-12-08; Fitts, discoverability).
        AddVehicleSection(uiState, onEvent)
        uiState.vehicles.forEach { entry ->
            VehicleCard(entry = entry, uiState = uiState, onEvent = onEvent, confirm = { question = it })
        }
        CfoFootnote(stringResource(R.string.vehicles_nothing_booked))
    }
    question?.let { pending ->
        RemovalDialog(pending, onConfirm = { onEvent(pending.event) }, onClose = { question = null })
    }
}

/**
 * What did not save, announced: the form that caused it can be several cards below.
 * Result: one line in the error colour. Input: [field] — what was refused, if known. Output: none.
 * Changelog: 2026-12-27 — Split out of [VehiclesContent] and announced.
 */
@Composable
private fun ErrorLine(field: String?) {
    val sameDay = field == VehicleRepository.FIELD_READING_DAY
    Text(
        stringResource(if (sameDay) R.string.vehicles_error_same_day else R.string.vehicles_error),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/**
 * The add form, or a button that opens it once a vehicle exists.
 * Why:    the form sat open under every list of vehicles, so a household with a car always had a
 *         second, empty card asking for another (screen review 2026-12-04; Hick, Selective
 *         Attention). With no vehicle the form is the screen's whole point and stays open; it also
 *         stays open while a name is half typed, so nothing typed is hidden.
 * Result: the form, or "Add another vehicle". It closes again once a vehicle is added.
 * Input:  [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-04 — Created.
 *            2026-12-08 — Cancel closes it; it sits above the list.
 *            2026-12-27 — Outlined while a card has a form open.
 */
@Composable
private fun AddVehicleSection(
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.vehicles.size) { adding = false }
    val hasVehicles = uiState.vehicles.isNotEmpty()
    if (!hasVehicles || adding || uiState.newLabel.isNotBlank()) {
        AddVehicleCard(
            uiState = uiState,
            onEvent = onEvent,
            onCancel =
                if (hasVehicles) {
                    {
                        adding = false
                        onEvent(VehiclesEvent.LabelChanged(""))
                    }
                } else {
                    null
                },
        )
    } else if (uiState.openVehicleId != null || uiState.editingVehicleId != null) {
        // A form open in a card has its own filled button, and that one is the task in hand.
        CfoSecondaryButton(text = stringResource(R.string.vehicles_add_another), onClick = { adding = true })
    } else {
        CfoButton(text = stringResource(R.string.vehicles_add_another), onClick = { adding = true })
    }
}

/**
 * The form that records a vehicle: a name and a class, which selects every interval it uses.
 * Input: [uiState]; [onEvent]; [onCancel] — closes the form, or `null` when there is nothing to
 * go back to. Output: none. Changelog: 2026-12-08 — Fields shared with the edit; Cancel added.
 *            2026-12-27 — The buttons wrap, and the title is a heading.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddVehicleCard(
    uiState: VehiclesUiState,
    onEvent: (VehiclesEvent) -> Unit,
    onCancel: (() -> Unit)?,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                stringResource(R.string.vehicles_add_action),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            VehicleDetailsFields(
                label = uiState.newLabel,
                vehicleClass = uiState.newClass,
                onLabel = { onEvent(VehiclesEvent.LabelChanged(it)) },
                onClass = { onEvent(VehiclesEvent.ClassChanged(it)) },
            )
            // Wraps: at a large font on a narrow phone a row squeezed Cancel out of sight.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                CfoButton(
                    text = stringResource(R.string.vehicles_add_action),
                    onClick = { onEvent(VehiclesEvent.AddVehicle) },
                    enabled = uiState.canAdd,
                )
                if (onCancel != null) {
                    CfoSecondaryButton(text = stringResource(R.string.vehicles_cancel), onClick = onCancel)
                }
            }
        }
    }
}

/**
 * Asks before a vehicle is removed or a record deleted.
 * Why:    both were one tap with no undo (screen review 2026-12-08; error prevention). The
 *         history is kept either way (DB-002), and the dialog says so, so the question is honest
 *         about what is lost: the item leaves the list and stops counting.
 * Result: the dialog; yes sends the event, and either answer closes it.
 * Input:  [question]; [onConfirm]; [onClose]. Output: none. Changelog: 2026-12-08 — Created.
 */
@Composable
private fun RemovalDialog(
    question: RemovalQuestion,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(question.title) },
        text = { Text(question.body) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onClose()
            }) { Text(question.confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.vehicles_cancel)) } },
    )
}
