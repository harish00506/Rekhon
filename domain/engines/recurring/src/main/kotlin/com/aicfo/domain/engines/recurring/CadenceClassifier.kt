package com.aicfo.domain.engines.recurring

import kotlin.math.abs

/**
 * A classified cadence: which one, and for a steady cycle, how many days.
 * Result: the classifier's answer. Input: [cadence]; [everyDays] — set only for
 * [Cadence.EVERY_N_DAYS]. Output: an immutable value.
 * Changelog: 2026-12-20 — Created.
 */
internal data class Classified(
    val cadence: Cadence,
    val everyDays: Int? = null,
) {
    /** The gap this cadence expects, in days: the cycle's own length or the nominal period. */
    val periodDays: Int get() = everyDays ?: cadence.periodDays
}

/**
 * Decides how often a series repeats, if it does (FR-TXN-006, RULE-RECUR-DETECT 1.2).
 *
 * Why:    two kinds of regularity live in a ledger. Bills land on the same **day of the month**
 *         (rent on the 3rd, a subscription on the 25th), so their gaps wobble 28–31. Prepaid plans
 *         run for a fixed **number of days** (28, 56, 84…), so their gaps are steady and the day of
 *         the month drifts. The steady cycle is tested first, because 28 days sits inside the
 *         monthly tolerance and would otherwise be called monthly.
 * What:   [classify] — the steady cycle, then the calendar cadences on the median gap.
 * Result: a [Classified], or `null` when the gaps are not regular.
 * Changelog: 2026-12-20 — Created, generalising 1.1's 28-day test to any steady N-day cycle.
 *
 * **No `java.*` import, on purpose** (ADR-0075): the calendar question — is each date about a month
 * after the last? — is answered by the caller, which already holds `LocalDate`s, and passed in as
 * a Boolean, so this file stays portable to Kotlin/Native.
 */
internal object CadenceClassifier {
    /**
     * Classifies one series' gaps.
     * Why:    calendar cadences are classified on the **median** gap and then verified against
     *         **every** gap — the median alone accepts 1 Mar / 31 Mar / 30 Apr / 30 Jun as monthly.
     * Result: the cadence, or `null`.
     * Input:  [gaps] — days between the occurrences, in order, never empty; [monthlyDay] — whether
     *         each occurrence is within a day of one calendar month after the one before (a bill's
     *         shape); [rules] — the tolerances. Output: [Classified]?.
     */
    fun classify(
        gaps: List<Long>,
        monthlyDay: Boolean,
        rules: RecurringRules,
    ): Classified? = steadyCycle(gaps, monthlyDay, rules) ?: calendar(gaps, rules)

    /**
     * A calendar cadence: picked on the median gap, then verified against every gap.
     * Result: the cadence, or `null`. Input: [gaps]; [rules]. Output: [Classified]?.
     */
    private fun calendar(
        gaps: List<Long>,
        rules: RecurringRules,
    ): Classified? {
        val median = gaps.lowerMedian()
        val candidate =
            RecurringRules.CALENDAR.firstOrNull { abs(median - it.periodDays) <= rules.toleranceDaysFor(it) }
                ?: return null
        val tolerance = rules.toleranceDaysFor(candidate)
        return Classified(candidate).takeIf { gaps.all { gap -> abs(gap - candidate.periodDays) <= tolerance } }
    }

    /**
     * A steady N-day cycle, or `null`.
     * Why:    three conditions, each a false positive it refuses. **At least [RecurringRules.
     *         fixedCycleMinGaps] gaps**: one gap of 29 days is also a monthly subscription that came a
     *         day early. **Every gap within the tolerance of the cycle**, which is centred on the
     *         midpoint of the shortest and longest gap: a recharge a day late then a day early
     *         (27, 29) is a 28-day plan, not a 27-day one.
     *         **Not about the same day each month**: a bill on the 5th has steady-looking 30/31-day
     *         gaps, and across February an exact 28. A steady 7 is weekly and a steady 365 yearly,
     *         so the familiar names are kept for them.
     * Result: the cycle, or `null`. Input: [gaps]; [monthlyDay]; [rules]. Output: [Classified]?.
     */
    private fun steadyCycle(
        gaps: List<Long>,
        monthlyDay: Boolean,
        rules: RecurringRules,
    ): Classified? {
        val cycle = (gaps.min() + gaps.max()) / 2
        val steady =
            gaps.size >= rules.fixedCycleMinGaps &&
                cycle in rules.fixedCycleMinDays..rules.fixedCycleMaxDays &&
                gaps.all { abs(it - cycle) <= rules.fixedCycleToleranceDays } &&
                !monthlyDay
        return when {
            !steady -> null
            cycle == Cadence.WEEKLY.periodDays.toLong() -> Classified(Cadence.WEEKLY)
            abs(cycle - Cadence.YEARLY.periodDays) <= 1 -> Classified(Cadence.YEARLY)
            else -> Classified(Cadence.EVERY_N_DAYS, cycle.toInt())
        }
    }
}
