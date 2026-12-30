package com.aicfo.core.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * The dates a repeating bill or income falls on (ADR-0097; FR-TXN-006, TIM-002).
 *
 * Why:  a rule stores one due date and nothing moved it on, so a rent due on 5 December was gone from
 *       January. The forecast worked the later dates out for itself; Home did not. Both ask here now.
 * What: every date is counted **from the first one**, never from the one before, so a bill due on the
 *       31st goes back to the 31st after a 30-day month.
 * Result: one calendar rule for the forecast and Safe to spend. Pure: the caller supplies the days (TIM-001).
 * Changelog: 2026-12-30 — Created for ADR-0097, from the forecast engine's own arithmetic.
 *
 * Input:  [first] — any one date it falls on; [repeat]. Output: an immutable value.
 */
data class DueDates(
    val first: LocalDate,
    val repeat: Repeat,
) {
    /** How often it repeats. Changelog: 2026-12-30 — Created. */
    sealed interface Repeat {
        /** Every [count] days, at least one. */
        data class Days(val count: Int) : Repeat {
            init {
                require(count > 0) { "A cycle is at least a day, was $count" }
            }
        }

        /** Every [count] calendar months, at least one. */
        data class Months(val count: Int) : Repeat {
            init {
                require(count > 0) { "A cycle is at least a month, was $count" }
            }
        }

        /** The last Monday-to-Friday day of every month (ADR-0094). */
        data object LastWorkingDay : Repeat
    }

    /**
     * The dates from [first] on that fall in a window.
     * Result: the dates in order, empty when there are none. Input: [from]; [to] — both inclusive.
     * Output: `List<LocalDate>`. Changelog: 2026-12-30 — Created.
     */
    fun between(
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> =
        generateSequence(0L) { it + 1 }
            .map(::at)
            .takeWhile { it <= to }
            .filter { it >= from }
            .toList()

    /**
     * The dates in a window, counting back past [first] too.
     * Why:    a rule found in the ledger starts at the **next** due date, and its earlier payments still
     *         have to be matched to the dates they paid.
     * Result: the dates in order. Input: [from]; [to] — both inclusive. Output: `List<LocalDate>`.
     * Changelog: 2026-12-30 — Created.
     */
    fun around(
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> {
        val earlier =
            generateSequence(-1L) { it - 1 }
                .map(::at)
                .takeWhile { it >= from }
                .filter { it <= to }
                .toList()
        return earlier.reversed() + between(from, to)
    }

    /** Result: the date [step] cycles from [first]; negative is earlier. Output: [LocalDate]. */
    private fun at(step: Long): LocalDate =
        when (repeat) {
            is Repeat.Days -> first.plusDays(step * repeat.count)
            is Repeat.Months -> first.plusMonths(step * repeat.count)
            Repeat.LastWorkingDay -> Payday.lastWorkingDayOf(YearMonth.from(first).plusMonths(step))
        }
}
