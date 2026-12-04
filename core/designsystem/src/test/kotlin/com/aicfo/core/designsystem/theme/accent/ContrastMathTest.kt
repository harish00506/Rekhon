package com.aicfo.core.designsystem.theme.accent

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The WCAG arithmetic (ACC-*).
 *
 * Why:  every derived accent role is only as readable as this maths is right. The expected values
 *       are the published WCAG reference points (black/white 21:1, identical 1:1, #767676 on
 *       white 4.54:1) plus the design's own pairs.
 * What: luminance end points, known ratios, symmetry, and the mix function's boundaries.
 * Result: a formula error fails here before it can mislead the palette tests.
 * Changelog: 2026-11-25 — Created.
 */
class ContrastMathTest {
    private val black = HexColor(0x000000)
    private val white = HexColor(0xFFFFFF)

    /** Input: black and white. Output: luminance 0 and 1. */
    @Test
    fun `luminance end points`() {
        assertEquals(0.0, ContrastMath.relativeLuminance(black), 1e-9)
        assertEquals(1.0, ContrastMath.relativeLuminance(white), 1e-9)
    }

    /** Input: reference pairs. Output: the published ratios. */
    @Test
    fun `known ratios`() {
        assertEquals(21.0, ContrastMath.contrastRatio(black, white), 1e-9)
        assertEquals(1.0, ContrastMath.contrastRatio(HexColor(0x2DD4BF), HexColor(0x2DD4BF)), 1e-9)
        // WebAIM: #767676 on white is 4.54:1 — the classic "just passes AA" grey.
        assertEquals(4.54, ContrastMath.contrastRatio(HexColor(0x767676), white), 0.01)
        // The design's mint on white is 1.86:1 — why a readable variant is needed at all.
        assertEquals(1.86, ContrastMath.contrastRatio(HexColor(0x2DD4BF), white), 0.01)
        // Slate Dark on Slate BG is 17.06:1.
        assertEquals(17.06, ContrastMath.contrastRatio(HexColor(0x0F172A), HexColor(0xF8FAFC)), 0.01)
    }

    /** Input: a pair both ways round. Output: the same ratio. */
    @Test
    fun `ratio is symmetric`() {
        val a = HexColor(0x123456)
        val b = HexColor(0xFEDCBA)
        assertEquals(ContrastMath.contrastRatio(a, b), ContrastMath.contrastRatio(b, a), 1e-12)
    }

    /** Input: fractions 0, 1, 0.5 and out of range. Output: the ends, the midpoint, clamped. */
    @Test
    fun `mix boundaries`() {
        val a = HexColor(0x000000)
        val b = HexColor(0xFF0080)
        assertEquals(a, ContrastMath.mix(a, b, 0.0))
        assertEquals(b, ContrastMath.mix(a, b, 1.0))
        assertEquals(HexColor.of(128, 0, 64), ContrastMath.mix(a, b, 0.5))
        assertEquals(a, ContrastMath.mix(a, b, -3.0))
        assertEquals(b, ContrastMath.mix(a, b, 7.0))
    }
}
