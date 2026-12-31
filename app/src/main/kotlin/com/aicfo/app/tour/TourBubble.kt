package com.aicfo.app.tour

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * What one step says, and its buttons.
 *
 * Why:  the bubble is the only thing a keyboard or a screen reader may reach while the tour is open:
 *       focus starts on its main button and cannot leave, Escape closes it, and each new step is
 *       announced.
 * What: "2 of 4", a title, a sentence, then Skip, Back and Next (Done on the last step).
 * Result: the words scroll if a large font needs it, so the buttons always stay on screen.
 * Changelog: 2026-12-31 — Created for the Home tour.
 *
 * Input:  [steps]; [index] — the one showing; [onGoTo] — Back or Next; [onFinish] — Skip, Done or
 *         Escape. Output: the composition.
 */
@Composable
internal fun TourBubble(
    steps: List<TourStep>,
    index: Int,
    onGoTo: (TourStep) -> Unit,
    onFinish: () -> Unit,
) {
    val step = steps[index]
    val title = stringResource(step.titleRes)
    Surface(
        shape = RoundedCornerShape(CfoDimens.radiusLg),
        color = MaterialTheme.colorScheme.surface,
        modifier =
            Modifier
                .testTag(TAG_TOUR_BUBBLE)
                .semantics { paneTitle = title }
                .onPreviewKeyEvent { event ->
                    val isEscape = event.key == Key.Escape && event.type == KeyEventType.KeyUp
                    if (isEscape) onFinish()
                    isEscape
                }
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
    ) {
        Column(
            modifier = Modifier.padding(CfoDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            TourWords(step, title, index + 1, steps.size, Modifier.weight(1f, fill = false))
            TourButtons(
                step = step,
                onBack = steps.getOrNull(index - 1)?.let { { onGoTo(it) } },
                onNext = steps.getOrNull(index + 1)?.let { { onGoTo(it) } },
                onFinish = onFinish,
            )
        }
    }
}

/**
 * The progress line, the title and the sentence.
 * Result: the text, read out when the step changes. Input: [step]; [title]; [number]; [count];
 * [modifier]. Output: none. Changelog: 2026-12-31 — Created.
 */
@Composable
private fun TourWords(
    step: TourStep,
    title: String,
    number: Int,
    count: Int,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
    ) {
        Text(
            text = stringResource(R.string.tour_progress, number, count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(step.textRes),
            style = MaterialTheme.typography.bodyMedium,
            // The title is announced as the pane's name; this adds the sentence.
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/**
 * Skip, Back and Next, or Back and Done on the last step.
 * Why:    a `FlowRow`, so three labels at a large font wrap instead of being cut off.
 * Result: the row; keyboard focus moves to the main button on every step. Input: [step]; [onBack];
 * [onNext]; [onFinish]. Output: none. Changelog: 2026-12-31 — Created.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TourButtons(
    step: TourStep,
    onBack: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onFinish: () -> Unit,
) {
    val mainButton = remember { FocusRequester() }
    LaunchedEffect(step) { mainButton.requestFocus() }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs, Alignment.End),
    ) {
        if (onNext != null) TextButton(onClick = onFinish) { Text(stringResource(R.string.tour_skip)) }
        if (onBack != null) TextButton(onClick = onBack) { Text(stringResource(R.string.tour_back)) }
        CfoButton(
            text = stringResource(if (onNext != null) R.string.tour_next else R.string.tour_done),
            onClick = onNext ?: onFinish,
            modifier = Modifier.focusRequester(mainButton),
        )
    }
}

internal const val TAG_TOUR_BUBBLE = "cfo_tour_bubble"
