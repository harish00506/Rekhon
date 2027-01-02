package com.aicfo.domain.engines.calculator

/**
 * What a slider's stops mean (`CALC-KB.sliders`).
 *
 * Why:  a slider hands back a step number, and turning it into a rate or a time belongs beside the engine,
 *       not in a screen (P-03). A figure the user typed in words may lie between two stops: it is kept
 *       exactly, and only the knob is drawn at the nearest stop.
 * Result: `rateAt(20)` is 500 bps; `stepOfRate(510)` is 20. Changelog: 2027-01-02 — Created.
 */
object CalculatorSteps {
    private val RULES = CalculatorRules.BUNDLED

    /** The stops on a rate slider, from nothing. */
    val RATES = 0..RULES.rateSteps

    /** The stops on a time slider, from the shortest. */
    val TERMS = 1..RULES.termSteps

    /** Input: [step] — held to [RATES]. Output: basis points a year. */
    fun rateAt(step: Int): Int = step.coerceIn(RATES) * RULES.rateStepBps

    /** Input: [step] — held to [TERMS]. Output: months. */
    fun monthsAt(step: Int): Int = step.coerceIn(TERMS) * RULES.termStepMonths

    /** Input: [rateBps]. Output: the nearest stop. */
    fun stepOfRate(rateBps: Int): Int = nearest(rateBps, RULES.rateStepBps).coerceIn(RATES)

    /** Input: [months]. Output: the nearest stop. */
    fun stepOfMonths(months: Int): Int = nearest(months, RULES.termStepMonths).coerceIn(TERMS)

    private fun nearest(
        value: Int,
        size: Int,
    ): Int = (value + size / 2) / size
}
