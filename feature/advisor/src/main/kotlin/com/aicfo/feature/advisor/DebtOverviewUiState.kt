package com.aicfo.feature.advisor

import com.aicfo.data.repository.DebtOverview

/**
 * Everything the debt overview draws (gap report 2026-11-28 §3.1; ARC-004, P-03).
 *
 * Why:  one immutable state with **no arithmetic in it**. The totals are summed in
 *       `:data:repository` and the minimums-only plan is AI-SIM's, so the screen is a pure function
 *       of this value and nothing here can disagree with the engine.
 * What: the overview once it arrives, or the error that stopped it.
 * Result: loading, debt-free, owing, or failed — each one a distinct, testable state.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 *
 * Input:  [overview] — `null` until the first emission; [errorCode] — the failure's code, `null`
 *         when there is none.
 * Output: an immutable value.
 */
data class DebtOverviewUiState(
    val overview: DebtOverview? = null,
    val errorCode: String? = null,
) {
    /** Whether the first answer is still on its way. */
    val isLoading: Boolean get() = overview == null && errorCode == null
}
