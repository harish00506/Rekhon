package com.aicfo.core.designsystem.theme.accent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The hex parser (issue UX-HEX).
 *
 * Why:  this is the gate between what a user types and what the theme draws with; every spelling
 *       people paste from a design tool must land, and everything else must be refused with the
 *       right reason so the screen can say how to fix it.
 * What: every accepted spelling, every refusal reason, the canonical form and the boundaries.
 * Result: a parser regression fails here, not on a user's screen.
 * Changelog: 2026-11-25 — Created.
 */
class HexColorTest {
    /** Input: the six-digit forms. Output: all parse to the same colour. */
    @Test
    fun `accepts six digits with or without hash in any case`() {
        listOf("#2DD4BF", "2DD4BF", "#2dd4bf", "2dD4bF", "  #2DD4BF  ", "# 2DD4BF").forEach {
            assertEquals(it, HexColorParse.Valid(HexColor(0x2DD4BF)), HexColor.parse(it))
        }
    }

    /** Input: CSS shorthand. Output: each digit doubled. */
    @Test
    fun `expands three digit shorthand`() {
        assertEquals(HexColorParse.Valid(HexColor(0xFFAA00)), HexColor.parse("#fa0"))
        assertEquals(HexColorParse.Valid(HexColor(0x000000)), HexColor.parse("000"))
    }

    /** Input: blank strings. Output: EMPTY. */
    @Test
    fun `blank input is EMPTY`() {
        listOf("", "   ", "#", " # ").forEach {
            assertEquals(it, HexColorParse.Invalid(HexColorError.EMPTY), HexColor.parse(it))
        }
    }

    /** Input: wrong lengths, including 8-digit alpha. Output: BAD_LENGTH. */
    @Test
    fun `wrong length is BAD_LENGTH`() {
        listOf("1", "12", "1234", "12345", "1234567", "FF2DD4BF").forEach {
            assertEquals(it, HexColorParse.Invalid(HexColorError.BAD_LENGTH), HexColor.parse(it))
        }
    }

    /** Input: non-hex characters. Output: BAD_CHARACTER, even when the length is also wrong. */
    @Test
    fun `non hex character is BAD_CHARACTER`() {
        listOf("GGGGGG", "#12345Z", "rgb(1,2,3)", "12 456", "teal", "-12345").forEach {
            assertEquals(it, HexColorParse.Invalid(HexColorError.BAD_CHARACTER), HexColor.parse(it))
        }
    }

    /** Input: colours. Output: the canonical upper-case form, zero padded. */
    @Test
    fun `canonical form is upper case and padded`() {
        assertEquals("#2DD4BF", HexColor(0x2DD4BF).toHexString())
        assertEquals("#000000", HexColor(0).toHexString())
        assertEquals("#00000F", HexColor(0xF).toHexString())
        assertEquals("#FFFFFF", HexColor(0xFFFFFF).toHexString())
    }

    /** Input: a parsed string. Output: round-trips through the canonical form. */
    @Test
    fun `canonical form round trips`() {
        val color = (HexColor.parse("#abc") as HexColorParse.Valid).color
        assertEquals(HexColorParse.Valid(color), HexColor.parse(color.toHexString()))
    }

    /** Input: a colour. Output: channels and the opaque ARGB long. */
    @Test
    fun `channels and argb`() {
        val c = HexColor(0x12AB7F)
        assertEquals(0x12, c.red)
        assertEquals(0xAB, c.green)
        assertEquals(0x7F, c.blue)
        assertEquals(0xFF12AB7FL, c.toArgbLong())
    }

    /** Input: out-of-range channels. Output: clamped, never thrown. */
    @Test
    fun `of clamps channels`() {
        assertEquals(HexColor(0xFF00FF), HexColor.of(300, -5, 255))
    }

    /** Input: values outside 24 bits. Output: refused at construction (programmer error). */
    @Test
    fun `constructor rejects more than 24 bits`() {
        assertThrows(IllegalArgumentException::class.java) { HexColor(0x1000000) }
        assertThrows(IllegalArgumentException::class.java) { HexColor(-1) }
    }

    /** Input: stored values, good and damaged. Output: the colour or the fallback. */
    @Test
    fun `parseOr falls back on missing or damaged values`() {
        val fallback = AccentPalette.DEFAULT
        assertEquals(HexColor(0x123456), HexColor.parseOr("#123456", fallback))
        assertEquals(fallback, HexColor.parseOr(null, fallback))
        assertEquals(fallback, HexColor.parseOr("", fallback))
        assertEquals(fallback, HexColor.parseOr("not a colour", fallback))
    }
}
