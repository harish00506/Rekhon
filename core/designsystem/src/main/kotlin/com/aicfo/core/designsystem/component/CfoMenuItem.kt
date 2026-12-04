package com.aicfo.core.designsystem.component

/**
 * One entry in a [CfoOverflowMenu].
 * Why:    the menu takes a list, so each entry needs its label and its action together; a data
 *         class keeps call sites readable (screen review 2026-12-04).
 * Changelog: 2026-12-04 — Created.
 * Input:  [label] — the localised text the caller resolved; [onClick] — what choosing it does.
 */
data class CfoMenuItem(
    val label: String,
    val onClick: () -> Unit,
)
