package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.Result
import com.aicfo.core.common.getOrNull
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.calculator.CalculatorAnswer
import com.aicfo.domain.engines.calculator.CalculatorEngine
import com.aicfo.domain.engines.calculator.CalculatorInput
import com.aicfo.domain.engines.calculator.CalculatorRequest
import com.aicfo.domain.engines.calculator.CalculatorTerms
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult

/**
 * Runs a chat calculation for the sentence and for the card under it (ADR-0099; P-03).
 *
 * Why:  both must come from one reading of the question, or the words and the card could disagree.
 * Result: a [ToolResult] or a [ChatCard.Calculator]. It reads nothing the user has recorded.
 * Input:  [engine] — AI-CALC; [clock] — for the provenance stamp (TIM-001). Output: the class.
 * Changelog: 2027-01-02 — Created.
 */
internal class ChatCalculator(
    private val engine: CalculatorEngine,
    private val clock: Clock,
) {
    /** Input: [call] — of `calculate`. Output: the figures the sentence may use; failed when none fit. */
    fun result(call: ToolCall): ToolResult {
        val opening = requestIn(call)?.let(engine::open)
        val answer = opening?.let { answer(it.terms).getOrNull() }
        return if (answer == null) {
            ToolResult(ToolName.CALCULATE, failed = true)
        } else {
            ToolResult(
                tool = ToolName.CALCULATE,
                figures = figuresOf(answer) + assumed(opening.assumed),
                citations = answer.provenance.evidence.map { it.ruleId },
                calculator = answer.terms.kind,
            )
        }
    }

    /** Input: [call]. Output: the card on the same numbers, or `null`. */
    fun card(call: ToolCall): ChatCard? {
        val terms = requestIn(call)?.let(engine::open)?.terms ?: return null
        return answer(terms).getOrNull()?.let { ChatCard.Calculator.opening(terms, it) }
    }

    /** Input: [terms]. Output: AI-CALC's answer, or its refusal. */
    fun answer(terms: CalculatorTerms): Result<CalculatorAnswer, AppError> =
        engine.compute(CalculatorInput(terms, clock.nowUtcMillis()))

    private fun figuresOf(answer: CalculatorAnswer): List<ToolFigure> =
        listOf(
            ToolFigure("amount", FigureKind.AMOUNT, amount = answer.terms.amount),
            ToolFigure("rate", FigureKind.RATE, number = answer.terms.rateBps),
            timeOf(answer.terms.months),
            ToolFigure("result", FigureKind.AMOUNT, amount = answer.headline.amount),
        )

    /** Result: whole years as years, because nobody says "60 months". Input: [months]. Output: the figure. */
    private fun timeOf(months: Int): ToolFigure =
        if (months % MONTHS_PER_YEAR == 0) {
            ToolFigure("years", FigureKind.COUNT, number = months / MONTHS_PER_YEAR)
        } else {
            ToolFigure("months", FigureKind.COUNT, number = months)
        }

    private fun assumed(count: Int): List<ToolFigure> =
        if (count == 0) emptyList() else listOf(ToolFigure("assumed", FigureKind.COUNT, number = count))

    /** Input: [call]. Output: what the question gave, or `null` when it names no calculator. */
    private fun requestIn(call: ToolCall): CalculatorRequest? {
        val kind = CalculatorKind.entries.firstOrNull { it.name == call.arguments[ToolCall.KIND] } ?: return null
        return CalculatorRequest(
            kind = kind,
            amount = call.arguments[ToolCall.AMOUNT]?.toLongOrNull()?.let(::Money),
            rateBps = call.arguments[ToolCall.RATE_BPS]?.toIntOrNull(),
            months = call.arguments[ToolCall.MONTHS]?.toIntOrNull(),
            marketRateBps = call.arguments[ToolCall.MARKET_RATE_BPS]?.toIntOrNull(),
        )
    }

    private companion object {
        const val MONTHS_PER_YEAR = 12
    }
}
