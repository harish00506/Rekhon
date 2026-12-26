package com.aicfo.core.designsystem.component

import androidx.compose.ui.text.AnnotatedString
import com.aicfo.core.model.AppCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The amount field's commas and cursor (UX review 2026-12-24).
 * Changelog: 2026-12-24 — Created.
 */
class CfoAmountFieldTest {
    /** Result: how [typed] is drawn. Input: [typed]; [currency]. Output: [String]. */
    private fun shown(
        typed: String,
        currency: AppCurrency = AppCurrency.INR,
    ): String = AmountGrouping(currency).filter(AnnotatedString(typed)).text.text

    @Test
    fun `amounts are grouped the Indian way as they are typed`() {
        mapOf(
            "" to "",
            "-" to "-",
            "500" to "500",
            "4500000" to "45,00,000",
            "-18240" to "-18,240",
            "1234567.5" to "12,34,567.5",
            "1000." to "1,000.",
            ".5" to ".5",
        ).forEach { (typed, expected) -> assertEquals(expected, shown(typed)) }
    }

    @Test
    fun `dollars are grouped in threes, and a pasted dollar sign is dropped`() {
        assertEquals("-4,500,000.5", shown("-4500000.5", AppCurrency.USD))
        assertEquals("4500000.50", plainAmountText("$4,500,000.50"))
    }

    @Test
    fun `text that is not a number is shown as typed`() {
        assertEquals("12ab34", shown("12ab34"))
    }

    @Test
    fun `the cursor maps both ways at every position`() {
        listOf("", "-", "4500000", "-18240.25").forEach { typed ->
            val drawn = AmountGrouping(AppCurrency.INR).filter(AnnotatedString(typed))
            (0..typed.length).forEach { offset ->
                val there = drawn.offsetMapping.originalToTransformed(offset)
                assertEquals("$typed at $offset", offset, drawn.offsetMapping.transformedToOriginal(there))
            }
            assertEquals(drawn.text.length, drawn.offsetMapping.originalToTransformed(typed.length))
        }
    }

    @Test
    fun `a pasted amount loses its sign, commas and spaces`() {
        assertEquals("4500000.50", plainAmountText("₹ 45,00,000.50 "))
    }

    /** A field read as digits only drops the paise: with its dot removed, 1250.50 is ₹1,25,050. */
    @Test
    fun `a whole-rupee field drops the paise instead of joining them on`() {
        assertEquals("1250", plainAmountText("₹1,250.50", wholeRupees = true))
        assertEquals("1250.50", plainAmountText("₹1,250.50"))
        assertEquals("", plainAmountText("", wholeRupees = true))
    }

    @Test
    fun `no error reserves no line`() {
        assertNull(fieldError(null))
    }
}
