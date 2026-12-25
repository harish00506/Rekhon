package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.FakeIdGenerator
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.TransactionEntity
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.networth.NetWorthEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

/**
 * The balance a user types is what the account holds now (ADR-0092; DB-001, FR-ACC-006).
 *
 * Why:  a first SMS scan reads back to January, so older transactions arrive after the balance was
 *       typed. They are already inside it, and counting them again gives a wrong balance.
 * What: creating, back-dating, editing, the cache repair and the balance on an earlier day.
 * Result: the typed amount stays true until something dated that day or later changes it.
 * Changelog: 2026-12-24 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StatedBalanceTest {
    private val clock = FakeClock()
    private lateinit var database: CfoDatabase
    private lateinit var accounts: AccountRepository

    /** Input: none. Output: an in-memory database and the repository over it. */
    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        accounts =
            RepositoryFactory.accounts(
                database = database,
                clock = clock,
                ids = FakeIdGenerator(),
                dispatchers = TestDispatchers(UnconfinedTestDispatcher()),
                activeProfileId = flowOf(PROFILE),
            )
    }

    /** Input: none. Output: closes the database between tests. */
    @After
    fun tearDown() = database.close()

    @Test
    fun `a transaction dated before the balance was typed does not change it`() =
        runTest {
            val id = createAccount(50_000_00L)

            spend(id, 2_000_00L, daysAgo = 5)

            assertEquals(Money(50_000_00L), balanceOf(id))
            assertEquals(Money(50_000_00L), accounts.observeAccounts().first().single().balance)
        }

    @Test
    fun `a transaction dated the same day does change it`() =
        runTest {
            val id = createAccount(50_000_00L)

            spend(id, 2_000_00L, daysAgo = 0)

            assertEquals(Money(48_000_00L), balanceOf(id))
        }

    @Test
    fun `an earlier day gets back what the account held then`() =
        runTest {
            val id = createAccount(50_000_00L)
            spend(id, 2_000_00L, daysAgo = 5)

            assertEquals(50_000_00L, netWorthBalance(daysAgo = 5))
            assertEquals(52_000_00L, netWorthBalance(daysAgo = 6))
        }

    @Test
    fun `an account from before this rule counts every transaction, as it always did`() =
        runTest {
            val id = createAccount(50_000_00L)
            val row = database.accountDao().findWithBalance(id, today())!!.account
            database.accountDao().update(row.copy(balanceStatedOnIsoDate = null))

            spend(id, 2_000_00L, daysAgo = 5)

            assertEquals(Money(48_000_00L), balanceOf(id))
        }

    @Test
    fun `the cache repair agrees with the balance on screen`() =
        runTest {
            val id = createAccount(50_000_00L)
            spend(id, 2_000_00L, daysAgo = 5)
            assertEquals("nothing drifted", Ok(0), accounts.refreshCachedBalances())

            spend(id, 1_000_00L, daysAgo = 0)
            assertEquals(Ok(1), accounts.refreshCachedBalances())

            val cached = database.accountDao().findWithBalance(id, today())!!.account.currentBalanceMinor
            assertEquals(balanceOf(id).minor, cached)
        }

    @Test
    fun `correcting the balance before anything is recorded leaves no adjustment`() =
        runTest {
            val id = createAccount(5_000_00L)

            accounts.update(id, draft(Money(50_000_00L))).expectOk()

            assertEquals(Money(50_000_00L), balanceOf(id))
            assertEquals(emptyList<Long>(), adjustments())
        }

    @Test
    fun `changing the balance after spending posts the difference as one adjustment`() =
        runTest {
            val id = createAccount(50_000_00L)
            spend(id, 2_000_00L, daysAgo = 0)

            val updated = accounts.update(id, draft(Money(47_500_00L))).expectOk()

            assertEquals(Money(47_500_00L), updated.balance)
            assertEquals("the typed amount is untouched", Money(50_000_00L), updated.openingBalance)
            assertEquals(listOf(-500_00L), adjustments())
        }

    @Test
    fun `the typed balance shows even when what was recorded cancels out`() =
        runTest {
            // Found by proofs/Cfo.lean: money in yesterday and the same out today sum to nothing.
            val threeDaysAgo = clock.today().minusDays(3).toString()
            val id = accounts.create(draft(Money(10_000_00L)).copy(statedOnIsoDate = threeDaysAgo)).expectOk().id
            spend(id, -500_00L, daysAgo = 1)
            spend(id, 500_00L, daysAgo = 0)

            val updated = accounts.update(id, draft(Money(12_000_00L))).expectOk()

            assertEquals(Money(12_000_00L), updated.balance)
            assertEquals(listOf(2_000_00L), adjustments())
        }

    @Test
    fun `an edit that names no balance, or the same one, moves nothing`() =
        runTest {
            val id = createAccount(50_000_00L)
            spend(id, 2_000_00L, daysAgo = 0)

            accounts.update(id, draft(null)).expectOk()
            accounts.update(id, draft(Money(48_000_00L))).expectOk()

            assertEquals(Money(48_000_00L), balanceOf(id))
            assertEquals(emptyList<Long>(), adjustments())
        }

    @Test
    fun `a balance from an earlier day counts only what is dated that day or later`() =
        runTest {
            val threeDaysAgo = clock.today().minusDays(3).toString()
            val id = accounts.create(draft(Money(50_000_00L)).copy(statedOnIsoDate = threeDaysAgo)).expectOk().id

            spend(id, 900_00L, daysAgo = 4)
            assertEquals(Money(50_000_00L), balanceOf(id))

            spend(id, 2_000_00L, daysAgo = 2)
            assertEquals(Money(48_000_00L), balanceOf(id))
        }

    @Test
    fun `a day still to come, or one that is not a date, is stored as today`() {
        val balance = draft(Money(1_00L))

        assertEquals(today(), balance.copy(statedOnIsoDate = "2999-01-01").statedOn(today()))
        assertEquals(today(), balance.copy(statedOnIsoDate = "yesterday").statedOn(today()))
        assertEquals(today(), balance.statedOn(today()))
    }

    @Test
    fun `a new account with no amount holds nothing`() =
        runTest {
            assertEquals(Money.ZERO, accounts.create(draft(null)).expectOk().balance)
        }

    @Test
    fun `a card's typed debt is not raised by older spending`() =
        runTest {
            val card = draft(Money(-18_000_00L)).copy(type = AccountType.CREDIT_CARD)
            val id = accounts.create(card).expectOk().id

            spend(id, 2_000_00L, daysAgo = 5)

            assertEquals(Money(-18_000_00L), balanceOf(id))
        }

    @Test
    fun `an old transaction marks the net-worth days before it as stale`() =
        runTest {
            // The app has run for ten days; the account is added today, then an SMS from day five.
            val netWorth = netWorthRepository()
            val firstDay = today()
            netWorth.snapshotUpToToday().expectOk()
            clock.advanceBy(Duration.ofDays(10))
            val id = createAccount(50_000_00L)
            netWorth.snapshotUpToToday().expectOk()
            clock.advanceBy(Duration.ofMinutes(1))

            spend(id, 2_000_00L, daysAgo = 5)

            val snapshots = database.netWorthSnapshotDao()
            assertEquals("the days before the spend held more", firstDay, snapshots.findEarliestStaleDay(PROFILE))
            netWorth.repairStaleHistory().expectOk()
            assertEquals(52_000_00L, snapshots.findForDate(PROFILE, firstDay)?.netWorthMinor)
            assertEquals(50_000_00L, snapshots.findForDate(PROFILE, today())?.netWorthMinor)
            assertEquals("a second run has nothing left to do", null, snapshots.findEarliestStaleDay(PROFILE))
        }

    // --- fixtures ---------------------------------------------------------------------------------

    /** Result: the new account's id. Input: [minor] — what it holds now, in paise. Output: [String]. */
    private suspend fun createAccount(minor: Long): String = accounts.create(draft(Money(minor))).expectOk().id

    /** Result: a bank account draft. Input: [balance]. Output: [AccountDraft]. */
    private fun draft(balance: Money?) =
        AccountDraft(name = "HDFC", type = AccountType.BANK, openingBalance = balance, currencyCode = "INR")

    /** Result: today, ISO (TIM-002). Input: none. Output: [String]. */
    private fun today(): String = clock.today().toString()

    /** Result: the balance the screens show. Input: [id]. Output: [Money]. */
    private suspend fun balanceOf(id: String): Money = accounts.find(id).expectOk().balance

    /** Result: the single account's balance that many days ago. Input: [daysAgo]. Output: paise. */
    private suspend fun netWorthBalance(daysAgo: Long): Long {
        val day = clock.today().minusDays(daysAgo).toString()
        val row = database.accountDao().balancesForNetWorth(PROFILE, day).single()
        return row.account.openingBalanceMinor + row.movementMinor
    }

    /** Result: the amount of every adjustment posted. Input: none. Output: `List<Long>`, paise. */
    private fun adjustments(): List<Long> =
        database.query("SELECT amount_minor FROM transactions WHERE type = 'adjustment'", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }

    /** Writes one expense. Input: [accountId]; [minor] — a positive amount; [daysAgo]. Output: none. */
    private suspend fun spend(
        accountId: String,
        minor: Long,
        daysAgo: Long,
    ) {
        val now = clock.nowUtcMillis()
        database.transactionDao().upsert(
            TransactionEntity(
                id = "txn:spend:$daysAgo",
                profileId = PROFILE,
                accountId = accountId,
                amountMinor = -minor,
                currencyCode = "INR",
                occurredAtUtcMillis = now,
                bookedOnIsoDate = clock.today().minusDays(daysAgo).toString(),
                source = "sms",
                type = "expense",
                createdAtUtcMillis = now,
                updatedAtUtcMillis = now,
            ),
        )
    }

    /** Result: the net-worth store over the same database. Input: none. Output: [NetWorthRepository]. */
    private fun netWorthRepository(): NetWorthRepository =
        RepositoryFactory.netWorth(
            database = database,
            engine = NetWorthEngineFactory.create(),
            clock = clock,
            dispatchers = TestDispatchers(UnconfinedTestDispatcher()),
            activeProfileId = flowOf(PROFILE),
        )

    /** Result: the value, or a failure naming the error. Input: the receiver. Output: [T]. */
    private fun <T> Result<T, AppError>.expectOk(): T = (this as? Ok)?.value ?: throw AssertionError("got $this")

    private companion object {
        const val PROFILE = "local"
    }
}
