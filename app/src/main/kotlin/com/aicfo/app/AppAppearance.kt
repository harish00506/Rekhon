package com.aicfo.app

import com.aicfo.core.datastore.SettingsSnapshot
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor

/**
 * How the app should look: light/dark choice and accent colour (Rekhon redesign; ADR-0083).
 *
 * Why:  the two appearance settings travel together from the store to `CfoTheme`, and both must be
 *       known before the lock screen draws. One value means one collector and no frame where the
 *       mode has changed but the accent has not.
 * What: the stored theme preference and the parsed accent.
 * Result: what [AppThemeViewModel] exposes and `MainActivity` hands to `CfoTheme`.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *
 * Input:  [theme] — light, dark or follow the system; [accent] — the user's colour or mint.
 * Output: an immutable value.
 */
data class AppAppearance(
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val accent: HexColor = AccentPalette.DEFAULT,
) {
    /**
     * Whether to draw dark.
     * Why:    `SYSTEM` is resolved here rather than in the store, because only the UI knows the
     *         device's current mode.
     * Result: true for DARK, false for LIGHT, [systemIsDark] for SYSTEM.
     * Input:  [systemIsDark] — the device's mode. Output: [Boolean].
     */
    fun isDark(systemIsDark: Boolean): Boolean =
        when (theme) {
            ThemeSetting.DARK -> true
            ThemeSetting.LIGHT -> false
            ThemeSetting.SYSTEM -> systemIsDark
        }

    companion object {
        /**
         * Reads the appearance out of a settings snapshot.
         * Why:    a missing snapshot (a read failure) or a damaged hex must still give a usable
         *         theme — the app is unusable without one, and this runs before the lock screen.
         * Result: the stored choices, each falling back to its default on its own.
         * Input:  [snapshot] — `null` when the store could not be read. Output: [AppAppearance].
         */
        fun from(snapshot: SettingsSnapshot?): AppAppearance =
            AppAppearance(
                theme = snapshot?.theme ?: ThemeSetting.SYSTEM,
                accent = HexColor.parseOr(snapshot?.accentHex, AccentPalette.DEFAULT),
            )
    }
}
