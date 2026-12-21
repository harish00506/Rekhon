package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The Reports tab: what this month's money did and where it is heading (ADR-0085).
 *
 * Why:  the laws-of-UX review (2026-11-29) found the Reports tab opened the category *editor* —
 *       not what anybody expects behind "Reports" (Jakob's law, mental model) — while the dashboard
 *       carried six analysis sections nobody checks daily (choice overload). This screen takes those
 *       six, so the tab says what its name says and the home screen gets shorter. It reads the same
 *       `DashboardViewModel`: the figures already exist, so nothing is computed twice (P-03).
 * What: plan vs outcome, recurring load, the ninety-day forecast, the health score, the cash flow,
 *       and a row to manage categories.
 * Result: every analysis figure the app has, in one place, each with its own working.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 *
 * Input:  [onManageCategories] — the category editor; [viewModel] — injected. Output: the screen.
 */
@Composable
fun ReportsScreen(
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReportsContent(uiState, onManageCategories, modifier)
}

/**
 * The tab as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onManageCategories]; [modifier]. Output: none.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 *            2026-12-03 — UI audit: a wider gap between sections, which now group by spacing.
 *            2026-12-21 — Redesign: each section is a card, so the gap between them tightens.
 */
@Composable
internal fun ReportsContent(
    uiState: DashboardUiState,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoScreenHeader(title = stringResource(R.string.reports_title))
        if (uiState.isLoading) {
            Text(text = stringResource(R.string.dashboard_loading), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        CashFlowSection(uiState)
        SpendSplitSection(uiState)
        ActualSpendSection(uiState)
        StreamLoadSection(uiState.streamProfile)
        ForecastSection(uiState.forecast)
        HealthSection(uiState.health)
        CfoCard {
            CfoNavRow(
                title = stringResource(R.string.reports_manage_categories),
                icon = CfoIcons.Allocation,
                onClick = onManageCategories,
            )
        }
    }
}
