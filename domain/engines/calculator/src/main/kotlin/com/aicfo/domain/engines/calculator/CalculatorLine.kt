package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.Money

/** One figure and what it is. Input: [part]; [amount]. Output: immutable. Changelog: 2027-01-02 — Created. */
data class CalculatorLine(
    val part: CalculatorPart,
    val amount: Money,
)
