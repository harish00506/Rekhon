package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.quicksetup.QuickSetupEngineFactory
import com.aicfo.domain.engines.quicksetup.QuickSetupInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Saving the monthly money again in Settings (FR-SET-001, FR-ONB-001 step 4).
 *
 * Why:  the save replaces the salary and rent rows, and the account onboarding attached to them was
 *       dropped each time.
 * What: an account attached, then a second save, for a confirmed rule and an unconfirmed one.
 * Result: the new amounts are stored and the account stays.
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class QuickSetupResaveTest {
    private lateinit var database: CfoDatabase
    private lateinit var repository: QuickSetupRepository
    private val clock = FakeClock()

    /** Input: none. Output: a fresh database and the repository over it. */
    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository =
            RepositoryFactory.quickSetup(database, clock, TestDispatchers(Dispatchers.Unconfined), flowOf(PROFILE))
    }

    /** Input: none. Output: closed. */
    @After
    fun tearDown() {
        database.close()
    }

    /** Input: as named. Output: asserts both rules keep the account and take the new amounts. */
    @Test
    fun `saving the amounts again keeps the account they belong to`() =
        runTest {
            save(income = 95_000_00L, rent = 28_000_00L)
            repository.attachAccountToSeededRules(PROFILE, "account:1")
            val dao = database.recurringRuleDao()
            val salary = dao.observeForProfile(PROFILE).first().single { it.amountMinor > 0 }
            dao.upsertAll(listOf(salary.copy(isConfirmed = true)))

            save(income = 1_00_000_00L, rent = 30_000_00L)

            val rules = dao.observeForProfile(PROFILE).first()
            assertEquals(setOf(1_00_000_00L, -30_000_00L), rules.map { it.amountMinor }.toSet())
            assertEquals(listOf("account:1", "account:1"), rules.map { it.accountId })
        }

    /** Result: the plan for these amounts is stored. Input: [income]; [rent] — paise. Output: none. */
    private suspend fun save(
        income: Long,
        rent: Long,
    ) {
        val input =
            QuickSetupInput(
                monthlyIncome = Money(income),
                rentOrEmi = Money(rent),
                typicalSavings = null,
                periodStartIsoDate = "2026-07-01",
                nowUtcMillis = clock.nowUtcMillis(),
            )
        val plan = (QuickSetupEngineFactory.create().plan(input) as Ok).value
        val saved = repository.applySeeds(plan, ProfileSeed("You", "Asia/Kolkata", "INR", PROFILE))
        assertEquals(Ok(Unit), saved)
    }

    private companion object {
        const val PROFILE = QuickSetupRepository.DEFAULT_PROFILE_ID
    }
}
