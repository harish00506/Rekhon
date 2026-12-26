package com.aicfo.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Headline figures to the nearest rupee (ADR-0085; MNY-001, CLAUDE.md §3 HALF_EVEN).
 *
 * Why:  money math is held to 100% coverage, and this is the one place a displayed amount is ever
 *       rounded. Half-even is the project's rule, so the ties are where it must be pinned — a
 *       half-up implementation would pass every other case and still be wrong on exactly half of
 *       the ₹x.50 figures.
 * What: whole amounts, below and above a half, both kinds of tie, negatives, a negative that rounds
 *       to nothing, zero, lakh/crore grouping, and the `Long` extremes.
 * Result: the headline shows the rupee figure the paise amount rounds to, and nothing else.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
class MoneyWholeFormatTest {
    @Test
    fun `a whole amount loses only its zero paise`() {
        assertEquals("₹34,600", MoneyFormatter.formatWhole(Money(34_600_00L), AppCurrency.INR))
    }

    @Test
    fun `under half rounds down and over half rounds up`() {
        assertEquals("₹10", MoneyFormatter.formatWhole(Money(10_49L), AppCurrency.INR))
        assertEquals("₹11", MoneyFormatter.formatWhole(Money(10_51L), AppCurrency.INR))
    }

    @Test
    fun `an exact half goes to the even rupee`() {
        assertEquals("₹10", MoneyFormatter.formatWhole(Money(10_50L), AppCurrency.INR))
        assertEquals("₹12", MoneyFormatter.formatWhole(Money(11_50L), AppCurrency.INR))
        assertEquals("₹0", MoneyFormatter.formatWhole(Money(50L), AppCurrency.INR))
    }

    @Test
    fun `a negative keeps its minus before the rupee sign`() {
        assertEquals("-₹1,23,457", MoneyFormatter.formatWhole(Money(-1_23_456_78L), AppCurrency.INR))
        assertEquals("-₹12", MoneyFormatter.formatWhole(Money(-11_50L), AppCurrency.INR))
    }

    @Test
    fun `a negative that rounds to nothing shows no sign`() {
        assertEquals("₹0", MoneyFormatter.formatWhole(Money(-40L), AppCurrency.INR))
        assertEquals("₹0", MoneyFormatter.formatWhole(Money.ZERO, AppCurrency.INR))
    }

    @Test
    fun `lakhs and crores group two, two, three`() {
        assertEquals("₹1,00,000", MoneyFormatter.formatWhole(Money(1_00_000_00L), AppCurrency.INR))
        assertEquals("₹12,34,56,789", MoneyFormatter.formatWhole(Money(12_34_56_789_00L), AppCurrency.INR))
        assertEquals("₹999", MoneyFormatter.formatWhole(Money(999_00L), AppCurrency.INR))
    }

    @Test
    fun `the Long extremes do not overflow`() {
        assertEquals("₹92,23,37,20,36,85,47,758", MoneyFormatter.formatWhole(Money(Long.MAX_VALUE), AppCurrency.INR))
        assertEquals("-₹92,23,37,20,36,85,47,758", MoneyFormatter.formatWhole(Money(Long.MIN_VALUE), AppCurrency.INR))
    }
}
