package com.aicfo.feature.transactions

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The amount hero's drawn rupee sign (2026-12-11).
 *
 * Why:  the sign is display-only. If the offset mapping is off by one, the caret lands inside the
 *       sign or past the last digit, and a tap can put the cursor somewhere the user cannot type.
 * What: the transformed text, and both offset directions, including the clamps at each end.
 * Result: a broken mapping fails here, not on someone's phone.
 * Changelog: 2026-12-11 — Created.
 */
class RupeePrefixTest {
    private val prefix = RupeePrefix("₹")

    @Test
    fun `an empty field shows nothing, so the placeholder carries the sign`() {
        val out = prefix.filter(AnnotatedString(""))

        assertEquals("", out.text.text)
        assertEquals(0, out.offsetMapping.originalToTransformed(0))
        assertEquals(0, out.offsetMapping.transformedToOriginal(0))
    }

    @Test
    fun `a typed amount is drawn behind the sign`() {
        assertEquals("₹1250.5", prefix.filter(AnnotatedString("1250.5")).text.text)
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
    fun `a longer sign shifts by its full length`() {
        val mapping = RupeePrefix("Rs ").filter(AnnotatedString("9")).offsetMapping

        assertEquals("Rs 9", RupeePrefix("Rs ").filter(AnnotatedString("9")).text.text)
        assertEquals(3, mapping.originalToTransformed(0))
        assertEquals(1, mapping.transformedToOriginal(4))
    }
}
