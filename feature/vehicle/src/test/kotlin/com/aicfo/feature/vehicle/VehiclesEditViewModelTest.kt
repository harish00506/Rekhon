package com.aicfo.feature.vehicle

import com.aicfo.core.common.AppError
import com.aicfo.core.common.FakeClock
import com.aicfo.domain.engines.vehicle.RenewalItem
import com.aicfo.domain.engines.vehicle.VehicleClass
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * Editing on the vehicle screen, through the view model (screen review 2026-12-08).
 *
 * Why:  the bug was that nothing could be edited. What this layer can still get wrong is *which*
 *       row an edit replaces, whether a correction leaks into the next new entry, and whether a
 *       refusal throws away what the person typed.
 * What: the vehicle edit, record corrections and removals, the renewal form, and refusals.
 * Result: each write the repository receives names the right row.
 * Changelog: 2026-12-08 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VehiclesEditViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeVehicleRepository()
    private val clock = FakeClock(Instant.parse("2026-08-15T04:30:00Z").toEpochMilli(), ZoneId.of("Asia/Kolkata"))

    /** Input: none. Output: the main dispatcher is the test one. */
    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    /** Input: none. Output: the main dispatcher is restored. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `editing a vehicle starts from what is on file and saves the change`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditVehicle(FakeVehicleRepository.VEHICLE_ID))
            assertEquals("Swift", model.uiState.first().editLabel)
            assertEquals(VehicleClass.HATCHBACK, model.uiState.first().editClass)

            model.onEvent(VehiclesEvent.EditLabelChanged("Creta"))
            model.onEvent(VehiclesEvent.EditClassChanged(VehicleClass.SUV))
            model.onEvent(VehiclesEvent.SaveVehicle)

            assertEquals(listOf("update:vehicle:1:Creta:SUV"), repository.writes)
            assertNull("a saved edit closes", model.uiState.first().editingVehicleId)
        }

    @Test
    fun `a blank name or no vehicle in edit saves nothing`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.SaveVehicle)
            model.onEvent(VehiclesEvent.EditVehicle(FakeVehicleRepository.VEHICLE_ID))
            model.onEvent(VehiclesEvent.EditLabelChanged("   "))
            model.onEvent(VehiclesEvent.SaveVehicle)

            assertTrue(repository.writes.isEmpty())
        }

    @Test
    fun `a refused vehicle edit stays open with what was typed`() =
        runTest(dispatcher) {
            repository.refusal = AppError.NotFound
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditVehicle(FakeVehicleRepository.VEHICLE_ID))
            model.onEvent(VehiclesEvent.EditLabelChanged("Creta"))

            model.onEvent(VehiclesEvent.SaveVehicle)

            val state = model.uiState.first()
            assertEquals(FakeVehicleRepository.VEHICLE_ID, state.editingVehicleId)
            assertEquals("Creta", state.editLabel)
            assertEquals("not_found", state.errorCode)
        }

    @Test
    fun `correcting a reading replaces that row, then the form is new again`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.READING))
            model.onEvent(VehiclesEvent.OdometerKmChanged("44500"))

            model.onEvent(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID))

            assertEquals(listOf("odometer:vehicle:1:2026-08-02:44500:replacing=odometer:1"), repository.writes)
            assertNull(model.uiState.first().editingRecordId)
        }

    @Test
    fun `correcting a service replaces that row with the rupees as paise`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.SERVICE))

            model.onEvent(VehiclesEvent.LogService(FakeVehicleRepository.VEHICLE_ID))

            assertEquals(listOf("service:vehicle:1:2026-06-01:40000:500000:replacing=service:1"), repository.writes)
        }

    @Test
    fun `a refused reading keeps the figure that was typed`() =
        runTest(dispatcher) {
            repository.refusal = AppError.Validation("vehicle.odometer")
            val model = viewModel()
            model.onEvent(VehiclesEvent.OdometerKmChanged("44000"))

            model.onEvent(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID))

            assertEquals("44000", model.uiState.first().odometerKm)
            assertEquals("validation", model.uiState.first().errorCode)
        }

    @Test
    fun `deleting the row being corrected ends the correction`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.READING))

            model.onEvent(VehiclesEvent.RemoveRecord(FakeVehicleRepository.READING))

            assertEquals(listOf("removeRecord:odometer:1"), repository.writes)
            assertNull(model.uiState.first().editingRecordId)
            assertEquals("", model.uiState.first().odometerKm)
        }

    @Test
    fun `deleting another row leaves a correction in progress alone`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.READING))

            model.onEvent(VehiclesEvent.RemoveRecord(FakeVehicleRepository.SERVICE))

            assertEquals("odometer:1", model.uiState.first().editingRecordId)
        }

    @Test
    fun `the renewal form defaults to today and forwards its price as paise`() =
        runTest(dispatcher) {
            val model = viewModel()
            assertEquals("2026-08-15", model.uiState.first().renewalDate)
            model.onEvent(VehiclesEvent.RenewalItemChanged(RenewalItem.INSURANCE))
            model.onEvent(VehiclesEvent.RenewalCostChanged("12,000"))
            val state = model.uiState.first()

            model.onEvent(
                VehiclesEvent.SetRenewal("vehicle:1", state.renewalItem, state.renewalDate, state.renewalCostRupees),
            )

            assertEquals(listOf("renewal:vehicle:1:INSURANCE:2026-08-15:1200000"), repository.writes)
            assertEquals("what was saved stays in view", "12000", model.uiState.first().renewalCostRupees)
        }

    @Test
    fun `a renewal with no date is not filed`() =
        runTest(dispatcher) {
            viewModel().onEvent(VehiclesEvent.SetRenewal("vehicle:1", RenewalItem.PUC, "", ""))

            assertTrue(repository.writes.isEmpty())
        }

    @Test
    fun `the next reading after a correction is for today, not over the row corrected`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.READING))
            model.onEvent(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID))

            model.onEvent(VehiclesEvent.OdometerKmChanged("45000"))
            model.onEvent(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID))

            assertEquals("odometer:vehicle:1:2026-08-15:45000", repository.writes.last())
        }

    @Test
    fun `two taps save one service`() =
        runTest(dispatcher) {
            val slow = CompletableDeferred<Unit>()
            repository.slowly = slow
            val model = viewModel()
            model.onEvent(VehiclesEvent.ServiceCostChanged("5000"))
            model.onEvent(VehiclesEvent.ServiceOdometerChanged("44000"))

            repeat(2) { model.onEvent(VehiclesEvent.LogService(FakeVehicleRepository.VEHICLE_ID)) }
            slow.complete(Unit)

            assertEquals(1, repository.writes.size)
        }

    @Test
    fun `a refusal names its field, and the next save clears it`() =
        runTest(dispatcher) {
            repository.refusal = AppError.Validation("vehicle.readingDay")
            val model = viewModel()
            model.onEvent(VehiclesEvent.OdometerKmChanged("44000"))
            model.onEvent(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID))
            assertEquals("vehicle.readingDay", model.uiState.first().errorField)

            repository.refusal = null
            model.onEvent(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID))
            assertNull(model.uiState.first().errorField)
        }

    @Test
    fun `deleting the renewal on the form empties the form`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.RENEWAL))

            model.onEvent(VehiclesEvent.RemoveRecord(FakeVehicleRepository.RENEWAL))

            assertEquals("", model.uiState.first().renewalCostRupees)
            assertEquals("2026-08-15", model.uiState.first().renewalDate)
        }

    private fun viewModel() = VehiclesViewModel(repository, clock)
}
