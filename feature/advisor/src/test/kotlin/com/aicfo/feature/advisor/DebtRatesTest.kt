package com.aicfo.feature.advisor

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Basis points as the percent a person reads (MNY-002).
 *
 * Why:  a factor of a hundred in the wrong place shows a 42% card as 0.42% or 4200%, and nothing
 *       else on the screen would look wrong. The boundaries are where that slips.
 * What: whole percents, one decimal, two decimals, zero, and a leading-zero fraction.
 * Result: the rate on screen is the rate on file.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 */
class DebtRatesTest {
    @Test
    fun `a whole percent has no decimals`() {
        assertEquals("42", DebtRates.percentText(4_200))
        assertEquals("9", DebtRates.percentText(900))
    }

    @Test
    fun `a rate with one significant decimal shows one`() {
        assertEquals("10.5", DebtRates.percentText(1_050))
    }

    @Test
    fun `a rate with two significant decimals shows both`() {
        assertEquals("8.99", DebtRates.percentText(899))
    }

    @Test
    fun `a fraction under ten keeps its leading zero`() {
        assertEquals("8.05", DebtRates.percentText(805))
    }

    @Test
    fun `zero and sub-percent rates are written plainly`() {
        assertEquals("0", DebtRates.percentText(0))
        assertEquals("0.5", DebtRates.percentText(50))
        assertEquals("0.01", DebtRates.percentText(1))
    }
}
