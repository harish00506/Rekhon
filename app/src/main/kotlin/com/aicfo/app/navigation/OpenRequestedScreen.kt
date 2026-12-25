package com.aicfo.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.delay

/**
 * Opens the screen a notification or widget tap asked for (NTF-003).
 *
 * Why:  it sits inside the lock gate, so no tap reaches a screen without the PIN. The request is
 *       cleared only after the graph has stayed up for [SETTLE_MILLIS]: the lock reads its timeout
 *       from storage as the app returns, so it can close just after this has navigated and discard
 *       the graph. The request then still waits, and opens its screen after the unlock.
 * What: pushes the target on top of what is showing, so a half-filled form is one Back away.
 * Result: the requested screen, once. During onboarding the request is dropped: there is no
 *         profile yet for any of these screens to show.
 * Changelog: 2026-12-25 — Created.
 * Input:  [navController] — the graph's controller; [viewModel] — holds the request.
 * Output: none; composes nothing.
 */
@Composable
internal fun OpenRequestedScreen(
    navController: NavHostController,
    viewModel: OpenTargetViewModel,
) {
    val target by viewModel.target.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val isGraphReady = entry != null
    LaunchedEffect(target, isGraphReady) {
        val requested = target ?: return@LaunchedEffect
        val current = navController.currentDestination ?: return@LaunchedEffect
        if (!current.hasRoute(CfoRoute.Onboarding::class)) {
            navController.navigate(requested.route) { launchSingleTop = true }
            delay(SETTLE_MILLIS)
        }
        viewModel.opened(requested)
    }
}

/** How long the graph must stay up before a request counts as shown. */
private const val SETTLE_MILLIS = 1_000L
