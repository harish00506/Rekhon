package com.aicfo.app.undo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.Ok
import com.aicfo.data.repository.DeletedItem
import com.aicfo.data.repository.DeletedItemRepository
import com.aicfo.data.repository.RecentDeletes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The app-level half of "Deleted · Undo" (ADR-0091; P-07).
 *
 * Why:  an account, goal, holding or budget is deleted on one tap. The offer to take that back sits
 *       above the navigation graph, like [UndoSaveViewModel]'s, so it survives leaving the screen.
 * What: the stream of deletes, and the undo.
 * Result: the snackbar can show and act without knowing which feature deleted (ARC-001).
 * Changelog: 2026-12-24 — Created (ADR-0091).
 *
 * Input:  [recentDeletes] — what the screens announced; [deletedItems] — the store that restores.
 * Output: the ViewModel.
 */
@HiltViewModel
class UndoDeleteViewModel
    @Inject
    constructor(
        private val recentDeletes: RecentDeletes,
        private val deletedItems: DeletedItemRepository,
    ) : ViewModel() {
        /** Every delete announced since the snackbar started listening. */
        val deleted: Flow<DeletedItem> get() = recentDeletes.deleted

        private val outcomeFlow =
            MutableSharedFlow<Boolean>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

        /** Each undo's outcome — `true` when the item is back — for the snackbar to report. */
        val outcomes: Flow<Boolean> = outcomeFlow.asSharedFlow()

        /**
         * Puts one deleted item back.
         * Why:    launched on `viewModelScope` (ARC-006), so it finishes even if the snackbar goes.
         * Result: the item returns and `true` is emitted, or the store refused and `false` is.
         * Input:  [item]. Output: none.
         */
        fun undo(item: DeletedItem) {
            viewModelScope.launch { outcomeFlow.emit(deletedItems.restore(item) is Ok) }
        }
    }
