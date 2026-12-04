package com.aicfo.core.designsystem.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * One value as a filled share of a track (UI audit 2026-12-03).
 *
 * Why:  the Reports page was all sentences. Two amounts side by side ("received" and "spent") or a
 *       score out of its maximum read faster as bars of different length than as two numbers to
 *       compare in your head. The bar draws a ratio the caller already has; it computes no money.
 * What: a rounded track with the first [fraction] of it filled in [color].
 * Result: a bar; a fraction outside 0..1 is clamped, so a bad ratio cannot overflow the track.
 * Changelog: 2026-12-03 — Created for the Reports charts.
 * Input:  [fraction] — the filled share, 0f..1f; [color] — the fill; [contentDescription] — what
 *         TalkBack reads; [modifier]; [height]. Output: the rendered bar.
 */
@Composable
fun CfoMeterBar(
    fraction: Float,
    color: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = CfoDimens.chartBarHeight,
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val filled = fraction.coerceIn(0f, 1f)
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .semantics { this.contentDescription = contentDescription },
    ) {
        drawRect(color = track, size = size)
        drawRect(color = color, size = Size(size.width * filled, size.height))
    }
}

/**
 * A colour swatch with its name, for a chart's legend.
 * Why:    a chart's colours mean nothing alone (P-02); every Reports chart names its parts the same
 *         way, so the pair is one component rather than a swatch and a text in each screen.
 * Result: a swatch followed by its label, vertically centred.
 * Changelog: 2026-12-03 — Created for the Reports charts.
 * Input:  [color] — the swatch; [label] — the part's name. Output: the rendered item.
 */
@Composable
fun CfoLegendItem(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
    ) {
        CfoLegendSwatch(color = color)
        Text(text = label, style = MaterialTheme.typography.bodySmall)
    }
}
