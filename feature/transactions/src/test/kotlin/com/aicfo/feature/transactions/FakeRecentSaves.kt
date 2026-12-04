package com.aicfo.feature.transactions

import com.aicfo.data.repository.RecentSaves
import com.aicfo.data.repository.UndoableSave
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * A [RecentSaves] that records what the add flow announced (ADR-0085).
 * Why:    the add screen's tests are about *what* it hands on for Undo; the snackbar is `:app`'s.
 * Result: every announcement, in order.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
class FakeRecentSaves : RecentSaves {
    /** Every save announced. */
    val announced: MutableList<UndoableSave> = mutableListOf()

    override val saved: Flow<UndoableSave> = emptyFlow()

    override fun announce(save: UndoableSave) {
        announced += save
    }
}
