package com.aicfo.data.repository

import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.BillCycle
import com.aicfo.domain.engines.emergencyfund.EmergencyFundRules
import com.aicfo.domain.engines.recurring.PLAN_SEPARATOR
import com.aicfo.domain.engines.recurring.sameTierAs
import java.time.YearMonth
import kotlin.math.abs

/*
 * Which ledger payments paid a recurring bill (ADR-0094).
 * Why:  the emergency fund takes a bill's payments out of the month, and a stopped bill's payments must
 *       leave the fund, the forecast and the streams. One answer to "did this payment pay that bill?"
 *       keeps the four in step. A split payment is always judged and removed whole.
 * Changelog: 2026-12-29 — Created after the ADR-0094 review.
 */

/**
 * What a bill costs and who it is paid to.
 * Input:  [payee] — the matching key; [plan] — the tagged plan, or `null`; [amount] — positive.
 * Output: an immutable value. Changelog: 2026-12-29 — Created.
 */
internal data class BillPrice(
    val payee: String,
    val plan: String?,
    val amount: Money,
) {
    /**
     * Whether a payment is this bill's.
     * Why:    a tag on both sides settles it even after a price rise; otherwise the price does, so the
     *         groceries bought at the payee that also sells the yearly plan are left alone.
     * Result: `true` for the same payee and the same plan or price tier. Input: [paid]. Output: [Boolean].
     */
    fun isPaidBy(paid: BillPayment): Boolean =
        payee == paid.payee &&
            if (plan != null && paid.plan != null) plan == paid.plan else paid.total.sameTierAs(amount)

    /**
     * Whether another price is this same bill **at this price**.
     * Why:    a bill is stopped at one price; the same plan at a new price is a new bill.
     * Result: `true` for the same payee, no conflicting plan, and the same price tier.
     * Input:  [other]. Output: [Boolean].
     */
    fun isSameBillAs(other: BillPrice): Boolean =
        payee == other.payee &&
            (plan == null || other.plan == null || plan == other.plan) &&
            other.amount.sameTierAs(amount)
}

/**
 * One outgoing payment, with its split lines added up.
 * Input:  [transactionId]; [bookedOnIsoDate]; [payee] — the matching key; [plan] — the tag, or `null`;
 *         [total] — positive. Output: an immutable value. Changelog: 2026-12-29 — Created.
 */
internal data class BillPayment(
    val transactionId: String,
    val bookedOnIsoDate: String,
    val payee: String,
    val plan: String?,
    val total: Money,
)

/**
 * A bill and how often it is charged.
 * Input:  [price]; [cycle]; [paidBeside] — other amounts paid to the payee in a month this bill was paid
 *         too, so none of them can be its older price. Output: an immutable value.
 * Changelog: 2026-12-29 — Created.
 */
internal data class BillCharge(
    val price: BillPrice,
    val cycle: BillCycle,
    val paidBeside: List<Money> = emptyList(),
) {
    /** Whether a smaller payment can be this bill before its price rose. Input: [paid]. Output: [Boolean]. */
    fun mayOnceHaveCost(paid: BillPayment): Boolean =
        paid.payee == price.payee && paid.total <= price.amount && paidBeside.none { paid.total.sameTierAs(it) }
}

/**
 * The bills, each knowing what else is paid to its payee beside it.
 * Why:    a phone recharge at the payee that also bills the broadband is not last year's broadband.
 * Result: the bills. Input: the receiver; [months] — ISO month to its rows. Output: `List<BillCharge>`.
 * Changelog: 2026-12-29 — Created.
 */
internal fun List<BillCharge>.seenIn(months: Map<String, List<NatureCandidateRow>>): List<BillCharge> {
    val paidByMonth = months.map { (isoMonth, rows) -> YearMonth.parse(isoMonth) to rows.payments() }
    return map { bill ->
        val beside =
            paidByMonth.flatMap { (month, paid) ->
                val (own, others) = paid.filter { it.payee == bill.price.payee }.partition { bill.price.isPaidBy(it) }
                // A weekly bill whose price rose mid-month is only part paid at the new price.
                val isPaid = own.size >= bill.cycle.sureChargesIn(month).coerceAtLeast(1)
                if (isPaid) others.map { it.total } else emptyList()
            }
        bill.copy(paidBeside = beside)
    }
}

/**
 * The price a recurring rule stands for.
 * Result: `null` for income and for a rule with no payee. Input: the receiver. Output: [BillPrice]?.
 * Changelog: 2026-12-29 — Created.
 */
internal fun RecurringRuleEntity.billPrice(): BillPrice? {
    val label = name.orEmpty()
    val payee = merchantKey(label.substringBefore(PLAN_SEPARATOR))
    val plan = merchantKey(label.substringAfter(PLAN_SEPARATOR, missingDelimiterValue = ""))
    return payee?.takeIf { amountMinor < 0L }?.let { BillPrice(it, plan, Money(-amountMinor)) }
}

/**
 * A recurring rule as a charge whose payments can be found.
 * Result: `null` for income, a rule that is not confirmed or not live, one with no payee, and a cadence
 *         this build does not know. Input: the receiver; [monthsPerYear] — `RULE-EMF-COVER`'s.
 * Output: [BillCharge]?. Changelog: 2026-12-29 — Moved from `CoverLedgerSource`; the forecast and the
 *         streams use it too.
 */
internal fun RecurringRuleEntity.billCharge(monthsPerYear: Int = EmergencyFundRules().monthsPerYear): BillCharge? {
    val isLive = isConfirmed && dismissedAtUtcMillis == null && deletedAtUtcMillis == null
    val price = billPrice()?.takeIf { isLive }
    val cycle = billCycleOf(cadence, monthsPerYear)
    return if (price == null || cycle == null) null else BillCharge(price, cycle)
}

/**
 * One month's rows without the payments of its bills.
 * Why:    a bill is counted at its spread-out monthly cost, so its payments must not be counted again.
 * Result: the rows, minus whole payments. Input: the receiver — one whole month; [bills]; [month].
 * Output: the rows. Changelog: 2026-12-29 — Created; replaces a per-payee allowance.
 */
internal fun List<NatureCandidateRow>.withoutBills(
    bills: List<BillCharge>,
    month: YearMonth,
): List<NatureCandidateRow> {
    val billed = payments().billed(bills, month)
    return filterNot { it.transactionId in billed }
}

/**
 * The transactions that paid a bill, over several months.
 * Why:    the forecast and the streams set a bill's payments apart too. They used to set apart everything
 *         paid to its payee, so a yearly plan hid a year of shopping at the same shop.
 * Result: transaction ids. Input: the receiver — rows of any months; [bills].
 * Output: `Set<String>`. Changelog: 2026-12-29 — Created.
 */
internal fun List<NatureCandidateRow>.billTransactions(bills: List<BillCharge>): Set<String> {
    val months = groupBy { it.bookedOnIsoDate.take(MonthWindow.ISO_MONTH_LENGTH) }
    val seen = bills.seenIn(months)
    return months.flatMapTo(HashSet()) { (isoMonth, rows) ->
        rows.payments().billed(seen, YearMonth.parse(isoMonth))
    }
}

/**
 * Which of one month's payments paid a bill.
 * Why:    a bill that was not charged this month must not take anything else out. First each bill takes
 *         the payments at its own price. Then a bill that is certainly due every month and is still
 *         short takes the nearest smaller payments to that payee: last year's lower rent is still the
 *         rent, unless that amount is also paid beside the bill ([seenIn]). A quarterly or yearly bill
 *         never does.
 * Result: transaction ids. Input: the receiver; [bills]; [month]. Output: `Set<String>`.
 * Changelog: 2026-12-29 — Created.
 */
private fun List<BillPayment>.billed(
    bills: List<BillCharge>,
    month: YearMonth,
): Set<String> {
    val open = toMutableList()
    val taken =
        bills.sortedByDescending { it.price.amount }.map { bill ->
            bill to open.claim(bill, bill.cycle.mostChargesIn(month)) { bill.price.isPaidBy(it) }
        }
    taken.forEach { (bill, count) ->
        open.claim(bill, bill.cycle.sureChargesIn(month) - count, bill::mayOnceHaveCost)
    }
    return (this - open.toSet()).mapTo(HashSet()) { it.transactionId }
}

/**
 * Removes the payments a bill claims, the closest amount first.
 * Result: how many were claimed. Input: the receiver — still unclaimed; [bill]; [most] — none when not
 * positive; [matches]. Output: [Int]. Changelog: 2026-12-29 — Created.
 */
private fun MutableList<BillPayment>.claim(
    bill: BillCharge,
    most: Int,
    matches: (BillPayment) -> Boolean,
): Int {
    val claimed =
        filter(matches)
            .sortedBy { abs(it.total.minor - bill.price.amount.minor) }
            .take(most.coerceAtLeast(0))
    removeAll(claimed.toSet())
    return claimed.size
}

/** The outgoing payments behind the rows, one per transaction, skipping those with no payee. */
internal fun List<NatureCandidateRow>.payments(): List<BillPayment> =
    filter { it.amountMinor < 0L }.groupBy { it.transactionId }.mapNotNull { (id, lines) ->
        merchantKey(lines.first().merchant)?.let { payee ->
            BillPayment(
                transactionId = id,
                bookedOnIsoDate = lines.first().bookedOnIsoDate,
                payee = payee,
                plan = merchantKey(lines.first().recurringPlan),
                total = Money(-lines.sumOf { it.amountMinor }),
            )
        }
    }
