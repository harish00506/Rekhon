package com.aicfo.feature.tax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the tax screen — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  ADR-0072's condition is visual: the limitations must read as prominently as the figure.
 *       Whether they still do in dark mode and at a doubled font is a claim about what reaches the
 *       eye, which only a picture can hold.
 * What: the empty form, and the typical comparison in three configurations.
 * Result: a visual diff fails the build when the layout moves unintentionally.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
class TaxScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: nothing typed yet. Output: the form and the dead button. */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(TaxUiState(), darkTheme = false) }
    }

    /** Input: the typical comparison. Output: records/verifies the baseline. */
    @Test
    fun result_light() {
        paparazzi.snapshot { Screen(result(), darkTheme = false) }
    }

    /** Input: the same in dark mode. Output: the limitations card stays as visible as the verdict. */
    @Test
    fun result_dark() {
        paparazzi.snapshot { Screen(result(), darkTheme = true) }
    }

    /** Input: the same at a 2x font scale. Output: the accessibility case §21.5 asks for. */
    @Test
    fun result_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(result(), darkTheme = false) }
    }

    /**
     * Input:  one regime's working, on a 320dp phone.
     * Output: the slab table, which the other pictures end above.
     * Changelog: 2026-12-27 — Created.
     */
    @Test
    fun working_narrow() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig =
                DeviceConfig.PIXEL_5.copy(
                    screenWidth = NARROW_SCREEN,
                ),
        )
        paparazzi.snapshot { Working() }
    }

    /** Input: the same at 200%. Output: every label and amount whole, the amount under its label. */
    @Test
    fun working_narrow_largeFont() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig =
                DeviceConfig.PIXEL_5.copy(
                    screenWidth = NARROW_SCREEN,
                    screenHeight = TALL_PAGE,
                    fontScale = LARGE_FONT_SCALE,
                ),
        )
        paparazzi.snapshot { Working() }
    }

    /** Result: the old regime's working alone. Changelog: 2026-12-27 — Created. */
    @Composable
    private fun Working() {
        CfoTheme {
            Surface {
                Column(
                    modifier = Modifier.padding(CfoDimens.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
                ) { RegimeWorking(FakeTaxRepository.TYPICAL.old) }
            }
        }
    }

    /** Result: the typical estimate with its inputs typed. Output: [TaxUiState]. */
    private fun result(): TaxUiState =
        TaxUiState(
            typed =
                mapOf(
                    TaxField.SALARY to "1800000",
                    TaxField.SECTION_80C to "150000",
                    TaxField.SECTION_80D to "25000",
                ),
            estimate = FakeTaxRepository.TYPICAL,
        )

    /**
     * The screen under one theme.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
     */
    @Composable
    private fun Screen(
        uiState: TaxUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface { TaxContent(uiState = uiState, onEvent = {}, onDone = {}) }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** 320dp at the Pixel 5's 440dpi, in pixels: the narrowest phone the app supports. */
        const val NARROW_SCREEN = 880

        /** Tall enough for the whole table, in pixels. */
        const val TALL_PAGE = 3_800
    }
}
