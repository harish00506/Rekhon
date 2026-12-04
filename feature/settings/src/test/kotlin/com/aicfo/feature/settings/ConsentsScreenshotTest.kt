package com.aicfo.feature.settings

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the consents dashboard — light, dark and 200% font (ADR-0082; §23, P-01).
 *
 * Why:  P-01 does not promise a panel of switches; it promises something a person can **audit**.
 *       Each row says what the consent is for, what stops when it is withdrawn, and when it was
 *       given or revoked — four lines per feature, repeated for every feature the build ships. That
 *       is the densest list of prose in the app, and whether it stays readable at 200% font or
 *       collapses into a wall is a question only a render answers.
 * What: a dashboard with one consent granted and one previously revoked, and the default state
 *       where nothing has ever been granted.
 * Result: a visual diff fails the build when a row's wording, dates or switch move unintentionally,
 *         and `docs/screens/SCREENS.md` has a current picture of the privacy screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class ConsentsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: one granted consent and one revoked. Output: records/verifies the baseline. */
    @Test
    fun mixed_light() {
        paparazzi.snapshot { Screen(mixed(), darkTheme = false) }
    }

    /** Input: the same dashboard in dark mode. Output: proves the switches and dates stay legible. */
    @Test
    fun mixed_dark() {
        paparazzi.snapshot { Screen(mixed(), darkTheme = true) }
    }

    /**
     * Input:  the same dashboard at a 2x font scale.
     * Output: the accessibility case, and the one that matters most on a screen whose content is
     *         entirely explanatory prose.
     */
    @Test
    fun mixed_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(mixed(), darkTheme = false) }
    }

    /**
     * Input:  a fresh install.
     * Output: the default P-01 requires — every feature off, nothing granted, and the standing line
     *         that nothing leaves the device.
     */
    @Test
    fun default_light() {
        paparazzi.snapshot { Screen(allDefault(), darkTheme = false) }
    }

    /**
     * A dashboard where one consent is live and one was withdrawn.
     *
     * Why:    both dates matter. A revoked consent keeps its grant date *and* its revocation date,
     *         because "you turned this off on the 3rd" is the part that makes the ledger an audit
     *         trail rather than a current-state switchboard.
     * Result: the state. Input: none. Output: [ConsentsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun mixed(): ConsentsUiState =
        ConsentsUiState(
            isLoading = false,
            rows =
                ConsentFeature.entries.mapIndexed { index, feature ->
                    when (index) {
                        0 ->
                            ConsentRow(
                                feature = feature,
                                granted = true,
                                grantedOnIsoDate = "2026-09-14",
                            )
                        1 ->
                            ConsentRow(
                                feature = feature,
                                granted = false,
                                grantedOnIsoDate = "2026-08-02",
                                revokedOnIsoDate = "2026-10-03",
                            )
                        else -> ConsentRow(feature = feature, granted = false)
                    }
                },
        )

    /** Result: every feature at its default of off, never granted. Output: [ConsentsUiState]. */
    private fun allDefault(): ConsentsUiState =
        ConsentsUiState(
            isLoading = false,
            rows = ConsentFeature.entries.map { ConsentRow(feature = it, granted = false) },
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `ConsentsContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: ConsentsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                ConsentsContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
