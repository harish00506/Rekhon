package com.aicfo.feature.transactions

import app.cash.turbine.test
import com.aicfo.data.repository.RepositoryFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * A row's own bin offers the Undo that a bulk delete does (ADR-0091; FR-TXN-008).
 *
 * Why:  its own file because `TransactionsViewModelTest` is at detekt's class limit.
 * What: one row deleted and put back, with both legs of a transfer.
 * Result: neither way of deleting a transaction can lose its Undo.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsRowDeleteTest {
    private val repository = FakeTransactionRepository()
    private val accounts = FakeAccountRepository()
    private val recurring = FakeRecurringRepository()
    private val receipts = FakeReceiptRepository()
    private val recentDeletes = RepositoryFactory.recentDeletes()

    /** Input: none. Output: `viewModelScope` runs on a test dispatcher. */
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    /** Input: none. Output: restores the real main dispatcher. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `deleting one row can be undone, both legs of a transfer included`() =
        runTest {
            // Screen review 2026-12-24: the bin on a row removed it for good on one tap, while
            // deleting the same row by selecting it offered Undo.
            repository.deleteAllReturns = listOf("tfr:1:out", "tfr:1:in")
            val viewModel = TransactionsViewModel(repository, recurring, receipts, accounts, recentDeletes)

            viewModel.onEvent(TransactionsEvent.Delete("tfr:1:out"))

            viewModel.uiState.test {
                assertEquals(UndoBatch(listOf("tfr:1:out", "tfr:1:in"), selectedCount = 1), awaitItem().undo)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.onEvent(BulkEvent.Undo)
            assertEquals("restoreAll:tfr:1:out,tfr:1:in", repository.bulkCalls.last())
        }
}
