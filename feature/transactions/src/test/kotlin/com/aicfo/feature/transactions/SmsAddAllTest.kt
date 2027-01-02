package com.aicfo.feature.transactions

import com.aicfo.core.model.Account
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SmsDraft
import com.aicfo.domain.engines.sms.SmsDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * "Add all" on the SMS review screen (2026-12-09).
 *
 * Why:  the owner asked for a year of bank alerts to go into the ledger in one action, with
 *       safeguards. These tests pin the safeguards: a confirmation before any write, flagged drafts
 *       and likely duplicates left for review, edits honoured, the ledger written oldest first, and
 *       duplicates judged against the ledger as it was, not against rows this action just wrote.
 * What: [SmsDraftsViewModel] with [SmsBulkAccept] against the in-memory SMS fake.
 * Result: the bulk path is pinned without a device or a database.
 * Changelog: 2026-12-09 — Created; also pins the scan on opening the screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SmsAddAllTest {
    private val sms = FakeSmsRepository()
    private val accounts = FakeAccountRepository()
    private val recentDeletes = RepositoryFactory.recentDeletes()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        accounts.setAccounts(ACCOUNT)
        sms.setAccess(consent = true, permission = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Input: "Add all" tapped. Output: a confirmation, and nothing written yet. */
    @Test
    fun `add all asks before it writes`() =
        runTest {
            sms.setDrafts(draft("d1"))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)

            assertTrue(viewModel.uiState.value.isConfirmingAddAll)
            assertTrue("nothing before the confirm", sms.accepted.isEmpty())
        }

    /** Input: confirm cancelled. Output: no write, dialog closed. */
    @Test
    fun `cancelling writes nothing`() =
        runTest {
            sms.setDrafts(draft("d1"))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)
            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)

            viewModel.onEvent(SmsDraftsEvent.AddAllCancelled)

            assertFalse(viewModel.uiState.value.isConfirmingAddAll)
            assertTrue(sms.accepted.isEmpty())
        }

    /** Input: clear, flagged and duplicate drafts, confirmed. Output: only the clear ones added. */
    @Test
    fun `flagged drafts and likely duplicates stay for review`() =
        runTest {
            sms.duplicateMagnitudes = setOf(99_900L)
            sms.setDrafts(
                draft("clear1", amount = Money(12_000L)),
                draft("flagged", amount = Money(50_000L), isLowConfidence = true),
                draft("dup", amount = Money(99_900L)),
                draft("clear2", amount = Money(30_000L), direction = SmsDirection.CREDIT),
            )
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)
            viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)

            assertEquals(setOf("clear1", "clear2"), sms.accepted.map { it.first }.toSet())
            assertEquals(SmsBulkOutcome(added = 2, leftForReview = 2), viewModel.uiState.value.lastBulk)
            assertEquals(
                "signs follow the alert",
                Money(30_000L),
                sms.accepted.first { it.first == "clear2" }.second.amount,
            )
        }

    /** Input: drafts on three days. Output: written oldest first, into the selected account. */
    @Test
    fun `the ledger is written oldest first into the selected account`() =
        runTest {
            sms.setDrafts(
                draft("new", day = 20),
                draft("old", day = 2),
                draft("mid", day = 11),
            )
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)
            viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)

            assertEquals(listOf("old", "mid", "new"), sms.accepted.map { it.first })
            assertTrue(sms.accepted.all { it.second.accountId == ACCOUNT.id })
        }

    /** Input: two equal payments on one day. Output: both added; neither blocks the other. */
    @Test
    fun `two equal payments on one day are both added`() =
        runTest {
            sms.setDrafts(draft("tea1", amount = Money(2_000L)), draft("tea2", amount = Money(2_000L)))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)
            viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)

            assertEquals(2, sms.accepted.size)
            assertEquals("every check ran before any write", 2, sms.duplicateChecks.size)
        }

    /** Input: an edited amount and payee. Output: the edits are what is saved. */
    @Test
    fun `the user's edits are what is saved`() =
        runTest {
            sms.setDrafts(draft("d1", amount = Money(12_000L)))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)
            viewModel.onEvent(SmsDraftsEvent.AmountEdited("d1", "150"))
            viewModel.onEvent(SmsDraftsEvent.MerchantEdited("d1", "Tea stall"))

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)
            viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)

            val saved = sms.accepted.single().second
            assertEquals(Money(-15_000L), saved.amount)
            assertEquals("Tea stall", saved.merchant)
        }

    /** Input: an amount corrected to one already in the ledger. Output: left for review, like any duplicate. */
    @Test
    fun `a corrected amount is the one checked for duplicates`() =
        runTest {
            sms.duplicateMagnitudes = setOf(15_000L)
            sms.setDrafts(draft("d1", amount = Money(12_000L)))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)
            viewModel.onEvent(SmsDraftsEvent.AmountEdited("d1", "150"))

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)
            viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)

            assertTrue(sms.accepted.isEmpty())
            assertEquals(SmsBulkOutcome(added = 0, leftForReview = 1), viewModel.uiState.value.lastBulk)
        }

    /** Input: a write that fails. Output: the banner, and the running flag cleared. */
    @Test
    fun `a failed write shows the banner`() =
        runTest {
            sms.acceptFails = true
            sms.setDrafts(draft("d1"))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)
            viewModel.onEvent(SmsDraftsEvent.AddAllConfirmed)

            assertNotNull(viewModel.uiState.value.errorCode)
            assertFalse(viewModel.uiState.value.isAddingAll)
        }

    /**
     * Input:  the screen opened with access granted and drafts already waiting.
     * Output: one scan, without a tap. The owner's 49 old drafts hid the only scan button, so the
     *         year's re-read never started (2026-12-09).
     */
    @Test
    fun `opening the screen scans once even with drafts waiting`() =
        runTest {
            sms.setDrafts(draft("old"))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            assertEquals(1, sms.scanCount)
            viewModel.onEvent(SmsDraftsEvent.AccountSelected(ACCOUNT.id))
            assertEquals("not again on an unrelated update", 1, sms.scanCount)
        }

    /** Input: only flagged drafts. Output: "Add all" is not offered and a request does nothing. */
    @Test
    fun `nothing eligible means no add all`() =
        runTest {
            sms.setDrafts(draft("flagged", isLowConfidence = true))
            val viewModel = SmsDraftsViewModel(sms, accounts, recentDeletes)

            viewModel.onEvent(SmsDraftsEvent.AddAllRequested)

            assertFalse(viewModel.uiState.value.canAddAll)
            assertFalse(viewModel.uiState.value.isConfirmingAddAll)
        }

    /** Result: one pending draft. Input: the fields under test. Output: [SmsDraft]. */
    private fun draft(
        id: String,
        amount: Money = Money(12_000L),
        direction: SmsDirection = SmsDirection.DEBIT,
        isLowConfidence: Boolean = false,
        day: Int = 5,
    ): SmsDraft =
        SmsDraft(
            id = id,
            sender = "VM-BOBTXN",
            amount = amount,
            direction = direction,
            bookedOn = LocalDate.of(2026, 12, day),
            counterparty = "shop@upi",
            accountTail = "4821",
            confidenceBps = if (isLowConfidence) 5_500 else 9_000,
            isLowConfidence = isLowConfidence,
        )

    private companion object {
        val ACCOUNT =
            Account(
                id = "a1",
                profileId = "p1",
                name = "Bank of Baroda",
                type = AccountType.BANK,
                institution = null,
                openingBalance = Money(0L),
                balance = Money(0L),
                currencyCode = "INR",
                isArchived = false,
            )
    }
}
