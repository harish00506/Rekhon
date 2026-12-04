package com.aicfo.feature.settings

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the erase-everything screen — light, dark and 200% font (ADR-0082).
 *
 * Why:  this screen destroys the key and with it every rupee of history, and the only protection
 *       against that happening by accident is what the user *reads* before typing the confirmation
 *       word. A warning rendered in a colour that vanishes on a dark surface, or pushed below the
 *       fold at 200% font, is the failure mode this test exists to catch — and it is a failure
 *       nothing else in the build would notice.
 * What: the screen as it is first met, and with the confirmation typed and the PIN demanded.
 * Result: a visual diff fails the build when the warning, the confirmation field or the final
 *         button move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class EraseScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: the screen as first met, nothing typed. Output: records/verifies the baseline. */
    @Test
    fun untouched_light() {
        paparazzi.snapshot { Screen(state(), darkTheme = false) }
    }

    /**
     * Input:  the same screen in dark mode.
     * Output: the render that matters here — a destructive action's warning has to stay a warning
     *         on a dark surface.
     */
    @Test
    fun untouched_dark() {
        paparazzi.snapshot { Screen(state(), darkTheme = true) }
    }

    /** Input: the same screen at a 2x font scale. Output: the accessibility case §21.5 asks for. */
    @Test
    fun untouched_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(state(), darkTheme = false) }
    }

    /**
     * Input:  the confirmation word typed on a profile whose app lock is on.
     * Output: the last step before the key is destroyed — the PIN the screen demands *in addition*
     *         to the word, which is the second of the two barriers and the one a screenshot of the
     *         untouched screen never shows.
     */
    @Test
    fun confirmed_light() {
        paparazzi.snapshot {
            Screen(state(confirmationText = WORD, isPinRequired = true, pinText = "1234"), darkTheme = false)
        }
    }

    /**
     * Result: a state with one field varied, the fixture `EraseScreenTest` uses.
     * Input:  [confirmationText]; [pinText]; [isPinRequired]. Output: [EraseUiState].
     */
    private fun state(
        confirmationText: String = "",
        pinText: String = "",
        isPinRequired: Boolean = false,
    ) = EraseUiState(
        confirmationText = confirmationText,
        confirmationWord = WORD,
        pinText = pinText,
        isPinRequired = isPinRequired,
    )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `EraseContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: EraseUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                EraseContent(uiState = uiState, onEvent = {}, onDone = {}, onErased = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** The word the screen asks for, fixed so the baseline is reproducible. */
        const val WORD = "ERASE"
    }
}
