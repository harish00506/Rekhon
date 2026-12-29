package com.aicfo.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * When a salary arrives (ADR-0094).
 * Why:  a payday a day out moves money across a month end, so every weekday a month can end on is
 *       pinned here. Changelog: 2026-12-28 — Created for ADR-0094.
 */
class PaydayTest {
    @Test
    fun `a month ending on a weekday is paid on its last day`() {
        assertEquals(LocalDate.of(2026, 12, 31), Payday.LastWorkingDay.dateIn(YearMonth.of(2026, 12)))
    }

    @Test
    fun `a month ending on a weekend is paid on the Friday before`() {
        // 31 Oct 2026 is a Saturday, 31 Jan 2027 a Sunday, 28 Feb 2027 a Sunday.
        assertEquals(LocalDate.of(2026, 10, 30), Payday.LastWorkingDay.dateIn(YearMonth.of(2026, 10)))
        assertEquals(LocalDate.of(2027, 1, 29), Payday.LastWorkingDay.dateIn(YearMonth.of(2027, 1)))
        assertEquals(LocalDate.of(2027, 2, 26), Payday.LastWorkingDay.dateIn(YearMonth.of(2027, 2)))
    }

    @Test
    fun `over ten years it is always a weekday with no later weekday in its month`() {
        generateSequence(YearMonth.of(2024, 1)) { it.plusMonths(1) }.take(120).forEach { month ->
            val payday = Payday.lastWorkingDayOf(month)
            val later = generateSequence(payday.plusDays(1)) { it.plusDays(1) }.takeWhile { it <= month.atEndOfMonth() }
            val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

            assertEquals(month, YearMonth.from(payday))
            assertEquals("$payday is a weekend", false, payday.dayOfWeek in weekend)
            assertEquals("a weekday follows $payday", true, later.all { it.dayOfWeek in weekend })
        }
    }

    @Test
    fun `the next payday counts today and rolls over once it has passed`() {
        val lastDay = LocalDate.of(2026, 12, 31)
        assertEquals(lastDay, Payday.LastWorkingDay.nextOnOrAfter(LocalDate.of(2026, 12, 28)))
        assertEquals(lastDay, Payday.LastWorkingDay.nextOnOrAfter(lastDay))
        // 30 January 2027 is a Saturday, after that month's payday on the 29th.
        assertEquals(LocalDate.of(2027, 2, 26), Payday.LastWorkingDay.nextOnOrAfter(LocalDate.of(2027, 1, 30)))
    }

    @Test
    fun `a fixed date uses a short month's last day and returns to its own afterwards`() {
        val payday = Payday.DayOfMonth(31)
        assertEquals(LocalDate.of(2027, 2, 28), payday.nextOnOrAfter(LocalDate.of(2027, 2, 1)))
        assertEquals(LocalDate.of(2027, 3, 31), payday.nextOnOrAfter(LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun `a day no month has is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Payday.DayOfMonth(0) }
        assertThrows(IllegalArgumentException::class.java) { Payday.DayOfMonth(32) }
    }
}
