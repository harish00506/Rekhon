package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money

/**
 * Every number one calculation runs on.
 * Input:  [kind]; [amount] — invested, borrowed, aimed for, paid monthly or today's price, by kind;
 *         [rateBps] — a year; [months]; [marketRateBps] — bonds only: what new bonds pay today, `null`
 *         while it is the same as [rateBps]; [saved] — goals only: what is already put by.
 * Output: immutable. Changelog: 2027-01-02 — Created.
 */
data class CalculatorTerms(
    val kind: CalculatorKind,
    val amount: Money,
    val rateBps: Int,
    val months: Int,
    val marketRateBps: Int? = null,
    val saved: Money = Money.ZERO,
) {
    /** What new bonds pay: the one given, or the bond's own rate. */
    val newBondRateBps: Int get() = marketRateBps ?: rateBps

    companion object {
        /** Input: [kind]. Output: the terms its calculator opens on with nothing said (`CALC-KB.start`). */
        fun startOf(kind: CalculatorKind): CalculatorTerms =
            CalculatorRules.BUNDLED.starts.getValue(
                kind,
            ).let { CalculatorTerms(kind, it.amount, it.rateBps, it.months) }
    }
}
