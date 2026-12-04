package com.aicfo.feature.advisor

/**
 * How an annual rate in basis points is written on screen (MNY-002).
 *
 * Why:  engines speak basis points; people read percent. Writing "4200" as "42%" is presentation,
 *       not arithmetic about money, but it is easy to get wrong by a factor of a hundred — so it
 *       lives in one place with its own tests rather than inline in a composable.
 * What: basis points to a percent string, keeping two decimals only when they are not zero.
 * Result: 4,200 → "42", 1,050 → "10.5", 899 → "8.99".
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 */
internal object DebtRates {
    private const val BPS_PER_PERCENT = 100
    private const val TENTHS = 10

    /**
     * Result: the rate as percent digits, without the sign — the string resource adds "%".
     * Input:  [bps] — an annual rate in basis points, zero or more. Output: e.g. "42" or "10.5".
     */
    fun percentText(bps: Int): String {
        val whole = bps / BPS_PER_PERCENT
        val fraction = bps % BPS_PER_PERCENT
        return when {
            fraction == 0 -> whole.toString()
            fraction % TENTHS == 0 -> "$whole.${fraction / TENTHS}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }
}
