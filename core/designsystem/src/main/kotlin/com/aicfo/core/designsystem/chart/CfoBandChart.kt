package com.aicfo.core.designsystem.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A daily series with its likely range and a threshold line (UI audit 2026-12-03; §8 forecast).
 *
 * Why:  "Lowest point ₹63,200 on 3 Mar (likely between ₹52,700 and ₹74,150)" is three numbers and a
 *       date in a sentence. The same forecast drawn as a line inside its range, with the buffer as a
 *       dashed line, shows at a glance whether and where the balance dips. Every value comes from
 *       the forecast engine (P-03); the chart only scales them to pixels.
 * What: the series' middle as a line, the band between its low and high filled behind it, and a
 *       dashed horizontal line at [threshold] when one is given.
 * Result: the chart, scaled so the band and the threshold always fit. With fewer than two points it
 *       draws nothing rather than a misleading dot.
 * Changelog: 2026-12-03 — Created for the Reports forecast; the three lists became [CfoBandSeries].
 * Input:  [series] — one low, middle and high value per day; [threshold] — the line to compare
 *         against, or `null` to leave it out; [colors]; [contentDescription] — what TalkBack reads;
 *         [modifier]. Output: the rendered chart, [BAND_CHART_HEIGHT] tall.
 */
@Composable
fun CfoBandChart(
    series: CfoBandSeries,
    threshold: Long?,
    colors: CfoBandColors,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val strokeDp = CfoDimens.chartStroke
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(BAND_CHART_HEIGHT)
                .semantics { this.contentDescription = contentDescription },
    ) {
        val count = series.count
        if (count < MIN_POINTS) return@Canvas
        val scale = BandScale.of(series.low.take(count), series.high.take(count), threshold, size.height)
        val grid = BandGrid(count = count, stepX = size.width / (count - 1).toFloat(), scale = scale)
        drawBand(series, grid, colors.band)
        drawSeries(series.middle, grid, colors.line, strokeDp.toPx())
        if (threshold != null) drawThreshold(scale.y(threshold), colors.threshold, strokeDp.toPx())
    }
}

/**
 * Maps a value onto the canvas's vertical axis.
 * Why:    the draw helpers share one mapping; a small class keeps it in one place.
 * Changelog: 2026-12-03 — Created.
 * Input:  [min], [max] — the value range; [height] — the canvas height in pixels.
 */
private class BandScale(
    private val min: Long,
    private val max: Long,
    private val height: Float,
) {
    /** Result: the y pixel for [value], top = [max]. A flat range is drawn at mid-height. */
    fun y(value: Long): Float {
        val range = (max - min).toFloat()
        val fraction = if (range == 0f) HALF else (value - min).toFloat() / range
        return height * (1f - fraction)
    }

    companion object {
        /** Result: a scale that fits every low, every high and the threshold if there is one. */
        fun of(
            low: List<Long>,
            high: List<Long>,
            threshold: Long?,
            height: Float,
        ): BandScale {
            val bottom = low.min()
            val top = high.max()
            return BandScale(minOf(bottom, threshold ?: bottom), maxOf(top, threshold ?: top), height)
        }
    }
}

/**
 * Where the days fall on the canvas: how many, how far apart, and the vertical scale.
 * Why:    every draw helper needs all three; bundling them keeps each helper's signature short.
 * Changelog: 2026-12-03 — Created.
 * Input:  [count] — days drawn; [stepX] — pixels between days; [scale] — the vertical mapping.
 */
private class BandGrid(
    val count: Int,
    val stepX: Float,
    val scale: BandScale,
) {
    /** Result: the canvas point for day [index] at [value]. */
    fun point(
        index: Int,
        value: Long,
    ): Offset = Offset(index * stepX, scale.y(value))
}

/** Fills the area between the series' low and high: along the top, then back along the bottom. */
private fun DrawScope.drawBand(
    series: CfoBandSeries,
    grid: BandGrid,
    color: Color,
) {
    val path = Path()
    for (i in 0 until grid.count) {
        val p = grid.point(i, series.high[i])
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    for (i in grid.count - 1 downTo 0) {
        val p = grid.point(i, series.low[i])
        path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path = path, color = color)
}

/** Draws [values] as a rounded line. */
private fun DrawScope.drawSeries(
    values: List<Long>,
    grid: BandGrid,
    color: Color,
    strokePx: Float,
) {
    val path = Path()
    for (i in 0 until grid.count) {
        val p = grid.point(i, values[i])
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    drawPath(path = path, color = color, style = Stroke(width = strokePx, cap = StrokeCap.Round))
}

/** Draws the dashed horizontal threshold at pixel row [y]. */
private fun DrawScope.drawThreshold(
    y: Float,
    color: Color,
    strokePx: Float,
) {
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = strokePx,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH, DASH)),
    )
}

/** Tall enough to read the dip, short enough to sit in a section. */
private val BAND_CHART_HEIGHT = 120.dp

private const val MIN_POINTS = 2
private const val HALF = 0.5f
private const val DASH = 12f
