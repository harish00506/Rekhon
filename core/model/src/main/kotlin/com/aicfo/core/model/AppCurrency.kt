package com.aicfo.core.model

/**
 * A currency the app can show amounts in (ADR-0093).
 *
 * Why:  `MoneyFormatter` had ₹ and Indian grouping written into it, so a US user could not be shown
 *       a dollar. What differs between the two is small and closed — a sign, how digits group, what
 *       a hundredth is called — so it is one enum rather than a locale: platform locale data varies
 *       by JDK and Android release, which is why the formatter never used it.
 * What: the currencies on offer, and how each is written.
 * Result: the one definition of a currency. A profile has exactly one, and **nothing converts**:
 *       showing ₹500 as $500 would be a wrong figure, so the choice is made once, at setup.
 * Changelog: 2026-12-26 — Created for ADR-0093.
 *
 * Input:  [code] — ISO-4217, what is stored; [symbol] — the sign before the digits; [minorUnitName] —
 *         what a hundredth is called; [laterGroupSize] — digits per group after the first three:
 *         2 for lakh and crore, 3 for thousands and millions.
 * Output: a member. **Every member has two decimal places**, which `Money`'s minor units assume; one
 *         without (the yen) needs more than a new row here.
 */
enum class AppCurrency(
    val code: String,
    val symbol: Char,
    val minorUnitName: String,
    val laterGroupSize: Int,
) {
    /** Indian rupee: ₹1,23,456.78. */
    INR(code = "INR", symbol = '₹', minorUnitName = "paise", laterGroupSize = 2),

    /** US dollar: $123,456.78. */
    USD(code = "USD", symbol = '$', minorUnitName = "cents", laterGroupSize = 3),
    ;

    companion object {
        /** The currency of a profile that never chose one: every profile made before ADR-0093. */
        val DEFAULT: AppCurrency = INR

        /**
         * Reads a stored code.
         * Why:    settings hold text, and an unset or unknown code must still show something. Rupees
         *         is right for unset, because until ADR-0093 no other code could be stored.
         * Result: the currency, or [DEFAULT]. Input: [code] — ISO-4217 or `null`.
         * Output: [AppCurrency]. Changelog: 2026-12-26 — Created.
         */
        fun fromCode(code: String?): AppCurrency = entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}
