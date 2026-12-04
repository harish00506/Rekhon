package com.aicfo.feature.dashboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * When the forecast chart draws the buffer line (UI audit 2026-12-03).
 *
 * Why:  a buffer far below the forecast squashed the whole band into the top of the chart to reach
 *       a line nothing touched. The chart now draws it only when the forecast comes near; this pins
 *       the rule at its boundary so a later "simplification" cannot bring the squashed chart back.
 * What: [bufferNearBand] inside, at, just below and far below the band.
 * Result: the rule's edge is exactly half the band's height under its floor.
 * Changelog: 2026-12-03 — Created for the UI audit.
 */
class ReportsChartsTest {
    /** Input: a buffer inside the band. Output: asserts it is drawn. */
    @Test
    fun `a buffer inside the band is drawn`() {
        assertTrue(bufferNearBand(buffer = 60_000, bandLow = 50_000, bandHigh = 70_000))
    }

    /** Input: a buffer exactly half the band's height below its floor. Output: asserts it is drawn. */
    @Test
    fun `a buffer at the edge is still drawn`() {
        assertTrue(bufferNearBand(buffer = 40_000, bandLow = 50_000, bandHigh = 70_000))
    }

    /** Input: a buffer one paisa past the edge. Output: asserts it is left out. */
    @Test
    fun `a buffer just past the edge is left out`() {
        assertFalse(bufferNearBand(buffer = 39_999, bandLow = 50_000, bandHigh = 70_000))
    }

    /** Input: the walk-through's case, ₹5,000 under a ₹52,700–₹74,150 band. Output: asserts it is left out. */
    @Test
    fun `a buffer far below the forecast is left out`() {
        assertFalse(bufferNearBand(buffer = 5_000_00, bandLow = 52_700_00, bandHigh = 74_150_00))
    }

    /** Input: a flat band (no height) with the buffer at its level. Output: asserts it is drawn. */
    @Test
    fun `a flat band still shows a buffer at its level`() {
        assertTrue(bufferNearBand(buffer = 50_000, bandLow = 50_000, bandHigh = 50_000))
    }
}
