package com.aicfo.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The "Saved · Undo" channel (ADR-0085).
 *
 * Why:  its two properties are both choices, so both are pinned: a collector receives every save in
 *       order, and a save nobody is listening for is **not** replayed later — replaying would offer
 *       Undo on something the user did long ago.
 * What: delivery in order; no replay to a late collector.
 * Result: the snackbar sees exactly the saves made while it was there.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecentSavesTest {
    @Test
    fun `a collector receives every save, in order`() =
        runTest(UnconfinedTestDispatcher()) {
            val channel = RepositoryFactory.recentSaves()
            val received = mutableListOf<UndoableSave>()
            val job = launch { channel.saved.collect { received += it } }

            channel.announce(UndoableSave("txn:1", "100"))
            channel.announce(UndoableSave(null, "5000"))

            assertEquals(listOf(UndoableSave("txn:1", "100"), UndoableSave(null, "5000")), received)
            job.cancel()
        }

    @Test
    fun `a save nobody heard is not replayed to a late collector`() =
        runTest(UnconfinedTestDispatcher()) {
            val channel = RepositoryFactory.recentSaves()
            channel.announce(UndoableSave("txn:1", "100"))

            val received = mutableListOf<UndoableSave>()
            val job = launch { channel.saved.collect { received += it } }

            assertTrue(received.isEmpty())
            job.cancel()
        }
}
