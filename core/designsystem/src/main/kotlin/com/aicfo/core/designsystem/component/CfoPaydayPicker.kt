package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.R
import com.aicfo.core.model.Payday

/**
 * When the salary arrives: the last working day of the month, or a date.
 *
 * Why:  settings and the chat ask the same question, and two pickers would drift apart.
 * Result: the two choices, the day slider once "a date" is chosen, and the honest note that bank
 *         holidays are not known.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *            2026-12-29 — A dragged day is handed over once, when the finger lifts.
 *
 * Input:  [payday] — the current choice, `null` when not said yet; [onChoose] — called with each new
 *         choice, never with the days passed on the way; [modifier]. Output: the picker. It saves nothing.
 */
@Composable
fun CfoPaydayPicker(
    payday: Payday?,
    onChoose: (Payday) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dated = payday as? Payday.DayOfMonth
    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.selectableGroup()) {
            CfoRadioRow(
                label = stringResource(R.string.cfo_payday_last_working_day),
                selected = payday == Payday.LastWorkingDay,
                onSelect = { onChoose(Payday.LastWorkingDay) },
            )
            CfoRadioRow(
                label = stringResource(R.string.cfo_payday_same_date),
                selected = dated != null,
                onSelect = { if (dated == null) onChoose(Payday.DayOfMonth(1)) },
            )
        }
        if (dated != null) CfoDayOfMonthSlider(day = dated.day, onChoose = { onChoose(Payday.DayOfMonth(it)) })
        if (payday == Payday.LastWorkingDay) {
            Text(
                text = stringResource(R.string.cfo_payday_holidays),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The day of the month, on a slider.
 *
 * Why:    a caller may write each choice to the database, so the thumb moves on a local day and only the
 *         day it is left on is handed over. That day is always handed over, even when it equals [day]:
 *         an earlier choice may still be on its way to disk, and going back must win over it.
 * Result: the thumb follows the finger, then keeps its place until [day] catches up.
 * Input:  [day] — the current choice; [onChoose] — called once per move. Output: the slider.
 * Changelog: 2026-12-29 — Split out of [CfoPaydayPicker] for the ADR-0094 fixes.
 */
@Composable
fun CfoDayOfMonthSlider(
    day: Int,
    onChoose: (Int) -> Unit,
) {
    var moved by remember { mutableStateOf<Int?>(null) }
    var isMoving by remember { mutableStateOf(false) }
    // A new stored day replaces the local one, but never under a finger that is still moving.
    LaunchedEffect(day) { if (!isMoving) moved = null }
    val shown = moved ?: day
    CfoStepSlider(
        label = stringResource(R.string.cfo_payday_day),
        valueText = shown.toString(),
        step = shown,
        range = 1..Payday.LONGEST_MONTH,
        onStep = {
            isMoving = true
            moved = it
        },
        onSettled = {
            isMoving = false
            moved?.let(onChoose)
        },
    )
}
