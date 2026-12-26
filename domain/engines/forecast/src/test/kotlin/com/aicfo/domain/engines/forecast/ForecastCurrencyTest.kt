package com.aicfo.domain.engines.forecast

import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

/** The rupee buffer applies to rupees only (ADR-0093). Changelog: 2026-12-26 — Created. */
class ForecastCurrencyTest {
    @Test
    fun `rupees keep the rulebook buffer and dollars have none`() {
        val rules = ForecastRules()

        assertEquals(rules, rules.forCurrency(AppCurrency.INR))
        assertEquals(rules.copy(buffer = Money.ZERO), rules.forCurrency(AppCurrency.USD))
    }
}
