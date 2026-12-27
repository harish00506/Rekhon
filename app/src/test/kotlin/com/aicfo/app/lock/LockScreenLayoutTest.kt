package com.aicfo.app.lock

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The lock keypad stays where it is when an error comes and goes.
 * Why:    the onboarding walk (2026-12-04) found a wrong-PIN card that pushed the keypad down and
 *         vanished on the next digit, pulling it back up — so the digits after the first landed on
 *         the wrong keys and a correct PIN kept failing, eating the attempts before a lockout.
 * What:   the "5" key's position with no error, with a wrong-PIN error, and with a biometric one.
 * Result: the same position in all three, and the error text on screen when there is one.
 * Changelog: 2026-12-04 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class LockScreenLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a wrong PIN error does not move the keypad`() {
        var state by mutableStateOf(locked(error = null))
        compose.setContent { CfoTheme { LockScreen(uiState = state, onEvent = {}, onBiometricRequested = {}) } }
        val before = compose.onNodeWithText("5").getUnclippedBoundsInRoot()

        // As in the app: the error and the attempts line arrive together.
        state = locked(error = AppLockUiState.WRONG_PIN, attempts = 4)
        compose.waitForIdle()

        compose.onNodeWithText("That PIN is not right.").assertIsDisplayed()
        assertEquals(before, compose.onNodeWithText("5").getUnclippedBoundsInRoot())
    }

    @Test
    fun `a biometric error does not move the keypad either`() {
        var state by mutableStateOf(locked(error = null))
        compose.setContent { CfoTheme { LockScreen(uiState = state, onEvent = {}, onBiometricRequested = {}) } }
        val before = compose.onNodeWithText("5").getUnclippedBoundsInRoot()

        state = locked(error = AppLockUiState.BIOMETRIC_FAILED)
        compose.waitForIdle()

        assertEquals(before, compose.onNodeWithText("5").getUnclippedBoundsInRoot())
    }

    @Test
    fun `typing after an error, which clears it, does not move the keypad back`() {
        var state by mutableStateOf(locked(error = AppLockUiState.WRONG_PIN, attempts = 4))
        compose.setContent { CfoTheme { LockScreen(uiState = state, onEvent = {}, onBiometricRequested = {}) } }
        val before = compose.onNodeWithText("5").getUnclippedBoundsInRoot()

        state = locked(error = null, attempts = 4).copy(pinEntry = "4")
        compose.waitForIdle()

        assertEquals(before, compose.onNodeWithText("5").getUnclippedBoundsInRoot())
    }

    @Test
    fun `learning that nothing leaves the phone does not move the keypad`() {
        // The consents are read a moment after the screen draws; a digit must not slide under a thumb.
        var state by mutableStateOf(locked(error = null))
        compose.setContent { CfoTheme { LockScreen(uiState = state, onEvent = {}, onBiometricRequested = {}) } }
        val before = compose.onNodeWithText("5").getUnclippedBoundsInRoot()
        compose.onNodeWithText("Everything stays on this phone.").assertDoesNotExist()

        state = state.copy(isAllLocal = true)
        compose.waitForIdle()

        compose.onNodeWithText("Everything stays on this phone.").assertIsDisplayed()
        assertEquals(before, compose.onNodeWithText("5").getUnclippedBoundsInRoot())
    }

    @Test
    fun `a lockout is announced, not only drawn`() {
        val state = locked(error = null, attempts = 0).copy(lockoutRemainingMillis = 30_000L)
        compose.setContent { CfoTheme { LockScreen(uiState = state, onEvent = {}, onBiometricRequested = {}) } }

        compose
            .onNodeWithText("Too many attempts. Try again in 30 seconds.")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    /**
     * Input:  [error] — the error code, or `null`; [attempts] — tries left, 5 meaning none used.
     * Output: a locked screen.
     */
    private fun locked(
        error: String?,
        attempts: Int = 5,
    ) = AppLockUiState(status = LockStatus.LOCKED, attemptsRemaining = attempts, errorCode = error)
}
