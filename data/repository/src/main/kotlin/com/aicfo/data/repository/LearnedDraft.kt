package com.aicfo.data.repository

import com.aicfo.core.database.dao.LearnedMerchantEditRow
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType

/**
 * A draft after the user's earlier edit of its payee has been applied, plus the spelling it came in
 * with (FR-TXN-005).
 *
 * Why:    `TransactionRepository.create` must store both the name the user chose and the bank's
 *         spelling (`merchant_raw`), so the next import of that spelling can be renamed too.
 * Result: what `create` writes. Input: [draft] — the draft to store; [merchantRaw] — the incoming
 *         spelling when an edit was applied, else `null`; [plan] — a learned recharge plan.
 *         Output: an immutable value.
 * Changelog: 2026-12-20 — Created (merchant edit).
 *            2026-12-20 — [plan].
 */
internal data class LearnedDraft(
    val draft: TransactionDraft,
    val merchantRaw: String?,
    /** The recharge plan to tag the row with, learned from the payee at this amount (schema 35). */
    val plan: String? = null,
)

/**
 * Gives a new draft the name, category and type the user last gave its payee.
 *
 * Why:    the user renamed "playstore@ybl" to "Claude", filed it under Subscriptions and maybe
 *         corrected its type; the next SMS from that payee should arrive the same way without
 *         asking again. Kept pure, apart from the lookup the caller already did, so every branch
 *         is testable without a database.
 *
 *         **The name always applies; category and type override only an automatic draft.** An
 *         SMS, import or receipt guessed its category and its sign, and the user's own edit is
 *         better evidence than a guess. A hand-typed transaction is the user speaking now, so
 *         their category and sign stand, and the learned category only fills a blank.
 * Result: the draft to store and its original spelling, or the draft untouched when there is no
 *         learned edit.
 * Input:  the receiver — the validated draft; [learned] — the most recent edit for its spelling.
 * Output: [LearnedDraft].
 * Changelog: 2026-12-20 — Created (merchant edit).
 */
internal fun TransactionDraft.withLearnedEdit(learned: LearnedMerchantEditRow?): LearnedDraft {
    if (learned == null) return LearnedDraft(this, merchantRaw = null)
    val automatic = source != TransactionSource.MANUAL
    val category = if (automatic) learned.categoryId ?: categoryId else categoryId ?: learned.categoryId
    val amount = if (automatic) amount.signedFor(TransactionType.fromStored(learned.type)) else amount
    return LearnedDraft(
        draft = copy(merchant = learned.merchant, categoryId = category, amount = amount),
        merchantRaw = merchant,
    )
}

/**
 * This amount with the sign [type] requires, for the two types a payee can be given.
 * Why:    type and sign must agree (`TransactionType.matches`), and `create` derives the type from
 *         the sign, so changing the sign is how a learned type is applied. A transfer or an
 *         adjustment type, or a zero amount, leaves the amount alone.
 * Result: the amount, negated when its sign disagrees with [type].
 * Input:  the receiver; [type] — the learned type, or `null`. Output: [Money].
 * Changelog: 2026-12-20 — Created.
 */
internal fun Money.signedFor(type: TransactionType?): Money =
    when {
        type == TransactionType.EXPENSE && this > Money.ZERO -> Money(-minor)
        type == TransactionType.INCOME && this < Money.ZERO -> Money(-minor)
        else -> this
    }
