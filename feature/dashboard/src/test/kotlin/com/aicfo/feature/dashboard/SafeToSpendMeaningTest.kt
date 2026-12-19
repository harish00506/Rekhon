package com.aicfo.feature.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The hero's meaning line reads the period from the result, or says nothing (ADR-0085 rule A).
 * Why:  a wrong "until" date under the headline would be worse than no line, so every shape that is
 *       not two ISO dates must give `null`.
 * Changelog: 2026-12-19 — Created for the fourth Home review.
 */
class SafeToSpendMeaningTest {
    /** Input: the repository's own window. Output: its end date. */
    @Test
    fun `a month window gives its last day`() {
        assertEquals("2026-12-31", SafeToSpendMeaning.periodEnd("2026-12-01..2026-12-31"))
    }

    /** Input: a window that crosses a year. Output: the later date. */
    @Test
    fun `a window across a year end gives the later date`() {
        assertEquals("2027-01-14", SafeToSpendMeaning.periodEnd("2026-12-15..2027-01-14"))
    }

    /** Input: no window. Output: no line. */
    @Test
    fun `no window gives no line`() {
        assertNull(SafeToSpendMeaning.periodEnd(null))
        assertNull(SafeToSpendMeaning.periodEnd(""))
    }

    /** Input: windows in other shapes. Output: no line, never a guess. */
    @Test
    fun `anything but two ISO dates gives no line`() {
        assertNull(SafeToSpendMeaning.periodEnd("2026-12"))
        assertNull(SafeToSpendMeaning.periodEnd("this month"))
        assertNull(SafeToSpendMeaning.periodEnd("2026-12-01.."))
        assertNull(SafeToSpendMeaning.periodEnd("..2026-12-31"))
        assertNull(SafeToSpendMeaning.periodEnd("2026-12-01..2026-12-31..2027-01-31"))
        assertNull(SafeToSpendMeaning.periodEnd("2026-12-01 .. 2026-12-31"))
    }
}
