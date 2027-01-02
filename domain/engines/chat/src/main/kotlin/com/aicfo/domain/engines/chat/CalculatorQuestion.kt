package com.aicfo.domain.engines.chat

import com.aicfo.core.model.CalculatorKind

/**
 * Reads a calculation out of "10 lakh home loan at 8.5% for 20 years" (ADR-0099, P-03).
 *
 * Why:  the numbers come from the user's own words, and a model must not be the one to read them. What was
 *       not said stays unsaid, so the engine can tell the user which numbers it filled in.
 * Result: the arguments of a `calculate` call. Input: [routes] — which words pick which calculator.
 * Output: the reader. Changelog: 2027-01-02 — Created.
 */
internal class CalculatorQuestion(
    private val routes: List<CalculatorRoute>,
) {
    /**
     * Result: the calculator, and each number that was given. Input: [question] — as typed.
     * Output: registry parameter names to values.
     */
    fun arguments(question: String): Map<String, String> {
        val rates = rates(question)
        // A rate and a time are numbers too, and neither may be read as the amount.
        val rest = listOf(PERCENT, NAMED_RATE, TERM).fold(question) { left, number -> left.replace(number, " ") }
        return buildMap {
            put(ToolCall.KIND, kind(question).name)
            PurchaseQuestion.price(rest)?.let { put(ToolCall.AMOUNT, it.minor.toString()) }
            rates.firstOrNull()?.let { put(ToolCall.RATE_BPS, it.toString()) }
            months(question)?.let { put(ToolCall.MONTHS, it.toString()) }
            rates.getOrNull(1)?.let { put(ToolCall.MARKET_RATE_BPS, it.toString()) }
        }
    }

    /** Input: [question]. Output: the first calculator it names; the last in the list when it names none. */
    private fun kind(question: String): CalculatorKind {
        val asked = question.lowercase()
        return (routes.firstOrNull { route -> route.keywords.any { it in asked } } ?: routes.last()).kind
    }

    /** Input: [question]. Output: its rates in the order written, in basis points; a third decimal is dropped. */
    private fun rates(question: String): List<Int> =
        listOf(PERCENT, NAMED_RATE)
            .flatMap { it.findAll(question) }
            .sortedBy { it.range.first }
            .map { hundredths(it.groupValues[1]) }

    /** Input: [number] — up to three digits, maybe with decimals. Output: a hundred of it, in whole numbers. */
    private fun hundredths(number: String): Int =
        (number.substringBefore('.') + number.substringAfter('.', "").take(2).padEnd(2, '0')).toInt()

    /** Input: [question]. Output: every length of time in it added up, in months; `null` when there is none. */
    private fun months(question: String): Int? =
        TERM.findAll(question)
            .map { match ->
                val (number, unit) = match.destructured
                val perUnit = if (unit.startsWith("y", ignoreCase = true)) MONTHS_PER_YEAR else 1
                hundredths(number) * perUnit / HUNDRED
            }.toList().takeIf { it.isNotEmpty() }?.sum()

    private companion object {
        const val MONTHS_PER_YEAR = 12
        const val HUNDRED = 100

        /** "5%", "5.25 percent". */
        val PERCENT =
            Regex("(?<![\\d.,])(\\d{1,3}(?:\\.\\d+)?)\\s*(?:%|percent|per cent|pct)", RegexOption.IGNORE_CASE)

        /** "interest rate of 7", when nothing after the number says it counts something else. */
        val NAMED_RATE =
            Regex(
                "(?:rate|interest)\\s+(?:of|at|is)?\\s*(\\d{1,2}(?:\\.\\d+)?)(?!\\s*[\\d,.a-z%])",
                RegexOption.IGNORE_CASE,
            )

        /** "5 years", "10-year", "1.5 yrs", "18 months". */
        val TERM =
            Regex(
                "(?<![\\d.,])(\\d{1,3}(?:\\.\\d+)?)[\\s-]*(years?|yrs?|months?|mths?)\\b",
                RegexOption.IGNORE_CASE,
            )
    }
}
