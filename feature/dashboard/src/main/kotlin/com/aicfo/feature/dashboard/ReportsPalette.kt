package com.aicfo.feature.dashboard

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.aicfo.core.designsystem.theme.CfoTheme

/*
 * The Reports page's series colours, shared by the bars and their ledger rows.
 *
 * Why:  a bar and the row that names its segment must be the same colour, so each is defined once.
 * Changelog: 2026-12-21 — Moved from ReportsCharts.kt with the Reports redesign.
 */

/** Needs in the accent, not in red: a need is not a bad thing. */
@Composable
internal fun needsColor(): Color = MaterialTheme.colorScheme.primary

/** Wants in amber. */
@Composable
internal fun wantsColor(): Color = CfoTheme.extendedColors.warning

/** Savings or what was kept, in green. */
@Composable
internal fun keptColor(): Color = CfoTheme.extendedColors.positive

/**
 * The three load colours: one accent at three strengths.
 * Why:    the bar and its ledger rows must use the same three colours, so they are defined once.
 * Result: fixed, semi-fixed, flexible. Input: none. Output: [Triple] of [Color].
 * Changelog: 2026-12-21 — Extracted from [StreamsBar].
 */
@Composable
internal fun streamColors(): Triple<Color, Color, Color> {
    val fixed = MaterialTheme.colorScheme.primary
    return Triple(fixed, fixed.copy(alpha = SEMI_ALPHA), fixed.copy(alpha = FLEXIBLE_ALPHA))
}

private const val SEMI_ALPHA = 0.6f
private const val FLEXIBLE_ALPHA = 0.3f
