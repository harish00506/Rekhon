package com.aicfo.feature.settings

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the settings screen — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this screen carries the two most consequential controls in the app — the encrypted backup
 *       and the app lock — and SEC-005's irrecoverability sentence is the only thing standing
 *       between a user and a backup they can never open. Whether that sentence is *on screen*
 *       beside the button, rather than scrolled past it, is exactly the kind of claim a render
 *       settles and a state test cannot.
 * What: the money plan filled in with backup consented, and the first-run state before anything is
 *       saved.
 * Result: a visual diff fails the build when the sections, the warning or the disabled-button
 *         reasons move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class SettingsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a configured profile with backup consented. Output: records/verifies the baseline. */
    @Test
    fun configured_light() {
        paparazzi.snapshot { Screen(configured(), darkTheme = false) }
    }

    /** Input: the same screen in dark mode. Output: proves the fields and switches are themed. */
    @Test
    fun configured_dark() {
        paparazzi.snapshot { Screen(configured(), darkTheme = true) }
    }

    /**
     * Input:  the same screen at a 2x font scale.
     * Output: the accessibility case §21.5 asks for, and the one this screen most needs: it is the
     *         longest in the app, and a warning that falls off the bottom is a warning nobody read.
     */
    @Test
    fun configured_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(configured(), darkTheme = false) }
    }

    /**
     * Input:  a fresh install with nothing saved and no consent given.
     * Output: the default state P-01 requires — every consent off, the backup unavailable, and the
     *         reason it is unavailable shown rather than a button that silently does nothing.
     */
    @Test
    fun firstRun_light() {
        paparazzi.snapshot { Screen(SettingsUiState(isLoading = false), darkTheme = false) }
    }

    /** Input: a tall screen. Output: every group in one picture, including the ones below the fold. */
    @Test
    fun wholeList_light() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = TALL_SCREEN))
        paparazzi.snapshot { Screen(configured(), darkTheme = false) }
    }

    @Test
    fun appLock_light() {
        paparazzi.snapshot { Page(SettingsPage.APP_LOCK, darkTheme = false) }
    }

    @Test
    fun appLock_dark() {
        paparazzi.snapshot { Page(SettingsPage.APP_LOCK, darkTheme = true) }
    }

    @Test
    fun appLock_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Page(SettingsPage.APP_LOCK, darkTheme = false) }
    }

    @Test
    fun monthlyMoney_light() {
        paparazzi.snapshot { Page(SettingsPage.MONTHLY_MONEY, darkTheme = false) }
    }

    @Test
    fun monthlyMoney_dark() {
        paparazzi.snapshot { Page(SettingsPage.MONTHLY_MONEY, darkTheme = true) }
    }

    @Test
    fun monthlyMoney_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Page(SettingsPage.MONTHLY_MONEY, darkTheme = false) }
    }

    @Test
    fun appearance_light() {
        paparazzi.snapshot { Page(SettingsPage.APPEARANCE, darkTheme = false) }
    }

    @Test
    fun appearance_dark() {
        paparazzi.snapshot { Page(SettingsPage.APPEARANCE, darkTheme = true) }
    }

    @Test
    fun appearance_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Page(SettingsPage.APPEARANCE, darkTheme = false) }
    }

    @Test
    fun language_light() {
        paparazzi.snapshot { Page(SettingsPage.LANGUAGE, darkTheme = false) }
    }

    @Test
    fun language_dark() {
        paparazzi.snapshot { Page(SettingsPage.LANGUAGE, darkTheme = true) }
    }

    @Test
    fun language_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Page(SettingsPage.LANGUAGE, darkTheme = false) }
    }

    @Test
    fun backup_light() {
        paparazzi.snapshot { Page(SettingsPage.BACKUP, darkTheme = false) }
    }

    @Test
    fun backup_dark() {
        paparazzi.snapshot { Page(SettingsPage.BACKUP, darkTheme = true) }
    }

    @Test
    fun backup_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Page(SettingsPage.BACKUP, darkTheme = false) }
    }

    /**
     * Input:  the backup card with both passphrases typed, on a 320dp phone at 200%.
     * Output: every label clear of its box and of the consent switch above it.
     * Changelog: 2026-12-27 — Created.
     */
    @Test
    fun backup_filled_largeFont() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig =
                DeviceConfig.PIXEL_5.copy(
                    screenWidth = NARROW_SCREEN,
                    screenHeight = TALL_PAGE,
                    fontScale = LARGE_FONT_SCALE,
                ),
        )
        paparazzi.snapshot { CfoTheme { Surface { BackupSection(uiState = backupFilled(), onEvent = {}) } } }
    }

    /** Input: the page mid-restore. Output: "Replace everything" in the danger colour, not the save one. */
    @Test
    fun backup_filled_light() {
        paparazzi.snapshot { Page(SettingsPage.BACKUP, darkTheme = false, uiState = backupFilled()) }
    }

    /** Result: [configured] with every passphrase typed and a file picked. Output: the state. */
    private fun backupFilled(): SettingsUiState =
        configured().copy(
            backup = BackupUiState(passphraseText = PASSPHRASE, confirmationText = PASSPHRASE, acknowledged = true),
            restore =
                RestoreUiState(passphraseText = PASSPHRASE, status = RestoreStatus.Picked(byteArrayOf(1))),
        )

    /**
     * One setting's own page.
     * Result: the page, configured. Input: [page]; [darkTheme]; [uiState]. Output: none.
     * Changelog: 2026-12-25 — Replaced the pictures of the old single page.
     */
    @Composable
    private fun Page(
        page: SettingsPage,
        darkTheme: Boolean,
        uiState: SettingsUiState = configured(),
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface { SettingsPageContent(page = page, uiState = uiState, onEvent = {}, onDone = {}) }
        }
    }

    /**
     * A profile with its money plan entered and cloud backup consented.
     * Result: the state. Input: none. Output: [SettingsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun configured(): SettingsUiState =
        SettingsUiState(
            monthlyIncomeText = "95000",
            rentOrEmiText = "28000",
            typicalSavingsText = "20000",
            consents = ConsentFeature.entries.associateWith { it == ConsentFeature.CLOUD_BACKUP },
            appLockEnabled = true,
            isLoading = false,
            // ADR-0083: a user part-way through choosing violet, so the baseline shows the field,
            // its colour dot and the live sample — the parts of the card that only exist mid-edit.
            appearance = AppearanceUiState(theme = ThemeSetting.LIGHT, accentInput = "#6D28D9"),
            savedAtLeastOnce = true,
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `SettingsContent` scrolls, applies its own IME padding
     *         and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: SettingsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                SettingsContent(uiState = uiState, onEvent = {}, onDone = {}, actions = SettingsActions())
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** 320dp at the Pixel 5's 440dpi, in pixels: the narrowest phone the app supports. */
        const val NARROW_SCREEN = 880

        /** Tall enough for the whole card, in pixels. */
        const val TALL_PAGE = 3_800

        /** Sample text only; it seals nothing. */
        const val PASSPHRASE = "correct horse battery staple"

        /** Tall enough for the whole list, in pixels. */
        const val TALL_SCREEN = 3_300
    }
}
