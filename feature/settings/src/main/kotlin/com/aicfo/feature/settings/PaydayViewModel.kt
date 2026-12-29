package com.aicfo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Payday
import com.aicfo.data.repository.PaydayRepository
import com.aicfo.data.repository.PaydayStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The payday card's state (ADR-0094; ARC-004).
 * Input:  [status] — what is stored; [saveFailed] — the last write did not land; [failedSaves] — how many
 *         have not, so the card can tell a second failure from the first. Output: immutable.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — [failedSaves].
 */
data class PaydayUiState(
    val status: PaydayStatus = PaydayStatus(),
    val saveFailed: Boolean = false,
    val failedSaves: Int = 0,
)

/**
 * Drives the payday card on Settings' monthly-money page (ADR-0094).
 * Why:    its own ViewModel, because `SettingsViewModel` is at the constructor limit and the payday
 *         lives on a recurring rule rather than in the settings store.
 * Result: the stored payday as a `StateFlow`; a choice is written at once and read back, so the card
 *         never shows one that did not reach disk.
 * Input:  [payday]. Output: the ViewModel. Changelog: 2026-12-28 — Created.
 *            2026-12-29 — Saves run one at a time and the newest choice is always the last one written.
 */
@HiltViewModel
class PaydayViewModel
    @Inject
    constructor(private val payday: PaydayRepository) : ViewModel() {
        private val _uiState = MutableStateFlow(PaydayUiState())
        val uiState: StateFlow<PaydayUiState> = _uiState.asStateFlow()

        /** The newest choice not written yet; an older one waiting here is replaced, not queued. */
        private val choices = Channel<Payday>(Channel.CONFLATED)

        init {
            payday.observePayday()
                .onEach { status -> _uiState.update { it.copy(status = status) } }
                .catch { _uiState.update { it.copy(saveFailed = true) } }
                .launchIn(viewModelScope)
            viewModelScope.launch { for (choice in choices) save(choice) }
        }

        /**
         * Stores the choice.
         * Why:    two writes started side by side could land in either order, and the older one would win.
         * Result: the card follows the store. Input: [choice]. Output: none.
         * Changelog: 2026-12-28 — Created. 2026-12-29 — Handed to one writer instead of a write per call.
         */
        fun choose(choice: Payday) {
            choices.trySend(choice)
        }

        /** Writes one choice. Result: whether it failed is on the card. Input: [choice]. Output: none (suspends). */
        private suspend fun save(choice: Payday) {
            when (payday.setPayday(choice)) {
                is Ok -> _uiState.update { it.copy(saveFailed = false) }
                is Err -> _uiState.update { it.copy(saveFailed = true, failedSaves = it.failedSaves + 1) }
            }
        }
    }
