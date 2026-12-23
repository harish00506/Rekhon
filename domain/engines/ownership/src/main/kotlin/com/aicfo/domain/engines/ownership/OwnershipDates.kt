package com.aicfo.domain.engines.ownership

import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/**
 * AI-OWN's calendar arithmetic, and the module's only `java.time` import (ADR-0075, ADR-0090).
 *
 * Why:  dates are where this engine can be quietly wrong, so they sit apart and are tested apart.
 * Result: ISO `yyyy-MM-dd` strings in and out (TIM-002). `java.time` clamps a month's end: 31
 *         January plus one month is the last day of February.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal object OwnershipDates {
    /** Result: whether [value] is a real ISO date. Input: [value]. Output: [Boolean]. */
    fun isIsoDate(value: String): Boolean =
        try {
            LocalDate.parse(value)
            true
        } catch (_: DateTimeParseException) {
            false
        }

    /** Result: [isoDate] moved by [months], which may be negative. Output: an ISO date. */
    fun plusMonths(
        isoDate: String,
        months: Int,
    ): String = LocalDate.parse(isoDate).plusMonths(months.toLong()).toString()

    /** Result: whole months from [from] to [to], negative when [to] is earlier. Output: [Int]. */
    fun monthsBetween(
        from: String,
        to: String,
    ): Int = ChronoUnit.MONTHS.between(LocalDate.parse(from), LocalDate.parse(to)).toInt()

    /** Result: days from [from] to [to], negative when [to] is earlier. Output: [Int]. */
    fun daysBetween(
        from: String,
        to: String,
    ): Int = ChronoUnit.DAYS.between(LocalDate.parse(from), LocalDate.parse(to)).toInt()

    /**
     * The renewal date that follows [dueIsoDate].
     * Why:    someone who renews early keeps their date, and someone years late must not be handed
     *         another date in the past.
     * Result: the first anniversary, at least one year on, that is after [todayIsoDate].
     * Input:  two ISO dates. Output: an ISO date.
     */
    fun nextAnniversary(
        dueIsoDate: String,
        todayIsoDate: String,
    ): String {
        val due = LocalDate.parse(dueIsoDate)
        val today = LocalDate.parse(todayIsoDate)
        return generateSequence(1L) { it + 1L }.map(due::plusYears).first { it > today }.toString()
    }
}
