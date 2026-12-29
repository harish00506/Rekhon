package com.aicfo.ml.llm

import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.VerbalisationDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What the shipped verbaliser must get right (issue 10.5; §19, P-03, P-04).
 *
 * Why:  this is the app's default model, so it is the one that actually speaks to users today. The
 *       ways it can be wrong are narrow and specific: it can state a figure no tool gave it, it can
 *       put a count where an amount belongs, or it can write around a missing figure and produce a
 *       half-answer that reads like a whole one.
 * What: every intent's sentence, the missing-figure case, the wrong-kind case, and determinism.
 * Result: words over figures, and nothing else.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
@RunWith(RobolectricTestRunner::class)
class TemplateLlmEngineTest {
    private val engine = TemplateLlmEngine(ApplicationProvider.getApplicationContext())

    @Test
    fun `it names itself, so a reply can say who wrote it`() {
        assertEquals("template", engine.id)
    }

    @Test
    fun `a spend answer needs only the total its tool returns`() {
        // ADR-0089: the sentence used to demand a count query_spend never returns, so every
        // spending question was answered "I could not find anything".
        val text =
            engine.verbalise(
                draft(ChatIntent.SPEND, ToolFigure("total", FigureKind.AMOUNT, amount = Money(61_427_00L))),
            ).expectOk()

        assertEquals("You have spent ₹61,427.00 so far this month.", text)
    }

    @Test
    fun `one item is not 1 items`() {
        // §21.6's ICU rule reaches the assistant too: a count in a sentence needs a plural.
        fun wishes(count: Int) =
            engine.verbalise(
                draft(ChatIntent.BUYLIST, ToolFigure("count", FigureKind.COUNT, number = count)),
            ).expectOk()

        assertNotEquals(wishes(2).replace("2", "1"), wishes(1))
    }

    @Test
    fun `a missing figure produces the sentence that claims nothing`() {
        // Writing around the gap would produce a half-answer that reads like a whole one.
        val text =
            engine.verbalise(draft(ChatIntent.HEALTH, ToolFigure("score", FigureKind.COUNT, number = 988)))
                .expectOk()

        assertEquals("I could not find anything to answer that with yet.", text)
    }

    @Test
    fun `an intent with no template says so rather than guessing`() {
        assertEquals(
            "I could not find anything to answer that with yet.",
            engine.verbalise(VerbalisationDraft(intent = null, results = emptyList())).expectOk(),
        )
    }

    @Test
    fun `a figure of the wrong kind is refused, not printed`() {
        // A count in an amount slot would print "₹23.00" from 23 transactions — which the guardrail
        // would block, leaving the user with silence and nobody any the wiser about why.
        val result =
            engine.verbalise(
                draft(
                    ChatIntent.SPEND,
                    ToolFigure("total", FigureKind.AMOUNT, number = 23),
                    ToolFigure("count", FigureKind.COUNT, number = 23),
                ),
            )

        assertTrue("a wrong-kind figure was printed", result is Err)
    }

    @Test
    fun `every intent the registry routes to has a sentence`() {
        // A route with no template is a question the assistant can plan and then not answer.
        ChatIntent.entries.forEach { intent ->
            val text = engine.verbalise(VerbalisationDraft(intent, emptyList())).expectOk()

            assertTrue("$intent has no sentence at all", text.isNotBlank())
        }
    }

    @Test
    fun `the emergency fund, the subscriptions and the payday have their own sentences`() {
        val fund =
            draft(
                ChatIntent.EMERGENCY_FUND,
                ToolFigure("monthlyCover", FigureKind.AMOUNT, amount = Money(41_999_00L)),
                ToolFigure("months", FigureKind.COUNT, number = 6),
                ToolFigure("target", FigureKind.AMOUNT, amount = Money(2_51_994_00L)),
                ToolFigure("ready", FigureKind.AMOUNT, amount = Money(1_00_000_00L)),
            )
        assertEquals(
            "One month of cover is ₹41,999.00. Held for 6 months that is ₹2,51,994.00, " +
                "and you have ₹1,00,000.00 ready.",
            engine.verbalise(fund).expectOk(),
        )
        val payday = draft(ChatIntent.PAYDAY, ToolFigure("payday", FigureKind.DATE, isoDate = "2026-12-31"))
        assertEquals("Your next payday is 31 Dec 2026.", engine.verbalise(payday).expectOk())
        assertEquals(
            "I do not know when your salary arrives yet. Once you choose the day, the forecast will use it.",
            engine.verbalise(draft(ChatIntent.PAYDAY)).expectOk(),
        )
    }

    @Test
    fun `bills that wait to be confirmed are named, and a confirmed total still comes first`() {
        fun waiting(count: Int) = ToolFigure("unconfirmed", FigureKind.COUNT, number = count)

        fun said(vararg figures: ToolFigure) = engine.verbalise(draft(ChatIntent.SUBSCRIPTIONS, *figures)).expectOk()

        assertEquals("I found 3 payments that look recurring. Confirm them and I can add them up.", said(waiting(3)))
        assertEquals("I found 1 payment that looks recurring. Confirm it and I can add it up.", said(waiting(1)))
        assertEquals(
            "You have 2 recurring bills, about ₹2,259.35 a month or ₹27,112.20 a year.",
            said(
                ToolFigure("count", FigureKind.COUNT, number = 2),
                ToolFigure("monthly", FigureKind.AMOUNT, amount = Money(2_259_35L)),
                ToolFigure("yearly", FigureKind.AMOUNT, amount = Money(27_112_20L)),
            ),
        )
    }

    /** Input: a payday in Hindi. Output: the stored date, because AI-GRD reads English month names only. */
    @Test
    @Config(qualifiers = "hi")
    fun `another language keeps a date the guardrail can read`() {
        val payday = draft(ChatIntent.PAYDAY, ToolFigure("payday", FigureKind.DATE, isoDate = "2026-12-31"))

        assertTrue("2026-12-31" in engine.verbalise(payday).expectOk())
    }

    @Test
    fun `the same figures produce the same words every time`() {
        // The scale is slotted in from a tool figure too, not written into the sentence: a device
        // run found the guardrail blocking "988 / 1000" because nothing had produced the 1000.
        val health =
            listOf(
                ToolFigure("score", FigureKind.COUNT, number = 988),
                ToolFigure("scoreMax", FigureKind.COUNT, number = 1_000),
            )
        val first = engine.verbalise(draft(ChatIntent.HEALTH, *health.toTypedArray()))
        val second = engine.verbalise(draft(ChatIntent.HEALTH, *health.toTypedArray()))

        assertEquals(first.expectOk(), second.expectOk())
        assertEquals("Your financial health score is 988 / 1000.", first.expectOk())
    }

    private fun draft(
        intent: ChatIntent,
        vararg figures: ToolFigure,
    ) = VerbalisationDraft(
        intent = intent,
        results = listOf(ToolResult(ToolName.QUERY_SPEND, figures.toList())),
    )

    private fun <T> com.aicfo.core.common.Result<T, com.aicfo.core.common.AppError>.expectOk(): T =
        when (this) {
            is Ok -> value
            is Err -> throw AssertionError("expected Ok, got $error")
        }
}
