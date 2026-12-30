package com.aicfo.core.model

import com.aicfo.core.model.DueDates.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests [DueDates] against dates worked out by hand (ADR-0097). Changelog: 2026-12-30 — Created. */
class DueDatesTest {
    @Test
    fun `a bill first due in December is due in January and February too`() {
        val rent = DueDates(day("2026-12-05"), Repeat.Months(1))

        assertEquals(listOf(day("2027-01-05")), rent.between(day("2027-01-01"), day("2027-01-31")))
        assertEquals(listOf(day("2027-02-05")), rent.between(day("2027-02-01"), day("2027-02-28")))
    }

    @Test
    fun `the 31st comes back after a short month`() {
        val dates = DueDates(day("2027-01-31"), Repeat.Months(1)).between(day("2027-02-01"), day("2027-03-31"))

        assertEquals(listOf(day("2027-02-28"), day("2027-03-31")), dates)
    }

    @Test
    fun `nothing is due before the first date`() {
        val insurance = DueDates(day("2027-03-10"), Repeat.Months(1))

        assertTrue(insurance.between(day("2027-02-01"), day("2027-02-28")).isEmpty())
    }

    @Test
    fun `counting back finds the dates before the first one`() {
        val rent = DueDates(day("2027-01-05"), Repeat.Months(1))

        assertEquals(
            listOf(day("2026-11-05"), day("2026-12-05"), day("2027-01-05")),
            rent.around(day("2026-11-01"), day("2027-01-31")),
        )
    }

    @Test
    fun `a window wholly before the first date still finds its dates`() {
        val rent = DueDates(day("2027-06-05"), Repeat.Months(1))

        assertEquals(listOf(day("2027-01-05")), rent.around(day("2027-01-01"), day("2027-01-31")))
    }

    @Test
    fun `weekly, every 28 days, yearly and the last working day`() {
        val year = day("2027-01-01") to day("2027-12-31")

        assertEquals(5, DueDates(day("2027-01-01"), Repeat.Days(7)).between(year.first, day("2027-01-31")).size)
        assertEquals(
            listOf(day("2027-01-20"), day("2027-02-17")),
            DueDates(day("2026-12-23"), Repeat.Days(28)).between(year.first, day("2027-02-28")),
        )
        assertEquals(
            listOf(day("2027-04-02")),
            DueDates(day("2025-04-02"), Repeat.Months(12)).between(year.first, year.second),
        )
        // 31 January 2027 is a Sunday.
        assertEquals(
            listOf(day("2027-01-29")),
            DueDates(day("2026-12-31"), Repeat.LastWorkingDay).between(year.first, day("2027-01-31")),
        )
    }

    @Test
    fun `a cycle of no length is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Repeat.Days(0) }
        assertThrows(IllegalArgumentException::class.java) { Repeat.Months(0) }
    }

    private fun day(iso: String): LocalDate = LocalDate.parse(iso)
}
