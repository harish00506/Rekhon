package com.aicfo.core.designsystem.chart

/**
 * The three daily series a [CfoBandChart] draws: the range's floor, the expected line, its ceiling.
 * Why:    the three lists always travel together and must be the same length; one value object
 *         keeps the chart's signature short (detekt LongParameterList) and names what each list is.
 * Changelog: 2026-12-03 — Created for the Reports forecast chart.
 * Input:  [low] — the range's floor per day; [middle] — the expected value per day; [high] — the
 *         range's ceiling per day. Minor units, or any Long scale. Output: the series.
 */
data class CfoBandSeries(
    val low: List<Long>,
    val middle: List<Long>,
    val high: List<Long>,
) {
    /** The number of days all three series cover: the shortest of them. */
    val count: Int get() = minOf(low.size, middle.size, high.size)
}
