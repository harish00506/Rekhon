package com.aicfo.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.aicfo.core.designsystem.R
import com.aicfo.core.model.DateFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/**
 * A day, shown the way the rest of the app shows one and changed with a calendar.
 *
 * Why:    a typed "YYYY-MM-DD" is a database format on a phone keyboard, and a calendar cannot
 *         produce a day that does not exist (screen review 2026-12-08; Postel, Jakob). It began in
 *         the vehicle log; a second screen needed it (ADR-0090), so it moved here.
 * Result: the field, and the calendar while open; the chosen day goes up as ISO (TIM-002).
 * Input:  [isoDate] — the current day, possibly blank; [label]; [onDateChosen] — also called with a
 *         blank when the day is cleared; [isError]; [isOptional] — offers "Clear" in the calendar,
 *         for a day that may be left out; [error] — the sentence under the field; [latestIsoDate] — the
 *         last day the calendar offers. Output: none.
 * Changelog: 2026-12-08 — Created in `:feature:vehicle`.
 *            2026-12-23 — Moved to the design system; the chosen day is read aloud (ADR-0090).
 *            2026-12-24 — [isError] and [isOptional], for the last four typed-date fields.
 *            2026-12-25 — [error], shown under the field, and [latestIsoDate], the last day offered.
 */
@Suppress("LongParameterList") // Every one past the first three is an optional, independent rule.
@Composable
fun CfoDateField(
    isoDate: String,
    label: String,
    isError: Boolean = false,
    isOptional: Boolean = false,
    error: String? = null,
    latestIsoDate: String? = null,
    onDateChosen: (String) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val day = if (isoDate.isBlank()) "" else DateFormatter.day(isoDate)
    Box {
        OutlinedTextField(
            value = day,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(CfoIcons.Plan, contentDescription = null) },
            singleLine = true,
            isError = isError || error != null,
            supportingText = fieldError(error),
            modifier = Modifier.fillMaxWidth(),
        )
        // A read-only text field swallows taps; this layer makes the whole field the target.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clickable(role = Role.Button) { picking = true }
                    .semantics {
                        contentDescription = label
                        // The layer hides the field beneath it, so it must say the chosen day too.
                        if (day.isNotEmpty()) stateDescription = day
                    },
        )
    }
    if (picking) {
        val canClear = isOptional && isoDate.isNotBlank()
        CfoDatePicker(isoDate, canClear, latestIsoDate, onDateChosen) { picking = false }
    }
}

/**
 * The calendar behind [CfoDateField], opened on [isoDate]'s day.
 * Input: [isoDate]; [canClear] — whether to offer "Clear"; [latestIsoDate] — the last day offered;
 *        [onDateChosen]; [onClose]. Output: none.
 * Changelog: 2026-12-08 — Created. 2026-12-23 — Moved with [CfoDateField].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CfoDatePicker(
    isoDate: String,
    canClear: Boolean,
    latestIsoDate: String?,
    onDateChosen: (String) -> Unit,
    onClose: () -> Unit,
) {
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = pickerMillis(isoDate),
            selectableDates = remember(latestIsoDate) { DaysUpTo(latestIsoDate) },
        )
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onDateChosen(pickerIsoDate(it)) }
                onClose()
            }) { Text(stringResource(R.string.cfo_date_confirm)) }
        },
        dismissButton = {
            if (canClear) {
                TextButton(onClick = {
                    onDateChosen("")
                    onClose()
                }) { Text(stringResource(R.string.cfo_date_clear)) }
            }
            TextButton(onClick = onClose) { Text(stringResource(R.string.cfo_cancel)) }
        },
    ) { DatePicker(state = state) }
}

/**
 * The days a calendar offers: all of them, or none after a given day.
 * Why:    a day that cannot be right should not be pickable, rather than picked and then refused.
 * Input:  [latestIsoDate] — the last day offered, or `null` for no limit.
 * Changelog: 2026-12-25 — Created.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class DaysUpTo(
    latestIsoDate: String?,
) : SelectableDates {
    private val latest = latestIsoDate?.let(::pickerMillis)

    /** Result: whether the day may be picked. Input: [utcTimeMillis] — its UTC midnight. */
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = latest == null || utcTimeMillis <= latest
}

/** Result: the picker's UTC-midnight millis for [isoDate], or `null` for a blank or malformed one. */
internal fun pickerMillis(isoDate: String): Long? =
    try {
        LocalDate.parse(isoDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }

/** Result: the ISO day a picker's UTC-midnight [millis] names; the picker works in UTC. */
internal fun pickerIsoDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
