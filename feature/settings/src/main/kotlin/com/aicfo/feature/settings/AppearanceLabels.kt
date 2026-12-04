package com.aicfo.feature.settings

import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.accent.HexColorError

/*
 * The Appearance card's enum → string mappings (Rekhon redesign; ADR-0083).
 *
 * Why:  kept apart from the composables so each `when` is exhaustive in one obvious place: a new
 *       theme mode or a new refusal reason fails to compile until it has words.
 * Changelog: 2026-11-25 — Created (split out of AppearanceSection for detekt's per-file limit).
 */

/** Input: [theme]. Output: its label resource. */
internal fun themeLabel(theme: ThemeSetting): Int =
    when (theme) {
        ThemeSetting.SYSTEM -> R.string.settings_theme_system
        ThemeSetting.LIGHT -> R.string.settings_theme_light
        ThemeSetting.DARK -> R.string.settings_theme_dark
    }

/** Input: [error]. Output: the message resource that says how to fix it. */
internal fun errorMessage(error: HexColorError): Int =
    when (error) {
        HexColorError.EMPTY -> R.string.settings_accent_error_empty
        HexColorError.BAD_LENGTH -> R.string.settings_accent_error_length
        HexColorError.BAD_CHARACTER -> R.string.settings_accent_error_character
    }
