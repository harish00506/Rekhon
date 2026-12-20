package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.database.entity.TransactionEntity
import com.aicfo.core.database.entity.TransactionSplitEntity
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.recurring.Cadence
import com.aicfo.domain.engines.recurring.RecurringEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/**
 * Editing a payee once renames every transaction and recurring rule that carries it (FR-TXN-005).
 *
 * Why:  the user's case: "playstore@… is a recurring expense on the 25th of the month — if I change
 *       it to Claude, the rest should all change to Claude", and the 28-day recharge series should
 *       follow too. Each test pins one part of that against a real in-memory Room database, because
 *       the behaviour lives in SQL (`LOWER(TRIM(merchant))`, `COALESCE`, the sign flip).
 * What: rename scope, the kept original spelling, category and type, what is never touched
 *       (transfers, split parents, deleted rows, other profiles), recurring rules and refusals.
 * Result: an edit means the payee, never just the tapped row, and never more than the payee.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
@RunWith(RobolectricTestRunner::class)
class MerchantEditRepositoryTest {
    private lateinit var database: CfoDatabase
    private lateinit var repository: MerchantEditRepository
    private val clock = FakeClock(initialMillis = Instant.parse("2026-12-20T06:30:00Z").toEpochMilli())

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

    // --- the user's case ---------------------------------------------------------------------------

    /** Every spelling of the payee is renamed; another payee is not. */
    @Test
    fun `renaming one charge renames every charge with the same name`() =
        runTest {
            insert("t:sep", "playstore@ybl", "2026-09-25")
            insert("t:oct", "PLAYSTORE@YBL", "2026-10-25")
            insert("t:nov", " playstore@ybl ", "2026-11-25")
            insert("t:other", "Swiggy", "2026-11-26")

            val renamed = repository.apply(MerchantEdit("t:oct", "Claude")).ok()

            assertEquals(3, renamed)
            assertEquals(List(3) { "Claude" }, listOf("t:sep", "t:oct", "t:nov").map { row(it).merchant })
            assertEquals("Swiggy", row("t:other").merchant)
        }

    /** The bank's spelling is kept on each row, so the next SMS can be renamed. */
    @Test
    fun `the original spelling is kept, and a second rename keeps the first one`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-11-25")

            repository.apply(MerchantEdit("t:1", "Claude")).ok()
            repository.apply(MerchantEdit("t:1", "Anthropic")).ok()

            assertEquals("Anthropic", row("t:1").merchant)
            assertEquals("the spelling the next SMS will carry", "playstore@ybl", row("t:1").merchantRaw)
        }

    /** After the rename the detector proposes one series under the new name. */
    @Test
    fun `the recurring detector proposes the renamed payee as one series`() =
        runTest {
            insert("t:sep", "playstore@ybl", "2026-09-25")
            insert("t:oct", "playstore@ybl", "2026-10-25")
            insert("t:nov", "playstore@ybl", "2026-11-25")

            repository.apply(MerchantEdit("t:nov", "Claude")).ok()

            val series = recurring().observeSuggestions().first().single()
            assertEquals("Claude", series.merchant)
            assertEquals(Cadence.MONTHLY, series.cadence)
        }

    /** A 28-day recharge series follows a rename too. */
    @Test
    fun `a 28-day recharge series follows the rename`() =
        runTest {
            listOf("2026-09-01", "2026-09-29", "2026-10-27").forEachIndexed { i, day ->
                insert("t:$i", "JIO PREPAID", day)
            }

            repository.apply(MerchantEdit("t:0", "Jio")).ok()

            val series = recurring().observeSuggestions().first().single()
            assertEquals("Jio", series.merchant)
            assertEquals(Cadence.EVERY_N_DAYS to 28, series.cadence to series.everyDays)
        }

    // --- recurring rules -------------------------------------------------------------------------

    /** A confirmed rule moves to the new name and its id is re-derived from it. */
    @Test
    fun `a confirmed recurring rule is renamed and re-keyed`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-11-25")
            database.recurringRuleDao().upsertAll(listOf(rule("playstore@ybl", dismissed = false)))

            repository.apply(MerchantEdit("t:1", "Claude", categoryId = "c:subs")).ok()

            val rules = rulesNamed("claude")
            assertEquals(
                "keyed by its price tier",
                listOf(
                    recurringRuleId(PROFILE, "Claude", Money(-100_00L)),
                ),
                rules.map {
                    it.id
                },
            )
            assertEquals("c:subs", rules.single().categoryId)
            assertEquals(emptyList<RecurringRuleEntity>(), rulesNamed("playstore@ybl"))
        }

    /** A dismissed rule stays dismissed under the new name, so the proposal does not come back. */
    @Test
    fun `a dismissed rule stays dismissed under the new name`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-10-25")
            insert("t:2", "playstore@ybl", "2026-11-25")
            database.recurringRuleDao().upsertAll(listOf(rule("playstore@ybl", dismissed = true)))

            repository.apply(MerchantEdit("t:1", "Claude")).ok()

            assertNotNull(rulesNamed("claude").single().dismissedAtUtcMillis)
            assertEquals(emptyList<Any>(), recurring().observeSuggestions().first())
        }

    // --- category and type -------------------------------------------------------------------------

    /** A new category reaches every plain row of the payee; a rename alone changes no category. */
    @Test
    fun `a category reaches every plain row, and a rename alone leaves categories alone`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-10-25", categoryId = "c:a")
            insert("t:2", "playstore@ybl", "2026-11-25", categoryId = "c:b")

            repository.apply(MerchantEdit("t:1", "Claude")).ok()
            assertEquals(listOf("c:a", "c:b"), listOf(row("t:1").categoryId, row("t:2").categoryId))

            repository.apply(MerchantEdit("t:1", "Claude", categoryId = "c:subs")).ok()
            assertEquals(listOf("c:subs", "c:subs"), listOf(row("t:1").categoryId, row("t:2").categoryId))
        }

    /** Changing the type flips the sign of rows that change, and leaves rows already of that type. */
    @Test
    fun `changing the type flips the sign only where the type changes`() =
        runTest {
            insert("t:out", "Upwork", "2026-11-01", amountMinor = -5_000_00L)
            insert("t:in", "Upwork", "2026-11-15", amountMinor = 7_000_00L, type = "income")

            repository.apply(MerchantEdit("t:out", "Upwork", type = TransactionType.INCOME)).ok()

            assertEquals(5_000_00L to "income", row("t:out").amountMinor to row("t:out").type)
            assertEquals(7_000_00L to "income", row("t:in").amountMinor to row("t:in").type)
        }

    /** Transfers and split parents keep their category and sign; they are still renamed. */
    @Test
    fun `transfers and split parents are renamed but keep their category and sign`() =
        runTest {
            insert("t:plain", "Amazon", "2026-11-01")
            insert("t:leg", "Amazon", "2026-11-02", type = "transfer_out", transferId = "x:1")
            insert("t:split", "Amazon", "2026-11-03")
            database.transactionSplitDao().upsertAll(listOf(split("t:split")))

            repository.apply(MerchantEdit("t:plain", "Amazon.in", "c:shop", TransactionType.INCOME)).ok()

            assertEquals("c:shop" to 100_00L, row("t:plain").categoryId to row("t:plain").amountMinor)
            listOf("t:leg", "t:split").forEach { id ->
                assertEquals("Amazon.in", row(id).merchant)
                assertEquals(null to -100_00L, row(id).categoryId to row(id).amountMinor)
            }
        }

    // --- what is never touched ---------------------------------------------------------------------

    /** Deleted rows and another profile's rows keep their name. */
    @Test
    fun `deleted rows and other profiles are never touched`() =
        runTest {
            insert("t:live", "playstore@ybl", "2026-11-25")
            insert("t:gone", "playstore@ybl", "2026-10-25")
            insert("t:demo", "playstore@ybl", "2026-11-25", profileId = "p:demo")
            database.transactionDao().softDelete("t:gone", clock.nowUtcMillis())

            assertEquals(1, repository.apply(MerchantEdit("t:live", "Claude")).ok())

            assertEquals("playstore@ybl", storedMerchant("t:gone"))
            assertEquals("playstore@ybl", row("t:demo").merchant)
        }

    /** A row with no payee is named on its own. */
    @Test
    fun `a row with no payee is named on its own`() =
        runTest {
            insert("t:blank", null, "2026-11-25")
            insert("t:other", null, "2026-11-26")

            assertEquals(1, repository.apply(MerchantEdit("t:blank", "Rent")).ok())

            assertEquals("Rent", row("t:blank").merchant)
            assertNull(row("t:other").merchant)
        }

    // --- counting and refusals ---------------------------------------------------------------------

    /** The count says how many rows the edit will reach, before saving. */
    @Test
    fun `the count includes every live row with the same name`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-10-25")
            insert("t:2", "Playstore@ybl", "2026-11-25")
            insert("t:blank", null, "2026-11-26")

            assertEquals(2, repository.countSameName("t:1").ok())
            assertEquals(1, repository.countSameName("t:blank").ok())
            assertEquals(Err(AppError.NotFound), repository.countSameName("t:missing"))
        }

    /** A blank name, a transfer type and a missing row are refused with nothing written. */
    @Test
    fun `a blank name, a transfer type and a missing row are refused`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-11-25")

            assertEquals(Err(AppError.Validation("name")), repository.apply(MerchantEdit("t:1", "   ")))
            assertEquals(
                Err(AppError.Validation("type")),
                repository.apply(MerchantEdit("t:1", "Claude", type = TransactionType.TRANSFER_OUT)),
            )
            assertEquals(Err(AppError.NotFound), repository.apply(MerchantEdit("t:missing", "Claude")))
            assertEquals("playstore@ybl", row("t:1").merchant)
        }

    /** The key ignores case and surrounding space, and has no key for a blank name. */
    @Test
    fun `the merchant key trims and lower-cases, and is null for a blank name`() {
        assertEquals("playstore@ybl", merchantKey("  PlayStore@YBL "))
        assertNull(merchantKey("   "))
        assertNull(merchantKey(null))
    }

    // --- fixtures ----------------------------------------------------------------------------------

    /** Result: a recurring repository over the same database. Output: [RecurringRepository]. */
    private fun recurring(): RecurringRepository =
        RepositoryFactory.recurring(
            database,
            RecurringEngineFactory.create(),
            clock,
            TestDispatchers(Dispatchers.Unconfined),
            MutableStateFlow(PROFILE),
        )

    /** Result: one row written straight to the DAO. Input: the fields these tests vary. */
    @Suppress("LongParameterList") // A row fixture: the count is the table's, not a design choice.
    private suspend fun insert(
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
    private fun rule(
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
    private fun split(parentId: String) =
        TransactionSplitEntity(
            id = "s:$parentId",
            profileId = PROFILE,
            transactionId = parentId,
            amountMinor = -100_00L,
            createdAtUtcMillis = clock.nowUtcMillis(),
            updatedAtUtcMillis = clock.nowUtcMillis(),
        )

    /** Result: the rules named after [key]. Input: a trimmed, lower-cased name. Output: the rows. */
    private suspend fun rulesNamed(key: String): List<RecurringRuleEntity> =
        database.merchantEditDao().recurringRulesNamed(PROFILE, key)

    /** Result: the live row, or a test failure. Input: [id]. Output: [TransactionEntity]. */
    private suspend fun row(id: String): TransactionEntity =
        checkNotNull(database.transactionDao().findById(id)) { "row $id is missing" }

    /** Result: a row's stored name, deleted or not. Input: [id]. Output: the merchant column. */
    private fun storedMerchant(id: String): String? =
        database.openHelper.readableDatabase
            .query("SELECT merchant FROM transactions WHERE id = ?", arrayOf(id))
            .use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    /** Result: the value of an `Ok`, or a test failure naming the error. */
    private fun <T> Result<T, AppError>.ok(): T = (this as? Ok)?.value ?: throw AssertionError("expected Ok, got $this")

    private companion object {
        const val PROFILE = "p:test"
    }
}
