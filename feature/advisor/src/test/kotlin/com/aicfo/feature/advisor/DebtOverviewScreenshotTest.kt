package com.aicfo.feature.advisor

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.data.repository.DebtOverview
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the debt overview — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  the screen is one large figure — everything owed — over the two that explain it. Whether
 *       the total stays legible on the ink hero in dark mode, and whether each row's rate and
 *       minimum survive a doubled font, are claims about what reaches the eye.
 * What: the owing household in three configurations, and the debt-free state.
 * Result: a visual diff fails the build when the layout moves unintentionally.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 */
class DebtOverviewScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: the owing household. Output: records/verifies the baseline. */
    @Test
    fun owing_light() {
        paparazzi.snapshot { Screen(owing(), darkTheme = false) }
    }

    /** Input: the same in dark mode. Output: the total stays legible on the ink hero. */
    @Test
    fun owing_dark() {
        paparazzi.snapshot { Screen(owing(), darkTheme = true) }
    }

    /** Input: the same at a 2x font scale. Output: the accessibility case §21.5 asks for. */
    @Test
    fun owing_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(owing(), darkTheme = false) }
    }

    /** Input: nothing owed. Output: the plain sentence and no button. */
    @Test
    fun debtFree_light() {
        paparazzi.snapshot { Screen(DebtOverviewUiState(overview = DebtOverview.EMPTY), darkTheme = false) }
    }

    /** Result: the overview the fake repository returns. Output: [DebtOverviewUiState]. */
    private fun owing(): DebtOverviewUiState = DebtOverviewUiState(overview = FakeSimulatorRepository.OVERVIEW)

    /**
     * The screen under one theme.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-11-28 — Created for the debt overview screen.
     */
    @Composable
    private fun Screen(
        uiState: DebtOverviewUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                DebtOverviewContent(uiState = uiState, onDone = {}, onOpenSimulators = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
