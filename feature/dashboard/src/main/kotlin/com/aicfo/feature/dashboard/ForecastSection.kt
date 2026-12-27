package com.aicfo.feature.dashboard

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoHeadlineAmountText
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.asAmount
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.DateFormatter
import com.aicfo.domain.engines.forecast.CashFlowForecast
import com.aicfo.domain.engines.forecast.ItemSource
import com.aicfo.domain.engines.forecast.ScheduledItem

/**
 * The next ninety days (issue 9.2; SRS §9 AI-FCT-001..003; P-02, P-03).
 *
 * Why:  the one figure on the dashboard about the future. It answers the question a forecast exists
 *       for — *when does it get tight, and how tight?* — before the detail: the lowest expected
 *       balance and its date with the likely range beside it, then whether any day falls under the
 *       buffer (AI-FCT-002). **AI-FCT-003 requires every component to be inspectable**, so the three
 *       parts are named with their totals and the next scheduled items are listed by name, each with
 *       where it came from. How much history the everyday estimate rests on is said plainly, and the
 *       rules that fired are named (P-02). Every amount is masked by the privacy blur.
 * What: label; lowest point with its P10–P90; crunch line; the three components; up to three next
 *       scheduled items; the history note; the rules.
 * Result: nothing before the first forecast — a row of zeroes would be a forecast the app made up
 *       (P-03).
 * Changelog: 2026-09-19 — Created for issue 9.2.
 *            2026-09-19 — Issue 9.3: the seasonal term beside the components, and a line per
 *            month it moves ([SeasonalLines]).
 *            2026-12-03 — UI audit: renders as one tightly spaced group; everything after the crunch
 *            line folds behind "How is this worked out?".
 *            2026-12-03 — UI audit: the 90 days drawn as a band chart against the buffer.
 *
 * Input:  [forecast] — or `null`. Output: the composition.
 * Changelog: 2026-12-21 — Reports redesign: drawn as a report card.
 *            2026-12-27 — The figure is in the amount typeface and always fits the card.
 */
@Composable
internal fun ForecastSection(forecast: CashFlowForecast?) {
    val lowest = forecast?.lowest ?: return

    ReportCard(title = stringResource(R.string.dashboard_forecast_label)) {
        // Neutral ink: a positive balance can still be below the buffer, so sign green would
        // read as good news. The crunch line below says which it is.
        CfoHeadlineAmountText(
            amount = lowest.p50,
            style = MaterialTheme.typography.headlineMedium.asAmount(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text =
                stringResource(
                    R.string.dashboard_forecast_lowest,
                    DateFormatter.day(lowest.date.toString()),
                    maskedAmount(lowest.p10),
                    maskedAmount(lowest.p90),
                ),
            style = MaterialTheme.typography.bodyMedium,
        )
        ForecastChart(forecast)
        CrunchLine(forecast)
        // The lowest point and the crunch stay in view; the components, the seasonal terms, the next
        // items and the provenance fold behind a tap (UI audit 2026-12-03: "text heavy").
        CfoWorking {
            ComponentsLine(forecast)
            SeasonalLines(forecast)
            forecast.scheduled.take(NEXT_ITEMS).forEach { item -> ScheduledLine(item) }
            ProvenanceNotes(forecast)
        }
    }
}

/**
 * How much history the estimate rests on, and the rules that fired (P-02).
 * Why:    a forecast from a fortnight of history reads the same as one from three months unless the
 *         card says which it is; kept apart so [ForecastSection] stays one screen long.
 * Result: the composition. Input: [forecast]. Output: none.
 * Changelog: 2026-09-19 — Created for issue 9.2.
 */
@Composable
private fun ProvenanceNotes(forecast: CashFlowForecast) {
    Note(
        if (forecast.historyDays == 0) {
            stringResource(R.string.dashboard_forecast_no_history)
        } else {
            pluralStringResource(R.plurals.dashboard_forecast_history, forecast.historyDays, forecast.historyDays)
        },
    )
    Note(
        stringResource(
            R.string.dashboard_forecast_rules,
            forecast.provenance.evidence.joinToString(", ") { "${it.ruleId} v${it.ruleVersion}" },
        ),
    )
}

/**
 * Whether any day falls under the buffer (AI-FCT-002, RULE-FCT-CRUNCH).
 * Why:    the count and the first date, in the negative colour when there is one — the day to act
 *         before — and a plain reassurance when there is none, so silence is never ambiguous.
 * Result: the composition. Input: [forecast]. Output: none.
 * Changelog: 2026-09-19 — Created for issue 9.2.
 */
@Composable
private fun CrunchLine(forecast: CashFlowForecast) {
    val first = forecast.crunchDays.firstOrNull()
    if (first == null) {
        Text(
            text = stringResource(R.string.dashboard_forecast_no_crunch, maskedAmount(forecast.buffer)),
            style = MaterialTheme.typography.bodySmall,
            color = CfoTheme.extendedColors.positive,
        )
    } else {
        Text(
            text =
                pluralStringResource(
                    R.plurals.dashboard_forecast_crunch,
                    forecast.crunchDays.size,
                    forecast.crunchDays.size,
                    maskedAmount(forecast.buffer),
                    DateFormatter.day(first.toString()),
                ),
            style = MaterialTheme.typography.bodySmall,
            color = CfoTheme.extendedColors.negative,
        )
    }
}

/**
 * One scheduled item: its date, its name (or a generic word for its source), its amount.
 * Result: the composition. Input: [item]. Output: none.
 * Changelog: 2026-09-19 — Created for issue 9.2.
 */
@Composable
private fun ScheduledLine(item: ScheduledItem) {
    val label = item.label ?: stringResource(item.source.fallbackLabel())
    Text(
        text =
            stringResource(
                R.string.dashboard_forecast_item,
                DateFormatter.day(item.date.toString()),
                label,
                maskedAmount(item.amount),
                stringResource(item.source.sourceLabel()),
            ),
        style = MaterialTheme.typography.bodySmall,
    )
}

/** A small, muted line. Input: [text]. Output: none. */
@Composable
private fun Note(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Where an item came from, in words (AI-FCT-003, P-02).
 * Why:    a `when`, so a new source fails to compile until it has words.
 * Result: a string resource. Input: the receiver. Output: a resource id.
 */
private fun ItemSource.sourceLabel(): Int =
    when (this) {
        ItemSource.RECURRING_RULE -> R.string.dashboard_forecast_source_rule
        ItemSource.FIXED_STREAM -> R.string.dashboard_forecast_source_fixed
        ItemSource.FUTURE_DATED -> R.string.dashboard_forecast_source_future
        // Issue 10.4: a predicted cost, not one the user scheduled — the wording says so.
        ItemSource.VEHICLE_PREDICTION -> R.string.dashboard_forecast_source_vehicle
        ItemSource.OWNED_PREDICTION -> R.string.dashboard_forecast_source_owned
    }

/** The name shown for an item that has none of its own. Result: a string resource. */
private fun ItemSource.fallbackLabel(): Int =
    when (this) {
        ItemSource.RECURRING_RULE -> R.string.dashboard_forecast_unnamed_rule
        ItemSource.FIXED_STREAM -> R.string.dashboard_forecast_unnamed_fixed
        ItemSource.FUTURE_DATED -> R.string.dashboard_forecast_unnamed_future
        ItemSource.VEHICLE_PREDICTION -> R.string.dashboard_forecast_unnamed_vehicle
        ItemSource.OWNED_PREDICTION -> R.string.dashboard_forecast_unnamed_owned
    }

/** How many of the next scheduled items the card lists. */
private const val NEXT_ITEMS = 3
