package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.Money

/**
 * Where one calculator's controls stand until the user moves them (`CALC-KB.start`).
 * Why:    not a forecast and not today's rate; the answer says when one of these was used (P-03).
 * Input:  [amount]; [rateBps]; [months]. Output: immutable. Changelog: 2027-01-02 — Created.
 */
data class StartingValues(
    val amount: Money,
    val rateBps: Int,
    val months: Int,
)
