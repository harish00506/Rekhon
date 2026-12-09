package com.aicfo.feature.vehicle

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.domain.engines.vehicle.VehicleClass
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

// The vehicle screen's input controls (issue 10.4; screen review 2026-12-08).
//
// Why:  the add form and the vehicle edit ask the same two questions, and the three log forms all
//       take a date. One definition each keeps them looking and behaving alike (Jakob, Similarity).
// What: a whole-number field, a date field with a calendar, and the name-and-class pair.
// Result: controls that hand the view model strings; parsing is its business.
// Changelog: 2026-12-08 — Created; NumberField moved here, the typed date field became a calendar.

/** A whole-number field; paise and kilometres are the ViewModel's business, not the user's. */
@Composable
internal fun NumberField(
    value: String,
    labelRes: Int,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * A day, shown the way the rest of the app shows one and changed with a calendar.
 * Why:    the log asked for "YYYY-MM-DD" typed by hand — a database format, on a phone keyboard
 *         (screen review 2026-12-08; Postel, Jakob). A calendar cannot produce a day that does not
 *         exist. Same pattern as the receipt check's date field.
 * Result: the field, and the calendar while open; the chosen day goes up as ISO (TIM-002).
 * Input:  [isoDate] — the current day, possibly blank; [labelRes]; [onDateChosen]. Output: none.
 * Changelog: 2026-12-08 — Created.
 */
@Composable
internal fun VehicleDateField(
    isoDate: String,
    labelRes: Int,
    onDateChosen: (String) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(labelRes)
    Box {
        OutlinedTextField(
            value = if (isoDate.isBlank()) "" else DateFormatter.day(isoDate),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(CfoIcons.Plan, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        // A read-only text field swallows taps; this layer makes the whole field the target.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clickable(role = Role.Button) { picking = true }
                    .semantics { contentDescription = label },
        )
    }
    if (picking) VehicleDatePicker(isoDate, onDateChosen) { picking = false }
}

/**
 * The calendar behind [VehicleDateField], opened on [isoDate]'s day.
 * Input: [isoDate]; [onDateChosen]; [onClose]. Output: none. Changelog: 2026-12-08 — Created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleDatePicker(
    isoDate: String,
    onDateChosen: (String) -> Unit,
    onClose: () -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = parseOrNull(isoDate)?.utcMillis())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onDateChosen(utcDay(it).toString()) }
                onClose()
            }) { Text(stringResource(R.string.vehicles_date_confirm)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.vehicles_cancel)) } },
    ) { DatePicker(state = state) }
}

/**
 * The name and the class of a vehicle — what the add form and the edit both ask.
 * Input: [label]; [vehicleClass]; [onLabel]; [onClass]. Output: none.
 * Changelog: 2026-12-08 — Created from the add form, so the edit asks the same way.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VehicleDetailsFields(
    label: String,
    vehicleClass: VehicleClass,
    onLabel: (String) -> Unit,
    onClass: (VehicleClass) -> Unit,
) {
    OutlinedTextField(
        value = label,
        onValueChange = onLabel,
        label = { Text(stringResource(R.string.vehicles_add_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.vehicles_add_class), style = MaterialTheme.typography.bodyMedium)
    // A flow row, not a Row: five chips do not fit across a phone, and a chip that is off the edge
    // of the screen is unselectable however well it tests (issue 10.2's lesson).
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        VehicleClass.entries.forEach { option ->
            FilterChip(
                selected = vehicleClass == option,
                onClick = { onClass(option) },
                label = { Text(stringResource(labelFor(option))) },
            )
        }
    }
}

/** Result: the string resource naming a vehicle class. Input: [vehicleClass]. Output: a res id. */
internal fun labelFor(vehicleClass: VehicleClass): Int =
    when (vehicleClass) {
        VehicleClass.TWO_WHEELER -> R.string.vehicles_class_two_wheeler
        VehicleClass.HATCHBACK -> R.string.vehicles_class_hatchback
        VehicleClass.SEDAN -> R.string.vehicles_class_sedan
        VehicleClass.SUV -> R.string.vehicles_class_suv
        VehicleClass.ELECTRIC -> R.string.vehicles_class_electric
    }

/** Result: the day [iso] names, or `null` for a blank or malformed one. */
internal fun parseOrNull(iso: String): LocalDate? =
    try {
        LocalDate.parse(iso)
    } catch (_: DateTimeParseException) {
        null
    }

/** Result: the picker's UTC-midnight millis for this day — the picker works in UTC. */
private fun LocalDate.utcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** Result: the day a picker's UTC-midnight millis names. Input: [millis]. */
internal fun utcDay(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
