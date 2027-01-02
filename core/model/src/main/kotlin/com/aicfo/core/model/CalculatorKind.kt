package com.aicfo.core.model

/**
 * The money questions the assistant can open a calculator for (ADR-0099, AI-CALC).
 *
 * Why:  the chat engine names the calculator, the calculator engine runs it and the screen draws it. The
 *       three may not know each other, so the closed set they share lives here.
 * Result: one definition of each kind.
 * Changelog: 2027-01-02 — Created.
 */
enum class CalculatorKind {
    /** A bond held to its end: what it pays, and what it would sell for. */
    BOND,

    /** One sum in a deposit that compounds. */
    DEPOSIT,

    /** The same sum every month (an SIP). */
    MONTHLY_INVESTMENT,

    /** A loan's equal monthly instalment. */
    LOAN_EMI,

    /** What to set aside each month to reach an amount. */
    SAVINGS_GOAL,

    /** What a price becomes. */
    INFLATION,
}
