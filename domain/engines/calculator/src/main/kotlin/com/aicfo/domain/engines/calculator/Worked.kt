package com.aicfo.domain.engines.calculator

/**
 * A calculation before it is signed with its provenance.
 * Input:  [headline]; [putIn]; [gained]; [extras]; [years] — as in [CalculatorAnswer]. Output: immutable.
 * Changelog: 2027-01-02 — Created.
 */
internal data class Worked(
    val headline: CalculatorLine,
    val putIn: CalculatorLine,
    val gained: CalculatorLine,
    val years: List<CalculatorYear>,
    val extras: List<CalculatorLine> = emptyList(),
)

/** Output: the end of every year, then the end itself. Input: the receiver — its months. */
internal fun CalculatorTerms.yearEnds(): List<Int> =
    (Growth.MONTHS_PER_YEAR until months step Growth.MONTHS_PER_YEAR) + months
