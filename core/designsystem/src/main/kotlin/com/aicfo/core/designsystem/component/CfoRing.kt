package com.aicfo.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A ring gauge with words in the middle — "2.5 months", "Saved" (Rekhon design).
 *
 * Why:  the design's ink heroes show how full a fund or a goal is as a ring. Like
 *       [CfoProgressBar], the fill is a drawing proportion handed in, never computed here, and the
 *       words in the centre are the caller's — an engine figure, not a percentage this component
 *       invents (P-03). It reports itself to TalkBack as progress with a description.
 * What: a faint full track and a round-capped arc, clockwise from twelve o'clock.
 * Result: `CfoRing(0.6f, "Cover: 2.5 months", track, fill) { Text("2.5 months") }`.
 * Changelog: 2026-11-25 — Created.
 *
 * Input:  [fraction] — 0..1, clamped; [contentDescription]; [track], [fill] — colours from the
 *         hero; [modifier]; [diameter]; [content] — the centre.
 * Output: the gauge.
 */
@Suppress(
    "LongParameterList",
) // A Compose component: the parameters after the required ones are optional, defaulted slots.
@Composable
fun CfoRing(
    fraction: Float,
    contentDescription: String,
    track: Color,
    fill: Color,
    modifier: Modifier = Modifier,
    diameter: Dp = 132.dp,
    content: @Composable () -> Unit,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier =
            modifier.size(diameter).semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val stroke = Stroke(width = size.minDimension * STROKE_RATIO, cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke.width, size.height - stroke.width)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, START_ANGLE, FULL_SWEEP, false, topLeft, arcSize, style = stroke)
            drawArc(fill, START_ANGLE, FULL_SWEEP * clamped, false, topLeft, arcSize, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

/** Twelve o'clock. */
private const val START_ANGLE = -90f

/** A full turn. */
private const val FULL_SWEEP = 360f

/** The ring's thickness relative to its size — the design's 8px on a 128px ring. */
private const val STROKE_RATIO = 0.07f
