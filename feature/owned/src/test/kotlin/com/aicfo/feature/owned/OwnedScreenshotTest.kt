package com.aicfo.feature.owned

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import org.junit.Rule
import org.junit.Test

/**
 * Renders of the "things you own" screen: light, dark, 200% font, empty, and a repair asked about
 * (ADR-0082, ADR-0090; §21.5). Changelog: 2026-12-23 — Created for ADR-0090.
 */
class OwnedScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    @Test
    fun loaded_light() = paparazzi.snapshot { Screen(LOADED, darkTheme = false) }

    @Test
    fun loaded_dark() = paparazzi.snapshot { Screen(LOADED, darkTheme = true) }

    @Test
    fun loaded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = TALL.copy(fontScale = 2.0f))
        paparazzi.snapshot { Screen(LOADED, darkTheme = false) }
    }

    @Test
    fun empty_light() = paparazzi.snapshot { Screen(OwnedUiState(OwnedFixtures.emptyRegister()), darkTheme = false) }

    /** The whole list on a tall page, with the repair question answered. */
    @Test
    fun repairAnswered_light() {
        paparazzi.unsafeUpdateConfig(deviceConfig = TALL)
        paparazzi.snapshot {
            Screen(
                LOADED.copy(
                    form = OwnedForm.Quote(OwnedFixtures.HEADSET_ID, "1500"),
                    verdict = OwnedFixtures.verdict(Money(1_500_00L)),
                ),
                darkTheme = false,
            )
        }
    }

    @Test
    fun addForm_light() {
        paparazzi.unsafeUpdateConfig(deviceConfig = TALL)
        paparazzi.snapshot { Screen(LOADED.copy(form = OwnedForm.Item()), darkTheme = false) }
    }

    /** The screen under one theme. Input: [uiState]; [darkTheme]. */
    @Composable
    private fun Screen(
        uiState: OwnedUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface { OwnedContent(uiState = uiState, onEvent = {}, onDone = {}, onOpenBuyList = {}) }
        }
    }

    private companion object {
        val LOADED = OwnedUiState(OwnedFixtures.register())
        val TALL = DeviceConfig.PIXEL_5.copy(screenHeight = 5_200)
    }
}
