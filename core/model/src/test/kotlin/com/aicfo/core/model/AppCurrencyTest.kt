package com.aicfo.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests for [AppCurrency] and the dollar half of [MoneyFormatter] (ADR-0093).
 * Why:    the rupee half is pinned by the older tests; these pin that dollars group in threes, round
 *         and mask by the same rules, and never lose a cent.
 * Changelog: 2026-12-26 — Created.
 */
class AppCurrencyTest {
    private fun usd(minor: Long) = MoneyFormatter.format(Money(minor), AppCurrency.USD)

    @Test
    fun `a stored code is read back, and anything else is rupees`() {
        AppCurrency.entries.forEach { assertEquals(it, AppCurrency.fromCode(it.code)) }
        listOf(null, "", "usd", "EUR").forEach { assertEquals(AppCurrency.INR, AppCurrency.fromCode(it)) }
    }

    @Test
    fun `dollars group in threes at every boundary`() {
        mapOf(
            0L to "$0.00",
            1L to "$0.01",
            999_99L to "$999.99",
            1_000_00L to "$1,000.00",
            123_456_78L to "$123,456.78",
            1_234_567_89L to "$1,234,567.89",
            -1_234_50L to "-$1,234.50",
        ).forEach { (minor, expected) -> assertEquals(expected, usd(minor)) }
    }

    @Test
    fun `dollars survive the Long extremes`() {
        assertEquals("$92,233,720,368,547,758.07", usd(Long.MAX_VALUE))
        assertEquals("-$92,233,720,368,547,758.08", usd(Long.MIN_VALUE))
    }

    @Test
    fun `whole dollars round half-even and never show a signed zero`() {
        mapOf(1_234_50L to "$1,234", 1_235_50L to "$1,236", -40L to "$0", -123_456_78L to "-$123,457")
            .forEach { (minor, expected) ->
                assertEquals(expected, MoneyFormatter.formatWhole(Money(minor), AppCurrency.USD))
            }
    }

    @Test
    fun `the dollar mask keeps the sign and hides the size`() {
        assertEquals("$•••••••", MoneyFormatter.mask(Money(1), AppCurrency.USD))
        assertEquals("-$•••••••", MoneyFormatter.mask(Money(-99_999_999), AppCurrency.USD))
    }

    @Test
    fun `every formatted amount reads back exactly, in every currency`() {
        val amounts = listOf(0L, 1L, -1L, 99L, 100_000_00L, -123_456_78L, Long.MAX_VALUE, Long.MIN_VALUE)
        AppCurrency.entries.forEach { currency ->
            amounts.map(::Money).forEach { money ->
                assertEquals(money, MoneyFormatter.parse(MoneyFormatter.format(money, currency)))
            }
        }
    }

    @Test
    fun `plain text has two decimals and no decoration, and other signs are refused`() {
        assertEquals("1234567.50", MoneyFormatter.plain(Money(1_234_567_50)))
        assertEquals("-0.05", MoneyFormatter.plain(Money(-5)))
        assertNull(MoneyFormatter.parse("€5"))
    }
}
