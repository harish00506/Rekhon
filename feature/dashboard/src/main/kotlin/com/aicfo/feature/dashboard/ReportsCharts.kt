package com.aicfo.feature.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.chart.CfoBandChart
import com.aicfo.core.designsystem.chart.CfoBandColors
import com.aicfo.core.designsystem.chart.CfoBandSeries
import com.aicfo.core.designsystem.chart.CfoLegendItem
import com.aicfo.core.designsystem.chart.CfoLegendRow
import com.aicfo.core.designsystem.chart.CfoMeterBar
import com.aicfo.core.designsystem.chart.CfoProportionBar
import com.aicfo.core.designsystem.chart.CfoProportionSegment
import com.aicfo.core.designsystem.component.CfoRing
import com.aicfo.core.designsystem.component.LocalPrivacyBlur
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.forecast.CashFlowForecast
import com.aicfo.domain.engines.healthscore.HealthScore
import com.aicfo.domain.engines.stream.StreamProfile

/*
 * The Reports page's graphics (UI audit 2026-12-03).
 *
 * Why:  the user asked for graphics on Reports: every section was a sentence of figures. Each chart
 *       here draws figures an engine already produced (P-03) — the only arithmetic is the drawing
 *       ratio between two of them, which is pixels, not money (MNY-001). The sentences stay beside
 *       the charts: a chart is a quicker read, the text is the exact one, and TalkBack needs words.
 * What: one composable per Reports section, plus the palette they share.
 * Changelog: 2026-12-03 — Created for the UI audit.
 *            2026-12-04 — The money charts draw nothing under Hide amounts; the health ring
 *            (a score, not an amount) still draws.
 */

/**
 * Received against spent, as two bars on one scale.
 * Why:    "is more going out than coming in?" is the question this section answers; two bars of
 *         unequal length answer it before the numbers are read.
 * Result: two labelled bars, the larger full width; nothing when both are zero.
 * Changelog: 2026-12-03 — Created.
 *            2026-12-25 — Spent is slate, not red: spending is not a fault.
 * Input:  [income], [expense] — this month's totals from the cash-flow summary. Output: none.
 */
@Composable
internal fun CashFlowBars(
    income: Money,
    expense: Money,
) {
    // Hide amounts hides the shapes too: a bar's length is a ratio of two amounts, and "spent most
    // of what came in" is what the blur is there to keep off a shared screen (P-01; Laws of UX
    // review 2026-12-03, open item 7). The masked sentences stay.
    if (LocalPrivacyBlur.current) return
    val largest = maxOf(income.minor, expense.minor)
    if (largest <= 0L) return
    val received = stringResource(R.string.reports_legend_received)
    val spent = stringResource(R.string.reports_legend_spent)
    LabelledBar(received, income.minor.toFloat() / largest, CfoTheme.extendedColors.positive)
    LabelledBar(spent, expense.minor.toFloat() / largest, MaterialTheme.colorScheme.secondary)
}

/**
 * A short label above a meter bar.
 * Why:    above, not beside: labels of different widths beside the bars would start each bar at a
 *         different x, and bars that do not share a left edge cannot be compared by length.
 * Result: the label, then a full-width bar. Input: [label]; [fraction]; [color]; [barModifier] —
 *         extra meaning for the bar. Output: none.
 * Changelog: 2026-12-03 — Created.
 *            2026-12-27 — TalkBack read the name twice; now the bar alone says it.
 */
@Composable
private fun LabelledBar(
    label: String,
    fraction: Float,
    color: Color,
    barModifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.clearAndSetSemantics {},
        )
        CfoMeterBar(fraction = fraction, color = color, contentDescription = label, modifier = barModifier)
    }
}

/**
 * Needs, wants and a third share as one bar; the ledger rows under it are its key.
 * Why:    the plan (needs/wants/savings) and the month as it happened (needs/wants/kept) have the
 *         same shape, so one chart serves both and they read alike.
 * Result: a proportion bar.
 * Changelog: 2026-12-03 — Created.
 *            2026-12-21 — Legend replaced by ledger rows.
 * Input:  [needs], [wants], [third] — the three shares in minor units; [description] — what
 *         TalkBack reads. Output: none.
 */
@Composable
internal fun NeedsWantsBar(
    needs: Long,
    wants: Long,
    third: Long,
    @StringRes description: Int,
) {
    if (LocalPrivacyBlur.current) return // hides the shape with the amounts; see CashFlowBars
    CfoProportionBar(
        segments =
            listOf(
                CfoProportionSegment(needs, needsColor()),
                CfoProportionSegment(wants, wantsColor()),
                CfoProportionSegment(third, keptColor()),
            ),
        contentDescription = stringResource(description),
    )
}

/**
 * Fixed, semi-fixed and flexible as one bar, in [streamColors]; the rows under it are its key.
 * Why:    the three loads are degrees of one thing, so one hue at three strengths, not three hues.
 * Result: a proportion bar.
 * Changelog: 2026-12-03 — Created.
 *            2026-12-21 — Legend replaced by ledger rows.
 * Input:  [profile] — the stream engine's typical month. Output: none.
 */
@Composable
internal fun StreamsBar(profile: StreamProfile) {
    if (LocalPrivacyBlur.current) return // hides the shape with the amounts; see CashFlowBars
    val (fixed, semi, flexible) = streamColors()
    CfoProportionBar(
        segments =
            listOf(
                CfoProportionSegment(profile.fixedLoad.minor, fixed),
                CfoProportionSegment(profile.semiFixedExpected.minor, semi),
                CfoProportionSegment(profile.variableBudgetable.minor, flexible),
            ),
        contentDescription = stringResource(R.string.reports_streams_chart_description),
    )
}

/**
 * The 90-day forecast as a line inside its likely range, against the buffer.
 * Result: the band chart and its key; nothing with fewer than two days.
 * Changelog: 2026-12-03 — Created.
 * Input:  [forecast] — the forecast engine's result. Output: none.
 */
@Composable
internal fun ForecastChart(forecast: CashFlowForecast) {
    if (forecast.days.size < MIN_DAYS || LocalPrivacyBlur.current) return
    val line = MaterialTheme.colorScheme.primary
    val band = line.copy(alpha = BAND_ALPHA)
    val buffer = CfoTheme.extendedColors.negative
    val low = forecast.days.map { it.p10.minor }
    val high = forecast.days.map { it.p90.minor }
    // The buffer line only when the forecast comes near it. Far below the band it squashed the
    // whole forecast into the top of the chart to reach a line nothing touches; the sentence under
    // the chart already says the balance stays above it.
    val bufferInView = bufferNearBand(forecast.buffer.minor, low.min(), high.max())
    CfoBandChart(
        series = CfoBandSeries(low = low, middle = forecast.days.map { it.p50.minor }, high = high),
        threshold = if (bufferInView) forecast.buffer.minor else null,
        colors = CfoBandColors(line = line, band = band, threshold = buffer),
        contentDescription = stringResource(R.string.reports_forecast_chart_description),
    )
    CfoLegendRow {
        CfoLegendItem(line, stringResource(R.string.reports_legend_expected))
        CfoLegendItem(band, stringResource(R.string.reports_legend_range))
        if (bufferInView) CfoLegendItem(buffer, stringResource(R.string.reports_legend_buffer))
    }
}

/**
 * The health score as a ring, and each pillar as a bar.
 * Why:    "1000 of 1000 (Excellent)" and five lines of pillar arithmetic become one ring to read
 *         and five bars to compare; the pillar text stays in the working.
 * Result: the ring with the score in it, then one labelled bar per pillar with data.
 * Changelog: 2026-12-03 — Created.
 *            2026-12-27 — The pillar bars use the engine's scale: all of them were drawn full.
 *            2026-12-27 — Each pillar bar tells TalkBack how full it is; it only said its name.
 * Input:  [health] — the health engine's result; [score] — its score, known not null; [band] — the
 *         band's word; [description] — the full score sentence, for TalkBack. Output: none.
 */
@Composable
internal fun HealthGraphic(
    health: HealthScore,
    score: Int,
    band: String,
    description: String,
) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        CfoRing(
            fraction = score.toFloat() / HEALTH_SCALE,
            contentDescription = description,
            track = MaterialTheme.colorScheme.surfaceVariant,
            fill = MaterialTheme.colorScheme.primary,
            diameter = RING_DIAMETER,
        ) {
            // The band word under the number, so the score is said once, here, not again in a
            // sentence below the ring (UI audit 2026-12-03).
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = score.toString(), style = MaterialTheme.typography.titleLarge)
                Text(text = band, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    health.pillars.forEach { pillar ->
        val points = pillar.points ?: return@forEach
        val fraction = points.toFloat() / PILLAR_SCALE
        LabelledBar(
            label = stringResource(pillar.pillar.label()),
            fraction = fraction,
            color = MaterialTheme.colorScheme.primary,
            barModifier = Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
        )
    }
}

/**
 * Whether the buffer is close enough to the forecast band to be worth drawing.
 * Why:    a pure function, so the rule is testable without a canvas.
 * Result: `true` when the buffer is at or above the band's floor less half the band's height.
 * Changelog: 2026-12-03 — Created.
 * Input:  [buffer], [bandLow], [bandHigh] — in minor units. Output: [Boolean].
 */
internal fun bufferNearBand(
    buffer: Long,
    bandLow: Long,
    bandHigh: Long,
): Boolean = buffer >= bandLow - (bandHigh - bandLow) / 2

private const val MIN_DAYS = 2
private const val BAND_ALPHA = 0.2f

/** §14's scale: the score is out of 1,000. */
private const val HEALTH_SCALE = 1_000f

/**
 * A pillar's points are hundredths of 100 (`PillarScore.points`), so 10,000 is full marks. This read
 * 1,000 until 2026-12-27, which drew every pillar above 10 out of 100 as a full bar.
 */
private const val PILLAR_SCALE = 10_000f

private val RING_DIAMETER = 112.dp
