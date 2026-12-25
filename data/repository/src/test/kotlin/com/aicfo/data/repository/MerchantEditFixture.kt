package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.AccountEntity
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.database.entity.TransactionEntity
import com.aicfo.core.database.entity.TransactionSplitEntity
import com.aicfo.core.model.AccountType
import com.aicfo.domain.engines.recurring.RecurringEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import java.time.Instant

/**
 * The database, the clock and the rows shared by the merchant-edit tests.
 * Why:  the tests are in two files (500-line limit) and need the same fixtures.
 * Changelog: 2026-12-25 — Split out of [MerchantEditRepositoryTest].
 */
abstract class MerchantEditFixture {
    protected lateinit var database: CfoDatabase
    protected lateinit var repository: MerchantEditRepository
    protected val clock = FakeClock(initialMillis = Instant.parse("2026-12-20T06:30:00Z").toEpochMilli())

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = RepositoryFactory.merchantEdit(database, clock, TestDispatchers(Dispatchers.Unconfined))
    }

    @After
    fun tearDown() {
        database.close()
    }

    // --- fixtures ----------------------------------------------------------------------------------

    /** Result: a recurring repository over the same database. Output: [RecurringRepository]. */
    protected fun recurring(): RecurringRepository =
        RepositoryFactory.recurring(
            database,
            RecurringEngineFactory.create(),
            clock,
            TestDispatchers(Dispatchers.Unconfined),
            MutableStateFlow(PROFILE),
        )

    /** Result: the clock moved. Input: [instant] — ISO UTC. Output: none. */
    protected fun at(instant: String) = clock.setTo(Instant.parse(instant).toEpochMilli())

    /** Result: the stored net worth on [isoDate], in paise. Input: [isoDate]. Output: [Long]?. */
    protected suspend fun worthOn(isoDate: String): Long? =
        database.netWorthSnapshotDao().findForDate(PROFILE, isoDate)?.netWorthMinor

    /** Result: a bank account that opened with ₹10,000. Input: none. Output: none. */
    protected suspend fun insertAccount() =
        database.accountDao().upsert(
            AccountEntity(
                id = "a:bank",
                profileId = PROFILE,
                name = "HDFC Savings",
                type = AccountType.BANK.storedValue,
                openingBalanceMinor = 10_000_00L,
                currentBalanceMinor = 10_000_00L,
                currencyCode = "INR",
                createdAtUtcMillis = clock.nowUtcMillis(),
                updatedAtUtcMillis = clock.nowUtcMillis(),
            ),
        )

    /** Result: one row written straight to the DAO. Input: the fields these tests vary. */
    @Suppress("LongParameterList") // A row fixture: the count is the table's, not a design choice.
    protected suspend fun insert(
        id: String,
        merchant: String?,
        bookedOn: String,
        amountMinor: Long = -100_00L,
        type: String = "expense",
        categoryId: String? = null,
        transferId: String? = null,
        profileId: String = PROFILE,
    ) = database.transactionDao().upsert(
        TransactionEntity(
            id = id,
            profileId = profileId,
            accountId = "a:bank",
            amountMinor = amountMinor,
            currencyCode = "INR",
            occurredAtUtcMillis = clock.nowUtcMillis(),
            bookedOnIsoDate = bookedOn,
            categoryId = categoryId,
            merchant = merchant,
            source = "sms",
            type = type,
            transferId = transferId,
            createdAtUtcMillis = clock.nowUtcMillis(),
            updatedAtUtcMillis = clock.nowUtcMillis(),
        ),
    )

    /** Result: a recurring rule named [name]. Input: [name]; [dismissed]. Output: the entity. */
    protected fun rule(
        name: String,
        dismissed: Boolean,
    ) = RecurringRuleEntity(
        id = recurringRuleId(PROFILE, name),
        profileId = PROFILE,
        name = name,
        amountMinor = -100_00L,
        cadence = "monthly",
        nextDueIsoDate = "2026-12-25",
        source = "detected",
        isConfirmed = !dismissed,
        dismissedAtUtcMillis = clock.nowUtcMillis().takeIf { dismissed },
        createdAtUtcMillis = clock.nowUtcMillis(),
        updatedAtUtcMillis = clock.nowUtcMillis(),
    )

    /** Result: one live split line under [parentId]. Output: the entity. */
    protected fun split(parentId: String) =
        TransactionSplitEntity(
            id = "s:$parentId",
            profileId = PROFILE,
            transactionId = parentId,
            amountMinor = -100_00L,
            createdAtUtcMillis = clock.nowUtcMillis(),
            updatedAtUtcMillis = clock.nowUtcMillis(),
        )

    /** Result: the rules named after [key]. Input: a trimmed, lower-cased name. Output: the rows. */
    protected suspend fun rulesNamed(key: String): List<RecurringRuleEntity> =
        database.merchantEditDao().recurringRulesNamed(PROFILE, key)

    /** Result: the live row, or a test failure. Input: [id]. Output: [TransactionEntity]. */
    protected suspend fun row(id: String): TransactionEntity =
        checkNotNull(database.transactionDao().findById(id)) { "row $id is missing" }

    /** Result: a row's stored name, deleted or not. Input: [id]. Output: the merchant column. */
    protected fun storedMerchant(id: String): String? =
        database.openHelper.readableDatabase
            .query("SELECT merchant FROM transactions WHERE id = ?", arrayOf(id))
            .use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    /** Result: the value of an `Ok`, or a test failure naming the error. */
    protected fun <T> Result<T, AppError>.ok(): T =
        (this as? Ok)?.value ?: throw AssertionError("expected Ok, got $this")

    protected companion object {
        const val PROFILE = "p:test"
    }
}
