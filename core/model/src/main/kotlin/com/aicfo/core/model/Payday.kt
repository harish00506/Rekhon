package com.aicfo.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * When a monthly salary arrives (ADR-0094).
 *
 * Why:  many Indian employers pay on the **last working day** of the month, and that is not a day
 *       number: it is the 31st in one month and the 29th in the next. Storing it as "the 30th" put
 *       the salary on the wrong side of the rent.
 * What: the two shapes a monthly payday takes, and the next date of each.
 * Result: one definition the settings, the recurring detector, the forecast and the chat share.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *
 * **Bank holidays are not known.** A working day here is Monday to Friday; no holiday calendar ships
 * with the app, so a month whose last weekday is a holiday is one day out, and the screens say so.
 */
sealed interface Payday {
    /** The last Monday-to-Friday day of every month. */
    data object LastWorkingDay : Payday

    /**
     * The same date every month; a month too short for it uses its last day.
     * Input: [day] — 1..31. Output: an immutable value; any other day is refused.
     */
    data class DayOfMonth(val day: Int) : Payday {
        init {
            require(day in 1..LONGEST_MONTH) { "A day of the month is 1..$LONGEST_MONTH, was $day" }
        }
    }

    /**
     * The payday inside one month.
     * Result: the date. Input: [month]. Output: [LocalDate].
     */
    fun dateIn(month: YearMonth): LocalDate =
        when (this) {
            LastWorkingDay -> lastWorkingDayOf(month)
            is DayOfMonth -> month.atDay(minOf(day, month.lengthOfMonth()))
        }

    /**
     * The next payday, counting [today] itself.
     * Why:    takes the day rather than reading a clock (TIM-001).
     * Result: this month's payday, or next month's when it has passed. Input: [today].
     * Output: [LocalDate].
     */
    fun nextOnOrAfter(today: LocalDate): LocalDate {
        val month = YearMonth.from(today)
        return dateIn(month).takeIf { it >= today } ?: dateIn(month.plusMonths(1))
    }

    companion object {
        /** The most days a month has. */
        const val LONGEST_MONTH = 31

        /**
         * The last Monday-to-Friday day of a month.
         * Result: the month's last day, moved back off a weekend. Input: [month]. Output: [LocalDate].
         */
        fun lastWorkingDayOf(month: YearMonth): LocalDate {
            val last = month.atEndOfMonth()
            return when (last.dayOfWeek) {
                DayOfWeek.SATURDAY -> last.minusDays(1)
                DayOfWeek.SUNDAY -> last.minusDays(2)
                else -> last
            }
        }
    }
}
