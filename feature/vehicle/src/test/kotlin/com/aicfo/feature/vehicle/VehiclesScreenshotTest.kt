package com.aicfo.feature.vehicle

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for §12's vehicle screen — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  every figure on this screen is a prediction about something the user owns — the next
 *       service, the renewal dates, the likely cost — and P-07's line that nothing has been booked
 *       is what keeps that from reading as an arrangement the app made. Whether that line is still
 *       on screen once the cards above it grow is a layout question only a render answers.
 * What: a vehicle with its predicted service and renewals, and the empty state with the class
 *       picker a new user starts from.
 * Result: a visual diff fails the build when the prediction cards, the evidence line or the "not
 *         booked" promise move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *            2026-12-08 — logOpen_light added for the edit and history rows.
 *
 * The entry is `FakeVehicleRepository.entry()`, the fixture `VehiclesScreenTest` renders, so both
 * tests look at the same screen.
 */
class VehiclesScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: one vehicle with its predictions. Output: records/verifies the baseline. */
    @Test
    fun loaded_light() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /** Input: the same vehicle in dark mode. Output: proves the alert bands are genuinely themed. */
    @Test
    fun loaded_dark() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = true) }
    }

    /**
     * Input:  the same vehicle at a 2x font scale.
     * Output: the accessibility case §21.5 asks for — the service sentence is long, and the cost
     *         range beneath it carries two amounts and the reason they are what they are.
     */
    @Test
    fun loaded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /**
     * Input:  no vehicles recorded.
     * Output: the five-class picker a new user starts from. Nothing here is predicted yet, and the
     *         screen has to say that rather than show a service date for a vehicle it knows
     *         nothing about (P-03).
     */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(VehiclesUiState(isLoaded = true), darkTheme = false) }
    }

    /**
     * Input:  the log open on one vehicle, with its history (screen review 2026-12-08).
     * Output: one form at a time under the tabs, and the history rows each with a ⋮ menu.
     */
    @Test
    fun logOpen_light() {
        paparazzi.snapshot {
            Screen(loaded().copy(openVehicleId = FakeVehicleRepository.VEHICLE_ID), darkTheme = false)
        }
    }

    /** Result: one vehicle with the engine's own predictions. Output: [VehiclesUiState]. */
    private fun loaded(): VehiclesUiState =
        VehiclesUiState(vehicles = listOf(FakeVehicleRepository.entry()), isLoaded = true)

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `VehiclesContent` scrolls and pads itself.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: VehiclesUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                VehiclesContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
