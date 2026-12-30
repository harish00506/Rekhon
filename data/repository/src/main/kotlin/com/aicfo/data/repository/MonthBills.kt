package com.aicfo.data.repository

import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import java.time.LocalDate

/**
 * One transaction going out, with its split lines together.
 * Input:  [lines] — its rows; [nature] — what its largest line became. Output: an immutable value.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 */
internal data class Outgoing(
    val lines: List<NatureCandidateRow>,
    val nature: CategoryNature?,
) {
    val bookedOn: LocalDate = LocalDate.parse(lines.first().bookedOnIsoDate)
    val total: Money = Money(-lines.sumOf { it.amountMinor })
    val payment: BillPayment? = lines.payments().singleOrNull()
    val isExpense: Boolean = lines.first().type == TransactionType.EXPENSE.storedValue
    val isToLoanAccount: Boolean = !isExpense && lines.first().counterpartAccountType == AccountType.LOAN.storedValue
    val isFromLoanAccount: Boolean = lines.first().accountType == AccountType.LOAN.storedValue

    /** A move to the user's own bank, cash or card. A card bill is one: its purchases were already counted. */
    val isOwnTransfer: Boolean = !isExpense && nature in setOf(null, CategoryNature.NEED, CategoryNature.WANT)
}

/**
 * What one bill asks of the month.
 * Input:  [nature] — what paying it is, `null` when unknown; [paid] — its payments this month, scheduled
 *         ones too; [due] — one amount per date still open. Output: an immutable value.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 */
internal data class BillMonth(
    val nature: CategoryNature?,
    val paid: List<Outgoing>,
    val due: List<Money>,
)

/**
 * Works out each confirmed bill's month: what was paid and what is still due (ADR-0097; RULE-STS).
 *
 * Why:  a bill has to leave Safe to spend once, in every month. That needs its dates rolled on, its
 *       payments matched to them, and one payment never counted for two bills.
 * What: bills with a payee choose their payments first, because a payee is better proof than an amount.
 * Result: one [BillMonth] per bill. Pure (P-08): the days and rows are given.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 *
 * Input:  [outgoings] — the last few months and what is scheduled this month; [month]; [today];
 *         [natureOfCategory] — for a rent typed at setup, which has only a category.
 */
internal class MonthBills(
    outgoings: List<Outgoing>,
    private val month: MonthWindow,
    private val today: LocalDate,
    private val natureOfCategory: (String) -> CategoryNature?,
) {
    private val unclaimed = outgoings.toMutableList()

    /** Result: the month of every live bill. Input: [rules] — the profile's. Output: `List<BillMonth>`. */
    fun of(rules: List<RecurringRuleEntity>): List<BillMonth> =
        rules.filter { it.isConfirmed && it.amountMinor < 0L }
            .sortedByDescending { it.billPrice() != null }
            .mapNotNull(::monthOf)

    /** Result: one bill's month, or `null` for a cadence this build does not know. Input: [rule]. */
    private fun monthOf(rule: RecurringRuleEntity): BillMonth? {
        val dates = rule.dueDates() ?: return null
        val payments = unclaimed.filter { it.pays(rule) }
        unclaimed.removeAll(payments)
        val latest = payments.filter { it.bookedOn <= today }.maxByOrNull { it.bookedOn }
        // The last amount paid, not the one confirmed: a bill moves a little and this is nearer the next.
        val price = latest?.total ?: Money(-rule.amountMinor)
        val open = BillClaims(dates).unpaid(payments.map { it.bookedOn }, today, LocalDate.parse(month.endIsoDate))
        return BillMonth(
            nature = latest?.nature ?: rule.categoryId?.let(natureOfCategory),
            paid = payments.filter { it.bookedOn >= LocalDate.parse(month.startIsoDate) },
            due = if (latest?.isOwnTransfer == true) emptyList() else open.map { price },
        )
    }

    private fun Outgoing.pays(rule: RecurringRuleEntity): Boolean {
        val price = rule.billPrice()
        return if (price == null) rule.isRentPaidBy(lines) else payment?.let(price::isPaidBy) == true
    }
}
