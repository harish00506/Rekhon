package com.aicfo.app

import com.aicfo.core.datastore.SettingsSnapshot
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * How stored settings become the app's appearance (Rekhon redesign; ADR-0083).
 *
 * Why:  this runs before the lock screen on every launch; a read failure or a damaged hex must
 *       give a usable theme, never a crash, and each setting must fall back on its own.
 * What: the mapping from snapshot to appearance and the dark-mode resolution.
 * Result: a regression in the fallbacks fails here.
 * Changelog: 2026-11-25 — Created.
 */
class AppAppearanceTest {
    /** Input: no snapshot (store unreadable). Output: system mode and mint. */
    @Test
    fun `an unreadable store gives the defaults`() {
        assertEquals(AppAppearance(ThemeSetting.SYSTEM, AccentPalette.DEFAULT), AppAppearance.from(null))
    }

    /** Input: a stored dark mode and violet. Output: both applied. */
    @Test
    fun `stored choices are applied`() {
        val appearance = AppAppearance.from(SettingsSnapshot(theme = ThemeSetting.DARK, accentHex = "#6D28D9"))
        assertEquals(ThemeSetting.DARK, appearance.theme)
        assertEquals(HexColor(0x6D28D9), appearance.accent)
    }

    /** Input: a damaged hex with a valid mode. Output: the mode survives, the accent falls back. */
    @Test
    fun `a damaged accent falls back on its own`() {
        val appearance = AppAppearance.from(SettingsSnapshot(theme = ThemeSetting.LIGHT, accentHex = "#ZZZ"))
        assertEquals(ThemeSetting.LIGHT, appearance.theme)
        assertEquals(AccentPalette.DEFAULT, appearance.accent)
    }

    /** Input: each mode against each system state. Output: SYSTEM follows, the others do not. */
    @Test
    fun `dark resolution`() {
        assertTrue(AppAppearance(ThemeSetting.DARK).isDark(systemIsDark = false))
        assertFalse(AppAppearance(ThemeSetting.LIGHT).isDark(systemIsDark = true))
        assertTrue(AppAppearance(ThemeSetting.SYSTEM).isDark(systemIsDark = true))
        assertFalse(AppAppearance(ThemeSetting.SYSTEM).isDark(systemIsDark = false))
    }
}
