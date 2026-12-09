package com.aicfo.feature.vehicle

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.domain.engines.vehicle.RenewalItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The edit and delete paths a person can actually reach on the vehicle screen (screen review
 * 2026-12-08).
 *
 * Why:  the complaint was "there is no option to add or edit". A view model that can edit is no
 *       answer if the screen offers no way in, so these tests start from what is visible.
 * What: the ⋮ menu on a vehicle, the history rows and their menus, the confirmation before a
 *       removal, the one-form-at-a-time log, and the add button above the list.
 * Result: every edit is two taps from the card, and nothing is removed without a yes.
 * Changelog: 2026-12-08 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class VehiclesEditScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val loaded = VehiclesUiState(vehicles = listOf(FakeVehicleRepository.entry()), isLoaded = true)
    private val open = loaded.copy(openVehicleId = FakeVehicleRepository.VEHICLE_ID)

    @Test
    fun `a vehicle's menu offers edit`() {
        val events = render(loaded)

        compose.onNodeWithContentDescription("More actions for Swift").performClick()
        compose.onNodeWithText("Edit name and kind").performClick()

        assertEquals(listOf(VehiclesEvent.EditVehicle(FakeVehicleRepository.VEHICLE_ID)), events)
    }

    @Test
    fun `removing a vehicle asks first, and only yes removes it`() {
        val events = render(loaded)

        compose.onNodeWithContentDescription("More actions for Swift").performClick()
        compose.onNodeWithText("Remove").performClick()
        compose.onNodeWithText("Remove Swift?").assertIsDisplayed()
        assertTrue("the menu must not remove on its own: $events", events.isEmpty())
        compose.onNodeWithText("Cancel").performClick()
        assertTrue("cancel must not remove: $events", events.isEmpty())

        compose.onNodeWithContentDescription("More actions for Swift").performClick()
        compose.onNodeWithText("Remove").performClick()
        // The menu has closed, so the only "Remove" left is the dialog's yes.
        compose.onNodeWithText("Remove").performClick()

        assertEquals(listOf(VehiclesEvent.Remove(FakeVehicleRepository.VEHICLE_ID)), events)
    }

    @Test
    fun `the vehicle edit form saves and cancels`() {
        val events =
            render(loaded.copy(editingVehicleId = FakeVehicleRepository.VEHICLE_ID, editLabel = "Creta"))

        compose.onNodeWithText("Creta").assertIsDisplayed()
        compose.onNodeWithText("Save changes").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performScrollTo().performClick()

        assertEquals(listOf(VehiclesEvent.SaveVehicle, VehiclesEvent.CancelVehicleEdit), events)
    }

    @Test
    fun `the open log lists the history, and a row can be edited`() {
        val events = render(open)

        compose.onNodeWithText("Odometer 44000 km").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Service, ₹5,000.00 at 40000 km").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("More actions for the entry from 2 Aug 2026")
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Edit").performClick()

        assertEquals(
            listOf(VehiclesEvent.EditRecord(FakeVehicleRepository.VEHICLE_ID, FakeVehicleRepository.READING)),
            events,
        )
    }

    @Test
    fun `deleting a row asks first`() {
        val events = render(open)

        compose.onNodeWithContentDescription("More actions for the entry from 1 Jun 2026")
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Delete this entry?").assertIsDisplayed()
        compose.onNodeWithText("Delete").performClick()

        assertEquals(listOf(VehiclesEvent.RemoveRecord(FakeVehicleRepository.SERVICE)), events)
    }

    @Test
    fun `the log shows one form at a time`() {
        render(open)

        compose.onNodeWithText("Save reading").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Save service").assertDoesNotExist()
        compose.onNodeWithText("Save renewal").assertDoesNotExist()
    }

    @Test
    fun `a correction says which entry it is and offers to cancel`() {
        val events =
            render(open.copy(editingRecordId = "odometer:1", odometerKm = "44000", odometerDate = "2026-08-02"))

        compose.onNodeWithText("Correcting the entry from 2 Aug 2026.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Update reading").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performScrollTo().performClick()

        assertEquals(
            listOf(VehiclesEvent.LogOdometer(FakeVehicleRepository.VEHICLE_ID), VehiclesEvent.CancelRecordEdit),
            events,
        )
    }

    @Test
    fun `the renewal tab takes a price and saves what is in the form`() {
        val events =
            render(open.copy(logTab = VehicleLogTab.RENEWAL, renewalDate = "2026-08-15", renewalCostRupees = "900"))

        compose.onNodeWithText("What it cost (₹, optional)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Save renewal").performScrollTo().performClick()

        assertEquals(
            listOf(
                VehiclesEvent.SetRenewal(
                    FakeVehicleRepository.VEHICLE_ID,
                    RenewalItem.INSURANCE,
                    "2026-08-15",
                    "900",
                ),
            ),
            events,
        )
    }

    @Test
    fun `adding another vehicle is offered above the list`() {
        render(loaded)

        compose.onNodeWithText("Add another vehicle").assertIsDisplayed()
    }

    private fun render(uiState: VehiclesUiState): List<VehiclesEvent> {
        val events = mutableListOf<VehiclesEvent>()
        compose.setContent { VehiclesContent(uiState = uiState, onEvent = events::add, onDone = {}) }
        return events
    }
}
