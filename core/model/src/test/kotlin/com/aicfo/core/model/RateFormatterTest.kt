package com.aicfo.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** [RateFormatter]: no empty decimals, and none lost. Changelog: 2027-01-02 — Created. */
class RateFormatterTest {
    @Test
    fun `a rate keeps its decimals and drops empty ones`() {
        mapOf(0 to "0%", 5 to "0.05%", 500 to "5%", 525 to "5.25%", 750 to "7.5%", 1_000 to "10%", 5_000 to "50%")
            .forEach { (bps, text) -> assertEquals(text, RateFormatter.percent(bps)) }
    }
}
