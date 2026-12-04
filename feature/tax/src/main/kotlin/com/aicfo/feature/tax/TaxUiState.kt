package com.aicfo.feature.tax

import com.aicfo.domain.engines.tax.TaxEstimate

/**
 * Everything the tax screen draws (ADR-0084; §38, ARC-004, P-03).
 *
 * Why:  one immutable state and **no tax arithmetic anywhere near it**. Every figure is AI-TAX's;
 *       the only conversion is rupees as typed into the paise the engine speaks, which the ViewModel
 *       does. An estimate is cleared the moment an input changes, so the screen never shows a result
 *       next to numbers that did not produce it.
 * What: what the user typed, the estimate once asked for, and the progress and error flags.
 * Result: a screen that is a function of its state.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 *
 * Input:  [typed] — whole rupees as typed, per field, empty when blank; [estimate] — `null` until
 *         asked, and again after any edit; [isEstimating]; [errorCode] — the refused field or
 *         failure, `null` when there is none.
 * Output: an immutable value.
 */
data class TaxUiState(
    val typed: Map<TaxField, String> = emptyMap(),
    val estimate: TaxEstimate? = null,
    val isEstimating: Boolean = false,
    val errorCode: String? = null,
) {
    /** Result: what was typed in [field], or "" when nothing was. */
    fun valueOf(field: TaxField): String = typed[field].orEmpty()

    /** Whether an estimate can be asked for: a salary above zero is the one requirement. */
    val canEstimate: Boolean get() = valueOf(TaxField.SALARY).toLongOrNull()?.let { it > 0 } == true
}

/**
 * What the user can do on the tax screen.
 * Why:  a sealed interface so a new event cannot be silently ignored (ARC-004). None of these files
 *       anything or changes a payroll declaration — the screen compares, the user decides (P-07).
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
sealed interface TaxEvent {
    /** A field changed; [rupees] is the text as typed. */
    data class FieldChanged(val field: TaxField, val rupees: String) : TaxEvent

    /** Compare the two regimes. */
    data object Estimate : TaxEvent

    /** Dismiss the error banner. */
    data object DismissError : TaxEvent
}
