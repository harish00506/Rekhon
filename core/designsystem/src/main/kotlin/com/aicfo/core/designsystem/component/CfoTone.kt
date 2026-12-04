package com.aicfo.core.designsystem.component

/**
 * What a status pill or progress bar is saying (Rekhon redesign; P-02).
 *
 * Why:  "On track", "Running tight", "Over" are a closed set of meanings, and each must map to the
 *       same colour on every screen. An enum makes the mapping one `when`, and keeps screens from
 *       picking colours — they pick a meaning.
 * What: the four tones a status can take.
 * Result: read by [CfoStatusPill] and [CfoProgressBar].
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * A tone is always shown with a text label beside it; colour never carries the meaning alone.
 */
enum class CfoTone {
    /** Nothing to say: neutral slate. */
    NEUTRAL,

    /** Good news or on plan: the accent. */
    ACCENT,

    /** Needs attention soon: the warning role. */
    WARNING,

    /** Over a limit or a loss: the negative role. */
    NEGATIVE,
}
