package com.aicfo.feature.dashboard

/**
 * What the hero's meaning line is built from (ADR-0085 fourth pass, rule A).
 *
 * Why:  the screen-design skill's move 2 asks for a line under every figure, from the same result.
 *       Safe-to-spend's result already names the period it read — `SafeToSpendRepository` writes
 *       `inputWindow` as `"<start>..<end>"`, two ISO dates (TIM-002) — so the line "left to spend
 *       until 31 Dec" needs no new figure and no engine change (P-03). Kept out of the composable so
 *       the parsing has a JVM test of its own.
 * What: [periodEnd], the window's last day.
 * Result: an ISO date, or `null` when the window is absent or not in that shape — then the hero
 *       shows no meaning line rather than a wrong one.
 * Changelog: 2026-12-19 — Created for the fourth Home review.
 */
internal object SafeToSpendMeaning {
    /** What `SafeToSpendRepository` puts between the window's two dates. */
    private const val RANGE = ".."

    /** An ISO `yyyy-MM-dd` date. */
    private val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")

    /**
     * The last day of the period safe-to-spend was worked out for.
     * Why:    the meaning line names the day the figure lasts until.
     * Result: the end date as an ISO string, or `null` for anything not `"<date>..<date>"`.
     * Input:  [inputWindow] — `EngineProvenance.inputWindow`, may be `null`. Output: `String?`.
     * Changelog: 2026-12-19 — Created.
     */
    fun periodEnd(inputWindow: String?): String? {
        val parts = inputWindow?.split(RANGE) ?: return null
        if (parts.size != 2 || !parts.all { ISO_DATE.matches(it) }) return null
        return parts[1]
    }
}
