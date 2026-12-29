package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlin.math.roundToInt

/**
 * A slider that moves in whole steps, with what it is and where it stands written above it.
 *
 * Why:  "what if I kept nine months?" is a question a thumb answers faster than a keyboard. It moves
 *       in whole steps and hands back a **step number**, never an amount: the caller asks an engine
 *       what that step means, so no figure is computed here (P-03).
 * Result: `CfoStepSlider("Months of cover", "9 months", 9, 3..12, onStep)`.
 * Changelog: 2026-12-28 — Created for the chat's cards (ADR-0094).
 *            2026-12-29 — [onSettled], for a caller that saves; and a step is compared with the last one
 *            sent, not the last one drawn, so moving 5, 6, 5 within one frame no longer ends on 6.
 *
 * Input:  [label]; [valueText] — the current value in words, also read by TalkBack; [step] — the
 *         current step; [range] — the first and last step; [onStep] — called when the step changes;
 *         [modifier]; [onSettled] — called once when the finger lifts, or a screen reader sets a value.
 * Output: the slider. The value drops under the label when the two do not fit on one line.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongParameterList") // a label, a value, its range and the change: nothing to bundle
fun CfoStepSlider(
    label: String,
    valueText: String,
    step: Int,
    range: IntRange,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onSettled: () -> Unit = {},
) {
    var sent by remember(step) { mutableIntStateOf(step) }
    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(text = valueText, style = MaterialTheme.typography.titleSmall)
        }
        Slider(
            value = step.coerceIn(range).toFloat(),
            onValueChange = { position ->
                val next = position.roundToInt()
                if (next != sent) {
                    sent = next
                    onStep(next)
                }
            },
            onValueChangeFinished = onSettled,
            valueRange = range.first.toFloat()..range.last.toFloat(),
            // Material counts the stops between the two ends.
            steps = (range.last - range.first - 1).coerceAtLeast(0),
            modifier =
                Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    stateDescription = valueText
                },
        )
    }
}
