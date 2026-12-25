package com.aicfo.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The hand-off between the screen that deleted and the snackbar that offers Undo (ADR-0091).
 *
 * Why:  the counterpart of [RecentSaves], for the same reason: feature modules may not depend on
 *       `:app` or on each other (ARC-001), and the offer has to outlive the screen, because leaving
 *       it is the natural next step after deleting.
 * What: announce a delete; observe announcements. It holds nothing and writes nothing.
 * Result: the newest delete reaches the snackbar whichever screen is showing.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
interface RecentDeletes {
    /** Result: every announced delete, in order, from the moment of collection. Output: a `Flow`. */
    val deleted: Flow<DeletedItem>

    /**
     * Announces one delete that the store has accepted.
     * Result: current collectors receive it; with none, it is dropped. Input: [item]. Output: none.
     */
    fun announce(item: DeletedItem)
}

/** [RecentDeletes] over [latestOnlyFlow]. Changelog: 2026-12-24 — Created (ADR-0091). */
internal class InMemoryRecentDeletes : RecentDeletes {
    private val flow = latestOnlyFlow<DeletedItem>()

    override val deleted: Flow<DeletedItem> = flow.asSharedFlow()

    override fun announce(item: DeletedItem) {
        flow.tryEmit(item)
    }
}
