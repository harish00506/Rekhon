package com.aicfo.domain.engines.calculator

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.map
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.loan.LoanEngine

/**
 * AI-CALC 1.0 (ADR-0099).
 * Result: picks the calculation for the kind and signs its answer.
 * Input:  [rules] — `calculators-kb.json`; [loans] — for the EMI. Output: the engine.
 * Changelog: 2027-01-02 — Created.
 */
internal class DefaultCalculatorEngine(
    private val rules: CalculatorRules,
    loans: LoanEngine,
) : CalculatorEngine {
    private val investments = InvestmentCalculations(rules)
    private val costs = CostCalculations(rules, loans)

    override fun open(request: CalculatorRequest): CalculatorOpening {
        val start = rules.starts.getValue(request.kind)
        return CalculatorOpening(
            terms =
                CalculatorTerms(
                    kind = request.kind,
                    amount = (request.amount ?: start.amount).coerceIn(rules.minAmount, rules.maxAmount),
                    rateBps = (request.rateBps ?: start.rateBps).coerceIn(0, rules.maxRateBps),
                    months = wholePeriods(request.kind, request.months ?: start.months),
                    marketRateBps =
                        request.marketRateBps?.takeIf { request.kind == CalculatorKind.BOND }
                            ?.coerceIn(0, rules.maxRateBps),
                ),
            assumed = listOf(request.amount, request.rateBps, request.months).count { it == null },
        )
    }

    /** Result: months inside the limits; a bond runs to its next interest payment. Output: [Int]. */
    private fun wholePeriods(
        kind: CalculatorKind,
        months: Int,
    ): Int {
        val period = periodOf(kind)
        return ((months + period - 1) / period * period).coerceIn(period, rules.maxMonths)
    }

    private fun periodOf(kind: CalculatorKind): Int =
        if (kind == CalculatorKind.BOND) Growth.MONTHS_PER_YEAR / rules.bondPaymentsPerYear else 1

    override fun compute(input: CalculatorInput): Result<CalculatorAnswer, AppError> {
        val terms = input.terms
        val refused = refusedField(terms)
        return if (refused == null) worked(terms).map { signed(it, input) } else Err(AppError.Validation(refused))
    }

    /** Input: [terms]. Output: the first field outside the limits, or `null`. */
    private fun refusedField(terms: CalculatorTerms): String? =
        when {
            !rules.allowsAmount(terms.amount) -> "calculator.amount"
            !rules.allowsSaved(terms.saved) -> "calculator.saved"
            terms.rateBps !in 0..rules.maxRateBps -> "calculator.rate"
            terms.newBondRateBps !in 0..rules.maxRateBps -> "calculator.marketRate"
            terms.months !in 1..rules.maxMonths || terms.months % periodOf(terms.kind) != 0 -> "calculator.months"
            else -> null
        }

    private fun worked(terms: CalculatorTerms): Result<Worked, AppError> =
        when (terms.kind) {
            CalculatorKind.BOND -> Ok(investments.bond(terms))
            CalculatorKind.DEPOSIT -> Ok(investments.deposit(terms))
            // What is already saved belongs to a goal only.
            CalculatorKind.MONTHLY_INVESTMENT -> Ok(investments.monthly(terms.copy(saved = Money.ZERO)))
            CalculatorKind.LOAN_EMI -> costs.loan(terms)
            CalculatorKind.SAVINGS_GOAL -> Ok(investments.goal(terms))
            CalculatorKind.INFLATION -> Ok(costs.inflation(terms))
        }

    private fun signed(
        worked: Worked,
        input: CalculatorInput,
    ) = CalculatorAnswer(
        terms = input.terms,
        headline = worked.headline,
        putIn = worked.putIn,
        gained = worked.gained,
        extras = worked.extras,
        years = worked.years,
        provenance =
            EngineProvenance(
                engineId = ENGINE_ID,
                engineVersion = ENGINE_VERSION,
                computedAtUtcMillis = input.nowUtcMillis,
                evidence = listOf(CalculatorRules.METHOD),
            ),
    )

    private companion object {
        const val ENGINE_ID = "AI-CALC"
        const val ENGINE_VERSION = "1.0"
    }
}
