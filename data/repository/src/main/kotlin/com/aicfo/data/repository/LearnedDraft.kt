package com.aicfo.data.repository

import com.aicfo.core.database.dao.LearnedMerchantEditRow
import com.aicfo.core.model.TransactionSource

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
 * Gives a new draft the name and category the user last gave its payee.
 *
 * Why:    the user renamed "playstore@ybl" to "Claude" and filed it under Subscriptions; the next SMS
 *         from that payee should arrive the same way without asking again. Kept pure, apart from the
 *         lookup the caller already did, so every branch is testable without a database.
 *
 *         **The name always applies; the category overrides only an automatic draft.** An SMS, import
 *         or receipt guessed its category, and the user's own edit is better evidence than a guess. A
 *         hand-typed transaction is the user speaking now, so the learned category only fills a blank.
 *
 *         **The direction is never learned.** The bank says whether money came in or went out, and one
 *         payee does both: a shop's refund was saved as a purchase because its last row was one.
 * Result: the draft to store and its original spelling, or the draft untouched when there is no
 *         learned edit.
 * Input:  the receiver — the validated draft; [learned] — the most recent edit for its spelling.
 * Output: [LearnedDraft].
 * Changelog: 2026-12-20 — Created (merchant edit).
 *            2026-12-30 — The learned type no longer turns a draft's sign (ADR-0086, amended).
 */
internal fun TransactionDraft.withLearnedEdit(learned: LearnedMerchantEditRow?): LearnedDraft {
    if (learned == null) return LearnedDraft(this, merchantRaw = null)
    val automatic = source != TransactionSource.MANUAL
    val category = if (automatic) learned.categoryId ?: categoryId else categoryId ?: learned.categoryId
    return LearnedDraft(
        draft = copy(merchant = learned.merchant, categoryId = category),
        merchantRaw = merchant,
    )
}
