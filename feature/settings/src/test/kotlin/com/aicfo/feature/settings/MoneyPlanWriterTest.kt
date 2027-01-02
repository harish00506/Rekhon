package com.aicfo.feature.settings

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.getOrNull
import com.aicfo.core.datastore.QuickSetupSeeds
import com.aicfo.core.model.Money
import com.aicfo.data.repository.ProfileSeed
import com.aicfo.data.repository.QuickSetupRepository
import com.aicfo.domain.engines.quicksetup.BudgetEnvelope
import com.aicfo.domain.engines.quicksetup.QuickSetupEngineFactory
import com.aicfo.domain.engines.quicksetup.QuickSetupPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Saving the monthly money, against the real engine (FR-SET-001, MNY-001).
 *
 * Why:  a rent the app could not read was treated as no rent: the rent bill was removed and the
 *       screen said "Saved".
 * What: readable figures, blank optional ones, and one unreadable figure in each field.
 * Result: an unreadable figure is refused by name and nothing is written.
 * Changelog: 2027-01-02 — Created.
 */
class MoneyPlanWriterTest {
    private val settings = FakeSettingsStore()
    private val plans = RecordingPlans()
    private val writer = DefaultMoneyPlanWriter(QuickSetupEngineFactory.create(), plans, settings, FakeClock())

    /** Input: as named. Output: asserts the seeds and the plan were written. */
    @Test
    fun `readable figures are stored`() =
        runTest {
            assertEquals(Ok(Unit), writer.save("95,000", "25000.50", ""))

            assertEquals(QuickSetupSeeds(Money(95_000_00L), Money(25_000_50L), null), stored())
            assertEquals(1, plans.applied.size)
        }

    /** Input: each field unreadable in turn. Output: asserts that field is named and nothing is stored. */
    @Test
    fun `an unreadable figure is refused by name and nothing changes`() =
        runTest {
            writer.save("95000", "25000", "10000")
            val before = stored()

            assertEquals(Err(AppError.Validation("monthlyIncome")), writer.save("95.0.0", "25000", "10000"))
            assertEquals(Err(AppError.Validation("rentOrEmi")), writer.save("95000", "25000.505", "10000"))
            assertEquals(Err(AppError.Validation("typicalSavings")), writer.save("95000", "25000", "ten"))

            assertEquals(before, stored())
            assertEquals(1, plans.applied.size)
        }

    /** A figure too long to work with crashed the app; a negative one was blamed on the income. */
    @Test
    fun `a very long or negative figure is refused by name`() =
        runTest {
            assertEquals(Err(AppError.Validation("rentOrEmi")), writer.save("95000", "9".repeat(16), ""))
            assertEquals(Err(AppError.Validation("monthlyIncome")), writer.save("9".repeat(16), "25000", ""))
            assertEquals(Err(AppError.Validation("typicalSavings")), writer.save("95000", "", "-500"))
            assertTrue(plans.applied.isEmpty())
        }

    /** Result: the seeds on file. Output: [QuickSetupSeeds]?. */
    private suspend fun stored(): QuickSetupSeeds? = settings.observe().first().getOrNull()?.quickSetup

    /** Records the plans it is asked to store. */
    private class RecordingPlans : QuickSetupRepository {
        val applied = mutableListOf<QuickSetupPlan>()

        override suspend fun applySeeds(
            plan: QuickSetupPlan,
            profile: ProfileSeed,
        ): Result<Unit, AppError> {
            applied += plan
            return Ok(Unit)
        }

        override fun observeLatestEnvelopes(): Flow<List<BudgetEnvelope>> = emptyFlow()

        override fun observeLatestEnvelopes(profileId: String): Flow<List<BudgetEnvelope>> = emptyFlow()

        override suspend fun attachAccountToSeededRules(
            profileId: String,
            accountId: String,
        ): Result<Unit, AppError> = Ok(Unit)
    }
}
