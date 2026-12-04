package com.aicfo.app.undo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.Ok
import com.aicfo.data.repository.RecentSaves
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.data.repository.UndoableSave
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The app-level half of "Saved · Undo" (ADR-0085; P-07).
 *
 * Why:  the add screen closes the moment a save succeeds, so the offer to take it back has to live
 *       above the navigation graph. This ViewModel exposes what the add flow announced and performs
 *       the undo as an ordinary soft delete — the same `TransactionRepository.delete` the list's own
 *       delete uses, so an undone save leaves exactly the trace a deleted one does (DB-002).
 * What: the stream of saves, and the undo.
 * Result: the snackbar can show and act without knowing any feature exists (ARC-001).
 * Changelog: 2026-12-03 — Created (ADR-0085).
 *
 * Input:  [recentSaves] — what the add flow announced; [transactions] — the store that deletes.
 * Output: the ViewModel.
 */
@HiltViewModel
class UndoSaveViewModel
    @Inject
    constructor(
        private val recentSaves: RecentSaves,
        private val transactions: TransactionRepository,
    ) : ViewModel() {
        /** Every save announced since the snackbar started listening. */
        val saved: Flow<UndoableSave> get() = recentSaves.saved

        private val outcomeFlow =
            MutableSharedFlow<Boolean>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

        /** Each undo's outcome — `true` when the row was removed — for the snackbar to report. */
        val outcomes: Flow<Boolean> = outcomeFlow.asSharedFlow()

        /**
         * Takes one save back.
         * Why:    launched on `viewModelScope` (structured, ARC-006) rather than exposed as a suspend
         *         function, so the delete outlives a snackbar that leaves composition mid-call; the
         *         result arrives on [outcomes].
         * Result: the row is soft-deleted and `true` is emitted, or the store refused and `false` is.
         *         A save with no row id (a transfer) is ignored — it was never offered an Undo.
         * Input:  [save]. Output: none.
         */
        fun undo(save: UndoableSave) {
            val id = save.transactionId ?: return
            viewModelScope.launch { outcomeFlow.emit(transactions.delete(id) is Ok) }
        }
    }
