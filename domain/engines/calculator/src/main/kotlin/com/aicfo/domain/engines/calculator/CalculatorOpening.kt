package com.aicfo.domain.engines.calculator

/**
 * The terms a calculator opens on.
 * Input:  [terms]; [assumed] — how many of the amount, the rate and the time the user did not give.
 * Output: immutable. Changelog: 2027-01-02 — Created.
 */
data class CalculatorOpening(
    val terms: CalculatorTerms,
    val assumed: Int,
)
