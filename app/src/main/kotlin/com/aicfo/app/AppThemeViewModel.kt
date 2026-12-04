package com.aicfo.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.getOrNull
import com.aicfo.core.datastore.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The app's appearance, read before anything else (Rekhon redesign; ADR-0083, SEC-002).
 *
 * Why:  the theme wraps the lock screen, so — like the language (`AppLanguageViewModel`) — it has
 *       to be known **above the app lock**, from a state holder that injects the settings store
 *       and nothing else. `MainViewModel` would open the encrypted database to get there.
 *       Before this existed the stored light/dark choice was never applied at all: `CfoTheme`
 *       followed the system whatever the user picked.
 * What: the stored theme preference and accent colour, as one `StateFlow`.
 * Result: `MainActivity` themes the whole app, lock screen included, in the user's colours.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *
 * Input:  [settingsStore]. Output: the view model.
 */
@HiltViewModel
class AppThemeViewModel
    @Inject
    constructor(
        settingsStore: SettingsStore,
    ) : ViewModel() {
        /**
         * The appearance the user chose.
         * Why:    collected rather than read once — it is changed *inside* the app, and the change
         *         should show the moment the user taps Apply. A read failure falls back to the
         *         defaults, which is what a fresh install looks like.
         * Result: `StateFlow<AppAppearance>`. Input: none. Output: the flow.
         */
        val appearance: StateFlow<AppAppearance> =
            settingsStore.observe()
                .map { AppAppearance.from(it.getOrNull()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppAppearance())

        private companion object {
            /** The same five seconds every other collector in this app uses (ARC-006). */
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
