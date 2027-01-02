package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.EngineProvenance

/**
 * The answer to one set of terms.
 * Input:  [terms] — what it answers, so a screen can tell an answer from an older one; [headline];
 *         [putIn] and [gained] — what it is made of; [extras] — further figures for this kind; [years] —
 *         the two parts at the end of every year; [provenance]. Output: immutable.
 * Changelog: 2027-01-02 — Created.
 */
data class CalculatorAnswer(
    val terms: CalculatorTerms,
    val headline: CalculatorLine,
    val putIn: CalculatorLine,
    val gained: CalculatorLine,
    val extras: List<CalculatorLine>,
    val years: List<CalculatorYear>,
    val provenance: EngineProvenance,
)
