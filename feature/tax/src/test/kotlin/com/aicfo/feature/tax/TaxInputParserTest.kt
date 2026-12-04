package com.aicfo.feature.tax

import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Typed rupees to the paise AI-TAX reads (MNY-001).
 *
 * Why:  the factor of a hundred has one definition, here, and an absurd paste must not overflow a
 *       `Long` on the way to the engine. Both are boundary questions, so the boundaries are tested.
 * What: digits kept, junk dropped, the length cap, blank as zero, exact conversion.
 * Result: what the user typed is what the engine sees.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
class TaxInputParserTest {
    @Test
    fun `only digits survive`() {
        assertEquals("1800000", TaxInputParser.digits("₹ 18,00,000"))
        assertEquals("", TaxInputParser.digits("abc"))
    }

    @Test
    fun `input longer than the cap is cut, not overflowed`() {
        val typed = "9".repeat(30)

        val digits = TaxInputParser.digits(typed)

        assertEquals(TaxInputParser.MAX_DIGITS, digits.length)
        assertEquals(Money(99_999_999_999L * 100L), TaxInputParser.rupeesToMoney(digits))
    }

    @Test
    fun `rupees become paise exactly`() {
        assertEquals(Money(18_00_000_00L), TaxInputParser.rupeesToMoney("1800000"))
        assertEquals(Money(100L), TaxInputParser.rupeesToMoney("1"))
    }

    @Test
    fun `a blank field is zero`() {
        assertEquals(Money.ZERO, TaxInputParser.rupeesToMoney(""))
    }
}
