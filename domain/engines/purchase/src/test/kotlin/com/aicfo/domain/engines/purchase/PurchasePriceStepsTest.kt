package com.aicfo.domain.engines.purchase

import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

/** The price slider's steps (ADR-0094). Changelog: 2026-12-28 — Created. */
class PurchasePriceStepsTest {
    private val typed = Money(45_000_00L)

    @Test
    fun `the middle step is the typed price to the paisa`() {
        assertEquals(Money(12_345_67L), PurchasePriceSteps.priceAt(Money(12_345_67L), PurchasePriceSteps.TYPED))
    }

    @Test
    fun `each step is a tenth of the typed price`() {
        assertEquals(Money(36_000_00L), PurchasePriceSteps.priceAt(typed, 8))
        assertEquals(Money(90_000_00L), PurchasePriceSteps.priceAt(typed, 20))
    }

    @Test
    fun `a step off the end is held to the end, and halves round to even`() {
        assertEquals(Money(4_500_00L), PurchasePriceSteps.priceAt(typed, 0))
        assertEquals(Money(90_000_00L), PurchasePriceSteps.priceAt(typed, 99))
        assertEquals(Money(2L), PurchasePriceSteps.priceAt(Money(5L), 5))
    }
}
