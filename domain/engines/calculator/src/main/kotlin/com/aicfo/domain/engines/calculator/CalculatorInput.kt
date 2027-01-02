package com.aicfo.domain.engines.calculator

/**
 * Input to [CalculatorEngine.compute].
 * Input:  [terms]; [nowUtcMillis] — stamped on the provenance only (TIM-001). Output: immutable.
 * Changelog: 2027-01-02 — Created.
 */
data class CalculatorInput(
    val terms: CalculatorTerms,
    val nowUtcMillis: Long = 0L,
)
