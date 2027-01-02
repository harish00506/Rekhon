package com.aicfo.domain.engines.chat

import com.aicfo.core.common.Ok
import com.aicfo.core.model.CalculatorKind
import com.aicfo.domain.engines.chat.ToolCall.Companion.AMOUNT
import com.aicfo.domain.engines.chat.ToolCall.Companion.KIND
import com.aicfo.domain.engines.chat.ToolCall.Companion.MARKET_RATE_BPS
import com.aicfo.domain.engines.chat.ToolCall.Companion.MONTHS
import com.aicfo.domain.engines.chat.ToolCall.Companion.RATE_BPS
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The numbers a calculation is read from (ADR-0099, P-03).
 * Why:    a rate taken for an amount, or a year for a rate, is a wrong answer with correct arithmetic.
 * Changelog: 2027-01-02 — Created.
 */
class CalculatorQuestionTest {
    private val reader = CalculatorQuestion(CalculatorRoute.BUNDLED)

    @Test
    fun `the question that started this opens a bond at five percent and assumes nothing else`() {
        assertEquals(
            mapOf(KIND to "BOND", RATE_BPS to "500"),
            reader.arguments("if i invest in bonds what will my prices with 5% interst rate"),
        )
    }

    @Test
    fun `an amount, a rate and a time are told apart`() {
        mapOf(
            "10 lakh home loan at 8.5% for 20 years" to numbers("LOAN_EMI", "100000000", "850", "240"),
            "SIP of 5,000 at 12 percent for 10 yrs" to numbers("MONTHLY_INVESTMENT", "500000", "1200", "120"),
            "fd of Rs 50000 for 18 months at 7.25 per cent" to numbers("DEPOSIT", "5000000", "725", "18"),
            "how much should i save to reach ₹10 lakh in 1.5 years at 6%" to
                numbers("SAVINGS_GOAL", "100000000", "600", "18"),
            "what does 6% inflation do to 50k in 10 years" to numbers("INFLATION", "5000000", "600", "120"),
            "a 10-year bond of 2 lakh, interest rate of 7" to numbers("BOND", "20000000", "700", "120"),
        ).forEach { (question, expected) -> assertEquals(question, expected, reader.arguments(question)) }
    }

    @Test
    fun `a second rate is what new bonds pay`() {
        val read = reader.arguments("price of a 5% bond of 1 lakh when new bonds pay 7% for 2 years 6 months")

        assertEquals(numbers("BOND", "10000000", "500", "30") + (MARKET_RATE_BPS to "700"), read)
    }

    @Test
    fun `two rates written differently keep the order they were asked in`() {
        val read = reader.arguments("bond interest rate is 5; new bonds pay 7%")

        assertEquals(listOf("500", "700"), listOf(read[RATE_BPS], read[MARKET_RATE_BPS]))
    }

    @Test
    fun `numbers that were not given are left out`() {
        listOf("open a calculator", "fd interest on 50000", "compound interest").forEach { question ->
            val read = reader.arguments(question)
            assertEquals(question, null, read[RATE_BPS])
            assertEquals(question, null, read[MONTHS])
        }
        assertEquals("5000000", reader.arguments("fd interest on 50000")[AMOUNT])
        assertEquals(null, reader.arguments("sip at 12% for 10 years")[AMOUNT])
    }

    @Test
    fun `a goal named with a monthly amount is a goal, and a monthly amount alone is an SIP`() {
        fun kindOf(question: String) = reader.arguments(question)[KIND]

        assertEquals("SAVINGS_GOAL", kindOf("how much should i save every month for 5 lakh"))
        assertEquals("MONTHLY_INVESTMENT", kindOf("if i invest 5000 every month"))
        assertEquals("DEPOSIT", kindOf("if i invest 1 lakh at 8%"))
        assertEquals("LOAN_EMI", kindOf("monthly emi for 5 lakh"))
    }

    @Test
    fun `every calculator is reachable by its own first word`() {
        CalculatorRoute.BUNDLED.forEach { assertEquals(it.kind.name, reader.arguments(it.keywords.first())[KIND]) }
        assertEquals(CalculatorKind.entries.size, CalculatorRoute.BUNDLED.size)
    }

    @Test
    fun `the plan carries the numbers to the tool`() {
        val plan = ChatEngineFactory.create().plan(ChatRequest("EMI for 5 lakh at 9% for 3 years", 0L)) as Ok

        assertEquals(
            listOf(ToolCall(ToolName.CALCULATE, numbers("LOAN_EMI", "50000000", "900", "36"))),
            plan.value.calls,
        )
    }

    private fun numbers(
        kind: String,
        amount: String,
        rate: String,
        months: String,
    ) = mapOf(KIND to kind, AMOUNT to amount, RATE_BPS to rate, MONTHS to months)
}
