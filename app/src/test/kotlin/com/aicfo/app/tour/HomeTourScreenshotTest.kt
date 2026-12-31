package com.aicfo.app.tour

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.app.CfoYouButton
import com.aicfo.app.navigation.CfoBottomBar
import com.aicfo.app.navigation.TopLevelTab
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoTourTarget
import com.aicfo.core.designsystem.component.LocalHeaderAction
import com.aicfo.core.designsystem.component.cfoTourTarget
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the Home tour (ADR-0082).
 *
 * Why:  the mask, the ring and the arrow are drawing; no other test can see them.
 * What: a bubble above its target in light, dark and 200% font, and one below its target.
 * Result: a layout change shows up as a baseline diff.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
class HomeTourScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    @Test
    fun light() = paparazzi.snapshot { Screen(darkTheme = false) }

    @Test
    fun dark() = paparazzi.snapshot { Screen(darkTheme = true) }

    @Test
    fun largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = 2.0f))
        paparazzi.snapshot { Screen(darkTheme = false) }
    }

    @Test
    fun headerTarget() = paparazzi.snapshot { Screen(darkTheme = false, hasBar = false) }

    /** Result: a stand-in Home. Input: [darkTheme]; [hasBar] — without it only the header is a target. */
    @Composable
    private fun Screen(
        darkTheme: Boolean,
        hasBar: Boolean = true,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                TourStage(isActive = true, onFinish = {}) {
                    Column(Modifier.fillMaxSize()) {
                        val you: @Composable () -> Unit = {
                            CfoYouButton(onClick = {}, modifier = Modifier.cfoTourTarget(CfoTourTarget.SETTINGS))
                        }
                        CompositionLocalProvider(LocalHeaderAction provides you) {
                            Box(Modifier.weight(1f).padding(CfoDimens.spaceMd)) { CfoScreenHeader("Home") }
                        }
                        if (hasBar) CfoBottomBar(TopLevelTab.HOME, {}, {}, {})
                    }
                }
            }
        }
    }
}
