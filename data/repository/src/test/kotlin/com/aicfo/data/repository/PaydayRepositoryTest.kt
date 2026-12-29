package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.domain.engines.quicksetup.ObligationVerdict
import com.aicfo.domain.engines.quicksetup.QuickSetupPlan
import com.aicfo.domain.engines.quicksetup.RecurringKind
import com.aicfo.domain.engines.quicksetup.RecurringSeed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
import java.time.Instant
import java.time.LocalDate

/**
 * The payday on the salary's own rule (ADR-0094).
 * Why:  one row answers the forecast, the goals screen and Settings, so a wrong write is wrong three
 *       times. Changelog: 2026-12-28 — Created for ADR-0094.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PaydayRepositoryTest {
    private lateinit var database: CfoDatabase
    private lateinit var repository: PaydayRepository
    private lateinit var quickSetup: QuickSetupRepository

    private val dispatchers = TestDispatchers(UnconfinedTestDispatcher())
    private val clock = FakeClock(initialMillis = Instant.parse("2026-12-28T06:00:00Z").toEpochMilli())

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = PaydayRepositoryFactory.create(database, clock, dispatchers, flowOf(PROFILE))
        quickSetup = RepositoryFactory.quickSetup(database, clock, dispatchers, flowOf(PROFILE))
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `with no salary recorded there is nothing to set`() =
        runTest {
            assertEquals(PaydayStatus(), repository.observePayday().first())
            assertEquals(Err(AppError.NotFound), repository.setPayday(Payday.LastWorkingDay))
        }

    @Test
    fun `the placeholder first of the month is reported as not known`() =
        runTest {
            saveIncome()

            assertEquals(PaydayStatus(hasSalary = true), repository.observePayday().first())
        }

    @Test
    fun `last working day is stored, confirmed and dated`() =
        runTest {
            saveIncome()

            assertTrue(repository.setPayday(Payday.LastWorkingDay) is Ok)

            assertEquals(PaydayStatus(true, Payday.LastWorkingDay, "2026-12-31"), repository.observePayday().first())
            assertEquals("monthly_last_working_day", rules().single().cadence)
            assertTrue(rules().single().isConfirmed)
        }

    @Test
    fun `saving the income again keeps the payday`() =
        runTest {
            saveIncome()
            repository.setPayday(Payday.LastWorkingDay)

            saveIncome(amount = 90_000_00L)

            assertEquals(90_000_00L, rules().single().amountMinor)
            assertEquals(Payday.LastWorkingDay, repository.observePayday().first().payday)
        }

    @Test
    fun `a fixed date is anchored on a month that has it`() =
        runTest {
            saveIncome()
            clock.setTo(Instant.parse("2027-02-10T06:00:00Z").toEpochMilli())

            repository.setPayday(Payday.DayOfMonth(31))

            assertEquals("2027-01-31", rules().single().nextDueIsoDate)
            assertEquals(PaydayStatus(true, Payday.DayOfMonth(31), "2027-02-28"), repository.observePayday().first())
        }

    @Test
    fun `a salary confirmed from transactions moves too, and answers first`() =
        runTest {
            saveIncome()
            database.recurringRuleDao().upsertAll(listOf(detected()))
            assertEquals(Payday.DayOfMonth(30), repository.observePayday().first().payday)

            repository.setPayday(Payday.LastWorkingDay)

            assertEquals(listOf("monthly_last_working_day"), rules().map { it.cadence }.distinct())
        }

    @Test
    fun `one salary recorded twice is projected once`() {
        val declared = detected().copy(id = "declared", seedKind = "income")

        assertEquals(listOf(detected()), listOf(declared, detected()).withOneSalary())
        assertEquals(listOf(declared), listOf(declared).withOneSalary())
        assertEquals(
            "interest paid each quarter is not a salary",
            2,
            listOf(declared, detected().copy(cadence = "every_91_days")).withOneSalary().size,
        )
    }

    @Test
    fun `the goals anchor follows the last working day and tolerates a bad date`() {
        val salary = detected().copy(seedKind = "income", cadence = "monthly_last_working_day")

        assertEquals(29, listOf(salary).paydayAnchor(LocalDate.of(2027, 1, 5)))
        assertEquals(1, listOf(salary.copy(cadence = "monthly", nextDueIsoDate = "2027-01-01")).paydayAnchor(TODAY))
        assertNull(listOf(salary.copy(cadence = "monthly", nextDueIsoDate = "soon")).paydayAnchor(TODAY))
        assertNull(emptyList<RecurringRuleEntity>().paydayAnchor(TODAY))
    }

    /** Output: a tenant's rent is other income — not the salary, not moved, not hiding it (review A4). */
    @Test
    fun `a second monthly income is not the salary`() =
        runTest {
            saveIncome()
            database.recurringRuleDao().upsertAll(listOf(tenant()))
            assertEquals(PaydayStatus(hasSalary = true), repository.observePayday().first())

            repository.setPayday(Payday.LastWorkingDay)

            assertEquals(Payday.LastWorkingDay, repository.observePayday().first().payday)
            assertEquals(tenant(), rules().single { it.seedKind == null })
            assertEquals(2, rules().withOneSalary().size)
        }

    /** Output: the credit closest to the typed amount is the salary, whatever else is larger. */
    @Test
    fun `the credit closest to the declared salary is matched`() {
        val declared = detected().copy(id = "declared", seedKind = "income", amountMinor = 80_000_00L)
        val bonus = detected().copy(id = "bonus", amountMinor = 95_000_00L)
        val rules = listOf(declared, bonus, tenant(), detected())

        assertEquals(Salary(declared, detected()), rules.salary())
        assertEquals(listOf(bonus, tenant(), detected()), rules.withOneSalary())
        assertEquals("nothing declared: the largest", Salary(null, bonus), (rules - declared).salary())
    }

    /** Output: a raise, and net pay against a gross figure, are one salary (review F2). */
    @Test
    fun `a raise or net pay does not count the salary twice`() {
        val declared = detected().copy(id = "declared", seedKind = "income", amountMinor = 80_000_00L)

        listOf(1_04_000_00L, 57_600_00L).forEach { credited ->
            val pay = detected().copy(amountMinor = credited)
            assertEquals(listOf(pay), listOf(declared, pay).withOneSalary())
        }
        assertEquals(2, listOf(declared, tenant()).withOneSalary().size)
    }

    /** Output: the status names whose credit is taken as the salary, and nobody for the typed one (P-02). */
    @Test
    fun `the status says which credit is the salary`() =
        runTest {
            saveIncome()
            database.recurringRuleDao().upsertAll(listOf(tenant()))
            assertNull(repository.observePayday().first().salaryFrom)

            database.recurringRuleDao().upsertAll(listOf(detected()))

            assertEquals("Acme", repository.observePayday().first().salaryFrom)
        }

    /** Output: the goals screen names the payday Settings shows, and none while Settings has none. */
    @Test
    fun `the goals anchor agrees with Settings`() =
        runTest {
            saveIncome()
            assertNull(rules().paydayAnchor(TODAY))

            database.recurringRuleDao().upsertAll(listOf(tenant(), detected()))

            assertEquals(Payday.DayOfMonth(30), repository.observePayday().first().payday)
            assertEquals(30, rules().paydayAnchor(TODAY))
        }

    /** Rent a tenant pays the user on the 5th. Output: the row. */
    private fun tenant() =
        detected().copy(id = "tenant", name = "Tenant", amountMinor = 10_000_00L, nextDueIsoDate = "2027-01-05")

    /** Writes the salary quick setup would. Input: [amount] in paise. Output: none. */
    private suspend fun saveIncome(amount: Long = 80_000_00L) {
        val seed = RecurringSeed(RecurringKind.INCOME, Money(amount), "2027-01-01")
        val plan =
            QuickSetupPlan(
                periodStartIsoDate = "2026-12-01",
                envelopes = emptyList(),
                recurring = listOf(seed),
                emergencyFundTarget = null,
                emergencyRunwayMonths = 0,
                obligationLoadBps = null,
                obligationVerdict = ObligationVerdict.entries.first(),
                provenance = EngineProvenance("test", "1", 0L, emptyList()),
            )
        quickSetup.applySeeds(plan, ProfileSeed("Asha", "Asia/Kolkata", "INR", PROFILE))
    }

    /** A salary the user confirmed from their transactions. Output: the row. */
    private fun detected() =
        RecurringRuleEntity(
            id = "$PROFILE:recurring:acme",
            profileId = PROFILE,
            name = "Acme",
            amountMinor = 81_000_00L,
            cadence = "monthly",
            nextDueIsoDate = "2026-12-30",
            source = "detected",
            isConfirmed = true,
            createdAtUtcMillis = 0L,
            updatedAtUtcMillis = 0L,
        )

    private suspend fun rules(): List<RecurringRuleEntity> =
        database.recurringRuleDao().observeForProfile(PROFILE).first()

    private companion object {
        const val PROFILE = "local"
        val TODAY: LocalDate = LocalDate.of(2026, 12, 28)
    }
}
