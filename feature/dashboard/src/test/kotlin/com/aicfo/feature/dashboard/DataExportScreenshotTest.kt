package com.aicfo.feature.dashboard

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the data export screen (ADR-0082, FR-SET).
 *
 * Why:  the screen scan of 2026-12-25 found no picture of it, so nothing would show it breaking.
 * What: light, dark and 200% font.
 * Result: a layout change shows up as a baseline diff. Demo data only.
 * Changelog: 2026-12-25 — Created.
 */
class DataExportScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    @Test
    fun light() {
        paparazzi.snapshot { Screen(darkTheme = false) }
    }

    @Test
    fun dark() {
        paparazzi.snapshot { Screen(darkTheme = true) }
    }

    @Test
    fun largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = 2.0f))
        paparazzi.snapshot { Screen(darkTheme = false) }
    }

    /** Result: the screen in the chosen theme. Input: [darkTheme]. Output: none. */
    @Composable
    private fun Screen(darkTheme: Boolean) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                DataExportContent(archive = ArchiveUiState.Idle, onEvent = {}, onPickArchive = {}, onDone = {})
            }
        }
    }
}
