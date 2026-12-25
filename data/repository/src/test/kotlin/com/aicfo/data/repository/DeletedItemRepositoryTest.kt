package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.FakeIdGenerator
import com.aicfo.core.common.Ok
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.AssetClass
import com.aicfo.core.model.LotKind
import com.aicfo.core.model.Money
import com.aicfo.core.model.Quantity
import com.aicfo.domain.engines.budget.BudgetEngineFactory
import com.aicfo.domain.engines.goals.GoalEngineFactory
import com.aicfo.domain.engines.investment.InvestmentEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

/**
 * Undo puts back exactly what the delete removed (ADR-0091; DB-002).
 *
 * Why:  "Undo" is a promise, and each way of breaking it still looks like it worked: an account that
 *       returns with a different balance, a holding that returns without its purchases, or one that
 *       returns with a purchase the user had removed earlier. These run the real deletes against a
 *       real SQL engine, because the promise is about rows.
 * What: every kind there and back, the lots that must and must not return, a double tap on Delete,
 *       the profile boundary, and an undo with nothing to undo.
 * Result: a mistaken tap can be taken back without side effects.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DeletedItemRepositoryTest {
    private lateinit var database: CfoDatabase
    private lateinit var accounts: AccountRepository
    private lateinit var investments: InvestmentRepository
    private lateinit var goals: GoalRepository
    private lateinit var budgets: BudgetRepository
    private lateinit var deleted: DeletedItemRepository

    private val clock = FakeClock()
    private val ids = FakeIdGenerator()
    private val dispatcher = UnconfinedTestDispatcher()
    private val profile = MutableStateFlow(REAL)

    /** Input: none. Output: an in-memory database and the real repositories over it. */
    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries().build()
        val io = TestDispatchers(dispatcher)
        accounts = RepositoryFactory.accounts(database, clock, ids, io, profile)
        investments =
            RepositoryFactory.investments(database, InvestmentEngineFactory.create(), clock, ids, io, profile)
        goals = RepositoryFactory.goals(database, GoalEngineFactory.create(), clock, ids, io, profile)
        budgets = RepositoryFactory.budgets(database, BudgetEngineFactory.create(), clock, io, profile)
        deleted = RepositoryFactory.deletedItems(database, clock, io, profile)
    }

    /** Input: none. Output: closes the database between tests. */
    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `an account comes back as it was, balance included`() =
        runTest(dispatcher) {
            val id = newAccount(AccountType.BANK)
            val before = accounts.observeAccounts(includeArchived = false).first()
            accounts.delete(id).ok()
            assertTrue(accounts.observeAccounts(includeArchived = false).first().isEmpty())

            deleted.restore(DeletedItem(DeletedItemKind.ACCOUNT, id)).ok()

            val after = accounts.observeAccounts(includeArchived = false).first()
            assertEquals(before.map { it.id to it.name }, after.map { it.id to it.name })
            assertEquals(before.map { it.balance }, after.map { it.balance })
        }

    @Test
    fun `a goal comes back`() =
        runTest(dispatcher) {
            val id =
                goals.save(
                    GoalDraft("Bike", Money(90_000_00L), "2027-06-01", Money(0), Money(5_000_00L)),
                ).ok()
            goals.delete(id).ok()
            assertTrue(database.goalDao().observeForProfile(REAL).first().isEmpty())

            deleted.restore(DeletedItem(DeletedItemKind.GOAL, id)).ok()

            assertEquals(listOf(id), database.goalDao().observeForProfile(REAL).first().map { it.id })
        }

    @Test
    fun `a budget comes back with its amount`() =
        runTest(dispatcher) {
            val categories = RepositoryFactory.categories(database, clock, ids, TestDispatchers(dispatcher), profile)
            categories.ensureSeeded()
            val categoryId = budgets.observeBudgets().first().first().category.id
            val id = budgets.setBudget(categoryId, Money(8_000_00L), rolloverEnabled = false).ok()
            val before = budgets.observeBudgets().first()
            budgets.deleteBudget(id).ok()
            assertTrue("the delete changed something", before != budgets.observeBudgets().first())

            deleted.restore(DeletedItem(DeletedItemKind.BUDGET, id)).ok()

            assertEquals(before, budgets.observeBudgets().first())
        }

    @Test
    fun `a holding comes back with its lots, but not with one removed earlier`() =
        runTest(dispatcher) {
            val id = newHolding()
            val removedEarlier = investments.saveLot(lot(id, "2026-01-05")).ok()
            val kept = investments.saveLot(lot(id, "2026-02-05")).ok()
            investments.deleteLot(removedEarlier).ok()
            clock.advanceBy(Duration.ofMinutes(1))
            investments.deleteHolding(id).ok()

            deleted.restore(DeletedItem(DeletedItemKind.HOLDING, id)).ok()

            assertEquals(id, investments.find(id).ok()?.id)
            assertEquals(listOf(kept), investments.lotsOf(id).ok().map { it.id })
        }

    @Test
    fun `a second tap on delete does not cost the holding its lots`() =
        runTest(dispatcher) {
            // The second delete used to re-stamp the holding but not its lots, and the shared stamp
            // is how Undo finds them.
            val id = newHolding()
            investments.saveLot(lot(id, "2026-02-05")).ok()
            investments.deleteHolding(id).ok()
            clock.advanceBy(Duration.ofMillis(300))
            investments.deleteHolding(id).ok()

            deleted.restore(DeletedItem(DeletedItemKind.HOLDING, id)).ok()

            assertEquals(1, investments.lotsOf(id).ok().size)
        }

    @Test
    fun `another profile cannot undo it`() =
        runTest(dispatcher) {
            val id = newAccount(AccountType.BANK)
            accounts.delete(id).ok()
            profile.value = "profile:demo"

            assertEquals(Err(AppError.NotFound), deleted.restore(DeletedItem(DeletedItemKind.ACCOUNT, id)))

            profile.value = REAL
            assertNull("it stayed deleted", accounts.observeAccounts(includeArchived = false).first().firstOrNull())
        }

    @Test
    fun `undoing something that is not deleted says so`() =
        runTest(dispatcher) {
            val live = newAccount(AccountType.BANK)

            assertEquals(Err(AppError.NotFound), deleted.restore(DeletedItem(DeletedItemKind.ACCOUNT, live)))
            DeletedItemKind.entries.forEach { kind ->
                assertEquals("$kind", Err(AppError.NotFound), deleted.restore(DeletedItem(kind, "missing")))
            }
        }

    /** Result: a stored account's id. Input: [type]. Output: [String]. */
    private suspend fun newAccount(type: AccountType): String =
        accounts.create(AccountDraft("HDFC", type, Money(12_345_67L), "INR")).ok().id

    /** Result: a stored holding's id, on a new investment account. Input: none. Output: [String]. */
    private suspend fun newHolding(): String =
        investments.saveHolding(
            HoldingDraft(
                accountId = newAccount(AccountType.INVESTMENT),
                name = "Flexi Cap",
                assetClass = AssetClass.EQUITY,
                unitPrice = Money(8_250),
                pricedOnIsoDate = "2026-01-01",
            ),
        ).ok()

    /** Result: a purchase of [holdingId] on [day]. Input: both. Output: [LotDraft]. */
    private fun lot(
        holdingId: String,
        day: String,
    ) = LotDraft(holdingId, LotKind.BUY, day, Quantity(100 * Quantity.SCALE), Money(750_000))

    /** Result: the value, failing the test on an error. Input: the receiver. Output: [T]. */
    private fun <T> com.aicfo.core.common.Result<T, AppError>.ok(): T = (this as Ok).value

    private companion object {
        const val REAL = "profile:real"
    }
}
