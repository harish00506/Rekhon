package com.aicfo.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoSectionHeader

/**
 * The places the dashboard can send the user.
 * Why:    extracted because adding FR-SET-001's settings button took [DashboardContent] past
 *         detekt's 40-line limit (§21.6) — the same pressure that produced [DashboardActions]
 *         itself. Grouping them also puts the navigation in one place rather than interleaved with
 *         the cards.
 *
 *         **Rekhon redesign (ADR-0083).** A card of icon rows instead of a stack of outlined
 *         buttons, as the design draws it. Accounts, budgets and settings left this list because
 *         they are tabs in the bottom bar now; "Can I afford this?" and the assistant moved into the
 *         safe-to-spend hero, beside the figure they are about. What stays is every destination
 *         that has no tab of its own.
 * Result: the composition. Input: [actions]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-09-25 — Issue 10.1 added the Purchase Advisor.
 *            2026-09-26 — Issue 10.3 added the simulators.
 *            2026-09-26 — Issue 10.4 added the vehicles.
 *            2026-09-26 — Issue 10.5 added the assistant.
 *            2026-09-27 — Issue 10.7 added the opportunity screen.
 *            2026-11-25 — Rekhon redesign: icon rows in a card; tab destinations removed.
 *            2026-11-29 — Laws-of-UX review: debts and tax in; simulators, vehicles, opportunity
 *            and transactions out to their parent screens (ADR-0085).
 */
@Composable
internal fun DestinationButtons(actions: DashboardActions) {
    CfoSectionHeader(title = stringResource(R.string.dashboard_explore_label))
    CfoCard {
        // Laws-of-UX review (ADR-0085): only what has no tab of its own, named as people ask for it
        // (mental model). Accounts and vehicles live under Money; budgets, the calculators and the
        // opportunity screen under Plan; analysis under Reports.
        CfoNavRow(
            title = stringResource(R.string.dashboard_debts_action),
            icon = CfoIcons.Card,
            onClick = actions.onNavigateToDebts,
        )
        actions.onNavigateToTax?.let { onTax ->
            CfoNavRow(
                title = stringResource(R.string.dashboard_tax_action),
                icon = CfoIcons.Calculator,
                onClick = onTax,
            )
        }
        CfoNavRow(
            title = stringResource(R.string.dashboard_goals_action),
            icon = CfoIcons.Goal,
            onClick = actions.onNavigateToGoals,
        )
        // Immediately below goals — §10.1 gates goals on the runway (RULE-EMERG-FIRST).
        CfoNavRow(
            title = stringResource(R.string.dashboard_emergency_fund_action),
            icon = CfoIcons.Savings,
            onClick = actions.onNavigateToEmergencyFund,
        )
    }
}
