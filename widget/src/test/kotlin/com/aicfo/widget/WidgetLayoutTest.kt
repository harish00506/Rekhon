package com.aicfo.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [WidgetLayout]: what fits at a size and a font scale.
 *
 * Why:  Glance has no screenshot test here (ADR-0024), so clipping is caught by arithmetic or not at
 *       all.
 * What: the two-figure threshold, the gap, and text shrinking by height and by width.
 * Result: a change that would cut a figure at the smallest size fails the build.
 * Changelog: 2026-12-27 — Created (design-skill pass).
 */
class WidgetLayoutTest {
    /** Input: heights either side of 102dp. Output: net worth only where both figures fit. */
    @Test
    fun `net worth is drawn only where both figures fit`() {
        assertFalse(layout(height = 70).showNetWorth)
        assertFalse(layout(height = 101).showNetWorth)
        assertTrue(layout(height = 102).showNetWorth)
    }

    /** Input: a two-row widget at 200% font. Output: the taller text leaves no room for both. */
    @Test
    fun `a large font needs more room for both`() {
        assertTrue(layout(height = 130).showNetWorth)
        assertFalse(layout(height = 130, fontScale = 2f).showNetWorth)
        assertTrue(layout(height = 200, fontScale = 2f).showNetWorth)
    }

    /** Input: just enough and plenty of height. Output: a gap between 4dp and 8dp. */
    @Test
    fun `the gap uses what room there is`() {
        assertEquals(4.dp, layout(height = 102).gap)
        assertEquals(8.dp, layout(height = 300).gap)
    }

    /** Input: an ordinary figure at the smallest size. Output: full size, nothing shrinks. */
    @Test
    fun `an ordinary figure keeps its size at the smallest widget`() {
        assertEquals(22f, layout(height = 70).fit("₹34,600.00", 22f).value, 0f)
    }

    /** Input: a crore-sized figure. Output: smaller, and its estimated width is inside the padding. */
    @Test
    fun `a long figure shrinks to one line`() {
        val text = "-₹1,23,45,678.00"
        val size = layout(height = 130).fit(text, 22f).value

        assertTrue(size < 22f)
        assertTrue(text.length * 0.6f * size <= 180f - 24f + 0.01f)
    }

    /** Input: 200% font at 70dp. Output: label and figure together stay inside the height. */
    @Test
    fun `a large font at the smallest height still fits`() {
        val layout = layout(height = 70, width = 400, fontScale = 2f)
        val factor = layout.fit("₹1", 22f).value / 22f

        assertTrue(46f * 2f * factor <= 70f - 16f + 0.01f)
    }

    /** Input: no size at all. Output: half size, never zero or a crash. */
    @Test
    fun `an empty size does not collapse the text`() {
        assertEquals(11f, layout(height = 0, width = 0).fit("₹1", 22f).value, 0f)
    }

    /** Result: a layout. Input: [height], [width] in dp; [fontScale]. Output: [WidgetLayout]. */
    private fun layout(
        height: Int,
        width: Int = 180,
        fontScale: Float = 1f,
    ) = WidgetLayout(DpSize(width.dp, height.dp), fontScale)
}
