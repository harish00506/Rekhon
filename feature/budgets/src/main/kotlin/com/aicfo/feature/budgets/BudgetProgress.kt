package com.aicfo.feature.budgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.domain.engines.budget.BudgetAlertBand
import com.aicfo.domain.engines.budget.BudgetStatus

/**
 * A budget's progress track (Rekhon redesign; ADR-0083).
 * Why:    the design draws every budget as a filling bar. Its length comes from the engine's own
 *         spent and budgeted figures, and its words stay the engine's; TalkBack reads the two
 *         amounts, masked when the privacy blur is on.
 * Result: the bar. Input: [budget]; [band] — the crossed alert band, `null` for none.
 * Output: the composition.
 * Changelog: 2026-11-25 — Created, split out of `BudgetCard` for the 40-line limit.
 */
@Composable
internal fun BudgetProgress(
    budget: CategoryBudget,
    band: BudgetAlertBand?,
) {
    val status = budget.status
    CfoProgressBar(
        fraction = status.fillFraction(),
        contentDescription =
            stringResource(
                R.string.budgets_progress_description,
                maskedAmount(status.spent),
                maskedAmount(status.budgeted + status.carriedOver),
            ),
        tone = band.tone(),
    )
}

/**
 * How full a budget's progress track is drawn.
 * Why:    a drawing proportion, not a figure the user reads — the percentages and amounts on the
 *         card all come from the engine (P-03). Computed on `Long` paise; only the final ratio is a
 *         float, because that is what a layout weight is.
 * Result: spent ÷ (budgeted + carried over), clamped to 0..1; a budget of nothing is drawn full
 *         once anything is spent and empty otherwise.
 * Input:  the receiver. Output: [Float].
 * Changelog: 2026-11-25 — Created.
 */
internal fun BudgetStatus.fillFraction(): Float {
    val availableMinor = budgeted.minor + carriedOver.minor
    if (availableMinor <= 0L) return if (spent.minor > 0L) 1f else 0f
    return (spent.minor.toDouble() / availableMinor).toFloat().coerceIn(0f, 1f)
}

/**
 * The colour meaning of a crossed band.
 * Result: over → negative, warned → warning, none → the accent. Input: the receiver. Output: [CfoTone].
 * Changelog: 2026-11-25 — Created.
 */
internal fun BudgetAlertBand?.tone(): CfoTone =
    when (this) {
        BudgetAlertBand.EXCEEDED -> CfoTone.NEGATIVE
        BudgetAlertBand.WARN -> CfoTone.WARNING
        null -> CfoTone.ACCENT
    }
