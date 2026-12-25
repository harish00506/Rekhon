package com.aicfo.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The date field's conversions (ADR-0090): a day must come back from the picker as the same day.
 * Changelog: 2026-12-23 — Created with the move to the design system.
 */
class CfoDateFieldTest {
    @Test
    fun `a day survives the trip through the picker`() {
        listOf("2026-12-23", "2024-02-29", "1969-12-31").forEach { day ->
            assertEquals(day, pickerIsoDate(pickerMillis(day)!!))
        }
    }

    @Test
    fun `the calendar offers no day after the last one allowed`() {
        val upTo = DaysUpTo("2026-12-25")

        assertTrue(upTo.isSelectableDate(pickerMillis("2026-12-25")!!))
        assertFalse(upTo.isSelectableDate(pickerMillis("2026-12-26")!!))
        assertTrue("no limit", DaysUpTo(null).isSelectableDate(pickerMillis("2999-01-01")!!))
    }

    @Test
    fun `a blank or impossible day opens the picker on no day`() {
        assertNull(pickerMillis(""))
        assertNull(pickerMillis("2026-02-30"))
    }
}
