package com.aicfo.feature.transactions

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.core.model.Account
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.ReceiptRepository
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SmsDraft
import com.aicfo.data.repository.SmsRepository
import com.aicfo.data.repository.TransactionDraft
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.domain.engines.sms.SmsDirection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * A second tap while the first is still being written (FR-TXN-009, FR-OCR-006, §23).
 *
 * Why:  the shared fakes answer at once, so no test here ever had a write in flight when the next
 *       tap landed. On a phone it does, and the same payment was recorded twice.
 * What: each write is held open on a gate, the button is tapped again, and the writes are counted.
 * Result: one tap or two, one record.
 * Changelog: 2027-01-02 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SavedOnceTest {
    private val sms = FakeSmsRepository()
    private val receipts = FakeReceiptRepository()
    private val ledger = FakeTransactionRepository()
    private val accounts = FakeAccountRepository()
    private val recentDeletes = RepositoryFactory.recentDeletes()
    private val gate = CompletableDeferred<Unit>()

    /** Input: none. Output: one account, one bank message waiting, and inline coroutines. */
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        accounts.setAccounts(ACCOUNT)
        sms.setAccess(consent = true, permission = true)
        sms.setDrafts(DRAFT)
    }

    /** Input: none. Output: the main dispatcher is restored. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Two taps on Add record the bank message once. */
    @Test
    fun `adding a bank message twice records one payment`() {
        val viewModel = SmsDraftsViewModel(HeldSms(), accounts, recentDeletes)

        viewModel.onEvent(SmsDraftsEvent.Accept(DRAFT.id))
        viewModel.onEvent(SmsDraftsEvent.Accept(DRAFT.id))
        gate.complete(Unit)

        assertEquals(listOf(DRAFT.id), sms.accepted.map { it.first })
        assertNull(viewModel.uiState.value.errorCode)
    }

    /** Dismissing a message that is being added does nothing, so Undo cannot bring it back to add again. */
    @Test
    fun `a message being added cannot also be dismissed`() {
        val viewModel = SmsDraftsViewModel(HeldSms(), accounts, recentDeletes)

        viewModel.onEvent(SmsDraftsEvent.Accept(DRAFT.id))
        viewModel.onEvent(SmsDraftsEvent.Dismiss(DRAFT.id))
        gate.complete(Unit)

        assertEquals(1, sms.accepted.size)
        assertEquals(emptyList<String>(), sms.dismissed)
    }

    /** "Add all" owns every message while it runs. */
    @Test
    fun `a message cannot be added on its own while add all is running`() {
        val viewModel = SmsDraftsViewModel(HeldSms(), accounts, recentDeletes)

        viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)
        viewModel.onEvent(SmsDraftsEvent.Accept(DRAFT.id))
        viewModel.onEvent(SmsDraftsEvent.Dismiss(DRAFT.id))
        gate.complete(Unit)

        assertEquals(1, sms.accepted.size)
        assertEquals(emptyList<String>(), sms.dismissed)
    }

    /** The guard lets go when the write fails, so the user can try again. */
    @Test
    fun `a message that could not be added can be tried again`() {
        gate.complete(Unit)
        val viewModel = SmsDraftsViewModel(HeldSms(), accounts, recentDeletes)
        sms.acceptFails = true
        viewModel.onEvent(SmsDraftsEvent.Accept(DRAFT.id))

        sms.acceptFails = false
        viewModel.onEvent(SmsDraftsEvent.Accept(DRAFT.id))

        assertEquals(1, sms.accepted.size)
    }

    /** Two taps on Merge attach the photo once. */
    @Test
    fun `merging a receipt twice attaches it once`() {
        val viewModel = ReceiptReviewViewModel(HeldReceipts(), accounts)
        viewModel.onEvent(ReceiptReviewEvent.ImagePicked(byteArrayOf(1)))

        viewModel.onEvent(ReceiptReviewEvent.MergeInto("txn:1"))
        viewModel.onEvent(ReceiptReviewEvent.MergeInto("txn:1"))
        gate.complete(Unit)

        assertEquals(listOf("txn:1"), receipts.merged)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    /** Two taps on a row's bin delete it once; the second found nothing and showed an error. */
    @Test
    fun `deleting a row twice asks the store once`() {
        ledger.setTransactions(ROW)
        val viewModel =
            TransactionsViewModel(HeldLedger(), FakeRecurringRepository(), receipts, accounts, recentDeletes)

        viewModel.onEvent(TransactionsEvent.Delete(ROW.id))
        viewModel.onEvent(TransactionsEvent.Delete(ROW.id))
        gate.complete(Unit)
        viewModel.onEvent(TransactionsEvent.Delete(ROW.id))

        assertEquals(listOf("deleteAll:${ROW.id}"), ledger.bulkCalls)
        assertEquals(listOf(ROW.id), viewModel.uiState.value.undo?.ids)
    }

    /** The SMS fake, whose [accept] waits for the gate. */
    private inner class HeldSms : SmsRepository by sms {
        override suspend fun accept(
            draftId: String,
            draft: TransactionDraft,
        ): Result<Transaction, AppError> {
            gate.await()
            return sms.accept(draftId, draft)
        }
    }

    /** The receipt fake, whose [mergeInto] waits for the gate. */
    private inner class HeldReceipts : ReceiptRepository by receipts {
        override suspend fun mergeInto(
            transactionId: String,
            imageBytes: ByteArray,
        ): Result<Unit, AppError> {
            gate.await()
            return receipts.mergeInto(transactionId, imageBytes)
        }
    }

    /** The ledger fake, whose [deleteAll] waits for the gate. */
    private inner class HeldLedger : TransactionRepository by ledger {
        override suspend fun deleteAll(ids: List<String>): Result<List<String>, AppError> {
            gate.await()
            return ledger.deleteAll(ids)
        }
    }

    private companion object {
        val ACCOUNT =
            Account(
                id = "a1",
                profileId = "p1",
                name = "HDFC Savings",
                type = AccountType.BANK,
                institution = null,
                openingBalance = Money(0L),
                balance = Money(0L),
                currencyCode = "INR",
                isArchived = false,
            )
        val DRAFT =
            SmsDraft(
                id = "d1",
                sender = "VM-HDFCBK",
                amount = Money(1_250_00L),
                direction = SmsDirection.DEBIT,
                bookedOn = LocalDate.of(2026, 12, 20),
                counterparty = "SWIGGY",
                accountTail = "4521",
                confidenceBps = 9_000,
                isLowConfidence = false,
            )
        val ROW =
            Transaction(
                id = "txn:1",
                accountId = "a1",
                amount = Money(-100_00L),
                occurredAtUtcMillis = 0L,
                bookedOn = "2026-12-20",
                categoryId = null,
                merchant = "Tea",
                note = null,
                source = TransactionSource.MANUAL,
                type = TransactionType.EXPENSE,
            )
    }
}
