package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.FakeIdGenerator
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Account
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.classification.ClassificationEngineFactory
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngineFactory
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.nature.NatureEngineFactory
import com.aicfo.domain.engines.quicksetup.QuickSetupEngineFactory
import com.aicfo.domain.engines.quicksetup.QuickSetupInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import java.time.Instant
import java.time.LocalDate

/**
 * What every emergency-fund repository test starts from: a real database, the real engines, and ways to
 * put months of money into them (issue 7.2, ADR-0094).
 *
 * Why:  two test classes ask different questions of the same setup, and two copies of the setup would
 *       drift apart. Result: a subclass holds only its questions.
 * Changelog: 2026-12-29 — Moved out of `EmergencyFundRepositoryTest`, which had passed 500 lines.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class EmergencyFundRepositoryFixture {
    protected lateinit var database: CfoDatabase
    protected lateinit var transactions: TransactionRepository
    protected lateinit var accounts: AccountRepository
    protected lateinit var categories: CategoryRepository
    protected lateinit var quickSetup: QuickSetupRepository
    protected lateinit var emergencyFund: EmergencyFundRepository

    // Mid-month on purpose: the history window is the *closed* months behind this one, and a clock
    // on the 1st or the 31st would let an off-by-one bound pass unnoticed.
    protected val clock = FakeClock(initialMillis = Instant.parse("2026-09-14T06:00:00Z").toEpochMilli())
    protected val ids = FakeIdGenerator()

    // One dispatcher, one scheduler, shared by setUp and every test. `combine` yields
    // between sources, and two schedulers make that throw rather than emit.
    protected val dispatcher = UnconfinedTestDispatcher()
    protected val activeProfileId = MutableStateFlow(REAL_PROFILE)

    // Internal, not protected: the fake is internal to this module and may not leak through a public class.
    internal val settings = FakeSettingsStore()

    /** Input: none. Output: a fresh in-memory database, the repositories, and a seeded taxonomy. */
    @Before
    fun setUp() =
        runTest(dispatcher) {
            database =
                Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    CfoDatabase::class.java,
                ).allowMainThreadQueries().build()
            val dispatchers = TestDispatchers(dispatcher)
            transactions =
                RepositoryFactory.transactions(
                    database, clock, ids, dispatchers, activeProfileId,
                    ClassificationEngineFactory.create(), NatureEngineFactory.create(),
                )
            accounts = RepositoryFactory.accounts(database, clock, ids, dispatchers, activeProfileId)
            categories = RepositoryFactory.categories(database, clock, ids, dispatchers, activeProfileId)
            quickSetup = RepositoryFactory.quickSetup(database, clock, dispatchers, activeProfileId)
            categories.ensureSeeded()
            emergencyFund =
                EmergencyFundFactory.create(
                    reads = EmergencyFundReads(transactions, accounts, quickSetup, settings),
                    database = database,
                    engine = EmergencyFundEngineFactory.create(),
                    natureEngine = NatureEngineFactory.create(),
                    clock = clock,
                    dispatchers = dispatchers,
                    activeProfileId = activeProfileId,
                )
        }

    /** Input: none. Output: closes the database between tests. */
    @After
    fun tearDown() {
        database.close()
    }

    /** Result: the current assessment. Input: none. Output: [EmergencyFundPlan]. */
    protected suspend fun plan(): EmergencyFundPlan = emergencyFund.observeEmergencyFund().first()

    /**
     * Seeds three closed months: groceries of ₹30,000 / ₹40,000 / ₹1,00,000 and a steady salary.
     * Result: the bank account. Input: none. Output: the account.
     */
    protected suspend fun seedThreeMonths(): Account {
        val bank = newBank()
        val groceries = idOf("Groceries")
        listOf("2026-06" to 30_000_00L, "2026-07" to 40_000_00L, "2026-08" to 1_00_000_00L)
            .forEach { (month, amount) ->
                expense(bank.id, Money(-amount), LocalDate.parse("$month-10"), groceries)
                income(bank.id, Money(50_000_00L), LocalDate.parse("$month-01"))
            }
        return bank
    }

    /** Result: a bank account opened with ₹2,00,000. Input: none. Output: the account. */
    protected suspend fun newBank() = newAccount(AccountType.BANK, "HDFC Savings", Money(2_00_000_00L))

    /** Result: a saved account. Input: [type]; [name]; [opening]. Output: the account. */
    protected suspend fun newAccount(
        type: AccountType,
        name: String,
        opening: Money,
    ) = database.trackedSince(
        accounts.create(
            AccountDraft(name = name, type = type, openingBalance = opening, currencyCode = "INR"),
        ).expectOk(),
    )

    /** Result: the seeded bank's id. Input: none. Output: [String]. */
    protected suspend fun bankId(): String = accounts.observeAccounts().first().first { it.name == "HDFC Savings" }.id

    /** Result: a saved expense. Input: [accountId]; [amount]; [on]; [categoryId]. Output: none. */
    protected suspend fun expense(
        accountId: String,
        amount: Money,
        on: LocalDate,
        categoryId: String? = null,
    ) {
        transactions.create(
            TransactionDraft(accountId = accountId, amount = amount, categoryId = categoryId, bookedOn = on),
        ).expectOk()
    }

    /** Result: a saved payment. Input: [accountId]; [payee]; [paise]; [on]; [category] — a seeded name. */
    protected suspend fun paid(
        accountId: String,
        payee: String,
        paise: Long,
        on: LocalDate,
        category: String,
    ) {
        transactions.create(
            TransactionDraft(
                accountId = accountId,
                amount = Money(-paise),
                merchant = payee,
                categoryId = idOf(category),
                bookedOn = on,
            ),
        ).expectOk()
    }

    /** Result: a recurring rule the user confirmed. Input: [name]; [paise]; [cadence] — a stored code; [id]. */
    protected suspend fun confirmed(
        name: String,
        paise: Long,
        cadence: String,
        id: String = "rule:$name",
    ) = database.recurringRuleDao().upsertAll(
        listOf(
            RecurringRuleEntity(
                id = id,
                profileId = REAL_PROFILE,
                name = name,
                amountMinor = -paise,
                cadence = cadence,
                nextDueIsoDate = "2026-10-01",
                source = "detected",
                isConfirmed = true,
                createdAtUtcMillis = 0L,
                updatedAtUtcMillis = 0L,
            ),
        ),
    )

    /** Result: a saved income row — a positive amount is `INCOME`. Input: [accountId]; [amount]; [on]. */
    protected suspend fun income(
        accountId: String,
        amount: Money,
        on: LocalDate,
    ) {
        transactions.create(TransactionDraft(accountId = accountId, amount = amount, bookedOn = on)).expectOk()
    }

    /** Result: the seeded category's id. Input: [name]. Output: [String]. */
    protected suspend fun idOf(name: String): String =
        categories.observeCategories().first().first { it.name == name }.id

    /**
     * Writes the onboarding envelopes, so the fallback has something to fall back to.
     * Result: none. Input: none. Output: none.
     */
    protected suspend fun seedEnvelopes() {
        // Through the real engine rather than a hand-built plan, the reasoning
        // `QuickSetupRepositoryTest` gives: a fixture would let this pass against an envelope the
        // engine never produces. ₹1,00,000 income with ₹20,000 rent keeps needs inside RULE-50-30-20's
        // 50% band with no metro flex, so the NEED envelope is exactly ₹50,000.
        val plan =
            (
                QuickSetupEngineFactory.create().plan(
                    QuickSetupInput(
                        monthlyIncome = Money(1_00_000_00L),
                        rentOrEmi = Money(20_000_00L),
                        typicalSavings = Money(20_000_00L),
                        periodStartIsoDate = "2026-09-01",
                        nowUtcMillis = clock.nowUtcMillis(),
                    ),
                ) as Ok
            ).value
        quickSetup.applySeeds(
            plan,
            ProfileSeed(displayName = "Arjun", timeZoneId = "Asia/Kolkata", currencyCode = "INR"),
        ).expectOk()
    }

    /**
     * Unwraps a result the test expects to have succeeded.
     * Why:    an `Err` here is a test failure, and `as Ok` would report it as a `ClassCastException`
     *         naming neither the code nor the call.
     * Result: the value. Input: the receiver. Output: [T]; throws [AssertionError] on an `Err`.
     * Changelog: 2026-09-02 — Created for issue 7.2.
     */
    protected fun <T> Result<T, AppError>.expectOk(): T =
        when (this) {
            is Ok -> value
            is Err -> throw AssertionError("expected Ok, got Err(${error.code})")
        }

    protected companion object {
        const val REAL_PROFILE = "local"
    }
}
