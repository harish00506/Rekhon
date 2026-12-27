package com.aicfo.feature.dashboard

import androidx.compose.material3.Surface
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.data.repository.CashFlowSummary
import com.aicfo.domain.engines.nature.NatureBreakdown
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the Reports tab and the slimmed dashboard's first-run state (ADR-0085; §21.5).
 *
 * Why:  both screens changed shape in the laws-of-UX review; a render is what shows the shape held.
 * What: Reports populated (light, dark); the fresh-household dashboard with its checklist.
 * Result: a visual diff fails the build when either layout moves unintentionally.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 *            2026-12-21 — Reports redesign: 200% font and overspent baselines.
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

    /** Input: 200% font. Output: ledger labels wrap and no amount is clipped. */
    @Test
    fun reports_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { CfoTheme(darkTheme = false) { Surface { ReportsContent(populatedDashboardState(), {}) } } }
    }

    /**
     * Input:  crore-sized figures, ₹1,23,45,678 overspent, at 200% font on a 320dp-wide phone.
     * Output: the net is whole, and each amount too wide for its row sits under its name.
     * Changelog: 2026-12-27 — Created (design-skill pass).
     */
    @Test
    fun reports_longAmounts_narrow_largeFont() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE, screenWidth = NARROW_PX),
        )
        val state =
            populatedDashboardState().copy(
                cashFlow = CashFlowSummary(Money(10_00_000_00L), Money(1_33_45_678_00L), Money(-1_23_45_678_00L)),
                spendSplit =
                    SpendSplit(needsMinor = 1_23_45_678_00L, wantsMinor = 25_500_00L, savingsMinor = 17_00_000_00L),
            )
        paparazzi.snapshot { CfoTheme(darkTheme = false) { Surface { ReportsContent(state, {}) } } }
    }

    /** Input: the health card alone. Output: pillar bars as long as their scores, not all full. */
    @Test
    fun health_light() {
        paparazzi.snapshot {
            CfoTheme(darkTheme = false) { Surface { HealthSection(populatedDashboardState().health) } }
        }
    }

    /** Input: a month with outcomes and more spent than received. Output: the words and the rows. */
    @Test
    fun reports_overspent() {
        val state =
            populatedDashboardState().copy(
                cashFlow = CashFlowSummary(Money(30_000_00L), Money(32_450_00L), Money(-2_450_00L)),
                spendSplit = null,
                natureBreakdown =
                    NatureBreakdown(needs = Money(18_000_00L), wants = Money(9_450_00L), invested = Money(5_000_00L)),
            )
        paparazzi.snapshot { CfoTheme(darkTheme = false) { Surface { ReportsContent(state, {}) } } }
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

    private companion object {
        const val LARGE_FONT_SCALE = 2f

        /** 320dp at this device's 440dpi. */
        const val NARROW_PX = 880
    }

    private fun noActions() = DashboardActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {})
}
