package com.aicfo.feature.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.model.DateFormatter
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * The receipt's date, read as a person writes it and changed with a calendar.
 * Why:    the receipt check asked for the date as typed ISO text ("2026-08-04"), the one place the
 *         app expected a user to write a database format (screen review 2026-12-04; Jakob, Postel).
 *         A calendar cannot produce a day that does not exist, and the field shows the date the way
 *         every other screen does. FR-OCR-004's low-confidence flag stays a word, not a colour.
 * What:   a read-only field showing [DateFormatter.day] of [isoDate]; tapping it opens a date
 *         picker; choosing a day sends it up as ISO (TIM-002).
 * Result: the field, and the dialog while open. An unparseable OCR value is shown as read, and
 *         the picker opens on no day, so the user can still fix it.
 * Changelog: 2026-12-04 — Created; replaces the typed date field.
 * Input:  [isoDate] — the extracted or chosen day, ISO `yyyy-MM-dd`, possibly unparseable;
 *         [flagged] — FR-OCR-004's low-confidence marker; [onDateChosen] — called with the new ISO
 *         day. Output: none.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReceiptDateField(
    isoDate: String,
    flagged: Boolean,
    onDateChosen: (String) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(R.string.receipt_date)
    val warning = stringResource(R.string.receipt_low_confidence)
    Box {
        OutlinedTextField(
            value = DateFormatter.day(isoDate),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            isError = flagged,
            supportingText = if (flagged) ({ Text(warning) }) else null,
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
                    .semantics { contentDescription = if (flagged) "$label. $warning" else label },
        )
    }
    if (picking) {
        ReceiptDatePicker(isoDate = isoDate, onDateChosen = onDateChosen, onClose = { picking = false })
    }
}

/**
 * The calendar dialog behind [ReceiptDateField].
 * Why:    split out for the 40-line limit (§21.6); the field and the dialog change for different
 *         reasons.
 * Result: the dialog, opened on [isoDate]'s day, or on no day when OCR read something else.
 * Input:  [isoDate]; [onDateChosen] — called with the chosen ISO day; [onClose] — closes the
 *         dialog, whether a day was chosen or not. Output: none. Changelog: 2026-12-04 — Created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptDatePicker(
    isoDate: String,
    onDateChosen: (String) -> Unit,
    onClose: () -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = parseOrNull(isoDate)?.utcMillis())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onDateChosen(it.toUtcLocalDate().toString()) }
                    onClose()
                },
            ) { Text(stringResource(R.string.add_txn_date_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.add_txn_cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

/** Result: the day [iso] names, or `null` when OCR read something that is not a date. */
private fun parseOrNull(iso: String): LocalDate? =
    try {
        LocalDate.parse(iso)
    } catch (_: DateTimeParseException) {
        null
    }
