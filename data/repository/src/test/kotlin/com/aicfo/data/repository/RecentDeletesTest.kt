package com.aicfo.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The "Deleted · Undo" channel (ADR-0091).
 *
 * Why:  replaying an old delete to a snackbar that appears later would offer Undo on something long
 *       past, so "delivered while listening, never afterwards" is the property to pin.
 * What: an unheard delete is not replayed; later ones arrive in order.
 * Result: the snackbar sees exactly the deletes made while it was there.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecentDeletesTest {
    @Test
    fun `a collector receives what is deleted from then on, in order`() =
        runTest(UnconfinedTestDispatcher()) {
            val channel = RepositoryFactory.recentDeletes()
            channel.announce(DeletedItem(DeletedItemKind.GOAL, "before"))
            val received = mutableListOf<DeletedItem>()
            val job = launch { channel.deleted.collect { received += it } }

            val first = DeletedItem(DeletedItemKind.ACCOUNT, "account:1")
            val second = DeletedItem(DeletedItemKind.BUDGET, "budget:1")
            channel.announce(first)
            channel.announce(second)

            assertEquals(listOf(first, second), received)
            job.cancel()
        }
}
