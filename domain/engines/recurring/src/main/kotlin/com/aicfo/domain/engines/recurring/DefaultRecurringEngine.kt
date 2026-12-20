package com.aicfo.domain.engines.recurring

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.model.EngineProvenance
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * The production [RecurringEngine] (issue 3.7; FR-TXN-006, MNY-001, MNY-002, TIM-002, P-02, P-08).
 *
 * Why:  the whole engine turns on one judgement — **a series is rejected unless *every* gap fits
 *       the cadence, not just the average one**. Three charges on the 1st, the 3rd and the 60th
 *       average out to a 30-day cadence and would be proposed as a monthly bill the user has never
 *       had. Checking every gap is the difference between a detector and a coincidence generator.
 * What: group by normalised payee → split each payee into plans and price tiers ([seriesGroups]) →
 *       sort by date → classify the gaps ([CadenceClassifier]) → verify the amounts → project the
 *       next due date.
 * Result: the proposals the transactions list shows. Nothing is written and nothing is created
 *       (P-07); the user confirms.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — 1.1: the 28-day recharge cycle.
 *            2026-12-20 — 1.2: a payee splits into tagged plans and price tiers, so a ₹19 add-on
 *            no longer hides a ₹299 plan; any steady N-day cycle is detected.
 *
 * `internal` per ARC-003 — constructed only by [RecurringEngineFactory].
 *
 * **There is not a `Double` in this file** (MNY-001).
 */
internal class DefaultRecurringEngine : RecurringEngine {
    override fun detect(input: RecurringInput): Result<List<RecurringSeries>, AppError> =
        runCatchingToResult {
            input.candidates
                .filter { it.merchant.isNotBlank() }
                .groupBy { it.merchant.trim().lowercase() }
                // Sorted by the normalised key, so two runs over the same rows propose the same
                // series in the same order (P-08).
                .toSortedMap()
                .values
                .flatMap { payee -> seriesGroups(payee, input.rules) }
                .mapNotNull { group -> seriesFrom(group, input.rules, input.nowUtcMillis) }
        }

    /**
     * Turns one group into a series, or into nothing.
     * Why:    every early return is a false positive the detector refuses to make: too few
     *         occurrences, an irregular gap, a wandering amount. A tagged plan skips the amount test,
     *         because the user said these are one plan, and a price rise must not split it.
     * Result: a [RecurringSeries], or `null` when the group fails any of the rulebook's tests.
     * Input:  [group] — one plan or price tier; [rules]; [nowUtcMillis] — the caller's clock (TIM-001).
     * Output: [RecurringSeries]?. Throws only for a `bookedOn` that is not ISO, which [detect] turns
     *         into an `Err`.
     * Changelog: 2026-08-05 — Created for issue 3.7.
     *            2026-12-20 — One group per plan or price tier; the tagged plan skips the amount test.
     */
    @Suppress("ReturnCount") // One early return per refusal — see the doc.
    private fun seriesFrom(
        group: SeriesGroup,
        rules: RecurringRules,
        nowUtcMillis: Long,
    ): RecurringSeries? {
        // Tie-broken by id: `occurrences` is shown to the user (P-02) and must not reshuffle.
        val sorted = group.rows.sortedWith(compareBy({ it.bookedOn }, { it.transactionId }))
        if (sorted.size < rules.minOccurrences) return null

        val dates = sorted.map { LocalDate.parse(it.bookedOn) }
        val gaps = dates.zipWithNext { earlier, later -> ChronoUnit.DAYS.between(earlier, later) }
        val classified = CadenceClassifier.classify(gaps, aboutSameDayEachMonth(dates), rules) ?: return null

        val medianAmount = sorted.map { it.amount }.representativeAmount()
        val amountsAgree = sorted.all { it.amount.within(medianAmount, rules.amountTolerancePct) }
        if (group.plan == null && !amountsAgree) return null

        return RecurringSeries(
            // The most recent spelling, not the matched key: `NETFLIX` stays `NETFLIX`.
            merchant = sorted.last().merchant.trim(),
            cadence = classified.cadence,
            medianAmount = medianAmount,
            nextDueIsoDate = classified.advance(dates.last()).toString(),
            occurrences = sorted.map { RecurringOccurrence(it.transactionId, it.bookedOn) },
            provenance =
                EngineProvenance(
                    engineId = ENGINE_ID,
                    engineVersion = ENGINE_VERSION,
                    computedAtUtcMillis = nowUtcMillis,
                    evidence = listOf(RecurringRules.SERIES_MATCH),
                    inputWindow = "${dates.first()}..${dates.last()}",
                    confidenceBps = confidenceBps(gaps, classified, rules),
                ),
            everyDays = classified.everyDays,
            plan = group.plan,
        )
    }

    /**
     * How regular the series is, in basis points (MNY-002).
     * Why:    the worst gap's distance from the expected one, as a share of the tolerance (+1 so a
     *         zero tolerance is not a division by zero and the worst permitted gap still scores).
     * Result: 10 000 for a perfectly regular series, lower as the worst gap drifts.
     * Input:  [gaps]; [classified]; [rules]. Output: [Int] in 0..10 000.
     */
    private fun confidenceBps(
        gaps: List<Long>,
        classified: Classified,
        rules: RecurringRules,
    ): Int {
        val worst = gaps.maxOf { abs(it - classified.periodDays) }
        val penalty = worst * BPS_FULL / (rules.toleranceDaysFor(classified.cadence) + 1)
        return (BPS_FULL - penalty).coerceIn(0L, BPS_FULL).toInt()
    }

    private companion object {
        /** Stable identifier stored with every proposal (AI-ARC-003). */
        const val ENGINE_ID = "recurring-detector"

        /**
         * Bump whenever the formula changes (AI-ARC-006). Stored with every proposal, so a rule the
         * user confirmed can still be explained after the detector is rewritten.
         */
        const val ENGINE_VERSION = "1.2"

        /** 10 000 bps = 100% (MNY-002). */
        const val BPS_FULL = 10_000L
    }
}

/**
 * Whether each occurrence falls within a day of one calendar month after the one before.
 * Why:    this is what a bill looks like — the 5th, then the 5th or 6th. A prepaid cycle moves two
 *         or three days a month, so it fails here. `plusMonths` clamps 31 Jan to 28 Feb. Here, not
 *         in `CadenceClassifier`, so that file needs no `java.time` (ADR-0075).
 * Result: `true` when every date is within a day of its predecessor plus one month.
 * Input:  [dates] — in order. Output: [Boolean].
 * Changelog: 2026-12-20 — Created (moved from `CadenceClassifier`).
 */
private fun aboutSameDayEachMonth(dates: List<LocalDate>): Boolean =
    dates.zipWithNext().all { (earlier, later) -> abs(ChronoUnit.DAYS.between(earlier.plusMonths(1), later)) <= 1 }

/**
 * Moves a date on by one period of this cadence.
 * Why:    calendar arithmetic for the calendar cadences — 31 January plus one month is 28 February,
 *         not 2 March. A steady cycle's validity really is a number of days, so it uses `plusDays`.
 * Result: the projected next occurrence. Input: the receiver; [from] — the last occurrence.
 * Output: [LocalDate].
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — The N-day cycle.
 */
private fun Classified.advance(from: LocalDate): LocalDate =
    when (cadence) {
        Cadence.WEEKLY -> from.plusWeeks(1)
        Cadence.MONTHLY -> from.plusMonths(1)
        Cadence.YEARLY -> from.plusYears(1)
        Cadence.EVERY_N_DAYS -> from.plusDays(periodDays.toLong())
    }
