package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money

/**
 * What a question said about a calculation.
 * Input:  [kind]; [amount], [rateBps], [months], [marketRateBps] — each `null` when it was not said, which
 *         is what [CalculatorOpening.assumed] counts. Output: immutable.
 * Changelog: 2027-01-02 — Created.
 */
data class CalculatorRequest(
    val kind: CalculatorKind,
    val amount: Money? = null,
    val rateBps: Int? = null,
    val months: Int? = null,
    val marketRateBps: Int? = null,
)
