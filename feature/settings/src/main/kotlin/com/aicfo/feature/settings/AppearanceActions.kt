package com.aicfo.feature.settings

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.datastore.SettingsSnapshot
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor
import com.aicfo.core.designsystem.theme.accent.HexColorParse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Appearance card's behaviour (Rekhon redesign; ADR-0083).
 *
 * Why:  split out of `SettingsViewModel` the way `BackupActions` is, so the view model stays a
 *       router and each card's rules sit in one readable place.
 * What: stores the light/dark choice and the accent; validates the typed hex before it is stored.
 * Result: the app recolours the moment a valid code is applied — `AppThemeViewModel` observes the
 *         same store — and a malformed code is refused with the reason, never stored.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *            2026-12-11 — Stores the "Hide amounts" switch (the privacy blur, issue 5.3).
 *
 * Input:  [settingsStore]; [state] — the screen's state; [scope] — the view model's scope.
 * Output: the actions object.
 */
internal class AppearanceActions(
    private val settingsStore: SettingsStore,
    private val state: MutableStateFlow<SettingsUiState>,
    private val scope: CoroutineScope,
) {
    /**
     * Handles one Appearance event.
     * Result: the field updates, or a write is launched. Input: [event]. Output: none.
     */
    fun onEvent(event: AppearanceEvent) {
        when (event) {
            is AppearanceEvent.ThemeChosen -> write { settingsStore.setTheme(event.theme) }
            is AppearanceEvent.AccentInputChanged ->
                updateAppearance { it.copy(accentInput = event.value, accentError = null) }
            is AppearanceEvent.AccentPresetChosen -> applyAccent(event.color)
            AppearanceEvent.ApplyAccent -> applyTypedAccent()
            AppearanceEvent.ResetAccent -> applyAccent(AccentPalette.DEFAULT)
            // The same setting the header's eye button writes, so the two can never disagree.
            is AppearanceEvent.HideAmountsChanged -> write { settingsStore.setPrivacyBlurEnabled(event.enabled) }
        }
    }

    /**
     * Copies what is stored into the card.
     * Why:    the card shows what is on disk, not what was last tapped — a write that failed must
     *         not leave the radio claiming a mode the app is not in. The field is filled from the
     *         store only while it is empty, so a code being typed is never overwritten mid-word.
     * Result: [state] carries the stored mode, accent and blur. Input: [settings] — `null` on a read
     *         failure, which keeps what the card had. Output: none.
     */
    fun onStored(settings: SettingsSnapshot?) {
        if (settings == null) return
        updateAppearance { current ->
            val applied = HexColor.parseOr(settings.accentHex, AccentPalette.DEFAULT)
            current.copy(
                theme = settings.theme,
                appliedAccentHex = settings.accentHex,
                hideAmounts = settings.privacyBlurEnabled,
                accentInput = current.accentInput.ifEmpty { applied.toHexString() },
            )
        }
    }

    /**
     * Applies what is in the field.
     * Why:    the only door a typed value has into the store, so it is the only place validation
     *         is needed — `SettingsStore` can trust what it is handed.
     * Result: a valid code is stored in canonical form; a malformed one sets the error instead.
     * Input:  none (reads [state]). Output: none.
     */
    private fun applyTypedAccent() {
        when (val parsed = HexColor.parse(state.value.appearance.accentInput)) {
            is HexColorParse.Valid -> applyAccent(parsed.color)
            is HexColorParse.Invalid -> updateAppearance { it.copy(accentError = parsed.error) }
        }
    }

    /**
     * Stores an accent and shows its canonical spelling in the field.
     * Why:    mint is stored as "no accent" (`null`) rather than as `#2DD4BF`, so a future change to
     *         the design's default reaches everyone who never picked a colour.
     * Result: the write is launched; the field reads `#RRGGBB`. Input: [color]. Output: none.
     */
    private fun applyAccent(color: HexColor) {
        updateAppearance { it.copy(accentInput = color.toHexString(), accentError = null) }
        val stored = if (color == AccentPalette.DEFAULT) null else color.toHexString()
        write { settingsStore.setAccentHex(stored) }
    }

    /**
     * Launches a store write and surfaces a failure on the screen's error line.
     * Input: [block] — the write. Output: none.
     */
    private fun write(block: suspend () -> Result<Unit, AppError>) {
        scope.launch {
            when (val result = block()) {
                is Ok -> Unit
                is Err -> state.update { it.copy(errorCode = result.error.code) }
            }
        }
    }

    /** Input: [transform] on the appearance slice. Output: none. */
    private fun updateAppearance(transform: (AppearanceUiState) -> AppearanceUiState) {
        state.update { it.copy(appearance = transform(it.appearance)) }
    }
}
