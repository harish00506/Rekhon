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
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Loan
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.classification.ClassificationEngineFactory
import com.aicfo.domain.engines.goals.GoalEngineFactory
import com.aicfo.domain.engines.loan.LoanEngineFactory
import com.aicfo.domain.engines.nature.NatureEngineFactory
import com.aicfo.domain.engines.quicksetup.QuickSetupEngineFactory
import com.aicfo.domain.engines.quicksetup.QuickSetupInput
import com.aicfo.domain.engines.safetospend.SafeToSpendEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

/**
 * Safe to spend and spare money over a household's second month (ADR-0097; RULE-STS 1.1, P-03).
 *
 * Why:    each bill has to leave the figure once, before and after it is paid, in every month. Every
 *         expected amount is worked by hand from income 80,000, a buffer of 4,000 and savings of 16,000,
 *         which leave **60,000** before any bill.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MonthCommitmentsTest {
    private lateinit var database: CfoDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var accounts: AccountRepository
    private lateinit var categories: CategoryRepository
    private lateinit var loans: LoanRepository
    private lateinit var quickSetup: QuickSetupRepository
    private lateinit var safeToSpend: SafeToSpendRepository
    private lateinit var rent: RentRepository
    private lateinit var bank: String
    private val clock = FakeClock(initialMillis = Instant.parse("2027-01-01T06:00:00Z").toEpochMilli())
    private val ids = FakeIdGenerator()
    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = TestDispatchers(dispatcher)
    private val profile = MutableStateFlow(PROFILE)

    /** Output: the repositories over a fresh database, with the plan saved and one bank account. */
    @Before
    fun setUp() =
        runTest(dispatcher) {
            database =
                Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                    .allowMainThreadQueries().build()
            val natures = NatureEngineFactory.create()
            transactions =
                RepositoryFactory.transactions(
                    database, clock, ids, dispatchers, profile, ClassificationEngineFactory.create(), natures,
                )
            accounts = RepositoryFactory.accounts(database, clock, ids, dispatchers, profile)
            categories = RepositoryFactory.categories(database, clock, ids, dispatchers, profile)
            loans = RepositoryFactory.loans(database, LoanEngineFactory.create(), clock, dispatchers, profile)
            quickSetup = RepositoryFactory.quickSetup(database, clock, dispatchers, profile)
            rent = RentRepositoryFactory.create(database, clock, dispatchers, profile)
            val goals =
                RepositoryFactory.goals(database, GoalEngineFactory.create(), clock, ids, dispatchers, profile)
            safeToSpend =
                RepositoryFactory.safeToSpend(
                    transactions = transactions,
                    database = database,
                    quickSetup = quickSetup,
                    goals = goals,
                    loans = loans,
                    natureEngine = natures,
                    engine = SafeToSpendEngineFactory.create(),
                    clock = clock,
                    dispatchers = dispatchers,
                    activeProfileId = profile,
                )
            saveSetup(rentTyped = null)
            categories.ensureSeeded()
            bank = open(AccountType.BANK)
        }

    @After
    fun tearDown() = database.close()

    @Test
    fun `last month's rent is due again this month, and paying it changes nothing`() =
        runTest(dispatcher) {
            bill("Landlord", 20_000, firstDue = "2026-12-05")

            assertLeft(40_000)
            on("2027-01-05") { pay(20_000, "Landlord") }
            assertLeft(40_000)
        }

    @Test
    fun `rent paid two days early is taken off once`() =
        runTest(dispatcher) {
            bill("Landlord", 20_000, firstDue = "2026-12-05")

            on("2027-01-03") { pay(20_000, "Landlord") }

            assertLeft(40_000)
        }

    @Test
    fun `rent for January paid on 30 December leaves January free, and February owes it again`() =
        runTest(dispatcher) {
            bill("Landlord", 20_000, firstDue = "2026-12-05")
            pay(20_000, "Landlord", on = "2026-12-05")
            pay(20_000, "Landlord", on = "2026-12-30")

            assertLeft(60_000)
            clock.setTo(noon("2027-02-01"))
            assertLeft(40_000)
        }

    @Test
    fun `a new rent replaces the old one`() =
        runTest(dispatcher) {
            bill("Landlord", 20_000, firstDue = "2026-11-05")
            pay(20_000, "Landlord", on = "2026-12-05")
            bill("Landlord", 22_000, firstDue = "2027-01-05")

            on("2027-01-05") { pay(22_000, "Landlord") }
            assertLeft(38_000)
            clock.setTo(noon("2027-02-01"))
            assertLeft(38_000)
        }

    @Test
    fun `two phones at one operator are two bills`() =
        runTest(dispatcher) {
            bill("Jio", 500, firstDue = "2026-12-10")
            bill("Jio", 999, firstDue = "2026-12-20")
            pay(500, "Jio", on = "2026-12-10")
            pay(999, "Jio", on = "2026-12-20")

            assertLeft(60_000 - 1_499)
        }

    @Test
    fun `a SIP is inside the planned savings, unless it is larger than them`() =
        runTest(dispatcher) {
            bill("Groww", 5_000, firstDue = "2026-12-10")
            pay(5_000, "Groww", category = "Investment", on = "2026-12-10")
            assertLeft(60_000)

            bill("Zerodha", 15_000, firstDue = "2026-12-12")
            pay(15_000, "Zerodha", category = "Investment", on = "2026-12-12")
            assertLeft(56_000)
            on("2027-01-10") { pay(5_000, "Groww", category = "Investment") }
            assertLeft(56_000)
        }

    @Test
    fun `an EMI is set aside from the first day, and a prepayment does not ruin the month`() =
        runTest(dispatcher) {
            val loan = loanWithTerms()

            assertLeft(45_000)
            on("2027-01-05") { payLoan(loan, 15_000) }
            assertLeft(45_000)
            payLoan(loan, 200_000)
            assertLeft(45_000)
        }

    @Test
    fun `an EMI the bank message left uncategorised is counted once`() =
        runTest(dispatcher) {
            loanWithTerms()
            bill("HDFC Loan", 15_000, firstDue = "2026-12-05")

            assertLeft(45_000)
            on("2027-01-05") { pay(15_000, "HDFC Loan") }
            assertLeft(45_000)
        }

    @Test
    fun `without terms, the EMI counts once it is paid, by transfer or as an expense`() =
        runTest(dispatcher) {
            val loan = open(AccountType.LOAN)
            assertLeft(60_000)

            on("2027-01-05") { payLoan(loan, 15_000) }
            assertLeft(45_000)
            pay(10_000, "Bajaj", category = "EMI")
            assertLeft(35_000)
        }

    @Test
    fun `paying the credit card is not an EMI`() =
        runTest(dispatcher) {
            val card = open(AccountType.CREDIT_CARD)
            payLoan(card, 30_000)

            assertLeft(60_000)
        }

    @Test
    fun `rent typed at setup counts once the user says so, and never twice`() =
        runTest(dispatcher) {
            saveSetup(rentTyped = 25_000)
            assertLeft(60_000)
            assertEquals(rupees(25_000), rent.observeUncounted().first())

            rent.count(RentKind.RENT, day = 5).expectOk()
            assertLeft(35_000)
            assertNull(rent.observeUncounted().first())

            on("2027-01-05") { pay(25_000, "Landlord") }
            assertLeft(35_000)
            bill("Landlord", 25_000, firstDue = "2027-02-05")
            assertLeft(35_000)
            saveSetup(rentTyped = 25_000)
            clock.setTo(noon("2027-02-01"))
            assertLeft(35_000)
        }

    @Test
    fun `saving setup again keeps the rent counted, at its new amount`() =
        runTest(dispatcher) {
            saveSetup(rentTyped = 25_000)
            rent.count(RentKind.RENT, day = 5).expectOk()

            saveSetup(rentTyped = 26_000)

            assertLeft(34_000)
        }

    @Test
    fun `maintenance in the rent category does not pay the rent`() =
        runTest(dispatcher) {
            saveSetup(rentTyped = 25_000)
            rent.count(RentKind.RENT, day = 5).expectOk()

            pay(2_000, "Society", category = "Rent")

            assertLeft(33_000)
        }

    @Test
    fun `rent left blank at setup is no longer counted`() =
        runTest(dispatcher) {
            saveSetup(rentTyped = 25_000)
            rent.count(RentKind.RENT, day = 5).expectOk()

            saveSetup(rentTyped = null)

            assertLeft(60_000)
        }

    @Test
    fun `an EMI typed at setup and entered as a loan is counted once`() =
        runTest(dispatcher) {
            saveSetup(rentTyped = 15_000)
            rent.count(RentKind.EMI, day = 5).expectOk()
            assertLeft(45_000)

            val loan = loanWithTerms()
            assertLeft(45_000)
            on("2027-01-04") { payLoan(loan, 15_000) }
            assertLeft(45_000)
        }

    @Test
    fun `counting rent that was never typed is refused`() =
        runTest(dispatcher) {
            assertNull(rent.observeUncounted().first())
            assertEquals(true, rent.count(RentKind.RENT, day = 5).isErr)
        }

    @Test
    fun `the demo is never asked about a rent nobody typed`() =
        runTest(dispatcher) {
            saveSetup(rentTyped = 25_000)
            val typed = database.recurringRuleDao().observeForProfile(PROFILE).first()
            database.recurringRuleDao().upsertAll(typed.map { it.copy(source = SOURCE_DEMO) })

            assertNull(rent.observeUncounted().first())
        }

    /**
     * Input:  rent 20,000, EMI 15,000, SIP 5,000, a card bill, and December and January on record.
     * Output: 60,000 − 20,000 − 15,000 = 25,000 all through January; and what January had spare:
     *         80,000 − 20,000 rent − 20,000 groceries − 15,000 EMI = 25,000.
     */
    @Test
    fun `one household, its second month`() =
        runTest(dispatcher) {
            val loan = loanWithTerms()
            val card = open(AccountType.CREDIT_CARD)
            bill("Landlord", 20_000, firstDue = "2026-12-05")
            bill("Groww", 5_000, firstDue = "2026-12-10")
            listOf("2026-10", "2026-11", "2026-12").forEach { month -> liveThrough(month, loan) }

            assertLeft(25_000)
            on("2027-01-05") {
                pay(20_000, "Landlord")
                payLoan(loan, 15_000)
            }
            assertLeft(25_000)
            on("2027-01-10") {
                pay(5_000, "Groww", category = "Investment")
                payLoan(card, 12_000)
            }
            assertLeft(25_000)

            val spare = RepositoryFactory.surplus(transactions, quickSetup, dispatchers)
            assertEquals(rupees(25_000), spare.observeMonthlySurplus().first().amount)
            val health = HealthSignals.savings(transactions.observeMonthlyLedger(3).first())
            assertEquals("the health score saves the same", rupees(25_000), health.months.first().saved)
        }

    // --- helpers ---------------------------------------------------------------------------------

    /** Records one ordinary month: salary, rent, groceries, EMI, SIP. Input: [month] — ISO; [loan]. */
    private suspend fun liveThrough(
        month: String,
        loan: String,
    ) {
        transactions.create(TransactionDraft(bank, rupees(80_000), bookedOn = LocalDate.parse("$month-01"))).expectOk()
        pay(20_000, "Landlord", category = "Rent", on = "$month-05")
        pay(20_000, "DMart", category = "Groceries", on = "$month-08")
        payLoan(loan, 15_000, on = "$month-05")
        pay(5_000, "Groww", category = "Investment", on = "$month-10")
    }

    private suspend fun assertLeft(expected: Long) =
        assertEquals(rupees(expected), safeToSpend.observeSafeToSpend().first()?.amount)

    private suspend fun on(
        day: String,
        act: suspend () -> Unit,
    ) {
        clock.setTo(noon(day))
        act()
    }

    private suspend fun pay(
        amount: Long,
        payee: String,
        category: String? = null,
        on: String? = null,
    ) {
        transactions.create(
            TransactionDraft(
                accountId = bank,
                amount = rupees(-amount),
                categoryId =
                    category?.let {
                            name ->
                        categories.observeCategories().first().first { it.name == name }.id
                    },
                merchant = payee,
                bookedOn = on?.let(LocalDate::parse),
            ),
        ).expectOk()
    }

    private suspend fun payLoan(
        account: String,
        amount: Long,
        on: String? = null,
    ) {
        transactions.createTransfer(
            TransferDraft(bank, account, rupees(amount), bookedOn = on?.let(LocalDate::parse)),
        ).expectOk()
    }

    private suspend fun open(type: AccountType): String =
        accounts.create(AccountDraft(type.name, type, Money.ZERO, "INR")).expectOk().id

    /** Result: a loan account whose terms ask for 15,000 on the 5th. Output: its id. */
    private suspend fun loanWithTerms(): String {
        val account = open(AccountType.LOAN)
        loans.save(Loan(account, rupees(1_000_000), 900, 120, "2026-06-05", rupees(15_000))).expectOk()
        return account
    }

    private suspend fun bill(
        payee: String,
        amount: Long,
        firstDue: String,
    ) = database.recurringRuleDao().upsertAll(
        listOf(
            RecurringRuleEntity(
                id = "$payee:$amount",
                profileId = PROFILE,
                name = payee,
                amountMinor = rupees(-amount).minor,
                cadence = "monthly",
                nextDueIsoDate = firstDue,
                source = "detected",
                isConfirmed = true,
                createdAtUtcMillis = clock.nowUtcMillis(),
                updatedAtUtcMillis = clock.nowUtcMillis(),
            ),
        ),
    )

    /** Saves setup the way onboarding and Settings do. Input: [rentTyped] — rupees, or `null` for blank. */
    private suspend fun saveSetup(rentTyped: Long?) {
        val input =
            QuickSetupInput(
                monthlyIncome = rupees(80_000),
                rentOrEmi = rentTyped?.let(::rupees),
                typicalSavings = rupees(16_000),
                periodStartIsoDate = clock.today().withDayOfMonth(1).toString(),
                nowUtcMillis = clock.nowUtcMillis(),
            )
        val plan = QuickSetupEngineFactory.create().plan(input).expectOk()
        quickSetup.applySeeds(plan, ProfileSeed("Asha", "Asia/Kolkata", "INR", PROFILE)).expectOk()
    }

    private fun <T> Result<T, AppError>.expectOk(): T = checkNotNull((this as? Ok)?.value) { "expected Ok, got $this" }

    private fun noon(day: String): Long = Instant.parse("${day}T06:30:00Z").toEpochMilli()

    private fun rupees(whole: Long): Money = Money(whole * 100L)

    private companion object {
        const val PROFILE = "local"
    }
}
