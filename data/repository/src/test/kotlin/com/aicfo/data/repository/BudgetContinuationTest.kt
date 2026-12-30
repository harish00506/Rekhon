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
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.budget.BudgetEngineFactory
import com.aicfo.domain.engines.classification.ClassificationEngineFactory
import com.aicfo.domain.engines.nature.NatureEngineFactory
import com.aicfo.domain.engines.quicksetup.BudgetEnvelope
import com.aicfo.domain.engines.quicksetup.BudgetNature.INVEST
import com.aicfo.domain.engines.quicksetup.BudgetNature.NEED
import com.aicfo.domain.engines.quicksetup.BudgetNature.WANT
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Budgets across a month end (ADR-0095; FR-BUD-001).
 * Why:  every budget disappeared on the 1st, and no test ever moved the clock past one.
 * What: December's budgets read on 1 January and later, through the real repository and database.
 * Changelog: 2026-12-29 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BudgetContinuationTest {
    private lateinit var database: CfoDatabase
    private lateinit var budgets: BudgetRepository
    private lateinit var transactions: TransactionRepository
    private lateinit var categories: CategoryRepository
    private lateinit var account: String

    private val clock = FakeClock(initialMillis = Instant.parse("2026-12-29T06:00:00Z").toEpochMilli())
    private val dispatcher = UnconfinedTestDispatcher()
    private val profile = MutableStateFlow("local")

    /** Output: an empty ledger with the default categories, on 29 December 2026. */
    @Before
    fun setUp() =
        runTest(dispatcher) {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            database =
                Room.inMemoryDatabaseBuilder(context, CfoDatabase::class.java).allowMainThreadQueries().build()
            val dispatchers = TestDispatchers(dispatcher)
            val ids = FakeIdGenerator()
            transactions =
                RepositoryFactory.transactions(
                    database, clock, ids, dispatchers, profile, ClassificationEngineFactory.create(),
                    NatureEngineFactory.create(),
                )
            categories = RepositoryFactory.categories(database, clock, ids, dispatchers, profile)
            budgets =
                RepositoryFactory.budgets(
                    database, BudgetEngineFactory.create(), clock, dispatchers, profile,
                    MutableStateFlow(AppCurrency.INR),
                )
            categories.ensureSeeded()
            account =
                RepositoryFactory.accounts(database, clock, ids, dispatchers, profile)
                    .create(AccountDraft("Savings", AccountType.BANK, Money(5_00_000_00L), "INR"))
                    .expectOk().id
        }

    /** Output: closes the database between tests. */
    @After
    fun tearDown() = database.close()

    @Test
    fun `a December budget is still there on the 1st of January`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()

            daysPass(3)

            assertEquals(LocalDate.of(2027, 1, 1), clock.today())
            assertEquals(Money(4_000_00L), budgetFor(DINING).planned)
            assertEquals("a new month has its own spending", Money.ZERO, budgetFor(DINING).status.spent)
        }

    @Test
    fun `its alert works in the new month without opening the budgets page`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()
            daysPass(5)
            spend(DINING, Money(4_500_00L))

            assertEquals(listOf(DINING), budgets.pendingAlerts().expectOk().map { it.category.name })
        }

    @Test
    fun `a removed budget stays removed`() =
        runTest(dispatcher) {
            val id = budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()
            budgets.deleteBudget(id).expectOk()
            daysPass(3)
            assertTrue(budgetFor(DINING).isUnbudgeted)
        }

    @Test
    fun `one removed in January does not come back in January or February`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()
            daysPass(3)
            budgets.deleteBudget(checkNotNull(budgetFor(DINING).id)).expectOk()

            assertTrue(budgetFor(DINING).isUnbudgeted)
            daysPass(31)
            assertTrue(budgetFor(DINING).isUnbudgeted)
        }

    @Test
    fun `one set in January is not overwritten by December's`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()
            daysPass(3)
            budgets.setBudget(idOf(DINING), Money(6_000_00L), rolloverEnabled = false).expectOk()

            assertEquals(Money(6_000_00L), budgetFor(DINING).planned)
            assertEquals(Money(6_000_00L), budgetFor(DINING).planned)
        }

    @Test
    fun `a budget survives months in which the app was never opened`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = true).expectOk()
            daysPass(70)

            // February was filled too, so its unspent 4,000 is carried into March, once.
            val march = budgetFor(DINING)
            assertEquals(Money(4_000_00L), march.planned)
            assertEquals(Money(4_000_00L), march.status.carriedOver)
        }

    @Test
    fun `a deleted category's budget does not continue`() =
        runTest(dispatcher) {
            val id = idOf(DINING)
            budgets.setBudget(id, Money(4_000_00L), rolloverEnabled = false).expectOk()
            val row = checkNotNull(database.categoryDao().findById(id))
            database.categoryDao().update(row.copy(deletedAtUtcMillis = clock.nowUtcMillis()))
            daysPass(3)
            budgets.observeBudgets().first()

            assertTrue(database.budgetDao().categoryBudgetsForPeriod("local", "2027-01-01").isEmpty())
        }

    @Test
    fun `accepting the review's amount keeps the choice to carry over`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = true).expectOk()
            listOf("2026-10-10", "2026-11-10", "2026-12-10").forEach { spend(DINING, Money(9_000_00L), it) }
            daysPass(3)

            val card = checkNotNull(budgets.observeReview().first())
            val proposed = checkNotNull(card.categories.single { it.categoryName == DINING }.proposal).amount

            budgets.acceptReviewProposal(idOf(DINING)).expectOk()

            assertEquals(proposed, budgetFor(DINING).planned)
            assertTrue(budgetFor(DINING).rolloverEnabled)
        }

    /**
     * Input: a monthly plan and a Dining budget in December; then January, with the budgets carried over.
     * Output: the plan is still there. It was read from the newest month with any budget, and January's
     *         first row was Dining's, so income and planned savings left Safe to spend (2026-12-30).
     */
    @Test
    fun `carrying a budget over does not hide the monthly plan`() =
        runTest(dispatcher) {
            val envelopes = listOf(NEED to 40_000_00L, WANT to 24_000_00L, INVEST to 16_000_00L)
            database.budgetDao().upsertAll(
                envelopes.map { (nature, amount) ->
                    BudgetEnvelope(nature, Money(amount), RuleCitation("RULE-503020", "1.0"))
                        .toEntity("local", "2026-12-01", clock.nowUtcMillis())
                },
            )
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()
            daysPass(3)
            assertEquals(Money(4_000_00L), budgetFor(DINING).planned)

            val dispatchers = TestDispatchers(dispatcher)
            val plan =
                RepositoryFactory.quickSetup(
                    database,
                    clock,
                    dispatchers,
                    profile,
                ).observeLatestEnvelopes().first()

            assertEquals(envelopes, plan.map { it.nature to it.amount.minor })
        }

    @Test
    fun `the user's budgets never reach the demo`() =
        runTest(dispatcher) {
            budgets.setBudget(idOf(DINING), Money(4_000_00L), rolloverEnabled = false).expectOk()
            daysPass(3)
            profile.value = "demo"

            assertTrue(budgets.observeBudgets().first().all { it.isUnbudgeted })
        }

    private fun daysPass(days: Long) = clock.advanceBy(Duration.ofDays(days))

    private suspend fun idOf(name: String): String = categories.observeCategories().first().first { it.name == name }.id

    private suspend fun budgetFor(name: String): CategoryBudget =
        budgets.observeBudgets().first().first { it.category.name == name }

    private suspend fun spend(
        name: String,
        amount: Money,
        isoDate: String = clock.today().toString(),
    ) = transactions.create(
        TransactionDraft(
            accountId = account,
            amount = Money(-amount.minor),
            categoryId = idOf(name),
            bookedOn = LocalDate.parse(isoDate),
        ),
    ).expectOk()

    /** Unwraps a success, or fails the test with the error. Input: the receiver. Output: [T]. */
    private fun <T> Result<T, AppError>.expectOk(): T =
        when (this) {
            is Ok -> value
            is Err -> throw AssertionError("expected Ok, got $error")
        }

    private companion object {
        const val DINING = "Dining"
    }
}
