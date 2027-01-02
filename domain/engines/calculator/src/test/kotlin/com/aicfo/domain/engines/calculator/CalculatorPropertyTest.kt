package com.aicfo.domain.engines.calculator

import com.aicfo.core.common.Ok
import com.aicfo.core.common.getOrNull
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * What must hold for every calculation, whatever the numbers (ADR-0099; §21.5, P-08).
 * Changelog: 2027-01-02 — Created.
 */
class CalculatorPropertyTest {
    private val engine = CalculatorEngineFactory.create()
    private val rules = CalculatorRules.BUNDLED

    @Test
    fun `the parts always make the whole`() {
        everyAnswer { answer ->
            val whole = answer.putIn.amount + answer.gained.amount
            when (answer.terms.kind) {
                CalculatorKind.LOAN_EMI ->
                    assertEquals(whole, answer.extras.single { it.part == CalculatorPart.TOTAL_PAID }.amount)
                CalculatorKind.SAVINGS_GOAL -> assertTrue("${answer.terms} falls short", whole >= answer.terms.amount)
                else -> assertEquals("${answer.terms}", whole, answer.headline.amount)
            }
        }
    }

    @Test
    fun `the last year end is the answer, and nothing shrinks on the way`() {
        everyAnswer { answer ->
            val last = answer.years.last()
            assertEquals(answer.terms.months, last.months)
            assertEquals(answer.putIn.amount, last.putIn)
            assertEquals(answer.gained.amount, last.gained)
            answer.years.zipWithNext { earlier, later ->
                assertTrue("${answer.terms}", later.putIn >= earlier.putIn && later.gained >= earlier.gained)
            }
        }
    }

    @Test
    fun `the same terms always give the same answer`() {
        everyAnswer { assertEquals(it, engine.compute(CalculatorInput(it.terms)).getOrNull()) }
    }

    @Test
    fun `a bond sells at its face value when new bonds pay the same, and for less when they pay more`() {
        everyAnswer(CalculatorKind.BOND) { answer ->
            val price = answer.extras.single { it.part == CalculatorPart.PRICE_TODAY }.amount
            val terms = answer.terms
            when {
                terms.newBondRateBps == terms.rateBps -> assertEquals(terms.amount, price)
                terms.newBondRateBps > terms.rateBps -> assertTrue(price <= terms.amount)
                else -> assertTrue(price >= terms.amount)
            }
        }
    }

    @Test
    fun `the largest inputs allowed never overflow`() {
        CalculatorKind.entries.forEach { kind ->
            listOf(Money.ZERO, rules.maxAmount).forEach { saved ->
                val terms = CalculatorTerms(kind, rules.maxAmount, rules.maxRateBps, rules.maxMonths, 0, saved)
                assertTrue("$kind", engine.compute(CalculatorInput(terms)) is Ok)
            }
        }
    }

    /** Runs [check] on seeded answers of one [kind], or of all. Output: none. */
    private fun everyAnswer(
        kind: CalculatorKind? = null,
        check: (CalculatorAnswer) -> Unit,
    ) {
        val random = Random(SEED)
        repeat(CASES) {
            val terms =
                CalculatorTerms(
                    kind = kind ?: CalculatorKind.entries.random(random),
                    amount = Money(random.nextLong(SMALLEST, rules.maxAmount.minor)),
                    rateBps = random.nextInt(0, 2_001),
                    months = random.nextInt(1, 61) * 6,
                    marketRateBps = random.nextInt(0, 2_001).takeIf { it % 3 != 0 },
                    saved = Money(random.nextLong(0, rules.maxAmount.minor)),
                )
            check((engine.compute(CalculatorInput(terms)) as Ok).value)
        }
    }

    private companion object {
        const val SEED = 20_270_102
        const val CASES = 300
        const val SMALLEST = 1_000_00L
    }
}
