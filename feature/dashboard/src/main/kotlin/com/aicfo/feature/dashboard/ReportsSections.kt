package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money

/*
 * The month's analysis: the plan, the outcome, and the cash flow (ADR-0085).
 *
 * Why:  moved off the dashboard by the laws-of-UX review (2026-11-29). The home screen keeps what
 *       a person checks daily; these three describe the month and belong on the Reports tab, beside
 *       the forecast and the health score. Moved unchanged apart from `private` → `internal`.
 * Changelog: 2026-11-29 — Moved from DashboardScreen.kt (ADR-0085).
 */

/**
 * The needs/wants/savings bar, or the empty state when there is no budget.
 * Why:    since issue 2.3 these are the user's real envelopes, so the absent case is now reachable:
 *         someone who skipped quick setup has no budget at all. Rendering a bar of three zeroes for
 *         them would be a chart of numbers nobody supplied (P-03), and it looks identical to a
 *         genuine budget of ₹0 — so the two are drawn differently.
 * Result: the labelled chart, or a line explaining how to get one. Input: [uiState].
 * Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-07-27 — Issue 2.3: real figures plus the empty state.
 *            2026-12-03 — UI audit: renders as one tightly spaced group.
 *            2026-12-03 — UI audit: the bar gains a legend; needs drawn in the accent, not red.
 */
@Composable
internal fun SpendSplitSection(uiState: DashboardUiState) {
    // A tight group, so a section's header sits with its own lines; the Reports column puts the
    // wide gap between sections. Spacing, not a card: these are facts, not items (UI audit 2026-12-03).
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        CfoSectionHeader(title = stringResource(R.string.dashboard_spend_split_label))
        val split = uiState.spendSplit
        if (split == null) {
            Text(
                text = stringResource(R.string.dashboard_spend_split_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
            return@Column
        }
        // With a legend now, and needs in the accent rather than red (UI audit 2026-12-03).
        NeedsWantsBar(
            needs = split.needsMinor,
            wants = split.wantsMinor,
            third = split.savingsMinor,
            thirdLabel = R.string.reports_legend_savings,
            description = R.string.dashboard_spend_split_description,
        )
    }
}

/**
 * What this month's money actually became (issue 4.3; SRS §8.3).
 *
 * Why:    the counterpart to [SpendSplitSection], and the two are deliberately adjacent. That one is
 *         the **plan** — the envelopes quick setup persisted. This is the **outcome**, classified
 *         from the ledger by §8.3.1. A dashboard showing only the plan is a dashboard that never
 *         disagrees with the user.
 *
 *         **The caveat is on screen, not only in ENGINE.md.** §8.3's true spend is
 *         `NEED + WANT + interest/fees`, and this build cannot split an EMI into principal and
 *         interest — so the figure is short by exactly that interest. An understated number the user
 *         is told about is a different thing from one they are not (P-02), and a footnote costs one
 *         line where a silently wrong total costs their trust.
 *
 *         Nothing at all before the first emission or for a month with no transactions, the same
 *         rule the split above follows: a row of zeroes is a figure the app made up (P-03).
 * Result: the composition, or nothing. Input: [uiState]. Output: none.
 * Changelog: 2026-08-10 — Created for issue 4.3.
 *            2026-12-03 — UI audit: renders as one tightly spaced group.
 *            2026-12-03 — UI audit: drawn as a bar with a legend.
 */
@Composable
internal fun ActualSpendSection(uiState: DashboardUiState) {
    val breakdown = uiState.natureBreakdown
    if (breakdown == null || breakdown.isEmpty) return

    // A tight group, so a section's header sits with its own lines; the Reports column puts the
    // wide gap between sections. Spacing, not a card: these are facts, not items (UI audit 2026-12-03).
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        CfoSectionHeader(title = stringResource(R.string.dashboard_actual_label))
        Text(
            text =
                stringResource(
                    R.string.dashboard_actual_values,
                    maskedAmount(breakdown.needs),
                    maskedAmount(breakdown.wants),
                    maskedAmount(breakdown.invested),
                ),
            style = MaterialTheme.typography.bodyMedium,
        )
        NeedsWantsBar(
            needs = breakdown.needs.minor,
            wants = breakdown.wants.minor,
            third = breakdown.invested.minor,
            thirdLabel = R.string.reports_legend_kept,
            description = R.string.reports_actual_chart_description,
        )
        if (breakdown.liabilities != Money.ZERO) {
            Text(
                text = stringResource(R.string.dashboard_actual_debt_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * This month's income and expense (issue 5.1; FR-DASH-*).
 * Why:    a raw ledger fact, not a judgment — no rule fired deciding it, so unlike
 *         [BudgetAlertsLine] there is nothing to cite (P-02 only asks for a citation where one
 *         exists). Nothing before the first read, the same rule [ActualSpendSection] follows.
 * Result: the line, or nothing. Input: [uiState]. Output: none.
 * Changelog: 2026-08-15 — Created for issue 5.1.
 *            2026-12-03 — UI audit: renders as one tightly spaced group.
 *            2026-12-03 — UI audit: received and spent drawn as bars.
 */
@Composable
internal fun CashFlowSection(uiState: DashboardUiState) {
    val flow = uiState.cashFlow ?: return
    // A tight group, so a section's header sits with its own lines; the Reports column puts the
    // wide gap between sections. Spacing, not a card: these are facts, not items (UI audit 2026-12-03).
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        CfoSectionHeader(title = stringResource(R.string.dashboard_cash_flow_label))
        Text(
            text =
                stringResource(
                    R.string.dashboard_cash_flow_values,
                    maskedAmount(flow.income),
                    maskedAmount(flow.expense),
                ),
            style = MaterialTheme.typography.bodyMedium,
        )
        CashFlowBars(income = flow.income, expense = flow.expense)
    }
}
