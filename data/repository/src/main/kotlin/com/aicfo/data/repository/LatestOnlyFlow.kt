package com.aicfo.data.repository

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * The flow behind both snackbar hand-offs, [RecentSaves] and [RecentDeletes].
 * Why:    no replay: the snackbar is composed whenever the app is unlocked, and replaying to a new
 *         collector (after a rotation, say) would offer Undo on something long past. One buffer slot,
 *         dropping the oldest, so a slow collector is offered only the newest.
 * Result: a flow that delivers what happens while someone is listening, and nothing older.
 * Input:  none. Output: the flow.
 * Changelog: 2026-12-24 — Extracted from `InMemoryRecentSaves` (ADR-0091).
 */
internal fun <T> latestOnlyFlow(): MutableSharedFlow<T> =
    MutableSharedFlow(replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
