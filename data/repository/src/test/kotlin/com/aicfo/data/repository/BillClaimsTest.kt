package com.aicfo.data.repository

import com.aicfo.core.model.DueDates
import com.aicfo.core.model.DueDates.Repeat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Tests which due dates [BillClaims] calls paid (ADR-0097). Changelog: 2026-12-30 — Created. */
class BillClaimsTest {
    private val rent = DueDates(day("2026-12-05"), Repeat.Months(1))

    @Test
    fun `an unpaid date stays open and a paid one does not`() {
        assertEquals(listOf(day("2027-01-05")), open(rent))
        assertEquals(emptyList<LocalDate>(), open(rent, "2027-01-05"))
    }

    @Test
    fun `a few days early pays the coming date, even when the last one was never recorded`() =
        assertEquals(emptyList<LocalDate>(), open(rent, "2026-12-30"))

    @Test
    fun `a late payment pays the date it was owed for`() =
        assertEquals(listOf(day("2027-01-05")), open(rent, "2026-12-09"))

    @Test
    fun `two payments in one month pay two dates`() =
        assertEquals(emptyList<LocalDate>(), open(rent, "2026-12-05", "2026-12-28"))

    @Test
    fun `nothing is owed before the first date`() =
        assertEquals(emptyList<LocalDate>(), open(DueDates(day("2027-03-05"), Repeat.Months(1))))

    @Test
    fun `a weekly bill paid a day late does not use up next week`() {
        val milk = DueDates(day("2027-01-01"), Repeat.Days(7))

        assertEquals(
            listOf("2027-01-15", "2027-01-22", "2027-01-29").map(::day),
            BillClaims(
                milk,
            ).unpaid(listOf("2027-01-02", "2027-01-09").map(::day), day("2027-01-09"), day("2027-01-31")),
        )
    }

    /** Result: January's open dates. Input: [dates]; [paidOn] — ISO days. Output: the dates. */
    private fun open(
        dates: DueDates,
        vararg paidOn: String,
    ): List<LocalDate> = BillClaims(dates).unpaid(paidOn.map(::day), day("2027-01-01"), day("2027-01-31"))

    private fun day(iso: String): LocalDate = LocalDate.parse(iso)
}
