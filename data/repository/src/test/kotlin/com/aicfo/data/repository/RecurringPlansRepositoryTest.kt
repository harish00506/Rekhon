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
import com.aicfo.core.model.TransactionSource
import com.aicfo.domain.engines.classification.ClassificationEngineFactory
import com.aicfo.domain.engines.nature.NatureEngineFactory
import com.aicfo.domain.engines.recurring.RecurringEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/**
 * One payee, several recharge plans, end to end over Room (FR-TXN-006, schema 35).
 *
 * Why:  the owner's case — "in Jio there are multiple costs and different tiers of recharges, and it
 *       is not able to track the recurring recharge for different patterns". The engine splits a
 *       payee into tiers and plans; these tests prove the repositories around it keep the tiers apart
 *       where it matters: proposals, decisions, rule ids, plan tags, renames and the next SMS.
 * What: two tiers proposed and decided separately; an N-day cadence stored as its code; a tag
 *       reaching only one price; a tier rule becoming the plan's rule; a rename keeping the plan;
 *       untagging; a new import inheriting the plan.
 * Result: each of a payee's recurring costs is tracked, decided and renamed on its own.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
@RunWith(RobolectricTestRunner::class)
class RecurringPlansRepositoryTest {
    private lateinit var database: CfoDatabase
    private lateinit var recurring: RecurringRepository
    private lateinit var edits: MerchantEditRepository
    private val clock = FakeClock(initialMillis = Instant.parse("2026-12-20T06:30:00Z").toEpochMilli())

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        val dispatchers = TestDispatchers(Dispatchers.Unconfined)
        recurring =
            RepositoryFactory.recurring(
                database,
                RecurringEngineFactory.create(),
                clock,
                dispatchers,
                MutableStateFlow(PROFILE),
            )
        edits = RepositoryFactory.merchantEdit(database, clock, dispatchers)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** A ₹299 28-day plan and a ₹719 84-day plan are two proposals; an add-on is neither. */
    @Test
    fun `two plans on one payee are proposed separately`() =
        runTest {
            insertTiers()

            val series = recurring.observeSuggestions().first()

            assertEquals(listOf(-299_00L, -719_00L), series.map { it.medianAmount.minor })
            assertEquals(listOf(28, 84), series.map { it.everyDays })
        }

    /** Confirming the ₹299 plan leaves the ₹719 plan proposed, under its own rule id and code. */
    @Test
    fun `confirming one plan does not hide the other`() =
        runTest {
            insertTiers()
            val short = recurring.observeSuggestions().first().first()

            recurring.confirm(short).ok()

            val left = recurring.observeSuggestions().first()
            assertEquals(listOf(-719_00L), left.map { it.medianAmount.minor })
            val rule = database.recurringRuleDao().observeForProfile(PROFILE).first().single()
            assertEquals(recurringRuleId(PROFILE, "Jio", Money(-299_00L)), rule.id)
            assertEquals("every_28_days", rule.cadence)
        }

    /** Tagging one ₹299 recharge tags every ₹299 Jio row, and only those. */
    @Test
    fun `a plan tag reaches one price only`() =
        runTest {
            insertTiers()

            edits.apply(MerchantEdit("t:s0", "Jio", plan = " Unlimited 28d ")).ok()

            assertEquals(List(3) { "Unlimited 28d" }, (0..2).map { plan("t:s$it") })
            assertNull(plan("t:l0"))
            assertNull(plan("t:addon"))
            val tagged = recurring.observeSuggestions().first().first { it.plan != null }
            assertEquals("Jio · Unlimited 28d", tagged.label)
        }

    /** A tier rule the user confirmed becomes the plan's rule, so the plan is not proposed again. */
    @Test
    fun `tagging moves the confirmed tier rule onto the plan`() =
        runTest {
            insertTiers()
            recurring.confirm(recurring.observeSuggestions().first().first()).ok()

            edits.apply(MerchantEdit("t:s0", "Jio", plan = "Unlimited 28d")).ok()

            val rule = database.recurringRuleDao().observeForProfile(PROFILE).first().single()
            assertEquals("Jio · Unlimited 28d", rule.name)
            assertEquals(recurringRuleId(PROFILE, "Jio · Unlimited 28d"), rule.id)
            assertEquals(listOf(-719_00L), recurring.observeSuggestions().first().map { it.medianAmount.minor })
        }

    /** A stopped plan is not proposed again at its price, and is at a new one (ADR-0094). */
    @Test
    fun `a stopped plan comes back only at a new price`() =
        runTest {
            insertTiers()
            edits.apply(MerchantEdit("t:s0", "Jio", plan = "Unlimited 28d")).ok()
            recurring.confirm(recurring.observeSuggestions().first().first { it.plan != null }).ok()
            val id = recurringRuleId(PROFILE, "Jio · Unlimited 28d")

            database.recurringRuleDao().softDelete(id, clock.nowUtcMillis())
            assertEquals(emptyList<String?>(), recurring.observeSuggestions().first().mapNotNull { it.plan })

            clock.setTo(Instant.parse("2027-01-25T06:30:00Z").toEpochMilli())
            listOf("2026-11-24", "2026-12-22", "2027-01-19").forEachIndexed { i, day ->
                insert("t:n$i", -349_00L, day)
                val row = checkNotNull(database.transactionDao().findById("t:n$i"))
                database.transactionDao().upsert(row.copy(recurringPlan = "Unlimited 28d"))
            }

            val offered = recurring.observeSuggestions().first().single { it.plan != null }
            assertEquals(Money(-349_00L), offered.medianAmount)
            assertEquals("2027-02-16", offered.nextDueIsoDate)
        }

    /** Renaming the payee keeps the plan in the rule's name. */
    @Test
    fun `a rename keeps the plan`() =
        runTest {
            insertTiers()
            edits.apply(MerchantEdit("t:s0", "Jio", plan = "Unlimited 28d")).ok()
            recurring.confirm(recurring.observeSuggestions().first().first { it.plan != null }).ok()

            edits.apply(MerchantEdit("t:s0", "Jio Prepaid")).ok()

            val rule = database.recurringRuleDao().observeForProfile(PROFILE).first().single()
            assertEquals("Jio Prepaid · Unlimited 28d", rule.name)
            assertEquals(recurringRuleId(PROFILE, "Jio Prepaid · Unlimited 28d"), rule.id)
        }

    /** Clearing the field untags the price's rows; an untouched field leaves the tag alone. */
    @Test
    fun `clearing the plan untags, and leaving it alone keeps it`() =
        runTest {
            insertTiers()
            edits.apply(MerchantEdit("t:s0", "Jio", plan = "Unlimited 28d")).ok()

            edits.apply(MerchantEdit("t:s1", "Jio")).ok()
            assertEquals("Unlimited 28d", plan("t:s2"))

            edits.apply(MerchantEdit("t:s1", "Jio", plan = "")).ok()
            assertNull(plan("t:s2"))
        }

    /** The next ₹299 SMS from Jio arrives tagged; a ₹719 one does not. */
    @Test
    fun `the next recharge at that price arrives tagged`() =
        runTest {
            val dispatchers = TestDispatchers(Dispatchers.Unconfined)
            val ids = FakeIdGenerator()
            val profile = MutableStateFlow(PROFILE)
            val accounts = RepositoryFactory.accounts(database, clock, ids, dispatchers, profile)
            val transactions =
                RepositoryFactory.transactions(
                    database,
                    clock,
                    ids,
                    dispatchers,
                    profile,
                    ClassificationEngineFactory.create(),
                    NatureEngineFactory.create(),
                )
            val account =
                accounts.create(AccountDraft("HDFC Savings", AccountType.BANK, Money(1_00_000_00L), "INR")).ok()
            val first = transactions.create(sms(account.id, -299_00L)).ok()
            edits.apply(MerchantEdit(first.id, "Jio", plan = "Unlimited 28d")).ok()

            val next = transactions.create(sms(account.id, -299_00L)).ok()
            val other = transactions.create(sms(account.id, -719_00L)).ok()

            assertEquals("Unlimited 28d", next.recurringPlan)
            assertNull(other.recurringPlan)
        }

    // --- fixtures ----------------------------------------------------------------------------------

    /** Writes a 28-day ₹299 plan, an 84-day ₹719 plan and one ₹19 add-on, all named "Jio". */
    private suspend fun insertTiers() {
        listOf("2026-09-01", "2026-09-29", "2026-10-27").forEachIndexed { i, d -> insert("t:s$i", -299_00L, d) }
        listOf("2026-03-01", "2026-05-24", "2026-08-16").forEachIndexed { i, d -> insert("t:l$i", -719_00L, d) }
        insert("t:addon", -19_00L, "2026-10-05")
    }

    /** Result: one SMS row written straight to the DAO. Input: [id], [amountMinor], [bookedOn]. */
    private suspend fun insert(
        id: String,
        amountMinor: Long,
        bookedOn: String,
    ) = database.transactionDao().upsert(
        TransactionEntity(
            id = id,
            profileId = PROFILE,
            accountId = "a:bank",
            amountMinor = amountMinor,
            currencyCode = "INR",
            occurredAtUtcMillis = clock.nowUtcMillis(),
            bookedOnIsoDate = bookedOn,
            merchant = "Jio",
            source = "sms",
            type = "expense",
            createdAtUtcMillis = clock.nowUtcMillis(),
            updatedAtUtcMillis = clock.nowUtcMillis(),
        ),
    )

    /** Result: an SMS draft from Jio. Input: [accountId]; [minor]. Output: [TransactionDraft]. */
    private fun sms(
        accountId: String,
        minor: Long,
    ) = TransactionDraft(accountId = accountId, amount = Money(minor), merchant = "Jio", source = TransactionSource.SMS)

    /** Result: a row's stored plan. Input: [id]. Output: the tag, or null. */
    private suspend fun plan(id: String): String? = database.transactionDao().findById(id)?.recurringPlan

    /** Result: the value of an `Ok`, or a test failure naming the error. */
    private fun <T> Result<T, AppError>.ok(): T = (this as? Ok)?.value ?: throw AssertionError("expected Ok, got $this")

    private companion object {
        const val PROFILE = "p:test"
    }
}
