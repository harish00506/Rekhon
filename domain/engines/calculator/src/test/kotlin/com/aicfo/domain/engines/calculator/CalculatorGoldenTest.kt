package com.aicfo.domain.engines.calculator

import com.aicfo.core.common.Ok
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The golden-file gate for AI-CALC (ADR-0099; §21.5, MNY-001).
 * Why:    every case was worked out period by period in `golden/calculator_oracle.py`, which shares no
 *         formula with the engine. Regenerate it only after deciding the oracle is right.
 * Result: a changed formula or rounding names the case it changed. Changelog: 2027-01-02 — Created.
 */
class CalculatorGoldenTest {
    private val engine = CalculatorEngineFactory.create()
    private val golden: List<String> by lazy {
        checkNotNull(javaClass.classLoader.getResource("golden/calculator.txt")) { "golden file missing" }
            .readText().lines().filter { it.isNotBlank() && !it.startsWith("#") }
    }

    @Test
    fun `every kind is in the file`() {
        assertEquals(
            CalculatorKind.entries.map { it.name }.toSet(),
            golden.map { it.substringBefore(' ') }.toSet(),
        )
    }

    @Test
    fun `every case matches the oracle to the paisa`() {
        assertEquals(golden, golden.map { line(it.substringBefore(" -> ")) })
    }

    /** Input: a case's left side. Output: the whole line, from the engine. */
    private fun line(case: String): String {
        val fields = case.split(' ')
        val numbers = fields.drop(1).map { it.toLong() }
        val terms =
            CalculatorTerms(
                kind = CalculatorKind.valueOf(fields.first()),
                amount = Money(numbers[0]),
                rateBps = numbers[1].toInt(),
                months = numbers[2].toInt(),
                marketRateBps = numbers[3].toInt(),
                saved = Money(numbers[4]),
            )
        val answer = (engine.compute(CalculatorInput(terms)) as Ok).value
        val figures = listOf(answer.headline, answer.putIn, answer.gained) + answer.extras
        return "$case -> ${figures.joinToString(" ") { it.amount.minor.toString() }}"
    }
}
