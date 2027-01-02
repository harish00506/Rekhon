package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.FakeIdGenerator
import com.aicfo.core.common.Ok
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.common.getOrNull
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.SmsDraftEntity
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.classification.ClassificationEngineFactory
import com.aicfo.domain.engines.nature.NatureEngineFactory
import com.aicfo.domain.engines.sms.SmsEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * One bank message, one payment (FR-TXN-009, §23).
 *
 * Why:  adding a message writes a payment and then marks the message as added. Nothing checked the
 *       mark first, and nothing undid the payment when the mark failed; either way the same spend
 *       ended up in the ledger twice.
 * What: a message added twice, and one whose mark is refused by the database.
 * Result: the ledger holds the payment once, or not at all.
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class SmsAcceptOnceTest {
    private lateinit var database: CfoDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var accounts: AccountRepository
    private lateinit var repository: SmsRepository
    private val clock = FakeClock(initialMillis = 1_786_082_400_000L)

    /** Input: none. Output: a database holding one waiting message, and the repository over it. */
    @Before
    fun setUp() =
        runTest {
            database =
                Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                    .allowMainThreadQueries()
                    .build()
            val io = TestDispatchers(Dispatchers.Unconfined)
            val ids = FakeIdGenerator()
            val profile = MutableStateFlow(PROFILE)
            transactions =
                RepositoryFactory.transactions(
                    database, clock, ids, io, profile, ClassificationEngineFactory.create(),
                    NatureEngineFactory.create(),
                )
            accounts = RepositoryFactory.accounts(database, clock, ids, io, profile)
            repository =
                RepositoryFactory.sms(
                    database = database,
                    transactions = transactions,
                    reader = FakeSmsInboxReader(),
                    engine = SmsEngineFactory.create(),
                    consents = FakeConsentStore(),
                    settings = FakeSettingsStore(),
                    clock = clock,
                    ids = ids,
                    dispatchers = io,
                    activeProfileId = profile,
                )
            database.smsDraftDao().insertIfNew(waitingMessage())
            Unit
        }

    /** Input: none. Output: closed. */
    @After
    fun tearDown() {
        database.close()
    }

    /** Input: as named. Output: asserts the second is refused and one payment is stored. */
    @Test
    fun `a message already added is not added again`() =
        runTest {
            val draft = payment()

            assertTrue(repository.accept(MESSAGE, draft) is Ok)
            assertEquals(Err(AppError.NotFound), repository.accept(MESSAGE, draft))

            assertEquals(1, transactions.liveTransactions().size)
        }

    /** Input: the mark refused once. Output: asserts nothing was kept, and a retry stores one payment. */
    @Test
    fun `a payment whose message could not be marked is not kept`() =
        runTest {
            val draft = payment()
            val sql = database.openHelper.writableDatabase
            sql.execSQL("CREATE TRIGGER refuse BEFORE UPDATE ON sms_draft BEGIN SELECT RAISE(ABORT, 'full'); END")

            assertTrue(repository.accept(MESSAGE, draft) is Err)
            assertEquals(0, transactions.liveTransactions().size)

            sql.execSQL("DROP TRIGGER refuse")
            assertTrue(repository.accept(MESSAGE, draft) is Ok)
            assertEquals(1, transactions.liveTransactions().size)
        }

    /** Result: the payment the message describes, into a new account. Output: [TransactionDraft]. */
    private suspend fun payment(): TransactionDraft {
        val account = accounts.create(AccountDraft("HDFC Savings", AccountType.BANK, Money(0L), currencyCode = "INR"))
        return TransactionDraft(accountId = account.getOrNull()!!.id, amount = Money(-1_250_00L))
    }

    /** Result: one message waiting for a decision. Output: the row. */
    private fun waitingMessage() =
        SmsDraftEntity(
            id = MESSAGE,
            profileId = PROFILE,
            smsId = 71L,
            sender = "VM-HDFCBK",
            amountMinor = 1_250_00L,
            direction = "debit",
            bookedOn = "2026-08-07",
            confidenceBps = 9_000,
            engineVersion = "1.0",
            ruleVersion = "1.0",
            status = SmsRepository.STATUS_PENDING,
            createdAtUtcMillis = clock.nowUtcMillis(),
            updatedAtUtcMillis = clock.nowUtcMillis(),
        )

    private companion object {
        const val PROFILE = "p1"
        const val MESSAGE = "smsd:1"
    }
}
