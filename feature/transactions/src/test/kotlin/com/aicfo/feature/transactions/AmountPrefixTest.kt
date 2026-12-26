package com.aicfo.feature.transactions

import androidx.compose.ui.text.AnnotatedString
import com.aicfo.core.model.AppCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The amount hero's drawn currency sign (2026-12-11).
 *
 * Why:  the sign is display-only. If the offset mapping is off by one, the caret lands inside the
 *       sign or past the last digit, and a tap can put the cursor somewhere the user cannot type.
 * What: the transformed text, and both offset directions, including the clamps at each end.
 * Result: a broken mapping fails here, not on someone's phone.
 * Changelog: 2026-12-11 — Created.
 *            2026-12-26 — Dollars; every sign is one character now (ADR-0093).
 */
class AmountPrefixTest {
    private val prefix = AmountPrefix(AppCurrency.INR)

    @Test
    fun `an empty field shows nothing, so the placeholder carries the sign`() {
        val out = prefix.filter(AnnotatedString(""))

        assertEquals("", out.text.text)
        assertEquals(0, out.offsetMapping.originalToTransformed(0))
        assertEquals(0, out.offsetMapping.transformedToOriginal(0))
    }

    @Test
    fun `a typed amount is drawn behind the sign`() {
        assertEquals("₹1,250.5", prefix.filter(AnnotatedString("1250.5")).text.text)
    }

    @Test
    fun `every typed position moves right by the sign's length`() {
        val mapping = prefix.filter(AnnotatedString("250")).offsetMapping

        assertEquals(1, mapping.originalToTransformed(0))
        assertEquals(4, mapping.originalToTransformed(3))
    }

    @Test
    fun `a tap on the sign puts the caret before the first digit, and never past the last`() {
        val mapping = prefix.filter(AnnotatedString("250")).offsetMapping

        assertEquals(0, mapping.transformedToOriginal(0))
        assertEquals(0, mapping.transformedToOriginal(1))
        assertEquals(2, mapping.transformedToOriginal(3))
        assertEquals(3, mapping.transformedToOriginal(4))
        assertEquals(3, mapping.transformedToOriginal(99))
    }

    @Test
    fun `dollars get their own sign and commas`() {
        val drawn = AmountPrefix(AppCurrency.USD).filter(AnnotatedString("1250000.5"))

        assertEquals("$1,250,000.5", drawn.text.text)
        assertEquals("1250000.5".length, drawn.offsetMapping.transformedToOriginal(drawn.text.length))
    }

    /** Commas are drawn after the sign, and every cursor position still maps back to itself. */
    @Test
    fun `a long amount is grouped and the cursor still lands on the right digit`() {
        val drawn = prefix.filter(AnnotatedString("125000.5"))

        assertEquals("₹1,25,000.5", drawn.text.text)
        (0.."125000.5".length).forEach { at ->
            assertEquals(at, drawn.offsetMapping.transformedToOriginal(drawn.offsetMapping.originalToTransformed(at)))
        }
        (0..drawn.text.length).forEach { at ->
            assertTrue(drawn.offsetMapping.transformedToOriginal(at) in 0.."125000.5".length)
        }
    }
}
