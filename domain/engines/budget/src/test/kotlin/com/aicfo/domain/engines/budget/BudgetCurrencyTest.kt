package com.aicfo.domain.engines.budget

import com.aicfo.core.model.AppCurrency
import org.junit.Assert.assertEquals
import org.junit.Test

/** Suggestions round to ₹100, or to $1 (ADR-0093). Changelog: 2026-12-26 — Created. */
class BudgetCurrencyTest {
    @Test
    fun `rupees keep the rulebook rounding and dollars round to one`() {
        val rules = BudgetRules()

        assertEquals(rules, rules.forCurrency(AppCurrency.INR))
        assertEquals(rules.copy(roundToMinor = 100L), rules.forCurrency(AppCurrency.USD))
    }
}
