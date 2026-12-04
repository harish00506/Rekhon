package com.aicfo.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/**
 * An app-wide control that every screen header shows in its trailing corner (UI audit 2026-12-03).
 *
 * Why:  the privacy toggle used to float over the whole nav graph, pinned to the top-right corner.
 *       As soon as a screen scrolled, content slid under it: on Home it covered "See all", and in
 *       Settings it covered the end of a text field. A header slot fixes that, because the control
 *       then scrolls away with the header it belongs to. The toggle lives in `:app` (it needs the
 *       settings store), while the headers live here. A composition local lets the app hand the
 *       control down without this module depending on `:app`, which ARC-001's one-way arrows forbid.
 * What: `null` by default, so previews, screenshot tests and feature tests render plain headers.
 *       `:app` provides the toggle around the nav graph, except on screens where it does not belong.
 * Result: [CfoScreenHeader] and [CfoTopBar] (when it has no action of its own) render the provided
 *       control at their trailing edge.
 * Changelog: 2026-12-03 — Created for the UI audit.
 */
val LocalHeaderAction = compositionLocalOf<(@Composable () -> Unit)?> { null }
