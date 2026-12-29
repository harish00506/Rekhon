package com.aicfo.core.designsystem.component

import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

/** How full a progress bar is drawn (ADR-0094). Changelog: 2026-12-28 — Created. */
class ProportionOfTest {
    @Test
    fun `a part of a whole is its share, held to the bar`() {
        assertEquals(0.25f, proportionOf(Money(25L), Money(100L)), 0f)
        assertEquals(1f, proportionOf(Money(250L), Money(100L)), 0f)
        assertEquals(0f, proportionOf(Money(-10L), Money(100L)), 0f)
    }

    @Test
    fun `with nothing to compare with, anything spent fills it`() {
        assertEquals(1f, proportionOf(Money(1L), Money.ZERO), 0f)
        assertEquals(0f, proportionOf(Money.ZERO, Money.ZERO), 0f)
    }
}
