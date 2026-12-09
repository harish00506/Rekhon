package com.aicfo.feature.vehicle

import com.aicfo.domain.engines.vehicle.RenewalItem
import com.aicfo.domain.engines.vehicle.VehicleClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * The pure half of the vehicle screen's state (screen review 2026-12-08).
 *
 * Why:  prefilling and clearing are where an edit goes wrong quietly — a correction that survives a
 *       tab change would send a reading's id as the row a service replaces.
 * What: every event [VehiclesFormReducer] owns, and the ones it must leave alone.
 * Result: each event moves only the fields it names.
 * Changelog: 2026-12-08 — Created.
 */
class VehiclesFormReducerTest {
    private val loaded = VehiclesUiState(vehicles = listOf(FakeVehicleRepository.entry()), isLoaded = true)

    @Test
    fun `a reading opens on its own tab, filled in`() {
        val state = reduce(loaded, VehiclesEvent.EditRecord("vehicle:1", FakeVehicleRepository.READING))

        assertEquals("vehicle:1", state.openVehicleId)
        assertEquals(VehicleLogTab.READING, state.logTab)
        assertEquals("odometer:1", state.editingRecordId)
        assertEquals("44000", state.odometerKm)
        assertEquals("2026-08-02", state.odometerDate)
    }

    @Test
    fun `a service opens on its own tab with whole rupees`() {
        val state = reduce(loaded, VehiclesEvent.EditRecord("vehicle:1", FakeVehicleRepository.SERVICE))

        assertEquals(VehicleLogTab.SERVICE, state.logTab)
        assertEquals("5000", state.serviceCostRupees)
        assertEquals("40000", state.serviceOdometerKm)
        assertEquals("2026-06-01", state.serviceDate)
    }

    @Test
    fun `changing tab or closing the log drops a correction and its figures`() {
        val editing = reduce(loaded, VehiclesEvent.EditRecord("vehicle:1", FakeVehicleRepository.READING))

        val switched = reduce(editing, VehiclesEvent.SelectLogTab(VehicleLogTab.SERVICE))
        val closed = reduce(editing, VehiclesEvent.ToggleLog("vehicle:1"))

        listOf(switched, closed).forEach {
            assertNull(it.editingRecordId)
            assertEquals("", it.odometerKm)
        }
        assertEquals(VehicleLogTab.SERVICE, switched.logTab)
        assertNull(closed.openVehicleId)
        assertEquals("the date is kept; only the figures go", "2026-08-02", switched.odometerDate)
    }

    @Test
    fun `cancelling with nothing to cancel changes nothing`() {
        val typed = loaded.copy(odometerKm = "123")

        assertSame(typed, reduce(typed, VehiclesEvent.CancelRecordEdit))
    }

    @Test
    fun `editing a vehicle that is no longer listed does nothing`() {
        assertNull(reduce(loaded, VehiclesEvent.EditVehicle("vehicle:gone")).editingVehicleId)
    }

    @Test
    fun `cancelling a vehicle edit closes it`() {
        val editing = reduce(loaded, VehiclesEvent.EditVehicle("vehicle:1"))

        assertNull(reduce(editing, VehiclesEvent.CancelVehicleEdit).editingVehicleId)
    }

    @Test
    fun `the renewal and edit fields move, and amounts keep only digits`() {
        val state =
            listOf(
                VehiclesEvent.RenewalItemChanged(RenewalItem.PUC),
                VehiclesEvent.RenewalDateChanged("2026-07-01"),
                VehiclesEvent.RenewalCostChanged("₹1,500"),
                VehiclesEvent.EditLabelChanged("Creta"),
                VehiclesEvent.EditClassChanged(VehicleClass.SUV),
            ).fold(loaded, ::reduce)

        assertEquals(RenewalItem.PUC, state.renewalItem)
        assertEquals("2026-07-01", state.renewalDate)
        assertEquals("1500", state.renewalCostRupees)
        assertEquals("Creta", state.editLabel)
        assertEquals(VehicleClass.SUV, state.editClass)
    }

    @Test
    fun `a write event is not the reducer's and leaves the state as it was`() {
        assertSame(loaded, reduce(loaded, VehiclesEvent.AddVehicle))
        assertSame(loaded, reduce(loaded, VehiclesEvent.RemoveRecord(FakeVehicleRepository.READING)))
    }

    private fun reduce(
        state: VehiclesUiState,
        event: VehiclesEvent,
    ): VehiclesUiState = VehiclesFormReducer.reduce(state, event)
}
