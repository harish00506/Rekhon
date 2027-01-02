package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.Money

/**
 * Where a calculation stands at one point on the way.
 * Input:  [months] — since the start; [putIn] and [gained] — as in [CalculatorAnswer], so far.
 * Output: immutable. Changelog: 2027-01-02 — Created.
 */
data class CalculatorYear(
    val months: Int,
    val putIn: Money,
    val gained: Money,
)
