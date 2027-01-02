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
    private val loaded =
        VehiclesUiState(vehicles = listOf(FakeVehicleRepository.entry()), isLoaded = true, today = TODAY)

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
        assertEquals("a kept date would put the next reading over the one corrected", TODAY, switched.odometerDate)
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
    fun `the renewal form opens on what is on file, and on today when there is nothing`() {
        val open = reduce(loaded, VehiclesEvent.ToggleLog("vehicle:1"))
        assertEquals(listOf("2026-07-01", "12000"), listOf(open.renewalDate, open.renewalCostRupees))

        val puc = reduce(open, VehiclesEvent.RenewalItemChanged(RenewalItem.PUC))
        assertEquals(listOf(TODAY, ""), listOf(puc.renewalDate, puc.renewalCostRupees))

        val typed = reduce(puc, VehiclesEvent.RenewalCostChanged("100"))
        assertSame(
            "the chosen chip tapped again",
            typed,
            reduce(typed, VehiclesEvent.RenewalItemChanged(RenewalItem.PUC)),
        )
    }

    @Test
    fun `a renewal opens on its own tab, filled in`() {
        val state = reduce(loaded, VehiclesEvent.EditRecord("vehicle:1", FakeVehicleRepository.RENEWAL))

        assertEquals(VehicleLogTab.RENEWAL, state.logTab)
        assertEquals(RenewalItem.INSURANCE, state.renewalItem)
        assertEquals("12000", state.renewalCostRupees)
        assertNull("its id is not a reading's or a service's", state.editingRecordId)
    }

    @Test
    fun `what was typed stays with its vehicle`() {
        val typed =
            listOf(
                VehiclesEvent.ToggleLog("vehicle:1"),
                VehiclesEvent.OdometerKmChanged("45000"),
            ).fold(loaded, ::reduce)

        val reopened =
            listOf(VehiclesEvent.ToggleLog("vehicle:1"), VehiclesEvent.ToggleLog("vehicle:1")).fold(typed, ::reduce)
        val another = reduce(typed, VehiclesEvent.ToggleLog("vehicle:2"))

        assertEquals("45000", reopened.odometerKm)
        assertEquals("", another.odometerKm)
    }

    @Test
    fun `a figure longer than any real one stops growing`() {
        val long = "9".repeat(25)
        val state =
            listOf(
                VehiclesEvent.OdometerKmChanged(long),
                VehiclesEvent.ServiceOdometerChanged(long),
                VehiclesEvent.ServiceCostChanged(long),
                VehiclesEvent.RenewalCostChanged(long),
            ).fold(loaded, ::reduce)

        assertEquals(listOf(7, 7), listOf(state.odometerKm.length, state.serviceOdometerKm.length))
        assertEquals(listOf(9, 9), listOf(state.serviceCostRupees.length, state.renewalCostRupees.length))
    }

    @Test
    fun `a half typed service says so`() {
        val half = reduce(loaded, VehiclesEvent.ServiceCostChanged("5000"))

        assertEquals(listOf(false, true), listOf(loaded.isServiceHalfTyped, half.isServiceHalfTyped))
        assertEquals(false, reduce(half, VehiclesEvent.ServiceOdometerChanged("40000")).isServiceHalfTyped)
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

    private companion object {
        const val TODAY = "2026-08-15"
    }
}
