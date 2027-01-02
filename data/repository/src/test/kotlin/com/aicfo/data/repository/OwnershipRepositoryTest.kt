package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.UuidIdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.appliance.ApplianceEngineFactory
import com.aicfo.domain.engines.ownership.OwnershipEngineFactory
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalKind
import com.aicfo.domain.engines.ownership.types.RepairAdvice
import kotlinx.coroutines.CoroutineDispatcher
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
import java.time.Instant
import java.time.ZoneId

/**
 * The owned-things register against a real database (ADR-0090).
 *
 * Why:  the engines are proven in their own modules. Only this layer can lose a row, store one the
 *       engine would refuse, use the wrong day, or show one profile's things to another.
 * What: every write and its refusals, the read, the profile scope, and what the feed and the
 *       forecast are handed.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class OwnershipRepositoryTest {
    private lateinit var database: CfoDatabase
    private lateinit var repository: OwnershipRepository

    private val dispatcher = UnconfinedTestDispatcher()

    /** 20:00 UTC on the 22nd is already the 23rd in Kolkata (TIM-001). */
    private val clock = FakeClock(Instant.parse("2026-12-22T20:00:00Z").toEpochMilli(), ZoneId.of("Asia/Kolkata"))
    private val activeProfileId = MutableStateFlow("local")
    private val activeCurrency = MutableStateFlow(AppCurrency.INR)

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository =
            OwnershipFactory.create(
                database = database,
                ownership = OwnershipEngineFactory.create(),
                appliances = ApplianceEngineFactory.create(),
                clock = clock,
                dispatchers = TestDispatchers(dispatcher),
                activeProfileId = activeProfileId,
                activeCurrency = activeCurrency,
                idGenerator = UuidIdGenerator(),
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a headset past its life is listed with what was typed`() =
        runTest(dispatcher) {
            repository.saveItem(HEADSET).expectOk()

            val answer = register().items.single().assessment

            assertEquals("Headset", answer.item.label)
            assertEquals(Money(4_999_00L), answer.item.price)
            assertEquals(LifeStage.PAST_LIFE, answer.stage)
            assertNull("a headset has no service schedule", register().items.single().service)
        }

    @Test
    fun `editing keeps the row and changes what was typed`() =
        runTest(dispatcher) {
            val id = repository.saveItem(HEADSET).expectOk()
            repository.saveItem(HEADSET.copy(id = id, label = " Sony ", price = null, lifeMonths = 96)).expectOk()

            val answer = register().items.single().assessment

            assertEquals(id, answer.item.id)
            assertEquals("Sony", answer.item.label)
            assertNull(answer.item.price)
            assertEquals(LifeStage.GOOD, answer.stage)
        }

    @Test
    fun `what cannot be is refused, and nothing is stored`() =
        runTest(dispatcher) {
            assertRefused("ownership.label", repository.saveItem(HEADSET.copy(label = " ")))
            assertRefused("ownership.purchasedOn", repository.saveItem(HEADSET.copy(purchasedOnIsoDate = "2026-12-24")))
            assertRefused("ownership.purchasedOn", repository.saveItem(HEADSET.copy(purchasedOnIsoDate = "")))
            assertRefused("ownership.life", repository.saveItem(HEADSET.copy(lifeMonths = 0)))
            assertRefused("ownership.label", repository.saveRenewal(DOMAIN.copy(label = "")))
            assertRefused("ownership.renewalDate", repository.saveRenewal(DOMAIN.copy(dueIsoDate = "")))
            assertEquals(Err(AppError.NotFound), repository.saveItem(HEADSET.copy(id = "gone")))
            assertEquals(Err(AppError.NotFound), repository.saveRenewal(DOMAIN.copy(id = "gone")))
            assertEquals(Err(AppError.NotFound), repository.markRenewed("gone"))
            assertEquals(Err(AppError.NotFound), repository.checkRepair("gone", Money(1L)))
            assertEquals(Err(AppError.NotFound), repository.logCare(CareDraft("gone", CareType.REPAIR, TODAY)))

            assertTrue(register().items.isEmpty() && register().renewals.isEmpty())
        }

    @Test
    fun `today is the profile's day, so an item bought today is accepted`() =
        runTest(dispatcher) {
            repository.saveItem(HEADSET.copy(purchasedOnIsoDate = TODAY)).expectOk()
        }

    @Test
    fun `a repair is dated between the purchase and today`() =
        runTest(dispatcher) {
            val id = repository.saveItem(HEADSET).expectOk()

            assertRefused("ownership.care", repository.logCare(CareDraft(id, CareType.REPAIR, "2023-11-01")))
            assertRefused("ownership.care", repository.logCare(CareDraft(id, CareType.REPAIR, "2026-12-24")))
            assertRefused("ownership.cost", repository.logCare(CareDraft(id, CareType.REPAIR, TODAY, Money(-1L))))
            repository.logCare(CareDraft(id, CareType.REPAIR, "2025-01-01")).expectOk()
            // Moving the purchase past its own repair would make the history impossible.
            assertRefused(
                "ownership.purchasedOn",
                repository.saveItem(HEADSET.copy(id = id, purchasedOnIsoDate = "2025-06-01")),
            )
        }

    @Test
    fun `earlier repairs count against a new one until they are taken back`() =
        runTest(dispatcher) {
            val id = repository.saveItem(HEADSET).expectOk()
            repository.logCare(CareDraft(id, CareType.REPAIR, "2026-10-01", Money(900_00L), " new cable ")).expectOk()
            val care = register().items.single().care.single()
            assertEquals("new cable", care.note)

            assertEquals(RepairAdvice.REPLACE, repository.checkRepair(id, Money(500_00L)).expectOk().advice)
            repository.removeCare(care.id).expectOk()
            assertEquals(RepairAdvice.REPAIR, repository.checkRepair(id, Money(500_00L)).expectOk().advice)
            assertTrue("asking stores nothing", register().items.single().care.isEmpty())
        }

    /** The appliance price list is in rupees (ADR-0093). */
    @Test
    fun `a dollar household gets the service date without a rupee price`() =
        runTest(dispatcher) {
            val fridge = HEADSET.copy(label = "Fridge", kind = ItemKind.REFRIGERATOR, purchasedOnIsoDate = "2024-01-10")
            repository.saveItem(fridge).expectOk()
            val rupees = register().items.single().service!!

            activeCurrency.value = AppCurrency.USD
            val dollars = register().items.single().service!!

            assertTrue(rupees.low != null)
            assertEquals(rupees.copy(low = null, high = null, expected = null), dollars)
            assertTrue("a card with no price is not sent", OwnershipSignals.household(register()).services.isEmpty())
        }

    @Test
    fun `a fridge gets a service date that its own service moves`() =
        runTest(dispatcher) {
            val fridge = HEADSET.copy(label = "Fridge", kind = ItemKind.REFRIGERATOR, purchasedOnIsoDate = "2024-01-10")
            val id = repository.saveItem(fridge).expectOk()
            val before = register().items.single().service!!
            assertTrue("never serviced, so overdue", before.needsAttention && before.expected == null)

            repository.logCare(CareDraft(id, CareType.REPAIR, "2026-12-01")).expectOk()
            assertEquals("a repair is not a service", before.dueIsoDate, register().items.single().service!!.dueIsoDate)

            repository.logCare(CareDraft(id, CareType.SERVICE, "2026-12-20")).expectOk()
            val after = register().items.single().service!!
            assertTrue(after.dueIsoDate > TODAY && !after.needsAttention)
            assertEquals(
                listOf(OwnedOutflow("Fridge", after.dueIsoDate, after.expected!!)),
                repository.observePredictedOutflows().first(),
            )
        }

    @Test
    fun `a domain is counted, renewed for a year, and removed`() =
        runTest(dispatcher) {
            val id = repository.saveRenewal(DOMAIN).expectOk()
            assertEquals(Money(1_199_00L), register().yearlyRenewalCost)

            repository.markRenewed(id).expectOk()
            assertEquals("2028-01-13", register().renewals.single().renewal.dueIsoDate)

            repository.saveRenewal(DOMAIN.copy(id = id, label = "new.in", cost = null)).expectOk()
            assertEquals("new.in", register().renewals.single().renewal.label)

            repository.removeRenewal(id).expectOk()
            assertTrue(register().renewals.isEmpty())
        }

    /** The second tap used to move the date on again, losing a year of reminders. Changelog: 2027-01-02 — Created. */
    @Test
    fun `marking a renewal done twice moves it on one year only`() =
        runTest(dispatcher) {
            val id = repository.saveRenewal(DOMAIN).expectOk()

            repository.markRenewed(id).expectOk()
            repository.markRenewed(id).expectOk()

            assertEquals("2028-01-13", register().renewals.single().renewal.dueIsoDate)
        }

    @Test
    fun `a removed item leaves the list, and another profile never sees it`() =
        runTest(dispatcher) {
            val id = repository.saveItem(HEADSET).expectOk()
            repository.saveRenewal(DOMAIN).expectOk()

            activeProfileId.value = "demo"
            assertTrue(register().items.isEmpty() && register().renewals.isEmpty())
            repository.removeItem(id).expectOk()

            activeProfileId.value = "local"
            assertEquals("the demo cannot remove it", 1, register().items.size)
            repository.removeItem(id).expectOk()
            assertTrue(register().items.isEmpty())
        }

    @Test
    fun `the feed hears about what needs a person, and nothing else`() =
        runTest(dispatcher) {
            repository.saveItem(HEADSET).expectOk()
            repository.saveItem(HEADSET.copy(label = "New", purchasedOnIsoDate = TODAY)).expectOk()
            repository.saveItem(HEADSET.copy(label = "AC", kind = ItemKind.WATER_PURIFIER)).expectOk()
            repository.saveRenewal(DOMAIN).expectOk()
            repository.saveRenewal(DOMAIN.copy(label = "later.in", dueIsoDate = "2027-08-01")).expectOk()

            val signals = OwnershipSignals.household(register())

            assertEquals(listOf("Headset"), signals.agedItems.map { it.label })
            assertEquals(listOf("AC"), signals.services.map { it.label })
            assertEquals(listOf("example.in"), signals.renewals.map { it.label })
        }

    @Test
    fun `an overdue renewal is not a cost still to come`() =
        runTest(dispatcher) {
            repository.saveRenewal(DOMAIN.copy(dueIsoDate = "2026-12-01")).expectOk()

            assertTrue(repository.observePredictedOutflows().first().isEmpty())
            assertEquals(22, OwnershipSignals.household(register()).renewals.single().daysLate)
        }

    private suspend fun register(): OwnedRegister = repository.observeRegister().first().expectOk()

    private fun assertRefused(
        field: String,
        result: Any,
    ) = assertEquals(Err(AppError.Validation(field)), result)

    private companion object {
        const val TODAY = "2026-12-23"
        val HEADSET =
            ItemDraft(
                label = "Headset",
                kind = ItemKind.HEADPHONES,
                purchasedOnIsoDate = "2023-11-02",
                price = Money(4_999_00L),
            )
        val DOMAIN = RenewalDraft(null, "example.in", RenewalKind.DOMAIN, "2027-01-13", Money(1_199_00L))
    }

    /** Every dispatcher is the test's, so nothing leaves the test thread. */
    private class TestDispatchers(dispatcher: CoroutineDispatcher) : DispatcherProvider {
        override val io = dispatcher
        override val default = dispatcher
        override val main = dispatcher
    }

    private fun <T> Result<T, AppError>.expectOk(): T =
        when (this) {
            is Ok -> value
            is Err -> throw AssertionError("expected Ok, was $error")
        }
}
