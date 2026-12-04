package com.aicfo.core.designsystem.theme.accent

/**
 * The four colours one accent becomes (issue UX-HEX; ACC-*).
 *
 * Why:    a single colour cannot do every job. The mint the design uses is a beautiful fill but
 *         only 1.8:1 as text on the page, so the theme needs the fill, a readable variant for text
 *         and thin marks, the colour of text placed on the fill, and a pale tint for chips. Naming
 *         them keeps a screen from using the fill where it needed the readable variant.
 * What:   the derived roles for one theme (light or dark).
 * Result: what [AccentPalette.derive] returns and `CfoTheme` installs.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *
 * Input:  [fill] — exactly what the user chose, for hero cards and accent buttons; [onFill] — text
 *         and icons on [fill], ≥ 4.5:1; [readable] — the accent as text, progress and selected
 *         marks on the page, ≥ 4.5:1 against every page surface; [soft] — a pale tint for chips and
 *         tonal buttons, on which [readable] is still ≥ 4.5:1.
 * Output: an immutable value.
 */
data class AccentRoles(
    val fill: HexColor,
    val onFill: HexColor,
    val readable: HexColor,
    val soft: HexColor,
)
