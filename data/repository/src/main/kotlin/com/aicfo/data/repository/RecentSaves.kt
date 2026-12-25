package com.aicfo.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A transaction that was just saved and can still be taken back (ADR-0085).
 *
 * Why:  the laws-of-UX review asked for "Saved · Undo" after adding a transaction. The add screen
 *       closes as soon as the write succeeds, so the offer has to outlive it; this is what it hands
 *       on to the app-level snackbar.
 * Input:  [transactionId] — the saved row, which `TransactionRepository.delete` accepts; `null` for
 *         a transfer, whose result carries the shared transfer id rather than a row id, so it is
 *         confirmed without an Undo; [amountText] — the rupees as the user typed them, for the message.
 * Output: an immutable value.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
data class UndoableSave(
    val transactionId: String?,
    val amountText: String,
)

/**
 * The hand-off between the screen that saved and the snackbar that offers Undo (ADR-0085).
 *
 * Why:  feature modules may not depend on each other or on `:app` (ARC-001), so the add screen
 *       cannot show a snackbar on whichever screen comes next. One app-scoped channel in the data
 *       layer, written by the add flow and read by `:app`, keeps every arrow pointing downward.
 *       It holds no data of its own and writes nothing; Undo itself is `TransactionRepository.delete`.
 * What: announce a save; observe announcements.
 * Result: the latest save reaches the snackbar even though its screen is already gone.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
interface RecentSaves {
    /** Result: every announced save, in order, from the moment of collection. Output: a `Flow`. */
    val saved: Flow<UndoableSave>

    /**
     * Announces one save. Result: current collectors receive it; with none, it is dropped.
     * Input: [save]. Output: none.
     */
    fun announce(save: UndoableSave)
}

/**
 * [RecentSaves] over [latestOnlyFlow].
 * Changelog: 2026-12-03 — Created (ADR-0085).
 *            2026-12-24 — The flow is shared with [RecentDeletes] (ADR-0091).
 */
internal class InMemoryRecentSaves : RecentSaves {
    private val flow = latestOnlyFlow<UndoableSave>()

    override val saved: Flow<UndoableSave> = flow.asSharedFlow()

    override fun announce(save: UndoableSave) {
        flow.tryEmit(save)
    }
}
