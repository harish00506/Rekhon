package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.Money

/**
 * The four calculations about money put away (ADR-0099).
 *
 * Why:  they share [Growth] and differ only in when money goes in and when interest is added.
 * Result: one [Worked] each. Input: [rules] — the payments and compounding a year. Output: the class.
 * Changelog: 2027-01-02 — Created.
 */
internal class InvestmentCalculations(
    private val rules: CalculatorRules,
) {
    /**
     * A bond bought at face value.
     * Why:    its interest is fixed, so when new bonds pay more, a buyer pays less for this one until both
     *         earn the same. Result: interest paid out and not reinvested, and the price today.
     * Input:  [terms] — [CalculatorTerms.months] is whole payment periods. Output: [Worked].
     */
    fun bond(terms: CalculatorTerms): Worked {
        val periodMonths = Growth.MONTHS_PER_YEAR / rules.bondPaymentsPerYear
        val payment = terms.amount.percentOf(terms.rateBps, rules.bondPaymentsPerYear)
        val interest = payment * (terms.months / periodMonths)
        val todayFactor =
            Growth.bondPrice(
                paid = Growth.rate(terms.rateBps, rules.bondPaymentsPerYear),
                wanted = Growth.rate(terms.newBondRateBps, rules.bondPaymentsPerYear),
                count = terms.months / periodMonths,
            )
        return Worked(
            headline = CalculatorLine(CalculatorPart.TOTAL_BACK, terms.amount + interest),
            putIn = CalculatorLine(CalculatorPart.AMOUNT_RETURNED, terms.amount),
            gained = CalculatorLine(CalculatorPart.INTEREST_PAID, interest),
            years = terms.yearEnds().map { CalculatorYear(it, terms.amount, payment * (it / periodMonths)) },
            extras =
                listOf(
                    CalculatorLine(CalculatorPart.YEARLY_INTEREST, terms.amount.percentOf(terms.rateBps)),
                    CalculatorLine(CalculatorPart.PRICE_TODAY, Growth.of(terms.amount, todayFactor)),
                ),
        )
    }

    /** One sum left to compound. Input: [terms]. Output: [Worked]. */
    fun deposit(terms: CalculatorTerms): Worked {
        fun earnedBy(months: Int) =
            Growth.of(terms.amount, Growth.after(terms.rateBps, rules.depositCompoundsPerYear, months)) - terms.amount
        val earned = earnedBy(terms.months)
        return Worked(
            headline = CalculatorLine(CalculatorPart.WORTH_AT_END, terms.amount + earned),
            putIn = CalculatorLine(CalculatorPart.AMOUNT_INVESTED, terms.amount),
            gained = CalculatorLine(CalculatorPart.INTEREST_EARNED, earned),
            years = terms.yearEnds().map { CalculatorYear(it, terms.amount, earnedBy(it)) },
        )
    }

    /** The same sum at the start of every month. Input: [terms]. Output: [Worked]. */
    fun monthly(terms: CalculatorTerms): Worked {
        val years = monthlyYears(terms, terms.amount)
        val end = years.last()
        return Worked(
            headline = CalculatorLine(CalculatorPart.WORTH_AT_END, end.putIn + end.gained),
            putIn = CalculatorLine(CalculatorPart.PAID_IN, end.putIn),
            gained = CalculatorLine(CalculatorPart.GROWTH, end.gained),
            years = years,
        )
    }

    /**
     * What a goal needs every month.
     * Why:    rounded up, because a saving a paisa short does not reach the goal.
     * Result: nothing to set aside once what is saved gets there alone. Input: [terms]. Output: [Worked].
     */
    fun goal(terms: CalculatorTerms): Worked {
        val missing = terms.amount - grownSaving(terms, terms.months)
        val needed =
            if (missing <= Money.ZERO) {
                Money.ZERO
            } else {
                Growth.shareRoundedUp(missing, Growth.ofMonthly(terms.rateBps, terms.months))
            }
        val years = monthlyYears(terms, needed)
        return Worked(
            headline = CalculatorLine(CalculatorPart.MONTHLY_SAVING, needed),
            putIn = CalculatorLine(CalculatorPart.PAID_IN, years.last().putIn),
            gained = CalculatorLine(CalculatorPart.GROWTH, years.last().gained),
            years = years,
        )
    }

    /** Input: [terms]; [monthly] — put in each month, over what is saved. Output: every year end. */
    private fun monthlyYears(
        terms: CalculatorTerms,
        monthly: Money,
    ): List<CalculatorYear> =
        terms.yearEnds().map { months ->
            val putIn = terms.saved + monthly * months
            val worth = grownSaving(terms, months) + Growth.of(monthly, Growth.ofMonthly(terms.rateBps, months))
            CalculatorYear(months, putIn, worth - putIn)
        }

    private fun grownSaving(
        terms: CalculatorTerms,
        months: Int,
    ): Money = Growth.of(terms.saved, Growth.after(terms.rateBps, Growth.MONTHS_PER_YEAR, months))
}
