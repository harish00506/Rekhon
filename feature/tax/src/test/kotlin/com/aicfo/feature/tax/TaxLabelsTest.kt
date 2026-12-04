package com.aicfo.feature.tax

import com.aicfo.domain.engines.tax.LimitationKind
import com.aicfo.domain.engines.tax.Regime
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Words for the engine's enums, and rates as percent (§21.6, MNY-002).
 *
 * Why:  a limitation with no sentence would be an omission nobody sees — exactly what ADR-0072 §2
 *       exists to prevent — and a rate off by a factor of a hundred would mislabel every slab.
 * What: every member of every set has its own string; basis points at the boundaries.
 * Result: each engine value reaches the screen as words, and each rate as the rate.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
class TaxLabelsTest {
    @Test
    fun `every limitation has its own sentence`() {
        val ids = LimitationKind.entries.map(TaxLabels::limitation)

        assertEquals(LimitationKind.entries.size, ids.toSet().size)
    }

    @Test
    fun `every field and regime has its own label`() {
        assertEquals(TaxField.entries.size, TaxField.entries.map(TaxLabels::field).toSet().size)
        assertEquals(Regime.entries.size, Regime.entries.map(TaxLabels::regime).toSet().size)
    }

    @Test
    fun `slab rates are written as the percent they are`() {
        assertEquals("30", TaxLabels.percentText(3_000))
        assertEquals("5", TaxLabels.percentText(500))
        assertEquals("0", TaxLabels.percentText(0))
        assertEquals("12.5", TaxLabels.percentText(1_250))
        assertEquals("0.05", TaxLabels.percentText(5))
    }
}
