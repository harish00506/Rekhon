package com.aicfo.data.repository

import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.quicksetup.RecurringKind
import com.aicfo.domain.engines.recurring.RecurringRules
import com.aicfo.domain.engines.recurring.sameTierAs

/*
 * The rent or EMI the user typed at setup (ADR-0097).
 * Why:  it was saved as "not confirmed" and no screen could confirm it, so Home said "after bills" over a
 *       figure that still held the rent. It has no payee, so it is matched by its category and amount.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 */

/** Whether this is the rent or EMI typed at setup. Output: [Boolean]. Changelog: 2026-12-30 — Created. */
internal fun RecurringRuleEntity.isDeclaredRent(): Boolean = seedKind == RecurringKind.RENT_EMI.storedValue

/**
 * The rules with one rent.
 * Why:    the app later finds the same rent in the payments and the user confirms that too.
 * Result: the typed rent is dropped once a confirmed bill of about that amount stands for it.
 * Input:  the receiver. Output: the rules. Changelog: 2026-12-30 — Created.
 */
internal fun List<RecurringRuleEntity>.withOneRent(): List<RecurringRuleEntity> =
    filterNot { typed -> typed.isDeclaredRent() && any { it.standsFor(typed) } }

/** Whether a confirmed bill found in the ledger is the rent the user typed. Input: [typed]. */
internal fun RecurringRuleEntity.standsFor(typed: RecurringRuleEntity): Boolean =
    isConfirmed && seedKind == null && amountMinor < 0L && Money(-amountMinor).sameTierAs(Money(-typed.amountMinor))

/**
 * Whether a transaction paid the typed rent.
 * Why:    under the rent's own category a payment may differ a little, because a rent rises; the
 *         maintenance charge in the same category is far smaller and is not it. A row with no category,
 *         or a transfer to a loan account, has only its amount to go by.
 * Result: `true` for a payment that fits. Input: the receiver — the typed rent; [lines] — one
 *         transaction. Output: [Boolean]. Changelog: 2026-12-30 — Created.
 */
internal fun RecurringRuleEntity.isRentPaidBy(lines: List<NatureCandidateRow>): Boolean {
    val row = lines.first()
    val total = Money(-lines.sumOf { it.amountMinor })
    val typed = Money(-amountMinor)
    val isUnlabelled = row.categoryId == null && row.type == TransactionType.EXPENSE.storedValue
    return isDeclaredRent() &&
        when {
            categoryId != null && row.categoryId == categoryId -> total.sameTierAs(typed, RENT_DRIFT)
            isUnlabelled || row.counterpartAccountType == AccountType.LOAN.storedValue -> total.sameTierAs(typed)
            else -> false
        }
}

/**
 * The transactions that paid a confirmed typed rent, so the forecast does not count them as daily spending.
 * Result: their ids. Input: the receiver — ledger rows; [rules]. Output: a set of ids.
 * Changelog: 2026-12-30 — Created.
 */
internal fun List<NatureCandidateRow>.rentTransactions(rules: List<RecurringRuleEntity>): Set<String> {
    val rent = rules.firstOrNull { it.isDeclaredRent() && it.isConfirmed } ?: return emptySet()
    return groupBy { it.transactionId }.filterValues(rent::isRentPaidBy).keys
}

/** A rent paid under its own category may be this far, in percent, from the one typed. */
private val RENT_DRIFT = RecurringRules(amountTolerancePct = 25)
