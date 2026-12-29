package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.toProfileDate
import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity

/*
 * Bills the user stopped, and the payments that belonged to them (ADR-0094).
 * Why:  the fund, the forecast, the streams and the suggestions must agree on where a stopped bill ends.
 * Changelog: 2026-12-29 — Split out of `BillPayments.kt`.
 */

/**
 * A bill the user stopped, and the last day its payments belong to it.
 * Why:    without the day, a bill paid again later would stay hidden for ever.
 * Input:  [price]; [lastIsoDate] — the profile's day of the stop (TIM-002).
 * Output: an immutable value. Changelog: 2026-12-29 — Created.
 */
internal data class EndedBill(val price: BillPrice, val lastIsoDate: String) {
    /** Whether a payment was this bill's while it lasted. Input: [paid]; [onIsoDate]. Output: [Boolean]. */
    fun covers(
        paid: BillPrice,
        onIsoDate: String,
    ): Boolean = onIsoDate <= lastIsoDate && price.isSameBillAs(paid)
}

/**
 * A stopped rule as an [EndedBill].
 * Result: `null` for a rule that is live or not a bill. Input: the receiver; [clock] — for the profile's
 *         zone (TIM-001). Output: [EndedBill]?. Changelog: 2026-12-29 — Created.
 */
internal fun RecurringRuleEntity.endedBill(clock: Clock): EndedBill? {
    val stoppedAt = deletedAtUtcMillis ?: return null
    return billPrice()?.let { EndedBill(it, clock.toProfileDate(stoppedAt).toString()) }
}

/**
 * The rows without the payments of bills the user stopped.
 * Why:    those payments are over. Left in, they would be forecast as everyday or fixed spending.
 * Result: the rows, minus whole payments at a stopped payee **and** price, booked no later than the day
 *         of the stop. A later payment stays. Totals of past months are read elsewhere and do not change.
 * Input:  the receiver; [ended]. Output: the rows. Changelog: 2026-12-29 — Created.
 */
internal fun List<NatureCandidateRow>.withoutStopped(ended: List<EndedBill>): List<NatureCandidateRow> {
    if (ended.isEmpty()) return this
    val over =
        payments().filter { paid ->
            val price = BillPrice(paid.payee, paid.plan, paid.total)
            ended.any { it.covers(price, paid.bookedOnIsoDate) }
        }.mapTo(HashSet()) { it.transactionId }
    return filterNot { it.transactionId in over }
}
