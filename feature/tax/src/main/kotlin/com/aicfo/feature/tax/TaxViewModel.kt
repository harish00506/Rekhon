package com.aicfo.feature.tax

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import com.aicfo.data.repository.TaxRepository
import com.aicfo.domain.engines.tax.Deductions
import com.aicfo.domain.engines.tax.SalaryIncome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the tax screen (ADR-0084; §38, ARC-004, MNY-001, P-03).
 *
 * Why:  **it computes no tax.** Slabs, rebate, cess and the break-even all come from AI-TAX through
 *       the repository. The one piece of arithmetic here is whole rupees to paise, and that is the
 *       risk this class carries: a factor of a hundred lost turns an ₹18 lakh salary into ₹18,000.
 * What: holds what was typed, asks for the estimate, and clears it whenever an input changes.
 * Result: one immutable [TaxUiState] as a `StateFlow`.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 *
 * Input:  [repository] — AI-TAX with the profile clock. Output: the ViewModel.
 */
@HiltViewModel
class TaxViewModel
    @Inject
    constructor(
        private val repository: TaxRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TaxUiState())

        /** The screen's state. */
        val uiState: StateFlow<TaxUiState> = _uiState.asStateFlow()

        /**
         * Handles one event.
         * Result: the state moves. Input: [event]. Output: none.
         */
        fun onEvent(event: TaxEvent) {
            when (event) {
                is TaxEvent.FieldChanged -> onFieldChanged(event.field, event.rupees)
                TaxEvent.Estimate -> estimate()
                TaxEvent.DismissError -> _uiState.update { it.copy(errorCode = null) }
            }
        }

        /**
         * Stores the digits typed in [field] and drops any estimate, which no longer matches.
         * Result: the state moves. Input: [field]; [typed]. Output: none.
         */
        private fun onFieldChanged(
            field: TaxField,
            typed: String,
        ) {
            _uiState.update { it.copy(typed = it.typed + (field to TaxInputParser.digits(typed)), estimate = null) }
        }

        /**
         * Asks AI-TAX for both regimes, once, when there is a salary to ask about.
         * Why:    a figure typed while the answer is on its way makes that answer about other figures,
         *         so it is dropped rather than shown beside them (P-02).
         * Result: the estimate, an error code, or nothing when a figure changed. Input/Output: none.
         * Changelog: 2027-01-02 — The late answer is dropped.
         */
        private fun estimate() {
            val state = _uiState.value
            if (!state.canEstimate || state.isEstimating) return
            _uiState.update { it.copy(isEstimating = true, errorCode = null) }
            viewModelScope.launch {
                val result = repository.estimate(salaryOf(state), deductionsOf(state))
                _uiState.update {
                    when {
                        it.typed != state.typed -> it.copy(isEstimating = false)
                        result is Ok -> it.copy(estimate = result.value, isEstimating = false)
                        result is Err -> it.copy(isEstimating = false, errorCode = result.error.code)
                        else -> it
                    }
                }
            }
        }

        /** Result: the typed salary as [SalaryIncome], in paise. Input: [state]. */
        private fun salaryOf(state: TaxUiState): SalaryIncome =
            SalaryIncome(grossAnnual = paise(state, TaxField.SALARY))

        /** Result: the typed deductions, in paise; a blank field is zero. Input: [state]. */
        private fun deductionsOf(state: TaxUiState): Deductions =
            Deductions(
                section80C = paise(state, TaxField.SECTION_80C),
                section80CcdOneB = paise(state, TaxField.SECTION_80CCD_1B),
                section80D = paise(state, TaxField.SECTION_80D),
                homeLoanInterest = paise(state, TaxField.HOME_LOAN_INTEREST),
                hraExempt = paise(state, TaxField.HRA_EXEMPT),
            )

        /** Result: [field]'s typed rupees as [Money] (MNY-001). Input: [state]; [field]. */
        private fun paise(
            state: TaxUiState,
            field: TaxField,
        ): Money = TaxInputParser.rupeesToMoney(state.valueOf(field))
    }
