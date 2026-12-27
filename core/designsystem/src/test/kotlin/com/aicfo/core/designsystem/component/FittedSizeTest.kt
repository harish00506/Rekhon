package com.aicfo.core.designsystem.component

import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * How a headline amount is made to fit.
 * Why:    a figure cut at the card's edge is a wrong number, so the stepping is pinned here.
 * Result: kept when it fits, stepped down when it does not, and never below the floor.
 * Changelog: 2026-12-27 — Created; the test came from Home, where the rule started.
 */
class FittedSizeTest {
    /** Input: sizes that fit, fit when smaller, and never fit. Output: kept, stepped down, floored. */
    @Test
    fun `a figure shrinks only as far as it must`() {
        assertEquals(40.sp, fittedSize(40.sp) { true })
        assertEquals(36f, fittedSize(40.sp) { it.value < 37f }.value, 0.01f)
        assertEquals(12.sp, fittedSize(40.sp) { false })
    }
}
