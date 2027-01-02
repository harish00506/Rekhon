package com.aicfo.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.model.Money
import com.aicfo.data.repository.RentKind
import com.aicfo.data.repository.RentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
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
 * What the rent card shows (ADR-0097; ARC-004).
 * Input:  [amount] — the rent typed at setup and not counted, `null` hides the card; [kind] — `null` until
 *         chosen; [day] — of the month; [isSaving]; [saveFailed]. Output: an immutable value.
 * Changelog: 2026-12-30 — Created.
 */
data class RentCardUiState(
    val amount: Money? = null,
    val kind: RentKind? = null,
    val day: Int = 1,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
)

/**
 * Asks once whether the rent typed at setup should be counted (ADR-0097).
 * Why:    its own ViewModel, because the question is unrelated to every figure [DashboardViewModel] shows.
 * Result: the card's state; the card goes away when the answer is stored. Input: [rent]. Output: it.
 * Changelog: 2026-12-30 — Created.
 */
@HiltViewModel
class RentCardViewModel
    @Inject
    constructor(private val rent: RentRepository) : ViewModel() {
        private val _uiState = MutableStateFlow(RentCardUiState())

        /** Result: the card's state. Output: a hot flow. */
        val uiState: StateFlow<RentCardUiState> = _uiState.asStateFlow()

        init {
            // A read that fails hides the card: Home's own figures report a broken store.
            rent.observeUncounted()
                .onEach { amount -> _uiState.update { it.copy(amount = amount) } }
                .catch { _uiState.update { it.copy(amount = null) } }
                .launchIn(viewModelScope)
        }

        /** Result: the kind is chosen. Input: [kind]. Output: none. */
        fun choose(kind: RentKind) = _uiState.update { it.copy(kind = kind) }

        /** Result: the day is chosen. Input: [day] — 1 to 31. Output: none. */
        fun chooseDay(day: Int) = _uiState.update { it.copy(day = day) }

        /**
         * Result: the answer is stored, or the card says it was not. Input: none. Output: none.
         * Changelog: 2027-01-02 — "No rent waiting" is a second tap on a stored answer, not a failure.
         */
        fun count() {
            val answer = _uiState.value
            val kind = answer.kind ?: return
            if (answer.isSaving) return
            _uiState.update { it.copy(isSaving = true, saveFailed = false) }
            viewModelScope.launch {
                val outcome = rent.count(kind, answer.day)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveFailed = outcome is Err && outcome.error != AppError.NotFound,
                    )
                }
            }
        }
    }
