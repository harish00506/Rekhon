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
import com.aicfo.core.database.dao.LearnedMerchantEditRow
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.classification.ClassificationEngineFactory
import com.aicfo.domain.engines.nature.NatureEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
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
 * A new transaction from a renamed payee arrives under the user's name, category and type
 * (FR-TXN-005).
 *
 * Why:  "make sure the app picks the same transaction to the named one" — the next SMS from
 *       "playstore@ybl" must say "Claude" without the user renaming it again. The pure rule
 *       ([withLearnedEdit], [signedFor]) is tested on its own, then once through
 *       `TransactionRepository.create` against a real database to prove the lookup is wired.
 * What: name, category and sign for automatic and hand-typed drafts; no edit means no change.
 * Result: a rename is learned once and applied to every later import of that spelling.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
@RunWith(RobolectricTestRunner::class)
class LearnedDraftTest {
    private lateinit var database: CfoDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var edits: MerchantEditRepository
    private lateinit var accounts: AccountRepository
    private val clock = FakeClock(initialMillis = Instant.parse("2026-12-20T06:30:00Z").toEpochMilli())

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        val dispatchers = TestDispatchers(Dispatchers.Unconfined)
        val ids = FakeIdGenerator()
        val profile = MutableStateFlow(PROFILE)
        transactions =
            RepositoryFactory.transactions(
                database, clock, ids, dispatchers, profile, ClassificationEngineFactory.create(),
                NatureEngineFactory.create(),
            )
        edits = RepositoryFactory.merchantEdit(database, clock, dispatchers)
        accounts = RepositoryFactory.accounts(database, clock, ids, dispatchers, profile)
    }

    @After
    fun tearDown() {
        database.close()
    }

    // --- the pure rule -------------------------------------------------------------------------------

    /** No learned edit: the draft is stored exactly as it came. */
    @Test
    fun `with nothing learned the draft is untouched`() {
        val draft = sms("playstore@ybl", -199_00L)

        assertEquals(LearnedDraft(draft, merchantRaw = null), draft.withLearnedEdit(null))
    }

    /** An SMS takes the learned name, category and type, and keeps its own spelling as the raw. */
    @Test
    fun `an automatic draft takes the learned name, category and type`() {
        val learned = LearnedMerchantEditRow("Claude", "c:subs", "income")

        val result = sms("playstore@ybl", -199_00L, categoryId = "c:guess").withLearnedEdit(learned)

        assertEquals("Claude", result.draft.merchant)
        assertEquals("the user's edit beats the classifier's guess", "c:subs", result.draft.categoryId)
        assertEquals(Money(199_00L), result.draft.amount)
        assertEquals("playstore@ybl", result.merchantRaw)
    }

    /** A hand-typed draft keeps its own category and sign; the learned category only fills a blank. */
    @Test
    fun `a typed draft keeps its own category and sign`() {
        val learned = LearnedMerchantEditRow("Claude", "c:subs", "income")
        val typed = sms("playstore@ybl", -199_00L).copy(source = TransactionSource.MANUAL)

        val blank = typed.withLearnedEdit(learned).draft
        val chosen = typed.copy(categoryId = "c:mine").withLearnedEdit(learned).draft

        assertEquals("Claude" to Money(-199_00L), blank.merchant to blank.amount)
        assertEquals("c:subs", blank.categoryId)
        assertEquals("c:mine", chosen.categoryId)
    }

    /** A learned edit with no category leaves the draft's own. */
    @Test
    fun `a learned edit with no category keeps the draft's category`() {
        val learned = LearnedMerchantEditRow("Claude", null, "expense")

        assertEquals("c:guess", sms("x", -1_00L, categoryId = "c:guess").withLearnedEdit(learned).draft.categoryId)
    }

    /** The sign follows expense and income, and nothing else moves it. */
    @Test
    fun `the sign follows expense and income only`() {
        assertEquals(Money(-5_00L), Money(5_00L).signedFor(TransactionType.EXPENSE))
        assertEquals(Money(-5_00L), Money(-5_00L).signedFor(TransactionType.EXPENSE))
        assertEquals(Money(5_00L), Money(-5_00L).signedFor(TransactionType.INCOME))
        assertEquals(Money(5_00L), Money(5_00L).signedFor(TransactionType.INCOME))
        assertEquals(Money(-5_00L), Money(-5_00L).signedFor(TransactionType.TRANSFER_IN))
        assertEquals(Money(-5_00L), Money(-5_00L).signedFor(null))
        assertEquals(Money.ZERO, Money.ZERO.signedFor(TransactionType.INCOME))
    }

    // --- through create, against a real database ---------------------------------------------------

    /** After a rename, the next SMS from that spelling arrives as "Claude" in the user's category. */
    @Test
    fun `the next SMS from a renamed payee arrives under the new name`() =
        runTest {
            val account = newAccount()
            val first = transactions.create(sms("playstore@ybl", -199_00L, account.id)).ok()
            edits.apply(MerchantEdit(first.id, "Claude", categoryId = "c:subs")).ok()

            val next = transactions.create(sms("PLAYSTORE@YBL ", -199_00L, account.id)).ok()

            assertEquals("Claude", next.merchant)
            assertEquals("c:subs", next.categoryId)
            val stored = database.transactionDao().findById(next.id)
            assertEquals("trimmed by validation", "PLAYSTORE@YBL", stored?.merchantRaw)
        }

    /** A payee nobody edited arrives as it came, with no raw spelling stored. */
    @Test
    fun `an unedited payee arrives as it came`() =
        runTest {
            val account = newAccount()

            val created = transactions.create(sms("Swiggy", -350_00L, account.id)).ok()

            assertEquals("Swiggy", created.merchant)
            assertNull(database.transactionDao().findById(created.id)?.merchantRaw)
        }

    // --- fixtures ----------------------------------------------------------------------------------

    /** Result: an SMS draft. Input: the fields these tests vary. Output: [TransactionDraft]. */
    private fun sms(
        merchant: String,
        minor: Long,
        accountId: String = "a:bank",
        categoryId: String? = null,
    ) = TransactionDraft(
        accountId = accountId,
        amount = Money(minor),
        categoryId = categoryId,
        merchant = merchant,
        source = TransactionSource.SMS,
    )

    /** Result: a live bank account on [PROFILE]. Output: the account. */
    private suspend fun newAccount() =
        accounts.create(
            AccountDraft(
                name = "HDFC Savings",
                type = AccountType.BANK,
                openingBalance = Money(1_00_000_00L),
                currencyCode = "INR",
            ),
        ).ok()

    /** Result: the value of an `Ok`, or a test failure naming the error. */
    private fun <T> Result<T, AppError>.ok(): T = (this as? Ok)?.value ?: throw AssertionError("expected Ok, got $this")

    private companion object {
        const val PROFILE = "p:test"
    }
}
