package com.aicfo.domain.engines.calculator

import com.aicfo.core.model.CalculatorKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Holds [CalculatorRules] to `ai/knowledge/calculators-kb.json` (§6, ADR-0017, ADR-0099).
 * Why:    the engine reads a copy, and a copy is safe only while something proves it still is one.
 * Changelog: 2027-01-02 — Created.
 */
class CalculatorKbDriftTest {
    private val kb: String by lazy {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "ai/knowledge/calculators-kb.json") }.first { it.isFile }.readText()
    }
    private val rules = CalculatorRules.BUNDLED

    @Test
    fun `the copy names the revision and the method it came from`() {
        assertEquals(rules.version, textIn(block("_meta"), "version"))
        assertEquals(CalculatorRules.METHOD.ruleId, textIn(block("method"), "id"))
        assertEquals(CalculatorRules.METHOD.ruleVersion, textIn(block("method"), "version"))
    }

    @Test
    fun `every number matches the file`() {
        val expected =
            mapOf(
                "method" to
                    mapOf(
                        "bond_payments_per_year" to rules.bondPaymentsPerYear.toLong(),
                        "deposit_compounds_per_year" to rules.depositCompoundsPerYear.toLong(),
                        "inflation_compounds_per_year" to rules.inflationCompoundsPerYear.toLong(),
                    ),
                "limits" to
                    mapOf(
                        "min_amount_minor" to rules.minAmount.minor,
                        "max_amount_minor" to rules.maxAmount.minor,
                        "max_rate_bps" to rules.maxRateBps.toLong(),
                        "max_months" to rules.maxMonths.toLong(),
                    ),
                "sliders" to
                    mapOf(
                        "rate_step_bps" to rules.rateStepBps.toLong(),
                        "rate_steps" to rules.rateSteps.toLong(),
                        "term_step_months" to rules.termStepMonths.toLong(),
                        "term_steps" to rules.termSteps.toLong(),
                    ),
            )
        expected.forEach { (name, numbers) -> assertEquals(name, numbers, numbersIn(block(name))) }
    }

    @Test
    fun `every kind's starting values match the file`() {
        assertEquals(CalculatorKind.entries.toSet(), rules.starts.keys)
        rules.starts.forEach { (kind, start) ->
            assertEquals(
                "$kind",
                mapOf(
                    "amount_minor" to start.amount.minor,
                    "rate_bps" to start.rateBps.toLong(),
                    "months" to start.months.toLong(),
                ),
                numbersIn(block(kind.name)),
            )
        }
    }

    /** Input: [name] — a key whose value is an object. Output: its text, nested objects cut off. */
    private fun block(name: String): String =
        kb.substringAfter("\"$name\": {", "").also { check(it.isNotEmpty()) { "no $name in the file" } }
            .substringBefore('}')

    private fun textIn(
        block: String,
        key: String,
    ): String? = Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"").find(block)?.groupValues?.get(1)

    private fun numbersIn(block: String): Map<String, Long> =
        Regex("\"(\\w+)\"\\s*:\\s*(\\d+)").findAll(block).associate { it.groupValues[1] to it.groupValues[2].toLong() }
}
