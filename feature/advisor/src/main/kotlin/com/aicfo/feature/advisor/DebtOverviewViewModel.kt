package com.aicfo.feature.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.data.repository.SimulatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Drives the debt overview (gap report 2026-11-28 §3.1; ARC-004, P-03, P-07).
 *
 * Why:  **it computes nothing and asks nothing.** The screen answers one question — what is owed
 *       and what the minimums cost — and the answer arrives whole from the repository. There are no
 *       events, because the only thing a user can do here is leave: to the simulators for a faster
 *       plan, or back. Neither moves money (P-07).
 * What: subscribes to the overview and keeps the last good one when a later emission fails.
 * Result: one immutable [DebtOverviewUiState] as a `StateFlow`.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 *
 * Input:  [repository] — the simulators' data side, which owns the overview. Output: the ViewModel.
 */
@HiltViewModel
class DebtOverviewViewModel
    @Inject
    constructor(
        private val repository: SimulatorRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DebtOverviewUiState())

        /** The screen's state. */
        val uiState: StateFlow<DebtOverviewUiState> = _uiState.asStateFlow()

        init {
            observeOverview()
        }

        /**
         * Subscribes to the overview.
         * Result: each emission replaces the overview and clears the error; a failure sets the error
         *         and keeps whatever overview was already showing. Input: none. Output: none.
         */
        private fun observeOverview() {
            repository.observeOverview()
                .onEach { overview -> _uiState.update { it.copy(overview = overview, errorCode = null) } }
                .catch { failure -> _uiState.update { it.copy(errorCode = failure::class.simpleName ?: "error") } }
                .launchIn(viewModelScope)
        }
    }
