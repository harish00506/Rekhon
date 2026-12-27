package com.aicfo.app.lock

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the app lock — light, dark and 200% font (ADR-0082; SEC-002, §23.1).
 *
 * Why:  this is the one screen whose job is to show **nothing** — no balance, no name, no figure —
 *       because the threat §23.1 names is somebody else holding the phone. "Nothing leaked" is a
 *       claim about pixels, and a render is the only thing that can check it. The screen's own
 *       comment records the second reason: at 200% font the title, body, field, two buttons and an
 *       error do not fit a small screen, and a lock whose Unlock button is below the fold is a lock
 *       the user cannot open.
 * What: the locked screen with biometrics offered, and the lockout after repeated failures.
 * Result: a visual diff fails the build when the gate's layout changes unintentionally, and
 *         `docs/screens/SCREENS.md` has a current picture of the first screen anyone sees.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class LockScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: locked, with biometrics available. Output: records/verifies the baseline. */
    @Test
    fun locked_light() {
        paparazzi.snapshot { Screen(locked(), darkTheme = false) }
    }

    /**
     * Input:  the same gate in dark mode.
     * Output: the render a user actually meets most often — the lock is the first thing on screen,
     *         frequently in the dark, and a PIN field that loses its outline there is unusable.
     */
    @Test
    fun locked_dark() {
        paparazzi.snapshot { Screen(locked(), darkTheme = true) }
    }

    /**
     * Input:  the same gate at a 2x font scale.
     * Output: the accessibility case, and the one this screen was explicitly built to survive: the
     *         Unlock button must stay reachable.
     */
    @Test
    fun locked_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(locked(), darkTheme = false) }
    }

    /**
     * Input:  a profile locked out after repeated wrong PINs (SEC-002).
     * Output: the refusal, which has to explain *when* the user may try again rather than simply
     *         rejecting a correct PIN with no reason given.
     */
    @Test
    fun lockedOut_light() {
        paparazzi.snapshot {
            Screen(
                locked().copy(pinEntry = "", attemptsRemaining = 0, lockoutRemainingMillis = LOCKOUT_MILLIS),
                darkTheme = false,
            )
        }
    }

    /**
     * Input:  the lockout on a 320dp phone at 200%.
     * Output: every wrapped line centred under the last, and Unlock still on the page.
     * Changelog: 2026-12-27 — Created.
     */
    @Test
    fun lockedOut_largeFont() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig =
                DeviceConfig.PIXEL_5.copy(
                    screenWidth = NARROW_SCREEN,
                    screenHeight = TALL_PAGE,
                    fontScale = LARGE_FONT_SCALE,
                ),
        )
        paparazzi.snapshot {
            Screen(locked().copy(attemptsRemaining = 0, lockoutRemainingMillis = LOCKOUT_MILLIS), darkTheme = false)
        }
    }

    /** Result: a locked profile with biometrics enabled and two tries left. Output: the state. */
    private fun locked(): AppLockUiState =
        AppLockUiState(
            status = LockStatus.LOCKED,
            attemptsRemaining = 2,
            biometricAvailable = true,
            biometricEnabled = true,
            isAllLocal = true,
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `LockScreen` fills, scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: AppLockUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                LockScreen(uiState = uiState, onEvent = {}, onBiometricRequested = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** 320dp at the Pixel 5's 440dpi, in pixels: the narrowest phone the app supports. */
        const val NARROW_SCREEN = 880

        /** Tall enough for the whole page, in pixels. */
        const val TALL_PAGE = 2_600

        /** Half a minute of lockout, fixed so the countdown in the baseline is reproducible. */
        const val LOCKOUT_MILLIS = 30_000L
    }
}
