package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Compound growth, exact enough to round once at the end (MNY-001, MNY-002, P-08).
 *
 * Why:  `(1+i)^n` is a factor and not an amount, so `Money` cannot hold it, and a `Double` would differ
 *       between phones. It is a `BigDecimal` at a fixed precision, as the loan engine's EMI is, and it
 *       becomes whole paise in one rounding.
 * Result: the three factors every calculator is built from. Changelog: 2027-01-02 — Created.
 */
internal object Growth {
    /** Input: [rateBps] — a year; [periods] — in a year. Output: one period's rate as a fraction. */
    fun rate(
        rateBps: Int,
        periods: Int,
    ): BigDecimal = BigDecimal.valueOf(rateBps.toLong()).divide(BigDecimal.valueOf(BPS_PER_UNIT * periods), CONTEXT)

    /** Input: [rate] — of one period; [count] — of periods. Output: what 1 becomes. */
    fun factor(
        rate: BigDecimal,
        count: Int,
    ): BigDecimal = BigDecimal.ONE.add(rate).pow(count, CONTEXT)

    /**
     * What 1 becomes after any number of months.
     * Why:    a deposit that adds interest quarterly has whole quarters and then a part of one; banks pay
     *         simple interest on that part. Input: [rateBps]; [periods] — a year; [months]. Output: the factor.
     */
    fun after(
        rateBps: Int,
        periods: Int,
        months: Int,
    ): BigDecimal {
        val monthsPerPeriod = MONTHS_PER_YEAR / periods
        val rest = BigDecimal.valueOf((months % monthsPerPeriod).toLong())
        return factor(rate(rateBps, periods), months / monthsPerPeriod)
            .multiply(BigDecimal.ONE.add(rate(rateBps, MONTHS_PER_YEAR).multiply(rest)), CONTEXT)
    }

    /** Input: [rateBps]; [months]. Output: what 1 put in at the start of each month has become. */
    fun ofMonthly(
        rateBps: Int,
        months: Int,
    ): BigDecimal {
        if (rateBps == 0) return BigDecimal.valueOf(months.toLong())
        val monthly = rate(rateBps, MONTHS_PER_YEAR)
        return factor(monthly, months).subtract(BigDecimal.ONE)
            .divide(monthly, CONTEXT)
            .multiply(BigDecimal.ONE.add(monthly), CONTEXT)
    }

    /** Input: [money]; [factor]. Output: the product, half-even to the paisa. */
    fun of(
        money: Money,
        factor: BigDecimal,
    ): Money = rounded(BigDecimal.valueOf(money.minor).multiply(factor, CONTEXT), RoundingMode.HALF_EVEN)

    /** Input: [money]; [factor] — not zero. Output: the quotient, half-even to the paisa. */
    fun shareOf(
        money: Money,
        factor: BigDecimal,
    ): Money = rounded(quotient(money, factor), RoundingMode.HALF_EVEN)

    /** Input: [money]; [factor] — not zero. Output: the quotient, so that [factor] of them is never short. */
    fun shareRoundedUp(
        money: Money,
        factor: BigDecimal,
    ): Money = rounded(quotient(money, factor), RoundingMode.CEILING)

    /**
     * A bond's price per 1 of face value.
     * Result: every payment still to come, counted at the rate a buyer wants. Input: [paid], [wanted] — of one
     *         period; [count] — of payments. Output: the factor.
     */
    fun bondPrice(
        paid: BigDecimal,
        wanted: BigDecimal,
        count: Int,
    ): BigDecimal {
        if (wanted.signum() == 0) return BigDecimal.ONE.add(paid.multiply(BigDecimal.valueOf(count.toLong())))
        val later = BigDecimal.ONE.divide(factor(wanted, count), CONTEXT)
        return BigDecimal.ONE.subtract(later).multiply(paid).divide(wanted, CONTEXT).add(later)
    }

    private fun quotient(
        money: Money,
        factor: BigDecimal,
    ): BigDecimal = BigDecimal.valueOf(money.minor).divide(factor, CONTEXT)

    private fun rounded(
        exact: BigDecimal,
        mode: RoundingMode,
    ): Money = Money(exact.setScale(0, mode).longValueExact())

    const val MONTHS_PER_YEAR = 12
    private const val BPS_PER_UNIT = 10_000L

    /** Part of the engine's version: a new precision can change an old answer. */
    private val CONTEXT: MathContext = MathContext.DECIMAL128
}
