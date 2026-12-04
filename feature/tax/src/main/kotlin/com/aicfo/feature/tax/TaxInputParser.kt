package com.aicfo.feature.tax

import com.aicfo.core.model.Money

/**
 * Turns what a person typed into what AI-TAX reads (MNY-001).
 *
 * Why:  the screen takes whole rupees, the engine takes paise. Keeping the conversion in one small
 *       object with its own tests means the factor of a hundred has exactly one definition, and an
 *       absurdly long number cannot overflow a `Long` on its way to the engine.
 * What: keep the digits, cap their length, and convert to paise.
 * Result: a blank or junk field is ₹0; anything else is exact.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
internal object TaxInputParser {
    /** 11 digits is ₹99,999 crore — far above any salary, far below `Long` overflow in paise. */
    const val MAX_DIGITS: Int = 11

    private const val PAISE_PER_RUPEE = 100L

    /**
     * Result: only the digits of [typed], at most [MAX_DIGITS] of them.
     * Input:  [typed] — raw text, which may hold commas, spaces or a ₹ sign. Output: a digit string.
     */
    fun digits(typed: String): String = typed.filter(Char::isDigit).take(MAX_DIGITS)

    /**
     * Result: whole rupees as [Money] in paise; blank or non-numeric text is [Money.ZERO].
     * Input:  [rupees] — a digit string as [digits] produced. Output: [Money].
     */
    fun rupeesToMoney(rupees: String): Money = Money((rupees.toLongOrNull() ?: 0L) * PAISE_PER_RUPEE)
}
