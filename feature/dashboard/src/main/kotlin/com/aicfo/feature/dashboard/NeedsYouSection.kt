package com.aicfo.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoSectionHeader

/**
 * Home's "What needs attention" block: where spare money should go, then the insights.
 *
 * Why:  ADR-0085 named this block "Needs you", but on screen the next-best-rupee card sat with no
 *       heading between the hero and the insights' own heading, so it read as part of the hero
 *       (fourth Home review, rule C: every block has a heading). One heading now covers both.
 * What: the heading, drawn only when something sits under it; the card; the feed.
 * Result: nothing at all when there is no ranking and no insight — silence is the app saying
 *       nothing needs attention, as the feed alone already did.
 * Changelog: 2026-12-19 — Created for the fourth Home review.
 *
 * Input:  [uiState]; [onEvent] — the insight verdicts; [actions] — the card's way to the full
 *         order. Output: the composition.
 */
@Composable
internal fun NeedsYouSection(
    uiState: DashboardUiState,
    onEvent: (DashboardEvent) -> Unit,
    actions: DashboardActions,
) {
    if (uiState.orderOfOperations == null && uiState.insights.isEmpty()) return
    CfoSectionHeader(title = stringResource(R.string.dashboard_insights_label))
    NextBestRupeeCard(
        ranking = uiState.orderOfOperations,
        onOpen = actions.onNavigateToOrderOfOperations,
    )
    InsightFeed(uiState = uiState, onEvent = onEvent)
}
