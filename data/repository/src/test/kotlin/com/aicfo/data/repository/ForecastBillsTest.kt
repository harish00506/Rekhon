package com.aicfo.data.repository

import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.forecast.CashFlowForecast
import com.aicfo.domain.engines.forecast.ForecastEngineFactory
import com.aicfo.domain.engines.seasonality.SeasonalityEngineFactory
import com.aicfo.domain.engines.stream.StreamEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

/**
 * Which incomes and bills the forecast projects (ADR-0094).
 * Why:  a salary counted twice or a cancelled bill still projected both look like a normal forecast.
 *       Apart from `ForecastRepositoryTest`, which is already over 500 lines.
 * Changelog: 2026-12-29 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ForecastBillsTest : EmergencyFundRepositoryFixture() {
    /** Output: the declared salary and the same one found in the transactions are one income. */
    @Test
    fun `one salary recorded twice is projected once`() =
        runTest(dispatcher) {
            shopping()
            income("Salary", 80_000_00L, seedKind = "income")
            income("Acme", 81_000_00L)

            assertEquals(setOf("Acme"), forecast().labels())
        }

    /** Output: a tenant's rent does not make the salary disappear. */
    @Test
    fun `two different incomes are both projected`() =
        runTest(dispatcher) {
            shopping()
            income("Salary", 80_000_00L, seedKind = "income")
            income("Tenant", 10_000_00L)

            assertEquals(setOf("Salary", "Tenant"), forecast().labels())
        }

    /** Output: a stopped weekly bill is neither scheduled nor smeared over everyday spending. */
    @Test
    fun `a stopped bill leaves the forecast`() =
        runTest(dispatcher) {
            val bank = shopping()
            val before = forecast()
            // Weekly, so the everyday average's trimming of rare days cannot hide a mistake.
            generateSequence(FIRST_DAY.plusDays(1)) { it.plusWeeks(1) }
                .takeWhile { it < TODAY }
                .forEach { paid(bank, "Tutor", 1_500_00L, it, "Subscriptions") }
            confirmed("Tutor", 1_500_00L, "weekly")
            assertEquals(setOf("Tutor"), forecast().labels())

            database.recurringRuleDao().softDelete("rule:Tutor", clock.nowUtcMillis())

            val after = forecast()
            assertEquals(emptySet<String?>(), after.labels())
            assertEquals(before.dailyBase, after.dailyBase)
        }

    /** Output: a yearly bill takes its own payment out of everyday spending, not the shopping (review C-D4). */
    @Test
    fun `shopping at a bill's payee stays everyday spending`() =
        runTest(dispatcher) {
            val bank = newBank().id
            // From mid-July: two closed months at most, too few for the category to be scored FIXED.
            generateSequence(LocalDate.of(2026, 7, 15)) { it.plusDays(1) }
                .takeWhile { it < TODAY }
                .forEach { expense(bank, Money(-100_00L), it) }
            generateSequence(LocalDate.of(2026, 7, 16)) { it.plusDays(2) }
                .takeWhile { it < TODAY }
                .forEach { paid(bank, "Amazon", 500_00L, it, "Groceries") }
            val before = forecast()

            paid(bank, "Amazon", 1_499_00L, LocalDate.of(2026, 7, 20), "Subscriptions")
            confirmed("Amazon", 1_499_00L, "yearly")

            assertEquals(before.dailyBase, forecast().dailyBase)
        }

    /** Output: a payment after the stop is spending again, and one dated ahead is still scheduled. */
    @Test
    fun `payments after the stop are forecast`() =
        runTest(dispatcher) {
            val bank = shopping()
            confirmed("Tutor", 1_500_00L, "weekly")
            database.recurringRuleDao().softDelete("rule:Tutor", Instant.parse("2026-09-01T06:00:00Z").toEpochMilli())
            val before = forecast()

            // Every day since, so the trimmed everyday average cannot drop them all.
            generateSequence(LocalDate.of(2026, 9, 2)) { it.plusDays(1) }
                .takeWhile { it < TODAY }
                .forEach { paid(bank, "Tutor", 1_500_00L, it, "Subscriptions") }
            assertTrue(forecast().dailyBase > before.dailyBase)

            paid(bank, "Tutor", 1_500_00L, LocalDate.of(2026, 9, 20), "Subscriptions")
            assertTrue("Tutor" in forecast().labels())
        }

    /** Output: the rent typed at setup is scheduled, and its past payments are not daily spending too (ADR-0097). */
    @Test
    fun `a counted rent is scheduled and not spread over the days`() =
        runTest(dispatcher) {
            val bank = shopping()
            val before = forecast()
            typedRent()
            listOf("2026-07-05", "2026-08-05", "2026-09-05").forEach {
                paid(bank, "Owner", 25_000_00L, LocalDate.parse(it), "Rent")
            }

            val after = forecast()

            assertEquals(3, after.scheduled.count { it.amount == Money(-25_000_00L) })
            // The total, not the typical day: a day's average ignores one large payment a month.
            assertEquals(before.predictedSpend, after.predictedSpend)
        }

    /** Output: after a price rise only the new rent is projected, not both (ADR-0097). */
    @Test
    fun `only a bill's newest price is projected`() =
        runTest(dispatcher) {
            val bank = shopping()
            paid(bank, "Landlord", 20_000_00L, LocalDate.of(2026, 8, 5), "Rent")
            paid(bank, "Landlord", 22_000_00L, LocalDate.of(2026, 9, 5), "Rent")
            confirmed("Landlord", 20_000_00L, "monthly", id = "rule:old")
            confirmed("Landlord", 22_000_00L, "monthly", id = "rule:new")

            assertEquals(setOf(Money(-22_000_00L)), forecast().scheduled.map { it.amount }.toSet())
        }

    /** Result: a rent of 25,000 typed at setup and counted from the 5th. */
    private suspend fun typedRent() {
        val rent =
            RecurringRuleEntity(
                id = "$REAL_PROFILE:recurring:rent_emi",
                profileId = REAL_PROFILE,
                name = null,
                seedKind = "rent_emi",
                amountMinor = -25_000_00L,
                cadence = "monthly",
                nextDueIsoDate = "2026-09-01",
                source = SOURCE_QUICK_SETUP,
                isConfirmed = false,
                createdAtUtcMillis = 0L,
                updatedAtUtcMillis = 0L,
            )
        database.recurringRuleDao().upsertAll(listOf(rent))
        RentRepositoryFactory.create(database, clock, TestDispatchers(dispatcher), activeProfileId)
            .count(RentKind.RENT, day = 5).expectOk()
    }

    /** Result: ₹100 of shopping every day before today. Output: the bank's id. */
    private suspend fun shopping(): String {
        val bank = newBank().id
        generateSequence(FIRST_DAY) { it.plusDays(1) }
            .takeWhile { it < TODAY }
            .forEach { expense(bank, Money(-100_00L), it) }
        return bank
    }

    /** Result: a confirmed monthly credit. Input: [name]; [paise]; [seedKind] — "income" when declared. */
    private suspend fun income(
        name: String,
        paise: Long,
        seedKind: String? = null,
    ) = database.recurringRuleDao().upsertAll(
        listOf(
            RecurringRuleEntity(
                id = "rule:$name",
                profileId = REAL_PROFILE,
                name = name,
                seedKind = seedKind,
                amountMinor = paise,
                cadence = "monthly",
                nextDueIsoDate = "2026-10-01",
                source = "detected",
                isConfirmed = true,
                createdAtUtcMillis = 0L,
                updatedAtUtcMillis = 0L,
            ),
        ),
    )

    /** Result: the forecast now, over the real streams and accounts. Output: [CashFlowForecast]. */
    private suspend fun forecast(): CashFlowForecast {
        val dispatchers = TestDispatchers(dispatcher)
        return RoomForecastRepository(
            database = database,
            accounts = accounts,
            streams =
                RepositoryFactory.streams(database, StreamEngineFactory.create(), clock, dispatchers, activeProfileId),
            engine = ForecastEngineFactory.create(),
            seasonality = SeasonalityEngineFactory.create(),
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = activeProfileId,
        ).observeForecast().first().expectOk()
    }

    /** What is scheduled from a recurring rule or stream; the ₹100-a-day shopping never is. */
    private fun CashFlowForecast.labels(): Set<String?> = scheduled.map { it.label }.toSet()

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 9, 14)

        /** Inside the forecast's lookback, so the ledger's start is the same in every reading. */
        val FIRST_DAY: LocalDate = LocalDate.of(2026, 7, 1)
    }
}
