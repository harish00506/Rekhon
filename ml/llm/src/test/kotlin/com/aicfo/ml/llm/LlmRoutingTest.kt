package com.aicfo.ml.llm

import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.VerbalisationDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RULE-CHT-ROUTE: which turns are simple and which are complex (ADR-0088).
 *
 * Why:  the routing rule is the user's request in code — simple to the template, complex to a
 *       model — so its boundary is pinned: below, at and above the figure threshold, and each
 *       language case.
 * Result: a change to the threshold or the language list fails here first.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
class LlmRoutingTest {
    private val routing = LlmRouting.BUNDLED

    @Test
    fun `an English answer with one figure is simple, so the template words it`() {
        assertEquals(LlmRoute.TEMPLATE, routing.route(draftWith(1), "en"))
    }

    @Test
    fun `an answer with no figures is simple`() {
        assertEquals(LlmRoute.TEMPLATE, routing.route(draftWith(0), "en"))
    }

    @Test
    fun `two figures is the threshold, so it goes to a model`() {
        assertEquals(LlmRoute.MODEL, routing.route(draftWith(2), "en"))
    }

    @Test
    fun `figures are counted across every tool result`() {
        val split = VerbalisationDraft(ChatIntent.FORECAST, listOf(resultWith(1), resultWith(1)))

        assertEquals(LlmRoute.MODEL, routing.route(split, "en"))
    }

    @Test
    fun `Hindi, Kannada and Tamil always go to a model, even with one figure`() {
        listOf("hi", "kn", "ta").forEach { language ->
            assertEquals(language, LlmRoute.MODEL, routing.route(draftWith(1), language))
        }
    }

    @Test
    fun `a region suffix does not hide the language`() {
        assertEquals(LlmRoute.MODEL, routing.route(draftWith(1), "hi-IN"))
        assertEquals(LlmRoute.TEMPLATE, routing.route(draftWith(1), "en-IN"))
    }

    @Test
    fun `an unknown language with one figure stays on the template`() {
        assertEquals(LlmRoute.TEMPLATE, routing.route(draftWith(1), "fr"))
    }

    @Test
    fun `the language line names the language in English`() {
        val line = routing.languageLine("hi")

        assertTrue(line, line.startsWith("Write the sentence in Hindi."))
        assertTrue(line, "exactly as it is written" in line)
    }

    @Test
    fun `a blank language falls back to English rather than an empty name`() {
        assertTrue(routing.languageLine("").startsWith("Write the sentence in English."))
    }

    private fun draftWith(figures: Int) = VerbalisationDraft(ChatIntent.SPEND, listOf(resultWith(figures)))

    private fun resultWith(figures: Int) =
        ToolResult(
            tool = ToolName.QUERY_SPEND,
            figures = List(figures) { index -> ToolFigure("f$index", FigureKind.AMOUNT, amount = Money(index * 100L)) },
        )
}
