package com.aicfo.core.designsystem.chart

import androidx.compose.ui.graphics.Color

/**
 * The colours a [CfoBandChart] draws with.
 * Why:    three colours travel together, and a data class keeps the call site readable.
 * Changelog: 2026-12-03 — Created for the Reports forecast chart; moved to its own file (one class
 *            per file, detekt MatchingDeclarationName).
 * Input:  [line] — the expected path; [band] — the likely range (drawn translucent); [threshold] —
 *         the buffer line. Output: the palette.
 */
data class CfoBandColors(
    val line: Color,
    val band: Color,
    val threshold: Color,
)
