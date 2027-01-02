package com.aicfo.domain.engines.calculator

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.core.common.map
import com.aicfo.core.model.Loan
import com.aicfo.core.model.sum
import com.aicfo.domain.engines.loan.AmortisationSchedule
import com.aicfo.domain.engines.loan.LoanEngine
import com.aicfo.domain.engines.loan.LoanTermsInput

/**
 * The two calculations about what something costs: a loan, and a price that rises (ADR-0099).
 * Input:  [rules]; [loans] — the engine behind the accounts screen's schedule. Output: the class.
 * Changelog: 2027-01-02 — Created.
 */
internal class CostCalculations(
    private val rules: CalculatorRules,
    private val loans: LoanEngine,
) {
    /**
     * A loan's instalment, from the loan engine's own schedule, so the two can never disagree.
     * Input: [terms]. Output: [Worked], or the loan engine's refusal.
     */
    fun loan(terms: CalculatorTerms): Result<Worked, AppError> =
        loans.schedule(LoanTermsInput(Loan(TRIAL, terms.amount, terms.rateBps, terms.months, ANY_DAY)))
            .map { worked(terms, it) }

    private fun worked(
        terms: CalculatorTerms,
        schedule: AmortisationSchedule,
    ) = Worked(
        headline = CalculatorLine(CalculatorPart.MONTHLY_PAYMENT, schedule.emi.amount),
        putIn = CalculatorLine(CalculatorPart.LOAN_REPAID, terms.amount),
        gained = CalculatorLine(CalculatorPart.INTEREST_COST, schedule.totalInterest),
        years =
            terms.yearEnds().map { months ->
                val paid = schedule.rows.take(months)
                CalculatorYear(months, paid.map { it.principal }.sum(), paid.map { it.interest }.sum())
            },
        extras = listOf(CalculatorLine(CalculatorPart.TOTAL_PAID, terms.amount + schedule.totalInterest)),
    )

    /** What a price becomes, and what today's amount would buy by then. Input: [terms]. Output: [Worked]. */
    fun inflation(terms: CalculatorTerms): Worked {
        fun factor(months: Int) = Growth.after(terms.rateBps, rules.inflationCompoundsPerYear, months)
        val later = Growth.of(terms.amount, factor(terms.months))
        return Worked(
            headline = CalculatorLine(CalculatorPart.PRICE_LATER, later),
            putIn = CalculatorLine(CalculatorPart.PRICE_NOW, terms.amount),
            gained = CalculatorLine(CalculatorPart.RISE, later - terms.amount),
            years =
                terms.yearEnds().map {
                    CalculatorYear(it, terms.amount, Growth.of(terms.amount, factor(it)) - terms.amount)
                },
            extras =
                listOf(CalculatorLine(CalculatorPart.BUYS_THEN, Growth.shareOf(terms.amount, factor(terms.months)))),
        )
    }

    private companion object {
        /** The loan engine wants an account and a first date; neither changes an amount. */
        const val TRIAL = "calculator"
        const val ANY_DAY = "2000-01-01"
    }
}
