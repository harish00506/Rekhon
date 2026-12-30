package com.aicfo.data.repository

import com.aicfo.core.model.Money
import com.aicfo.domain.engines.recurring.sameTierAs
import kotlin.math.abs

/**
 * What loans take out of one month (ADR-0097; RULE-STS 1.1).
 *
 * Why:  an EMI is neither a need nor a want, so paying one used to **raise** Safe to spend: the bill left
 *       and nothing took its place. The same EMI can also be on record three ways: the loan's own terms,
 *       a repeating bill, and a bank message. It has to count once.
 * What: the instalments the loans' terms put in this month, paid or not, and any other debt payment that
 *       is not one of them.
 * Result: [total]. Paying an instalment does not move it, and a prepayment is not in it: a large one-off
 *       transfer to a loan with terms counts only as far as the instalment.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 *
 * Input:  [instalments] — this month's, from the terms; [toLoanAccounts] — moved into loan accounts this
 *         month; [hasLoanWithoutTerms] — then a transfer is the only sign of that loan's EMI;
 *         [otherDebt] — debt payments outside loan accounts, made or due, one each; [everydayPayments] —
 *         this month's ordinary payments and bills due.
 * Output: an immutable value.
 */
internal data class LoanMonth(
    val instalments: List<Money>,
    val toLoanAccounts: Money,
    val hasLoanWithoutTerms: Boolean,
    val otherDebt: List<Money>,
    val everydayPayments: List<Money>,
) {
    /** Result: the month's loan payments. Output: [Money]. */
    val total: Money
        get() {
            // An uncategorised bank message for exactly the EMI is already in "spent".
            val everyday = everydayPayments.toMutableList()
            val owed = instalments.filterNot { emi -> everyday.removeFirst { it.isAlmost(emi) } }
            val others = otherDebt.toMutableList()
            instalments.forEach { emi -> others.removeFirst { it.sameTierAs(emi) } }
            val scheduled = owed.sum()
            return (if (hasLoanWithoutTerms) maxOf(scheduled, toLoanAccounts) else scheduled) + others.sum()
        }

    /** Within a rupee: a bank rounds an EMI, and anything looser could be the shopping. */
    private fun Money.isAlmost(other: Money): Boolean = abs(minor - other.minor) <= ONE_RUPEE_MINOR

    private fun MutableList<Money>.removeFirst(matches: (Money) -> Boolean): Boolean {
        val index = indexOfFirst(matches)
        if (index >= 0) removeAt(index)
        return index >= 0
    }

    private companion object {
        const val ONE_RUPEE_MINOR = 100L
    }
}

/** The total of some amounts. Output: [Money]. Changelog: 2026-12-30 — Created. */
internal fun Iterable<Money>.sum(): Money = fold(Money.ZERO) { running, amount -> running + amount }
