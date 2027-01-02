package com.aicfo.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The names of the calculators (ADR-0099).
 * Why:    `ai/skills/tool-registry.json`, `ai/knowledge/calculators-kb.json` and a tool call all carry these
 *         names as text, so a rename here must be a decision. Changelog: 2027-01-02 — Created.
 */
class CalculatorKindTest {
    @Test
    fun `the names the data files use are fixed`() {
        assertEquals(
            listOf("BOND", "DEPOSIT", "MONTHLY_INVESTMENT", "LOAN_EMI", "SAVINGS_GOAL", "INFLATION"),
            CalculatorKind.entries.map { it.name },
        )
    }
}
