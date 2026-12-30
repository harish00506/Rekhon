package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.data.repository.RentKind
import org.junit.Rule
import org.junit.Test

/** Screenshots of the rent question on Home (ADR-0097). Changelog: 2026-12-30 — Created. */
class RentCardScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    @Test
    fun asked_light() = paparazzi.snapshot { Card(ASKED, darkTheme = false) }

    @Test
    fun failed_dark() =
        paparazzi.snapshot { Card(ASKED.copy(kind = RentKind.EMI, day = 5, saveFailed = true), darkTheme = true) }

    @Test
    fun asked_large_font() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = 2.0f))
        paparazzi.snapshot { Card(ASKED, darkTheme = false) }
    }

    @Test
    fun asked_tamil() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "ta"))
        paparazzi.snapshot { Card(ASKED, darkTheme = false) }
    }

    @Composable
    private fun Card(
        uiState: RentCardUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                Box(Modifier.padding(CfoDimens.spaceMd)) { RentCard(uiState, onChoose = {}, onDay = {}, onCount = {}) }
            }
        }
    }

    private companion object {
        val ASKED = RentCardUiState(amount = Money(25_000_00L))
    }
}
