package com.aicfo.core.designsystem.component

/**
 * The two colourings of a hero card (Rekhon design; ADR-0083).
 *
 * Why:  the design uses the accent hero for the app's headline answers (Safe to spend, items to
 *       check) and an ink hero — slate-dark with accent figures — for a detail screen's metric
 *       (emergency cover, a goal, portfolio value, net worth, total spent). Two named tones keep a
 *       screen from inventing a third.
 * What: the closed set of hero colourings.
 * Result: read by [CfoHeroCard].
 * Changelog: 2026-11-25 — Created.
 */
enum class CfoHeroTone {
    /** The user's accent as the fill; text in the on-accent colour. */
    ACCENT,

    /** Ink fill in both themes; white text, figures in the accent readable on ink. */
    INK,
}
