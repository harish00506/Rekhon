package com.aicfo.core.model

/**
 * A rate as a person reads it (MNY-002, ADR-0099).
 * Why:    the chat's sentence and its card must show one rate the same way, and the guardrail accepts only
 *         an exact rendering. Result: 500 → `5%`, 525 → `5.25%`, 750 → `7.5%`. Changelog: 2027-01-02 — Created.
 */
object RateFormatter {
    /** Input: [bps] — basis points. Output: the percentage with no empty decimals. */
    fun percent(bps: Int): String {
        val decimals = (bps % BPS_PER_PERCENT).toString().padStart(2, '0').trimEnd('0')
        return if (decimals.isEmpty()) "${bps / BPS_PER_PERCENT}%" else "${bps / BPS_PER_PERCENT}.$decimals%"
    }

    private const val BPS_PER_PERCENT = 100
}
