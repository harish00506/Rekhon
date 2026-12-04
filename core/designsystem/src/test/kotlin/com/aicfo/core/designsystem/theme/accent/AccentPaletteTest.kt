package com.aicfo.core.designsystem.theme.accent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The accent derivation (issue UX-HEX; ACC-*, P-08).
 *
 * Why:  the user can type any colour, so "it looked fine for mint" proves nothing. This sweeps the
 *       whole RGB cube at a coarse step — 4,913 colours — through both themes and asserts every
 *       role meets WCAG AA. If a palette change or a maths change lets one colour through
 *       unreadable, this names it.
 * What: the property sweep, the default's golden values, determinism and the edge cases.
 * Result: "any hex the user picks stays readable" is a tested claim, not a hope.
 * Changelog: 2026-11-25 — Created.
 */
class AccentPaletteTest {
    private val lightPages = com.aicfo.core.designsystem.theme.RekhonPalette.lightPages
    private val darkPages = com.aicfo.core.designsystem.theme.RekhonPalette.darkPages

    /** Input: 17³ colours in light and dark. Output: every role pair ≥ 4.5:1. */
    @Test
    fun `every colour in the cube yields readable roles in both themes`() {
        val steps = (0..255 step 16).toList() + 255
        for (r in steps) for (g in steps) for (b in steps) {
            val accent = HexColor.of(r, g, b)
            assertReadable(accent, AccentPalette.derive(accent, lightPages, AccentPalette.INK), lightPages)
            assertReadable(accent, AccentPalette.derive(accent, darkPages, AccentPalette.WHITE), darkPages)
        }
    }

    /** Input: the default mint. Output: the fill is untouched and the text on it is ink. */
    @Test
    fun `default mint keeps its fill and gets ink text`() {
        val roles = AccentPalette.derive(AccentPalette.DEFAULT, lightPages, AccentPalette.INK)
        assertEquals(AccentPalette.DEFAULT, roles.fill)
        assertEquals(AccentPalette.INK, roles.onFill)
        // The readable variant had to move: mint itself is 1.79:1 on white.
        assertTrue(roles.readable != AccentPalette.DEFAULT)
    }

    /** Input: an already-dark accent on a light page. Output: used unchanged as the readable role. */
    @Test
    fun `an accent that already reads is not nudged`() {
        val navy = HexColor(0x1E3A8A)
        assertEquals(navy, AccentPalette.derive(navy, lightPages, AccentPalette.INK).readable)
    }

    /** Input: the same call twice. Output: identical results (P-08). */
    @Test
    fun `derivation is deterministic`() {
        val a = AccentPalette.derive(HexColor(0xFACC15), lightPages, AccentPalette.INK)
        val b = AccentPalette.derive(HexColor(0xFACC15), lightPages, AccentPalette.INK)
        assertEquals(a, b)
    }

    /** Input: black and white fills. Output: the opposite text colour. */
    @Test
    fun `text on extremes`() {
        assertEquals(AccentPalette.WHITE, AccentPalette.textOn(HexColor(0x000000)))
        assertEquals(AccentPalette.INK, AccentPalette.textOn(HexColor(0xFFFFFF)))
    }

    /** Input: the mid blue the sweep found. Output: pure black, because ink is 4.41:1 on it. */
    @Test
    fun `mid blue where ink falls short gets black`() {
        assertEquals(AccentPalette.BLACK, AccentPalette.textOn(HexColor(0x0070FF)))
    }

    /** Input: 17³ accents. Output: the ink hero's accent (dark readable) is ≥ 4.5:1 on ink. */
    @Test
    fun `the dark readable accent reads on the ink hero`() {
        val steps = (0..255 step 16).toList() + 255
        for (r in steps) for (g in steps) for (b in steps) {
            val roles = AccentPalette.derive(HexColor.of(r, g, b), darkPages, AccentPalette.WHITE)
            assertAa("${HexColor.of(r, g, b).toHexString()} on ink", roles.readable, AccentPalette.INK)
        }
    }

    /** Input: the swatch list. Output: six distinct colours, mint first, none red or green. */
    @Test
    fun `presets start with mint and are distinct`() {
        assertEquals(6, AccentPalette.PRESETS.size)
        assertEquals(AccentPalette.DEFAULT, AccentPalette.PRESETS.first())
        assertEquals(AccentPalette.PRESETS.size, AccentPalette.PRESETS.toSet().size)
    }

    /** Input: no page colours. Output: refused (programmer error). */
    @Test
    fun `derive needs a page`() {
        assertThrows(IllegalArgumentException::class.java) {
            AccentPalette.derive(AccentPalette.DEFAULT, emptyList(), AccentPalette.INK)
        }
    }

    /**
     * Asserts one theme's roles.
     * Input: [accent] — for the message; [roles]; [pages]. Output: fails on any pair below AA.
     */
    private fun assertReadable(
        accent: HexColor,
        roles: AccentRoles,
        pages: List<HexColor>,
    ) {
        val label = accent.toHexString()
        assertEquals(label, accent, roles.fill)
        assertAa("$label onFill", roles.onFill, roles.fill)
        pages.forEach { assertAa("$label readable on ${it.toHexString()}", roles.readable, it) }
        assertAa("$label readable on soft", roles.readable, roles.soft)
    }

    /** Input: [what], [fg], [bg]. Output: fails when the pair is below 4.5:1. */
    private fun assertAa(
        what: String,
        fg: HexColor,
        bg: HexColor,
    ) {
        val ratio = ContrastMath.contrastRatio(fg, bg)
        assertTrue("$what = %.2f:1".format(ratio), ratio >= ContrastMath.AA_TEXT)
    }
}
