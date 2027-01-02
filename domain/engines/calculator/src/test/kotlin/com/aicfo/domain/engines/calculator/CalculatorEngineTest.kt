package com.aicfo.domain.engines.calculator

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What a calculator opens on, what it refuses, and how it signs its answer (ADR-0099).
 * Changelog: 2027-01-02 — Created.
 */
class CalculatorEngineTest {
    private val engine = CalculatorEngineFactory.create()
    private val deposit = CalculatorTerms(CalculatorKind.DEPOSIT, Money(1_00_000_00L), 700, 60)

    @Test
    fun `a question with no numbers opens on the starting values and says all three are assumed`() {
        CalculatorKind.entries.forEach { kind ->
            val opening = engine.open(CalculatorRequest(kind))
            val start = CalculatorRules.BUNDLED.starts.getValue(kind)

            assertEquals(CalculatorTerms(kind, start.amount, start.rateBps, start.months), opening.terms)
            assertEquals(3, opening.assumed)
            assertTrue("$kind cannot answer its own start", engine.compute(CalculatorInput(opening.terms)) is Ok)
        }
    }

    @Test
    fun `what was said is used and only the rest is assumed`() {
        val opening = engine.open(CalculatorRequest(CalculatorKind.BOND, rateBps = 510, marketRateBps = 700))

        assertEquals(510, opening.terms.rateBps)
        assertEquals(700, opening.terms.newBondRateBps)
        assertEquals(2, opening.assumed)
        assertEquals(0, engine.open(request(Money(5_000_00L), 800, 12)).assumed)
    }

    @Test
    fun `a bond runs to its next interest payment`() {
        fun monthsFor(asked: Int) = engine.open(CalculatorRequest(CalculatorKind.BOND, months = asked)).terms.months

        assertEquals(listOf(6, 6, 12, 360), listOf(1, 6, 7, 360).map(::monthsFor))
    }

    @Test
    fun `only a bond has another bond's rate`() {
        assertNull(engine.open(CalculatorRequest(CalculatorKind.DEPOSIT, marketRateBps = 700)).terms.marketRateBps)
    }

    @Test
    fun `numbers past the limits open at the limit`() {
        val rules = CalculatorRules.BUNDLED
        val high = engine.open(request(Money(Long.MAX_VALUE), 99_999, 9_999)).terms
        val low = engine.open(request(Money(1L), 0, 0)).terms

        assertEquals(request(rules.maxAmount, rules.maxRateBps, rules.maxMonths), high.asRequest())
        assertEquals(request(rules.minAmount, 0, 1), low.asRequest())
    }

    @Test
    fun `terms outside the limits are refused by field`() {
        val rules = CalculatorRules.BUNDLED
        val bond = deposit.copy(kind = CalculatorKind.BOND)
        mapOf(
            deposit.copy(amount = Money.ZERO) to "calculator.amount",
            deposit.copy(amount = rules.maxAmount + Money(1L)) to "calculator.amount",
            deposit.copy(saved = Money(-1L)) to "calculator.saved",
            deposit.copy(saved = rules.maxAmount + Money(1L)) to "calculator.saved",
            deposit.copy(rateBps = -1) to "calculator.rate",
            deposit.copy(rateBps = rules.maxRateBps + 1) to "calculator.rate",
            bond.copy(marketRateBps = rules.maxRateBps + 1) to "calculator.marketRate",
            deposit.copy(months = 0) to "calculator.months",
            deposit.copy(months = rules.maxMonths + 1) to "calculator.months",
            bond.copy(months = 7) to "calculator.months",
        ).forEach { (terms, field) ->
            assertEquals(Err(AppError.Validation(field)), engine.compute(CalculatorInput(terms)))
        }
    }

    @Test
    fun `a loan too small to pay down is refused and not looped`() {
        val loan = CalculatorTerms(CalculatorKind.LOAN_EMI, Money(1_00L), 5_000, 360)

        assertTrue(engine.compute(CalculatorInput(loan)) is Err)
    }

    @Test
    fun `savings typed for a goal do not leak into a monthly investment`() {
        val sip = CalculatorTerms(CalculatorKind.MONTHLY_INVESTMENT, Money(5_000_00L), 1_200, 120)

        assertEquals(answer(sip).headline, answer(sip.copy(saved = Money(9_00_000_00L))).headline)
    }

    @Test
    fun `an answer names its engine, its method and when it ran`() {
        val provenance = (engine.compute(CalculatorInput(deposit, nowUtcMillis = 7L)) as Ok).value.provenance

        assertEquals("AI-CALC", provenance.engineId)
        assertEquals("1.0", provenance.engineVersion)
        assertEquals(7L, provenance.computedAtUtcMillis)
        assertEquals(listOf(RuleCitation("CALC-KB.method", "1.0")), provenance.evidence)
    }

    @Test
    fun `the year ends run to the end, part years included`() {
        assertEquals(listOf(12, 24, 30), answer(deposit.copy(months = 30)).years.map { it.months })
        assertEquals(listOf(5), answer(deposit.copy(months = 5)).years.map { it.months })
        assertEquals(listOf(12), answer(deposit.copy(months = 12)).years.map { it.months })
    }

    @Test
    fun `a slider stop and its value are each other's inverse`() {
        CalculatorSteps.RATES.forEach { assertEquals(it, CalculatorSteps.stepOfRate(CalculatorSteps.rateAt(it))) }
        CalculatorSteps.TERMS.forEach { assertEquals(it, CalculatorSteps.stepOfMonths(CalculatorSteps.monthsAt(it))) }
        assertEquals(20, CalculatorSteps.stepOfRate(510))
        assertEquals(CalculatorSteps.RATES.last, CalculatorSteps.stepOfRate(5_000))
        assertEquals(CalculatorSteps.TERMS.first, CalculatorSteps.stepOfMonths(1))
        assertEquals(CalculatorSteps.rateAt(CalculatorSteps.RATES.last), CalculatorSteps.rateAt(9_999))
    }

    private fun request(
        amount: Money,
        rateBps: Int,
        months: Int,
    ) = CalculatorRequest(CalculatorKind.DEPOSIT, amount, rateBps, months)

    private fun CalculatorTerms.asRequest() = CalculatorRequest(kind, amount, rateBps, months)

    private fun answer(terms: CalculatorTerms) = (engine.compute(CalculatorInput(terms)) as Ok).value
}
