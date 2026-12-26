package com.aicfo.domain.engines.chat

import com.aicfo.core.model.Money

/**
 * Reads the price and the item out of "can I afford a phone for 45000?" (§13, §19.2; ADR-0089).
 *
 * Why:  AI-PA cannot judge a purchase without a price, and the only place a chat price exists is the
 *       user's own words. The model must not be the one to read it: a misread price would become a
 *       wrong verdict with correct arithmetic (P-03). No library parses "₹1.5 lakh" to paise, so
 *       these few rules are written here, in integer arithmetic only (MNY-001).
 * What: [price] understands ₹/Rs, Indian commas, decimals, and k / lakh / crore; [item] takes the
 *       words after "afford" or "buy".
 * Result: the arguments of a `purchase_check` call, or no price, which the engine turns into a
 *         request for one. Changelog: 2026-12-22 — Created for ADR-0089.
 */
internal object PurchaseQuestion {
    /**
     * Finds the price.
     * Why:    "an iPhone 15 for ₹80,000" holds two numbers. One written as money (a rupee sign or a
     *         unit) beats a bare one, then the largest wins, because judging too high a price is
     *         the safer error. A bare number under [MIN_BARE_RUPEES] is a model number or a
     *         quantity, never a price; the answer repeats the price, so a misreading is visible.
     * Result: the price, or `null` when the question names none.
     * Changelog: 2026-12-22 — Created. Input: [question] — as typed. Output: [Money]?
     */
    fun price(question: String): Money? = chosen(question)?.price

    /**
     * Finds what is being bought, for the advisor's own history on the phone.
     * Result: e.g. "phone"; the whole question when nothing is named. Never sent to a model.
     * Changelog: 2026-12-22 — Created. Input: [question] — as typed. Output: a non-blank [String]
     *         for a non-blank question.
     */
    fun item(question: String): String {
        val wanted = WANTED.find(question)?.groupValues?.get(1).orEmpty()
        val beforePrice = wanted.take(chosen(wanted)?.startsAt ?: wanted.length)
        val named = beforePrice.replace(LINK_WORD, "").replace(ARTICLE, "").trim(' ', '?', '.', ',', '!')
        return named.ifEmpty { question.trim() }
    }

    /** Result: the number in [text] that is the price, by [price]'s rule. Output: [Candidate]?. */
    private fun chosen(text: String): Candidate? {
        val found = AMOUNT.findAll(text).mapNotNull { candidate(text, it) }.filter { it.price > Money.ZERO }.toList()
        val usable = found.filter { it.marked }.ifEmpty { found.filter { it.price >= MIN_BARE_RUPEES } }
        return usable.maxByOrNull { it.price }
    }

    /**
     * Result: one number as a possible price; `null` when it is part of a word ("s24", "256gb") or
     *         absurdly long. Input: [text]; [match] — of [AMOUNT] in it. Output: [Candidate]?.
     */
    private fun candidate(
        text: String,
        match: MatchResult,
    ): Candidate? {
        val number = match.groups[NUMBER] ?: return null
        val signed = match.groupValues[SIGN].isNotEmpty()
        val unitZeros = UNIT_ZEROS[match.groupValues[NEXT_WORD].lowercase()]
        val joinedBefore = !signed && text.getOrNull(number.range.first - 1).let { it != null && isJoined(it) }
        val joinedAfter = unitZeros == null && text.getOrNull(number.range.last + 1)?.isLetter() == true
        val price = paise(number.value, unitZeros ?: RUPEE_ZEROS).takeUnless { joinedBefore || joinedAfter }
        return price?.let { Candidate(it, marked = signed || unitZeros != null, startsAt = match.range.first) }
    }

    /** Result: whether a number straight after [before] is part of something longer. Output: [Boolean]. */
    private fun isJoined(before: Char): Boolean = before.isLetterOrDigit() || before == '.' || before == ','

    /**
     * Result: "1,23,456.78" as paise, or `null` when it is too long to be a price.
     * Input:  [number] — digits, commas and dots; [zeros] — digits between its unit and paise.
     * Output: [Money]?.
     */
    private fun paise(
        number: String,
        zeros: Int,
    ): Money? {
        val parts = number.split('.')
        val digits = parts.first().filter(Char::isDigit) + parts.getOrElse(1) { "" }.take(zeros).padEnd(zeros, '0')
        return digits.takeIf { it.length <= MAX_PAISE_DIGITS }?.let { Money(it.toLong()) }
    }

    /**
     * Input:  [price]; [marked] — written as money rather than as a bare number; [startsAt] — where
     *         it, or its rupee sign, begins. Output: a value.
     */
    private data class Candidate(val price: Money, val marked: Boolean, val startsAt: Int)

    private const val RUPEE_ZEROS = 2
    private const val THOUSAND_ZEROS = 5
    private const val LAKH_ZEROS = 7
    private const val CRORE_ZEROS = 9

    /** The words that may follow a price, and how many digits separate each from paise. */
    private val UNIT_ZEROS =
        listOf("rs", "inr", "rupee", "rupees", "usd", "dollar", "dollars").associateWith { RUPEE_ZEROS } +
            listOf("k", "thousand").associateWith { THOUSAND_ZEROS } +
            listOf("lakh", "lakhs", "lac", "lacs").associateWith { LAKH_ZEROS } +
            listOf("cr", "crore", "crores").associateWith { CRORE_ZEROS }

    /** The groups of [AMOUNT], in order. */
    private const val SIGN = 1
    private const val NUMBER = 2
    private const val NEXT_WORD = 3

    private const val MIN_BARE_PAISE = 100_00L
    private val MIN_BARE_RUPEES = Money(MIN_BARE_PAISE)
    private const val MAX_PAISE_DIGITS = 15

    /** A number, any currency sign before it, and the word after it (looked at, not consumed). */
    private val AMOUNT =
        Regex("([₹$]|\\brs\\.?|\\binr|\\busd)?\\s*(\\d[\\d,.]*)(?=\\s*([a-z]*))", RegexOption.IGNORE_CASE)

    /** Everything after "afford", "afford to buy" or "buy". */
    private val WANTED = Regex("\\b(?:afford(?:\\s+to\\s+buy)?|buy)\\s+(.*)", RegexOption.IGNORE_CASE)

    /** The word that joins the item to its price. */
    private val LINK_WORD = Regex("\\b(?:for|at|worth|costing|of)\\s*$", RegexOption.IGNORE_CASE)

    private val ARTICLE = Regex("^\\s*(?:a|an|the|this|that|it)\\b", RegexOption.IGNORE_CASE)
}
