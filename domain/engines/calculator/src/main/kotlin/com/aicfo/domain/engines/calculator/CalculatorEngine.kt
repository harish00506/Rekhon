package com.aicfo.domain.engines.calculator

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.domain.engines.loan.LoanEngineFactory

/**
 * AI-CALC — the calculators the assistant can open (ADR-0099; §19, P-03).
 *
 * Why:  "what would a bond at 5% pay me?" has an exact answer that no model may work out. This engine
 *       works it out, from numbers the user gave or can see and change.
 * What: [open] turns what was said into a full set of terms; [compute] answers a set of terms.
 * Result: the headline figure, what it is made of, and every year on the way.
 * Changelog: 2027-01-02 — Created.
 *
 * Pure (P-08): no clock, no I/O, no randomness. Amounts are `Money`, rates are basis points.
 */
interface CalculatorEngine {
    /**
     * Fills in what the question left out.
     * Why:    a calculator has to open on something. Starting values are data (`CALC-KB.start`), and the
     *         count of them goes along so the answer can say so (P-02).
     * Result: terms inside the limits. Input: [request]. Output: [CalculatorOpening].
     */
    fun open(request: CalculatorRequest): CalculatorOpening

    /**
     * Answers one set of terms.
     * Result: `Ok(CalculatorAnswer)`; `Err(AppError.Validation)` for terms outside the limits.
     * Input:  [input]. Output: `Result<CalculatorAnswer, AppError>`.
     */
    fun compute(input: CalculatorInput): Result<CalculatorAnswer, AppError>
}

/** Builds the engine (ARC-003: the implementation stays `internal`). Changelog: 2027-01-02 — Created. */
object CalculatorEngineFactory {
    /** Input: none. Output: [CalculatorEngine]. */
    fun create(): CalculatorEngine = DefaultCalculatorEngine(CalculatorRules.BUNDLED, LoanEngineFactory.create())
}
