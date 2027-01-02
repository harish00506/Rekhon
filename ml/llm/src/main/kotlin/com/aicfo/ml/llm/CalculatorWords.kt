package com.aicfo.ml.llm

import android.content.Context
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.core.model.RateFormatter
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.VerbalisationDraft

/**
 * A calculation in one sentence (ADR-0099; P-02, P-03, §21.6).
 *
 * Why:  the sentence repeats the amount, the rate and the time, so a misread question is visible, and it
 *       says so when a number was not the user's. Every number in it is a tool figure.
 * Result: one lookup per kind. Changelog: 2027-01-02 — Created.
 * Input:  [context] — for the string resources only. Output: a [CalculatorWords].
 */
internal class CalculatorWords(
    private val context: Context,
) {
    /** Input: [kind]; [draft]. Output: the sentence; the one that claims nothing when a figure is missing. */
    fun of(
        kind: CalculatorKind,
        draft: VerbalisationDraft,
    ): String {
        val figures = draft.results.flatMap { it.figures }.associateBy { it.key }
        val slots =
            listOfNotNull(
                figures["amount"]?.amount?.let { MoneyFormatter.format(it, draft.currency) },
                figures["rate"]?.number?.let(RateFormatter::percent),
                figures["years"]?.let { lasting(R.plurals.llm_calc_years, it) }
                    ?: figures["months"]?.let { lasting(R.plurals.llm_calc_months, it) },
                figures["result"]?.amount?.let { MoneyFormatter.format(it, draft.currency) },
            )
        if (slots.size < SLOTS) return context.getString(R.string.llm_nothing)

        @Suppress("SpreadOperator") // four elements; the price of getString's vararg
        val sentence = context.getString(sentenceFor(kind), *slots.toTypedArray())
        return if ("assumed" in figures) "$sentence ${context.getString(R.string.llm_calc_assumed)}" else sentence
    }

    private fun lasting(
        words: Int,
        figure: ToolFigure,
    ): String? = figure.number?.let { context.resources.getQuantityString(words, it, it) }

    private fun sentenceFor(kind: CalculatorKind): Int =
        when (kind) {
            CalculatorKind.BOND -> R.string.llm_calc_bond
            CalculatorKind.DEPOSIT -> R.string.llm_calc_deposit
            CalculatorKind.MONTHLY_INVESTMENT -> R.string.llm_calc_monthly
            CalculatorKind.LOAN_EMI -> R.string.llm_calc_loan
            CalculatorKind.SAVINGS_GOAL -> R.string.llm_calc_goal
            CalculatorKind.INFLATION -> R.string.llm_calc_inflation
        }

    private companion object {
        /** The amount, the rate, the time and the result. */
        const val SLOTS = 4
    }
}
