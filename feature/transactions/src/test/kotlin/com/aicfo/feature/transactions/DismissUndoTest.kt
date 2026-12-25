package com.aicfo.feature.transactions

import com.aicfo.core.common.AppError
import com.aicfo.data.repository.DeletedItem
import com.aicfo.data.repository.DeletedItemKind
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.domain.engines.recurring.RecurringSeries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * "Not recurring" and "dismiss this alert" can be taken back (ADR-0091; P-07).
 *
 * Why:  both answers are final for the app: it never asks again. A mistaken tap therefore lost a
 *       payment for good, with nothing on screen saying so.
 * What: each dismissal offers Undo with the id the store needs, and a refused one offers nothing.
 * Result: the snackbar always has the right thing to put back.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DismissUndoTest {
    private val sms = FakeSmsRepository()
    private val recurring = FakeRecurringRepository()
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

    /** Input: a rejected repeat. Output: asserts Undo is offered for the row that recorded it. */
    @Test
    fun `rejecting a repeat offers undo`() =
        runTest {
            val offered = offeredUndos()

            transactions().onEvent(RecurringEvent.Dismiss(SERIES))

            assertEquals(listOf(DeletedItem(DeletedItemKind.RECURRING_SUGGESTION, "rule:Netflix")), offered)
        }

    /** Input: a rejection the store refuses. Output: asserts the error shows and no Undo is offered. */
    @Test
    fun `a rejection that was not stored offers no undo`() =
        runTest {
            recurring.failWith = AppError.Storage("disk")
            val offered = offeredUndos()
            val viewModel = transactions()

            viewModel.onEvent(RecurringEvent.Dismiss(SERIES))

            assertEquals(AppError.Storage("disk").code, viewModel.uiState.value.errorCode)
            assertTrue(offered.isEmpty())
        }

    /** Input: a confirmed repeat. Output: asserts no Undo: it can be edited, nothing was lost. */
    @Test
    fun `confirming a repeat offers no undo`() =
        runTest {
            val offered = offeredUndos()

            transactions().onEvent(RecurringEvent.Confirm(SERIES))

            assertTrue(offered.isEmpty())
        }

    /** Input: a dismissed alert. Output: asserts Undo is offered for that draft. */
    @Test
    fun `dismissing an alert offers undo`() =
        runTest {
            val offered = offeredUndos()

            drafts().onEvent(SmsDraftsEvent.Dismiss("d1"))

            assertEquals(listOf(DeletedItem(DeletedItemKind.SMS_DRAFT, "d1")), offered)
        }

    /** Input: a dismissal the store refuses. Output: asserts the error shows and no Undo is offered. */
    @Test
    fun `an alert that was not dismissed offers no undo`() =
        runTest {
            sms.dismissFailsWith = AppError.NotFound
            val offered = offeredUndos()
            val viewModel = drafts()

            viewModel.onEvent(SmsDraftsEvent.Dismiss("d1"))

            assertEquals(AppError.NotFound.code, viewModel.uiState.value.errorCode)
            assertTrue(offered.isEmpty())
        }

    /** Result: the list's ViewModel over the fakes. Input: none. Output: [TransactionsViewModel]. */
    private fun transactions() =
        TransactionsViewModel(
            FakeTransactionRepository(),
            recurring,
            FakeReceiptRepository(),
            FakeAccountRepository(),
            recentDeletes,
        )

    /** Result: the alert screen's ViewModel. Input: none. Output: [SmsDraftsViewModel]. */
    private fun drafts() = SmsDraftsViewModel(sms, FakeAccountRepository(), recentDeletes)

    /** Result: a list that fills as Undo is offered. Input: the running test. Output: the live list. */
    private fun TestScope.offeredUndos(): List<DeletedItem> =
        mutableListOf<DeletedItem>().also { offered ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { recentDeletes.deleted.toList(offered) }
        }

    private companion object {
        val SERIES: RecurringSeries = series(merchant = "Netflix", minor = -649_00L)
    }
}
