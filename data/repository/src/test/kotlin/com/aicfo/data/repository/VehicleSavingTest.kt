package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.common.UuidIdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.vehicle.RenewalItem
import com.aicfo.domain.engines.vehicle.VehicleClass
import com.aicfo.domain.engines.vehicle.VehicleEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
import java.time.ZoneId

/**
 * What a person saves about a vehicle is still there, whole, afterwards (§12, FR-TXN-002).
 * Why:    each test is a way a saved row used to be hidden, overwritten or stripped without a word.
 * Changelog: 2027-01-02 — Created with the fixes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class VehicleSavingTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val clock = FakeClock(Instant.parse("2026-08-15T04:30:00Z").toEpochMilli(), ZoneId.of("Asia/Kolkata"))
    private lateinit var database: CfoDatabase
    private lateinit var repository: VehicleRepository

    /** Input: none. Output: an in-memory database and the repository over it. */
    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository =
            StoredVehicleRepository(
                database = database,
                engine = VehicleEngineFactory.create(),
                clock = clock,
                dispatchers = TestDispatchers(dispatcher),
                activeProfileId = flowOf(PROFILE),
                idGenerator = UuidIdGenerator(),
            )
    }

    /** Input: none. Output: closed. */
    @After
    fun tearDown() = database.close()

    @Test
    fun `a renewal is in the history with its price, or without one`() =
        runTest(dispatcher) {
            val id = vehicle()
            repository.setRenewal(id, RenewalItem.INSURANCE, "2026-07-01", Money(12_00_000L)).expectOk()
            repository.setRenewal(id, RenewalItem.PUC, "2026-08-01", null).expectOk()

            val renewals = records().map { it as VehicleRecord.Renewal }

            assertEquals(listOf(RenewalItem.PUC, RenewalItem.INSURANCE), renewals.map { it.item })
            assertEquals(listOf(null, Money(12_00_000L)), renewals.map { it.cost })
        }

    @Test
    fun `a renewal recorded again keeps its row, and can be taken back and recorded anew`() =
        runTest(dispatcher) {
            val id = vehicle()
            repository.setRenewal(id, RenewalItem.PUC, "2026-02-01", null).expectOk()
            val first = records().single()
            repository.setRenewal(id, RenewalItem.PUC, "2026-08-01", Money(10_000L)).expectOk()
            assertEquals(
                VehicleRecord.Renewal(first.id, "2026-08-01", RenewalItem.PUC, Money(10_000L)),
                records().single(),
            )

            repository.removeRecord(first).expectOk()
            assertTrue(records().isEmpty())
            assertEquals("DB-002: soft delete", 1, database.vehicleDao().allRenewals(PROFILE).size)

            repository.setRenewal(id, RenewalItem.PUC, "2026-08-02", null).expectOk()
            assertEquals("2026-08-02", records().single().isoDate)
        }

    @Test
    fun `moving a reading onto another reading's day is refused, and both survive`() =
        runTest(dispatcher) {
            val id = vehicle()
            repository.logOdometer(id, "2026-07-01", 40_000).expectOk()
            repository.logOdometer(id, "2026-08-01", 42_000).expectOk()
            val newest = records().first()

            val moved = repository.logOdometer(id, "2026-07-01", 42_000, replacingId = newest.id)

            assertEquals(Err(AppError.Validation(VehicleRepository.FIELD_READING_DAY)), moved)
            assertEquals(2, records().size)
        }

    @Test
    fun `the day of a deleted reading is free again`() =
        runTest(dispatcher) {
            val id = vehicle()
            repository.logOdometer(id, "2026-07-01", 40_000).expectOk()
            repository.removeRecord(records().single()).expectOk()
            repository.logOdometer(id, "2026-08-01", 42_000).expectOk()

            repository.logOdometer(id, "2026-07-01", 41_000, replacingId = records().single().id).expectOk()

            assertEquals("2026-07-01", records().single().isoDate)
        }

    @Test
    fun `correcting a service keeps its note and the day it was first recorded`() =
        runTest(dispatcher) {
            val id = vehicle()
            repository.logService(id, "2026-06-01", 40_000, Money(5_00_000L), note = "new brake pads").expectOk()
            val before = database.vehicleDao().allServices(PROFILE).single()
            clock.advanceBy(Duration.ofMinutes(1))

            repository.logService(id, "2026-06-01", 40_000, Money(6_00_000L), replacingId = before.id).expectOk()

            val after = database.vehicleDao().allServices(PROFILE).single()
            assertEquals(
                before.copy(costMinor = 6_00_000L, updatedAtUtcMillis = before.updatedAtUtcMillis + 60_000),
                after,
            )
        }

    @Test
    fun `a figure the prediction would refuse is refused before it hides the vehicle`() =
        runTest(dispatcher) {
            val id = vehicle()

            val service = repository.logService(id, "2026-06-01", -1, Money(5_00_000L))
            val renewal = repository.setRenewal(id, RenewalItem.PUC, "2026-06-01", Money(-1L))

            assertEquals(Err(AppError.Validation("vehicle.odometer")), service)
            assertEquals(Err(AppError.Validation("vehicle.renewalCost")), renewal)
            assertEquals(1, repository.observeVehicles().first().size)
        }

    private suspend fun vehicle() = repository.addVehicle("Swift", VehicleClass.HATCHBACK).expectOk()

    private suspend fun records() = repository.observeVehicles().first().single().records

    private fun <T> Result<T, AppError>.expectOk(): T =
        when (this) {
            is Ok -> value
            is Err -> throw AssertionError("expected Ok, got $error")
        }

    private companion object {
        const val PROFILE = "local"
    }
}
