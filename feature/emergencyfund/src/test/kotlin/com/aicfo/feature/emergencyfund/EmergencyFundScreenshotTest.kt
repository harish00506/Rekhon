package com.aicfo.feature.emergencyfund

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the emergency fund — light, dark and 200% font (ADR-0082; §10.1, §21.5).
 *
 * Why:  §10.1 asks for every figure in the explanation to link to its evidence, and the screen
 *       answers that with an expandable panel listing which accounts counted as liquid and why the
 *       multiplier M came out as it did. Whether that panel is readable once opened — and whether
 *       the runway sentence survives beside it — is a layout question a render settles and a state
 *       test cannot. Issue 7.1's "at ₹0.00 a month you get there" bug was exactly this kind: every
 *       figure correct, the sentence absurd.
 * What: a part-funded plan with its evidence open, and the unknown-essentials state a fresh install
 *       actually sees first.
 * Result: a visual diff fails the build when the coach line, the runway or the evidence panel move
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The plan comes from the real engine through `FakeEmergencyFundRepository.plan()`, as the flow
 * test's does: a screenshot of figures no engine produced is a screenshot of nothing (P-03).
 */
class EmergencyFundScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a part-funded fund. Output: records/verifies the baseline. */
    @Test
    fun partFunded_light() {
        paparazzi.snapshot { Screen(state(FakeEmergencyFundRepository.plan()), darkTheme = false) }
    }

    /** Input: the same fund in dark mode. Output: proves the progress bar and coach line are themed. */
    @Test
    fun partFunded_dark() {
        paparazzi.snapshot { Screen(state(FakeEmergencyFundRepository.plan()), darkTheme = true) }
    }

    /**
     * Input:  the same fund at a 2x font scale.
     * Output: the accessibility case §21.5 asks for — the coach line is a full sentence above a
     *         target, a runway and a monthly figure.
     */
    @Test
    fun partFunded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(state(FakeEmergencyFundRepository.plan()), darkTheme = false) }
    }

    /**
     * Input:  the same fund with §10.1's evidence panel open.
     * Output: the proof behind the target — the liquid accounts counted, the essential categories
     *         read, and the multiplier's reasoning. A figure whose evidence nobody can see is the
     *         black-box verdict P-02 forbids.
     */
    @Test
    fun evidenceOpen_light() {
        paparazzi.snapshot {
            Screen(state(FakeEmergencyFundRepository.plan(), evidenceOpen = true), darkTheme = false)
        }
    }

    /**
     * Input:  a profile with no essentials observed yet.
     * Output: the state every fresh install meets. It must explain itself rather than render a ₹0
     *         target, which is the difference between "we do not know yet" and "you need nothing"
     *         (P-03).
     */
    @Test
    fun unknownEssentials_light() {
        paparazzi.snapshot {
            Screen(state(FakeEmergencyFundRepository.plan(essentials = null, liquid = Money.ZERO)), darkTheme = false)
        }
    }

    /** Input: a month with bills, wants and investments. Output: the switches and their amounts, light. */
    @Test
    fun coverParts_light() {
        val plan = FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER)
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = TALL_SCREEN))
        paparazzi.snapshot { Screen(state(plan), darkTheme = false) }
    }

    /** Result: a loaded state around [plan]. Input: [plan]; [evidenceOpen]. Output: the state. */
    private fun state(
        plan: EmergencyFundPlan,
        evidenceOpen: Boolean = false,
    ) = EmergencyFundUiState(plan = plan, isEvidenceOpen = evidenceOpen, isLoading = false)

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `EmergencyFundContent` scrolls and pads itself.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: EmergencyFundUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                EmergencyFundContent(uiState = uiState, onEvent = {}, onDone = {}, onOpenTransactions = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** Tall enough that the parts card, which sits below the fold, is in the picture. */
        const val TALL_SCREEN = 3_600
    }
}
