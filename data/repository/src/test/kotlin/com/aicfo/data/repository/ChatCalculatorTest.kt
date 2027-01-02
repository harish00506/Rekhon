package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.getOrNull
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import com.aicfo.data.repository.ChatCardChange.Calculation
import com.aicfo.domain.engines.calculator.CalculatorEngineFactory
import com.aicfo.domain.engines.calculator.CalculatorPart
import com.aicfo.domain.engines.calculator.CalculatorSteps
import com.aicfo.domain.engines.calculator.CalculatorTerms
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The calculators behind a chat answer, on the real engine (ADR-0099; P-03, P-04).
 * Why:    the sentence and the card must agree, and no calculation may need the user's records: every
 *         repository here throws when it is read. Changelog: 2027-01-02 — Created.
 */
class ChatCalculatorTest {
    private val clock =
        object : Clock {
            override fun nowUtcMillis() = 42L

            override fun zone(): ZoneId = ZoneOffset.UTC
        }
    private val engine = CalculatorEngineFactory.create()
    private val cards =
        ChatCardFactory.create(unread(), unread(), unread(), unread(), unread(), unread(), engine, clock)

    @Test
    fun `the sentence and the card answer with the same figures`() =
        runTest {
            val call = bond(ToolCall.AMOUNT to "20000000", ToolCall.MARKET_RATE_BPS to "700")
            val result = ChatCalculator(engine, clock).result(call)
            val card = card(call)

            assertEquals(card.current?.headline?.amount, result.figures.single { it.key == "result" }.amount)
            assertEquals(Money(2_00_000_00L), card.terms.amount)
            assertEquals(700, card.terms.newBondRateBps)
            assertEquals("200000", card.amountText)
            assertEquals(42L, card.answer?.provenance?.computedAtUtcMillis)
            assertEquals(CalculatorKind.BOND, result.calculator)
            assertEquals(listOf("CALC-KB.method"), result.citations)
            assertEquals(5, result.figures.single { it.key == "years" }.number)
            assertEquals("the time was not given", 1, result.figures.single { it.key == "assumed" }.number)
        }

    @Test
    fun `a full question assumes nothing, and a part of a year is said in months`() {
        val figures =
            ChatCalculator(engine, clock)
                .result(bond(ToolCall.AMOUNT to "100000", ToolCall.MONTHS to "18")).figures

        assertEquals(listOf("amount", "rate", "months", "result"), figures.map { it.key })
    }

    @Test
    fun `a call that names no calculator, or one that cannot be answered, fails honestly`() =
        runTest {
            val unpayable =
                ToolCall(
                    ToolName.CALCULATE,
                    mapOf(
                        ToolCall.KIND to "LOAN_EMI",
                        ToolCall.AMOUNT to "100",
                        ToolCall.RATE_BPS to "5000",
                        ToolCall.MONTHS to "360",
                    ),
                )
            listOf(ToolCall(ToolName.CALCULATE), unpayable).forEach { call ->
                assertTrue(ChatCalculator(engine, clock).result(call).failed)
                assertTrue(cards.cardsFor(listOf(call)).isEmpty())
            }
        }

    @Test
    fun `a moved control hides the old answer until the engine gives the new one`() =
        runTest {
            val moved = card(bond()).moved(Calculation.Rate(28)) as ChatCard.Calculator
            assertNull(moved.current)

            val answered = cards.answered(moved).getOrNull() as ChatCard.Calculator
            assertEquals(700, answered.terms.rateBps)
            assertEquals(Money(1_35_000_00L), answered.current?.headline?.amount)
        }

    @Test
    fun `each control changes its own number`() =
        runTest {
            val card = card(bond())
            val terms = card.terms

            mapOf(
                Calculation.Amount("250000") to terms.copy(amount = Money(2_50_000_00L)),
                Calculation.Saved("5000") to terms.copy(saved = Money(5_000_00L)),
                Calculation.MarketRate(40) to terms.copy(marketRateBps = CalculatorSteps.rateAt(40)),
                Calculation.Time(3) to terms.copy(months = 18),
            ).forEach { (change, expected) ->
                assertEquals(expected, (card.moved(change) as ChatCard.Calculator).terms)
            }
            assertEquals(card, card.moved(ChatCardChange.CoverMonths(4)))
        }

    @Test
    fun `an amount that cannot be used is kept as typed and not sent to the engine`() =
        runTest {
            listOf("", "abc", "0", "99999999999999999999").forEach { typed ->
                val card = card(bond()).moved(Calculation.Amount(typed)) as ChatCard.Calculator

                assertEquals(typed, card.amountText)
                assertFalse(card.isAmountUsable)
                assertEquals(Ok(card), cards.answered(card))
                assertNull(card.current)
            }
            val saved = card(bond()).moved(Calculation.Saved("99999999999")) as ChatCard.Calculator
            assertFalse(saved.isSavedUsable)
        }

    @Test
    fun `another calculator opens on its own starting values`() =
        runTest {
            val moved = card(bond()).moved(Calculation.Kind(CalculatorKind.SAVINGS_GOAL))
            val goal = cards.answered(moved).getOrNull() as ChatCard.Calculator

            assertEquals(CalculatorTerms.startOf(CalculatorKind.SAVINGS_GOAL), goal.terms)
            assertEquals(CalculatorPart.MONTHLY_SAVING, goal.current?.headline?.part)
        }

    @Test
    fun `there is nothing to save`() = runTest { assertNull(cards.save(card(bond())).getOrNull()) }

    private suspend fun card(call: ToolCall) = cards.cardsFor(listOf(call)).single() as ChatCard.Calculator

    private fun bond(vararg numbers: Pair<String, String>) =
        ToolCall(ToolName.CALCULATE, mapOf(ToolCall.KIND to "BOND", ToolCall.RATE_BPS to "500") + numbers)

    /** Result: a repository that fails the test when anything reads it. */
    private inline fun <reified T> unread(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            throw AssertionError("a calculator read ${method.name}")
        } as T
}
