package com.aicfo.ml.llm

import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.Ok
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ChatEvidence
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.VerbalisationDraft
import com.aicfo.domain.engines.guardrail.GuardrailEngineFactory
import com.aicfo.domain.engines.guardrail.GuardrailInput
import com.aicfo.domain.engines.guardrail.GuardrailVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A calculation in words (ADR-0099; AI-ARC-004).
 * Why:    a sentence the guardrail blocks leaves the user with nothing, so every kind is checked against the
 *         real one, in every language the app ships. Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class CalculatorWordsTest {
    private val engine = TemplateLlmEngine(ApplicationProvider.getApplicationContext())
    private val figures =
        listOf(
            ToolFigure("amount", FigureKind.AMOUNT, amount = Money(1_00_000_00L)),
            ToolFigure("rate", FigureKind.RATE, number = 525),
            ToolFigure("years", FigureKind.COUNT, number = 5),
            ToolFigure("result", FigureKind.AMOUNT, amount = Money(1_26_250_00L)),
        )
    private val assumed = ToolFigure("assumed", FigureKind.COUNT, number = 2)

    @Test
    fun `a bond says what it pays back`() {
        assertEquals(
            "A bond of ₹1,00,000.00 that pays 5.25% a year for 5 years gives you back ₹1,26,250.00 in all.",
            said(CalculatorKind.BOND, figures),
        )
    }

    @Test
    fun `numbers the user did not give are admitted`() {
        assertTrue(said(CalculatorKind.BOND, figures + assumed).endsWith("You can change them below."))
    }

    @Test
    fun `months are said as months`() {
        val months = figures.filterNot { it.key == "years" } + ToolFigure("months", FigureKind.COUNT, number = 18)

        assertTrue("for 18 months" in said(CalculatorKind.LOAN_EMI, months))
    }

    @Test
    fun `a missing figure claims nothing`() {
        listOf("amount", "rate", "years", "result").forEach { missing ->
            assertEquals(
                "I could not find anything to answer that with yet.",
                said(CalculatorKind.DEPOSIT, figures.filterNot { it.key == missing }),
            )
        }
    }

    @Test
    fun `every sentence passes the guardrail`() = passesForEveryKind()

    @Test
    @Config(qualifiers = "hi")
    fun `every Hindi sentence passes the guardrail`() = passesForEveryKind()

    @Test
    @Config(qualifiers = "kn")
    fun `every Kannada sentence passes the guardrail`() = passesForEveryKind()

    @Test
    @Config(qualifiers = "ta")
    fun `every Tamil sentence passes the guardrail`() = passesForEveryKind()

    private fun passesForEveryKind() {
        val guardrail = GuardrailEngineFactory.create()
        val sentences = CalculatorKind.entries.map { said(it, figures + assumed) }
        assertEquals("two kinds share a sentence", sentences.size, sentences.toSet().size)
        sentences.forEach { text ->
            val verdict = guardrail.verify(GuardrailInput(text, ChatEvidence.of(figures), 0, 0L)) as Ok
            assertTrue("$text was blocked: ${verdict.value}", verdict.value is GuardrailVerdict.Pass)
            listOf("₹1,00,000.00", "5.25%", "₹1,26,250.00").forEach { assertTrue("$text lacks $it", it in text) }
        }
    }

    private fun said(
        kind: CalculatorKind,
        figures: List<ToolFigure>,
    ): String {
        val result = ToolResult(ToolName.CALCULATE, figures, calculator = kind)
        return (engine.verbalise(VerbalisationDraft(ChatIntent.CALCULATE, listOf(result))) as Ok).value
    }
}
