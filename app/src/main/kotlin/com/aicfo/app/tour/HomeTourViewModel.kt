package com.aicfo.app.tour

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.getOrNull
import com.aicfo.core.datastore.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Decides whether the Home tour is due (ARC-004).
 *
 * Why:  the tour is for a new user, once. Finishing onboarding makes it due; Skip or Done ends it.
 *       Leaving Home part-way does neither, so an interrupted tour is offered again.
 * What: one flag from settings, plus a dismissal held in memory.
 * Result: [isDue], and the two ways to change it.
 * Changelog: 2026-12-31 — Created for the Home tour.
 *
 * Input:  [settingsStore] — holds the flag. Output: an observable flag.
 */
@HiltViewModel
class HomeTourViewModel
    @Inject
    constructor(
        private val settingsStore: SettingsStore,
    ) : ViewModel() {
        /** Set the moment the user closes the tour, so a failed write cannot leave them behind the mask. */
        private val isDismissed = MutableStateFlow(false)

        /**
         * Whether the tour should show when Home is on screen; `false` when settings cannot be read.
         *
         * The dismissal is dropped once the stored flag is clear. Kept longer, it hid the tour that
         * finishing onboarding makes due after one was closed in the demo (found on a device). It is
         * dropped after the two are combined, so the tour cannot flash back in between.
         */
        val isDue: StateFlow<Boolean> =
            combine(settingsStore.observe(), isDismissed) { settings, dismissed ->
                (settings.getOrNull()?.homeTourPending == true) to dismissed
            }.onEach { (pending, dismissed) ->
                if (!pending && dismissed) isDismissed.value = false
            }.map { (pending, dismissed) ->
                pending && !dismissed
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

        /** Ends the tour, by Skip or Done. Result: it does not show by itself again. Input: none. Output: none. */
        fun finish() {
            isDismissed.value = true
            viewModelScope.launch { settingsStore.setHomeTourPending(false) }
        }

        /** Makes the tour due again, from Settings. Result: it shows on Home. Input: none. Output: none. */
        fun replay() {
            isDismissed.value = false
            viewModelScope.launch { settingsStore.setHomeTourPending(true) }
        }

        private companion object {
            /** Long enough to survive a configuration change without restarting the collector. */
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
