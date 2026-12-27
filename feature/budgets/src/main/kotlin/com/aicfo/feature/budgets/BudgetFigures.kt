package com.aicfo.feature.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.domain.engines.budget.BudgetAlertBand
import com.aicfo.domain.engines.budget.BudgetStatus

/**
 * What is left, or how far over, with the crossed band beside it.
 * Why:    the two say one thing ("₹600 over", "Over budget"), so they share a line. A `FlowRow`,
 *         so the band drops below at a large font instead of squeezing the sentence.
 * Result: one line on an ordinary phone. Input: [status]; [band]; [usedPct]. Output: none.
 * Changelog: 2026-12-24 — Split out; an overspent budget says how much it is over.
 *            2026-12-25 — The band moved onto this line, and carries the red.
 *            2026-12-27 — A gap above the band when it wraps below the sentence.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RemainingLine(
    status: BudgetStatus,
    band: BudgetAlertBand?,
    usedPct: Int,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = remainingText(status), style = MaterialTheme.typography.bodyMedium)
        BudgetBandChip(band = band, usedPct = usedPct)
    }
}

/**
 * Result: the sentence saying what is left, or how far over. Input: [status]. Output: [String].
 * Changelog: 2026-12-25 — Split out of [RemainingLine].
 */
@Composable
private fun remainingText(status: BudgetStatus): String =
    if (status.isOverspent) {
        // "-₹600 left" makes the reader undo a minus sign; say which side of the line it is.
        stringResource(
            R.string.budgets_over_by,
            maskedAmount(Money.ZERO - status.remaining),
            maskedAmount(status.budgeted),
        )
    } else {
        stringResource(R.string.budgets_remaining, maskedAmount(status.remaining), maskedAmount(status.budgeted))
    }

/**
 * The words under the category's name, saying what the amount beside it is.
 * Why:    a budget larger than the number the user typed must say why on its face (P-02), so
 *         what was carried in is named here when anything was.
 * Result: "Spent this month", with the carry-over when there is one. Input: [budget].
 * Output: [String]. Changelog: 2026-12-25 — Moved from `BudgetsScreen.kt`.
 */
@Composable
internal fun spentText(budget: CategoryBudget): String =
    if (budget.rolloverEnabled && budget.status.carriedOver > Money.ZERO) {
        stringResource(R.string.budgets_planned_with_rollover, maskedAmount(budget.status.carriedOver))
    } else {
        stringResource(R.string.budgets_spent_description)
    }

/**
 * FR-BUD-003's figures, as sentences.
 * Why:    split out of [BudgetCard] for the 40-line limit. Written as full lines rather than a
 *         two-column table because a table of six numbers at 200% font is unreadable on a phone, and
 *         because each of these needs a word to mean anything.
 * Result: pace and projection. Input: [budget]. Output: the composition.
 * Changelog: 2026-08-11 — Created for issue 4.4.
 *            2026-12-24 — An overspent budget says how much it is over.
 */
@Composable
internal fun BudgetFigures(budget: CategoryBudget) {
    val status = budget.status
    Text(
        text =
            stringResource(
                if (status.isAheadOfPace) R.string.budgets_pace_ahead else R.string.budgets_pace_within,
                maskedAmount(status.safePaceToDate),
            ),
        style = MaterialTheme.typography.bodySmall,
    )
    val projected = status.projectedEndOfMonth
    Text(
        text =
            when {
                // Withheld, not zero: below the engine's elapsed-days floor a run rate would say more
                // about one coffee than about the month (RULE-BUD-PACE).
                projected == null -> stringResource(R.string.budgets_projection_pending)
                status.isProjectedToOverspend ->
                    stringResource(R.string.budgets_projection_over, maskedAmount(projected))
                else -> stringResource(R.string.budgets_projection_within, maskedAmount(projected))
            },
        style = MaterialTheme.typography.bodySmall,
    )
}
