package com.aicfo.feature.settings

import androidx.compose.runtime.Immutable
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor
import com.aicfo.core.designsystem.theme.accent.HexColorError
import com.aicfo.core.designsystem.theme.accent.HexColorParse

/**
 * The Appearance card's state: light/dark and the accent hex (Rekhon redesign; ADR-0083).
 *
 * Why:  the user types a hex code and sees it before committing. That needs three things kept
 *       apart: what is stored (and therefore what the app is drawn in), what is in the text field,
 *       and why the text field was refused. Mixing the first two would recolour the app on every
 *       keystroke, half-way through typing `#6D2…`.
 * What: the stored choices, the field text, and the last refusal.
 * Result: part of [SettingsUiState]; the derived properties drive the preview and the buttons.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *            2026-12-11 — [hideAmounts]: the privacy blur's switch, mirrored from the header eye.
 *
 * Input:  [theme] — the stored mode; [appliedAccentHex] — the stored hex, `null` for mint;
 *         [accentInput] — the field text; [accentError] — set by Apply on a malformed code,
 *         cleared on the next keystroke; [hideAmounts] — the stored privacy blur (issue 5.3).
 * Output: an immutable value.
 */
@Immutable
data class AppearanceUiState(
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val appliedAccentHex: String? = null,
    val accentInput: String = "",
    val accentError: HexColorError? = null,
    val hideAmounts: Boolean = false,
) {
    /** The accent the app is drawn in right now. Result: the stored colour or mint. */
    val appliedAccent: HexColor get() = HexColor.parseOr(appliedAccentHex, AccentPalette.DEFAULT)

    /** What the field would apply. Result: the parsed colour, `null` while it does not parse. */
    val previewAccent: HexColor? get() = (HexColor.parse(accentInput) as? HexColorParse.Valid)?.color

    /** Whether Apply does anything. Result: true for a valid code that differs from the stored one. */
    val canApply: Boolean get() = previewAccent.let { it != null && it != appliedAccent }

    /** Whether Reset does anything. Result: true unless the app is already mint. */
    val canReset: Boolean get() = appliedAccent != AccentPalette.DEFAULT
}

/**
 * The Appearance card's events.
 * Why:    kept as their own sealed branch so `SettingsViewModel` hands them to [AppearanceActions]
 *         in one line, the way it already hands off backup and restore.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 */
sealed interface AppearanceEvent : SettingsEvent {
    /** Input: [theme]. Output: an event storing the mode. */
    data class ThemeChosen(
        val theme: ThemeSetting,
    ) : AppearanceEvent

    /** Input: [value] — the field text. Output: an event updating the field. */
    data class AccentInputChanged(
        val value: String,
    ) : AppearanceEvent

    /** Input: [color] — a swatch. Output: an event that fills the field and applies it at once. */
    data class AccentPresetChosen(
        val color: HexColor,
    ) : AppearanceEvent

    /** Applies the field's code, or explains why it cannot. */
    data object ApplyAccent : AppearanceEvent

    /** Returns to the design's mint. */
    data object ResetAccent : AppearanceEvent

    /** Input: [enabled] — hide every amount (issue 5.3). Output: an event storing the blur. */
    data class HideAmountsChanged(
        val enabled: Boolean,
    ) : AppearanceEvent
}
