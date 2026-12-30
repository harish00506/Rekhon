package com.aicfo.data.repository

import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.DueDates
import com.aicfo.core.model.DueDates.Repeat
import com.aicfo.domain.engines.recurring.Cadence
import com.aicfo.domain.engines.recurring.CadenceCode
import java.time.LocalDate

/*
 * Reading confirmed rules as the bills that are in force today (ADR-0097).
 * Why:  a rent that rose from 20,000 to 22,000 is found again as a second bill, and once confirmed both
 *       were counted. Safe to spend, the forecast and the emergency fund drop the old one here.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 */

/**
 * The rules without those whose price has changed.
 * Why:    two bills to one payee can both be real: two phones at one operator. They are the same bill
 *         only when the newer price took over: it was paid after the older one, and no month has both.
 * Result: the rules, minus the old prices. Input: the receiver — any rules; [rows] — recent ledger rows.
 * Output: `List<RecurringRuleEntity>`. Changelog: 2026-12-30 — Created.
 */
internal fun List<RecurringRuleEntity>.withoutReplaced(rows: List<NatureCandidateRow>): List<RecurringRuleEntity> {
    val payments = rows.payments()
    val paid =
        filter { it.isConfirmed }.mapNotNull { rule ->
            rule.billPrice()?.let { price -> PaidRule(rule, price, payments.filter(price::isPaidBy)) }
        }
    val replaced = paid.filter { old -> paid.any { it.tookOverFrom(old) } }.mapTo(HashSet()) { it.rule.id }
    return filterNot { it.id in replaced }
}

/** A confirmed rule, its price and the payments at that price. */
private data class PaidRule(
    val rule: RecurringRuleEntity,
    val price: BillPrice,
    val payments: List<BillPayment>,
) {
    /** Whether this rule is [old] at a new price. Input: [old]. Output: [Boolean]. */
    fun tookOverFrom(old: PaidRule): Boolean {
        val isOneBill =
            rule.id != old.rule.id && rule.cadence == old.rule.cadence &&
                price.payee == old.price.payee && price.plan == old.price.plan
        val lastPaid = payments.maxOfOrNull { it.bookedOnIsoDate }
        val oldLastPaid = old.payments.maxOfOrNull { it.bookedOnIsoDate }
        val isLater = lastPaid != null && (if (oldLastPaid == null) isNewerThan(old) else lastPaid > oldLastPaid)
        return isOneBill && isLater && months().intersect(old.months()).isEmpty()
    }

    /** With no payment of the old price to go by, the rule confirmed later wins. Input: [old]. */
    private fun isNewerThan(old: PaidRule): Boolean = rule.createdAtUtcMillis > old.rule.createdAtUtcMillis

    private fun months(): Set<String> =
        payments.mapTo(HashSet()) { it.bookedOnIsoDate.take(MonthWindow.ISO_MONTH_LENGTH) }
}

/**
 * When a rule falls due.
 * Result: the dates, or `null` for a cadence this build does not know. Input: the receiver.
 * Output: [DueDates]?. Changelog: 2026-12-30 — Created.
 */
internal fun RecurringRuleEntity.dueDates(): DueDates? {
    val (cadence, everyDays) = CadenceCode.decode(cadence) ?: return null
    val repeat =
        when (cadence) {
            Cadence.WEEKLY -> Repeat.Days(cadence.periodDays)
            Cadence.MONTHLY -> Repeat.Months(1)
            Cadence.YEARLY -> Repeat.Months(MONTHS_PER_YEAR)
            Cadence.EVERY_N_DAYS -> Repeat.Days(everyDays ?: return null)
            Cadence.MONTHLY_LAST_WORKING_DAY -> Repeat.LastWorkingDay
        }
    return DueDates(LocalDate.parse(nextDueIsoDate), repeat)
}

private const val MONTHS_PER_YEAR = 12
