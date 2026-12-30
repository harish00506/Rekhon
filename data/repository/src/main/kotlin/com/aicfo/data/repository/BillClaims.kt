package com.aicfo.data.repository

import com.aicfo.core.model.DueDates
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Which due dates of one bill have been paid (ADR-0097).
 *
 * Why:  a bill is taken off Safe to spend until it is paid, and then the payment is. Paying the rent two
 *       days early used to take it off twice. Looking only at the month is not enough either: rent for
 *       the 5th is often paid on the 30th, and a late payment on the 2nd belongs to the month before.
 * What: walks the payments in order and gives each the date it most likely paid.
 * Result: the dates still open. Pure and deterministic (P-08).
 * Changelog: 2026-12-30 — Created for ADR-0097.
 *
 * Input:  [dates] — when it falls due. Output: see [unpaid].
 */
internal class BillClaims(private val dates: DueDates) {
    /**
     * Result: the due dates in the window that no payment covers. Input: [paidOn] — the bill's payment
     * days, any order; [from]; [to] — the window, both inclusive. Output: `List<LocalDate>`.
     */
    fun unpaid(
        paidOn: List<LocalDate>,
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> {
        val earliest = paidOn.minOrNull()?.let { minOf(it, from) } ?: from
        val open = dates.around(earliest.minusDays(REACH_DAYS), to.plusDays(REACH_DAYS)).toMutableList()
        paidOn.sorted().forEach { paid -> dateFor(paid, open)?.let(open::remove) }
        // Nothing is owed before the rule's first date: a yearly premium due in June is not due in January.
        return open.filter { it >= maxOf(from, dates.first) && it <= to }
    }

    /**
     * The open date one payment most likely paid.
     * Why:    a few days early is this bill. Later than that, it is the last one still owed. Only when
     *         nothing is owed can it be the next one, paid well ahead.
     * Result: the date, or `null` when none is near. Input: [paid]; [open]. Output: [LocalDate]?.
     */
    private fun dateFor(
        paid: LocalDate,
        open: List<LocalDate>,
    ): LocalDate? {
        val next = open.firstOrNull { it >= paid }
        val owed = open.lastOrNull { it < paid && daysBetween(it, paid) <= OWED_DAYS }
        val ahead = next?.let { daysBetween(paid, it) } ?: Long.MAX_VALUE
        return when {
            ahead <= EARLY_DAYS && (owed == null || ahead <= daysBetween(owed, paid)) -> next
            owed != null -> owed
            ahead <= REACH_DAYS -> next
            else -> null
        }
    }

    private fun daysBetween(
        from: LocalDate,
        to: LocalDate,
    ): Long = ChronoUnit.DAYS.between(from, to)

    private companion object {
        /** A payment this close before a due date is that bill, whatever else is open. */
        const val EARLY_DAYS = 7L

        /** The furthest ahead a payment can be of the bill it pays. */
        const val REACH_DAYS = 15L

        /** After a month unpaid, the next bill is due and an old one is no longer what a payment is for. */
        const val OWED_DAYS = 31L
    }
}
