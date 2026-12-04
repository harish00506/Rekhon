package com.aicfo.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController

/**
 * The bottom bar and its quick-actions sheet, as one piece (Rekhon redesign; ADR-0083).
 * Why:    the bar and the sheet share one piece of state — whether the sheet is open — and both
 *         only navigate. Holding them together keeps `AppContent` to its job (banner, graph, blur,
 *         FAB) and inside the 40-line limit.
 * What: the bar on a tab root, and the sheet when the add button is long-pressed.
 * Result: nothing on a non-tab destination; the bar (and, on request, the sheet) on a tab.
 * Changelog: 2026-11-25 — Created.
 *
 * Input:  [tab] — the current tab, `null` off the tab roots; [navController].
 * Output: the composition.
 */
@Composable
fun CfoTabChrome(
    tab: TopLevelTab?,
    navController: NavHostController,
) {
    // rememberSaveable: a rotation with the sheet open keeps it open.
    var showQuickActions by rememberSaveable { mutableStateOf(false) }
    if (tab != null) {
        CfoBottomBar(
            selected = tab,
            onTabSelected = navController::navigateToTab,
            onAdd = { navController.navigate(CfoRoute.AddTransaction) },
            onMoreActions = { showQuickActions = true },
        )
    }
    if (showQuickActions) {
        QuickActionsSheet(
            onNavigate = { route ->
                showQuickActions = false
                navController.navigate(route)
            },
            onDismiss = { showQuickActions = false },
        )
    }
}
