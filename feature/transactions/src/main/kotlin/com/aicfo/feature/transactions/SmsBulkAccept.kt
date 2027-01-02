package com.aicfo.feature.transactions

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.map
import com.aicfo.core.model.Money
import com.aicfo.data.repository.SmsDraft
import com.aicfo.data.repository.SmsRepository
import com.aicfo.data.repository.TransactionDraft

/**
 * What one "Add all" did: how many became transactions and how many were left for review.
 * Input:  [added] — drafts accepted; [leftForReview] — flagged or possible duplicates, untouched.
 * Output: an immutable value.
 * Changelog: 2026-12-09 — Created.
 */
data class SmsBulkOutcome(
    val added: Int,
    val leftForReview: Int,
)

/**
 * Accepts every clear SMS draft into one account, on the user's one confirmed tap.
 *
 * Why:  the owner's inbox gave a year of Bank of Baroda alerts at once, hundreds of drafts, and they
 *       asked for them all in the app (2026-12-09). The review screen had no bulk action on purpose
 *       (P-07: the user looks at each figure). The owner chose a bulk action **with safeguards**, so
 *       this keeps the two cases the one-by-one review exists for: a draft the parser **flagged**
 *       (several figures, so the amount is a guess) and a draft that **looks like a transaction
 *       already in the ledger** (within RULE-SMS-PARSE's 1% / 1 day band) stay in the list.
 *       It is still the user's decision: nothing here runs without the confirm dialog.
 * What: [eligible] says which drafts would be added; [acceptAll] adds them, oldest first, one ledger
 *       write each through `SmsRepository.accept`, which stamps the `sms` source (FR-TXN-009).
 * Result: an [SmsBulkOutcome], or the first failure (drafts accepted before it stay accepted).
 * Changelog: 2026-12-09 — Created.
 * Input:  [sms] — the drafts' repository. Output: a helper the view model owns.
 */
class SmsBulkAccept(
    private val sms: SmsRepository,
) {
    /**
     * The drafts "Add all" would take before the duplicate check: not flagged, with a usable amount.
     * Result: the drafts, in screen order. Input: [state]. Output: `List<SmsDraft>`.
     */
    fun eligible(state: SmsDraftsUiState): List<SmsDraft> = state.bulkEligible

    /**
     * Adds every eligible draft that has no likely duplicate to [accountId].
     * Why:    duplicates are checked against the ledger **before** anything is added, so two real
     *         ₹20 payments on one day do not block each other; the second would otherwise match the
     *         first the moment it was written. Oldest first, so the ledger is written in calendar
     *         order; the user's own edits to an amount or a payee are used, as the single "Add it"
     *         button would.
     * Result: `Ok(outcome)`, or `Err` on the first failure.
     * Input:  [state] — the drafts and edits on screen; [accountId] — the account picked above the
     *         list. Output: `Result<SmsBulkOutcome, AppError>`.
     */
    suspend fun acceptAll(
        state: SmsDraftsUiState,
        accountId: String,
    ): Result<SmsBulkOutcome, AppError> =
        clearDrafts(state).flatMap { clear ->
            addEach(state, clear, accountId)
                .map { SmsBulkOutcome(added = clear.size, leftForReview = state.drafts.size - clear.size) }
        }

    /**
     * The eligible drafts with no likely duplicate in the ledger as it stands, oldest first.
     * Result: `Ok(drafts)`, or the first failed check. Input: [state]. Output: `Result<List<SmsDraft>, AppError>`.
     */
    private suspend fun clearDrafts(state: SmsDraftsUiState): Result<List<SmsDraft>, AppError> {
        val clear = mutableListOf<SmsDraft>()
        for (draft in eligible(state).sortedWith(compareBy({ it.bookedOn }, { it.id }))) {
            when (val duplicate = sms.findDuplicates(amountOf(state, draft), draft.bookedOn)) {
                is Err -> return Err(duplicate.error)
                is Ok -> if (duplicate.value.isEmpty()) clear += draft
            }
        }
        return Ok(clear)
    }

    /**
     * Accepts [drafts] in order into [accountId].
     * Result: `Ok(Unit)`, or the first failed write (earlier ones stay accepted).
     * Input:  [state] — for the user's edits; [drafts]; [accountId]. Output: `Result<Unit, AppError>`.
     */
    private suspend fun addEach(
        state: SmsDraftsUiState,
        drafts: List<SmsDraft>,
        accountId: String,
    ): Result<Unit, AppError> {
        drafts.forEach { draft ->
            val accepted = sms.accept(draft.id, transactionFor(state, draft, accountId))
            if (accepted is Err) return Err(accepted.error)
        }
        return Ok(Unit)
    }

    /** Result: the ledger draft for [draft], with the user's edits. Input: [state]; [draft]; [accountId]. */
    private fun transactionFor(
        state: SmsDraftsUiState,
        draft: SmsDraft,
        accountId: String,
    ): TransactionDraft =
        TransactionDraft(
            accountId = accountId,
            amount = amountOf(state, draft),
            merchant = state.editFor(draft).merchantText.trim().ifBlank { null },
            bookedOn = draft.bookedOn,
        )

    /**
     * The signed amount that will be stored: the user's correction, or the parser's reading.
     * Why:    the duplicate check used the parser's reading while the correction was what got saved,
     *         so an amount corrected to one already in the ledger was added again.
     * Result: [Money], signed by the alert's direction. Input: [state]; [draft]. Output: [Money].
     * Changelog: 2027-01-02 — Created.
     */
    private fun amountOf(
        state: SmsDraftsUiState,
        draft: SmsDraft,
    ): Money = draft.signedMagnitude(state.editedAmount(draft) ?: draft.amount)
}
