package com.aicfo.app.tour

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.aicfo.app.navigation.TopLevelTab
import com.aicfo.core.designsystem.component.CfoTourAnchors
import com.aicfo.core.designsystem.component.LocalTourAnchors

/**
 * The app with the Home tour above it.
 *
 * Why:  the tour points at the tab bar and at Home's own content, so it has to sit above both.
 * What: the content, and the tour while it is due and Home is on screen.
 * Result: going to another screen takes the mask away and leaves the tour due.
 * Changelog: 2026-12-31 — Created for the Home tour.
 *
 * Input:  [navController] — says which screen is showing; [viewModel]; [content] — the app, given the
 *         action that replays the tour. Output: the composition.
 */
@Composable
internal fun HomeTourHost(
    navController: NavHostController,
    viewModel: HomeTourViewModel = hiltViewModel(),
    content: @Composable (onReplay: () -> Unit) -> Unit,
) {
    val isDue by viewModel.isDue.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val isHome = TopLevelTab.of(entry?.destination) == TopLevelTab.HOME
    TourStage(isActive = isDue && isHome, onFinish = viewModel::finish) { content(viewModel::replay) }
}

/**
 * [HomeTourHost] without Hilt or navigation, so a test can drive it.
 * Why:    while the tour shows, a screen reader must not wander into the dimmed screen behind it.
 * Result: [content], and the overlay when [isActive] and at least one target exists.
 * Input:  [isActive]; [onFinish] — Skip, Done or Back; [content]. Output: the composition.
 * Changelog: 2026-12-31 — Created.
 */
@Composable
internal fun TourStage(
    isActive: Boolean,
    onFinish: () -> Unit,
    content: @Composable () -> Unit,
) {
    val anchors = remember { CfoTourAnchors() }
    // Derived: the anchors change on every scroll, the list of steps almost never.
    val steps by remember { derivedStateOf { TourStep.entries.filter { it.target in anchors.present } } }
    val isShowing = isActive && steps.isNotEmpty()
    // Measured here, before the overlay exists, so the mask and the bubble arrive in the same frame.
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Box(modifier = if (isShowing) Modifier.clearAndSetSemantics {} else Modifier) {
            CompositionLocalProvider(LocalTourAnchors provides anchors, content = content)
        }
        if (isShowing) TourOverlay(steps, anchors, origin, onFinish)
    }
}
