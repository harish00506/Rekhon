package com.aicfo.domain.engines.recurring

import com.aicfo.core.model.RuleCitation

/**
 * The thresholds this engine applies, copied from `ai/rules/rules-kb.json` (ADR-0005).
 *
 * Why:  CLAUDE.md §6 says a financial threshold is a **data row in `ai/`, never a hardcoded
 *       number** — and these are hardcoded numbers. That is the same deliberate, recorded deferral
 *       ADR-0005 made for `QuickSetupRules`: nothing in the app loads `ai/` yet, so honouring §6
 *       literally would mean this issue first building an asset pipeline and a rulebook parser.
 *       `RulebookDriftTest` closes the gap that matters — edit a threshold in the rulebook and the
 *       build goes red until this file agrees.
 * What: one field per `RULE-RECUR-DETECT` parameter, each carrying the rule id it came from.
 * Result: every number in the detector is attributable to a rulebook row a reviewer can open.
 * Changelog: 2026-08-05 — Created for issue 3.7 from rules-kb.json v1.7.0.
 *            2026-12-20 — The 28-day recharge cycle (rule 1.1).
 *            2026-12-20 — Rule 1.2: the 28-day cycle generalised to any steady N-day cycle
 *            ([fixedCycleToleranceDays], [fixedCycleMinGaps], [fixedCycleMinDays],
 *            [fixedCycleMaxDays]); a payee's amounts are split into price tiers by
 *            [amountTolerancePct] before a series is looked for.
 *            2026-12-28 — Rule 1.3: [monthEndMinOccurrences], for the last working day of the month.
 *            2026-12-29 — [salaryMinPctOfDeclared], still rule 1.3, which had not shipped.
 *
 * **Injected rather than read, so a test can move a threshold** and assert the engine moves with
 * it — which is also the seam the real loader will use when it lands, with no change to the engine.
 *
 * Input:  [minOccurrences] — FR-TXN-006's "≥ 2"; [amountTolerancePct] — how far one occurrence's
 *         amount may sit from its tier, as a whole percent (MNY-002 keeps it integer);
 *         [weeklyToleranceDays] / [monthlyToleranceDays] / [yearlyToleranceDays] — how far a gap
 *         may sit from the nominal period, in whole days; [fixedCycleToleranceDays] — how far a gap
 *         may sit from the series' own steady gap (prepaid recharges: 28, 56, 84 days…);
 *         [fixedCycleMinGaps] — gaps needed before a steady gap is believed (one gap is also what a
 *         monthly bill that came a day early looks like); [fixedCycleMinDays] /
 *         [fixedCycleMaxDays] — the range of steady gaps that count as a cycle;
 *         [monthEndMinOccurrences] — how many latest months in a row must land on the last working day;
 *         [salaryMinPctOfDeclared] — how much of the salary the user typed a monthly credit must reach to
 *         be that salary. No upper limit: people type gross pay and get net, and pay rises. Counting one
 *         salary twice is the worse mistake.
 * Output: an immutable value.
 */
data class RecurringRules(
    /** RULE-RECUR-DETECT `min_occurrences`. */
    val minOccurrences: Int = 2,
    /** RULE-RECUR-DETECT `amount_tolerance_pct`. */
    val amountTolerancePct: Int = 5,
    /** RULE-RECUR-DETECT `cadence_tolerance_days.weekly`. */
    val weeklyToleranceDays: Int = 2,
    /** RULE-RECUR-DETECT `cadence_tolerance_days.monthly`. */
    val monthlyToleranceDays: Int = 4,
    /** RULE-RECUR-DETECT `cadence_tolerance_days.yearly`. */
    val yearlyToleranceDays: Int = 10,
    /** RULE-RECUR-DETECT `fixed_cycle.tolerance_days`. */
    val fixedCycleToleranceDays: Int = 1,
    /** RULE-RECUR-DETECT `fixed_cycle.min_gaps`. */
    val fixedCycleMinGaps: Int = 2,
    /** RULE-RECUR-DETECT `fixed_cycle.min_days`. */
    val fixedCycleMinDays: Int = 5,
    /** RULE-RECUR-DETECT `fixed_cycle.max_days`. */
    val fixedCycleMaxDays: Int = 400,
    /** RULE-RECUR-DETECT `month_end.min_occurrences`. */
    val monthEndMinOccurrences: Int = 3,
    /** RULE-RECUR-DETECT `salary_match.min_pct_of_declared`. */
    val salaryMinPctOfDeclared: Int = 50,
) {
    init {
        // FR-TXN-006 says "≥ 2 similar transactions", and one transaction is not a series under any
        // reading — a rulebook edit to 1 would make the detector propose every purchase ever made.
        require(minOccurrences >= MIN_SERIES_LENGTH) {
            "A series needs at least $MIN_SERIES_LENGTH occurrences (FR-TXN-006), was $minOccurrences"
        }
        require(amountTolerancePct in 0..PCT_TOTAL) {
            "amountTolerancePct is a whole percent in 0..$PCT_TOTAL, was $amountTolerancePct"
        }
        require(salaryMinPctOfDeclared in 1..PCT_TOTAL) {
            "salaryMinPctOfDeclared is a whole percent up to $PCT_TOTAL, was $salaryMinPctOfDeclared"
        }
        // Checked as a group: a tolerance wide enough to swallow its own period would classify a
        // gap of zero days as that cadence, which is how a detector starts proposing nonsense.
        CALENDAR.forEach { cadence ->
            val tolerance = toleranceDaysFor(cadence)
            require(tolerance in 0 until cadence.periodDays) {
                "${cadence.name} tolerance must be under its ${cadence.periodDays}-day period, was $tolerance"
            }
        }
        require(fixedCycleMinGaps >= 1) { "fixedCycleMinGaps must be at least 1, was $fixedCycleMinGaps" }
        require(fixedCycleToleranceDays in 0 until fixedCycleMinDays) {
            "fixedCycleToleranceDays must be under fixedCycleMinDays ($fixedCycleMinDays), was $fixedCycleToleranceDays"
        }
        require(monthEndMinOccurrences >= MIN_SERIES_LENGTH) {
            "monthEndMinOccurrences must be at least $MIN_SERIES_LENGTH, was $monthEndMinOccurrences"
        }
        require(fixedCycleMinDays <= fixedCycleMaxDays) {
            "fixedCycleMinDays ($fixedCycleMinDays) must not exceed fixedCycleMaxDays ($fixedCycleMaxDays)"
        }
    }

    /**
     * How far a gap may sit from one cadence's period.
     * Why:    the tolerances are separate fields because the rulebook holds them separately, but
     *         every caller wants them keyed by cadence — so the mapping lives here once.
     * Result: whole days. Input: [cadence]. Output: [Int].
     * Changelog: 2026-08-05 — Created for issue 3.7.
     *            2026-12-20 — The fixed N-day cycle.
     *            2026-12-28 — The last working day, which shares the monthly tolerance.
     */
    fun toleranceDaysFor(cadence: Cadence): Int =
        when (cadence) {
            Cadence.WEEKLY -> weeklyToleranceDays
            Cadence.MONTHLY, Cadence.MONTHLY_LAST_WORKING_DAY -> monthlyToleranceDays
            Cadence.YEARLY -> yearlyToleranceDays
            Cadence.EVERY_N_DAYS -> fixedCycleToleranceDays
        }

    companion object {
        /** The rule every proposal cites as its evidence (P-02, AI-ARC-006). */
        val SERIES_MATCH = RuleCitation("RULE-RECUR-DETECT", "1.3")

        /** The cadences with a nominal period, matched on the median gap. */
        val CALENDAR: List<Cadence> = listOf(Cadence.WEEKLY, Cadence.MONTHLY, Cadence.YEARLY)
    }
}

/**
 * How often a series repeats (issue 3.7; FR-TXN-006).
 *
 * Why:    an enum, not a string, so the engine cannot emit a cadence no screen knows how to render
 *         and no screen can invent one the engine never produces. [periodDays] lives here because
 *         it is the cadence's definition, not the engine's opinion of it.
 * What:   three calendar cadences, and a steady cycle of a series' own length.
 * Result: carried on every [RecurringSeries] and mapped to copy by the UI — **never to copy here**,
 *         because `:domain:*` holds no user-visible strings (§21.6).
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — `EVERY_28_DAYS`, the prepaid recharge cycle.
 *            2026-12-20 — Replaced by [EVERY_N_DAYS]: Jio, Airtel and Vi sell 28-, 56-, 84- and
 *            longer plans, and one fixed number covered only the first.
 *            2026-12-28 — [MONTHLY_LAST_WORKING_DAY] (ADR-0094).
 *
 * Input:  [periodDays] — the nominal gap in days. Monthly is 30 and yearly 365 on purpose: these
 *         are *match* targets compared against a tolerance, not calendar arithmetic. **0 for
 *         [EVERY_N_DAYS]**, whose length is the series' own `RecurringSeries.everyDays`.
 * Output: an enum constant.
 */
enum class Cadence(val periodDays: Int) {
    WEEKLY(DAYS_IN_WEEK),
    MONTHLY(DAYS_IN_NOMINAL_MONTH),
    YEARLY(DAYS_IN_NOMINAL_YEAR),

    /** A steady cycle of `RecurringSeries.everyDays` days — a prepaid plan's validity. */
    EVERY_N_DAYS(0),

    /** The last Monday-to-Friday day of each month — how many salaries are paid (ADR-0094). */
    MONTHLY_LAST_WORKING_DAY(DAYS_IN_NOMINAL_MONTH),
}

/** The whole of an amount, as the percent a tolerance is bounded by. */
private const val PCT_TOTAL = 100

/** The three nominal periods. Match targets for classifying a gap, never used to project a date
 * (calendar arithmetic does that). */
private const val DAYS_IN_WEEK = 7

private const val DAYS_IN_NOMINAL_MONTH = 30

private const val DAYS_IN_NOMINAL_YEAR = 365

/** Two occurrences is the shortest thing FR-TXN-006 calls a series. */
private const val MIN_SERIES_LENGTH = 2
