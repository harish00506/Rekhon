package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation

/**
 * `ai/knowledge/calculators-kb.json`, as values the engine can read (§6, ADR-0017, ADR-0099).
 *
 * Why:  a pure engine cannot open a file (ARC-002), so it reads this copy, and `CalculatorKbDriftTest`
 *       fails the build when the two differ.
 * Input:  [version] — of the file; the payment and compounding counts a year; the limits; the slider
 *         steps; [starts] — one per kind. Output: immutable; [BUNDLED] is the one to use.
 * Changelog: 2027-01-02 — Created.
 */
data class CalculatorRules(
    val version: String,
    val bondPaymentsPerYear: Int,
    val depositCompoundsPerYear: Int,
    val inflationCompoundsPerYear: Int,
    val minAmount: Money,
    val maxAmount: Money,
    val maxRateBps: Int,
    val maxMonths: Int,
    val rateStepBps: Int,
    val rateSteps: Int,
    val termStepMonths: Int,
    val termSteps: Int,
    val starts: Map<CalculatorKind, StartingValues>,
) {
    /** Input: [amount]. Output: whether a calculator may run on it. */
    fun allowsAmount(amount: Money): Boolean = amount in minAmount..maxAmount

    /** Input: [saved]. Output: whether it may be what is already put by; nothing is allowed. */
    fun allowsSaved(saved: Money): Boolean = saved in Money.ZERO..maxAmount

    companion object {
        /** How the calculators compound (P-02). */
        val METHOD = RuleCitation("CALC-KB.method", "1.0")

        private fun start(
            rupees: Long,
            rateBps: Int,
            months: Int,
        ) = StartingValues(Money(rupees * PAISE), rateBps, months)

        private const val PAISE = 100L

        /** The shipped copy. */
        val BUNDLED =
            CalculatorRules(
                version = "1.0",
                bondPaymentsPerYear = 2,
                depositCompoundsPerYear = 4,
                inflationCompoundsPerYear = 1,
                minAmount = Money(1_00L),
                maxAmount = Money(1_00_00_00_000_00L),
                maxRateBps = 5_000,
                maxMonths = 360,
                rateStepBps = 25,
                rateSteps = 80,
                termStepMonths = 6,
                termSteps = 60,
                starts =
                    mapOf(
                        CalculatorKind.BOND to start(1_00_000L, 500, 60),
                        CalculatorKind.DEPOSIT to start(1_00_000L, 700, 60),
                        CalculatorKind.MONTHLY_INVESTMENT to start(5_000L, 1_200, 120),
                        CalculatorKind.LOAN_EMI to start(10_00_000L, 900, 60),
                        CalculatorKind.SAVINGS_GOAL to start(10_00_000L, 700, 60),
                        CalculatorKind.INFLATION to start(1_00_000L, 600, 120),
                    ),
            )
    }
}
