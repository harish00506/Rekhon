package com.aicfo.feature.dashboard

import androidx.compose.material3.Surface
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the Reports tab and the slimmed dashboard's first-run state (ADR-0085; §21.5).
 *
 * Why:  both screens changed shape in the laws-of-UX review; a render is what shows the shape held.
 * What: Reports populated (light, dark); the fresh-household dashboard with its checklist.
 * Result: a visual diff fails the build when either layout moves unintentionally.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
class ReportsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a populated month. Output: records/verifies the baseline. */
    @Test
    fun reports_light() {
        paparazzi.snapshot { CfoTheme(darkTheme = false) { Surface { ReportsContent(populatedDashboardState(), {}) } } }
    }

    /** Input: the same in dark mode. Output: the analysis stays legible. */
    @Test
    fun reports_dark() {
        paparazzi.snapshot { CfoTheme(darkTheme = true) { Surface { ReportsContent(populatedDashboardState(), {}) } } }
    }

    /** Input: a household that has set nothing up. Output: the checklist and the empty-state buttons. */
    @Test
    fun dashboardFirstRun_light() {
        paparazzi.snapshot {
            CfoTheme(darkTheme = false) {
                Surface { DashboardContent(DashboardUiState(isLoading = false), {}, noActions()) }
            }
        }
    }

    private fun noActions() = DashboardActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {})
}
