package com.aicfo.domain.engines.chat

import com.aicfo.core.model.CalculatorKind

/**
 * The words that pick one calculator (the registry's `calculators`; ADR-0099).
 * Why:    "home loan for my goal" names two; the first route in the list that is named wins, so the order is
 *         part of the data. Input: [kind]; [keywords] — lower-case, matched as substrings.
 * Output: immutable. Changelog: 2027-01-02 — Created.
 */
data class CalculatorRoute(
    val kind: CalculatorKind,
    val keywords: List<String>,
) {
    companion object {
        /** The registry's list, held to it by `ChatRegistryDriftTest`. */
        val BUNDLED =
            listOf(
                CalculatorRoute(CalculatorKind.BOND, listOf("bond")),
                CalculatorRoute(CalculatorKind.LOAN_EMI, listOf("emi", "loan", "borrow")),
                CalculatorRoute(CalculatorKind.INFLATION, listOf("inflation")),
                CalculatorRoute(
                    CalculatorKind.SAVINGS_GOAL,
                    listOf(
                        "should i save",
                        "need to save",
                        "have to save",
                        "to reach",
                        "goal",
                        "target",
                    ),
                ),
                CalculatorRoute(
                    CalculatorKind.MONTHLY_INVESTMENT,
                    listOf(
                        "sip",
                        "mutual fund",
                        "if i save",
                        "recurring deposit",
                        "every month",
                        "each month",
                        "a month",
                        "per month",
                        "monthly",
                    ),
                ),
                CalculatorRoute(CalculatorKind.DEPOSIT, listOf("deposit", "fd", "if i invest", "compound")),
            )
    }
}
