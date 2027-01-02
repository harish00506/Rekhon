package com.aicfo.domain.engines.calculator

/**
 * What one figure in an answer is. The words for it live in the app's strings (§21.6).
 * Changelog: 2027-01-02 — Created.
 */
enum class CalculatorPart {
    /** A bond: everything it pays, with the money returned. */
    TOTAL_BACK,

    /** A deposit or a monthly investment at the end. */
    WORTH_AT_END,

    /** A loan's instalment. */
    MONTHLY_PAYMENT,

    /** What a goal needs every month. */
    MONTHLY_SAVING,

    /** The same thing's price later. */
    PRICE_LATER,

    /** A bond's face value, returned at the end. */
    AMOUNT_RETURNED,

    /** The sum put in a deposit. */
    AMOUNT_INVESTED,

    /** Everything put in month by month, with what was already saved. */
    PAID_IN,

    /** The loan itself. */
    LOAN_REPAID,

    /** Today's price. */
    PRICE_NOW,

    /** Interest a bond pays out. */
    INTEREST_PAID,

    /** Interest a deposit earns. */
    INTEREST_EARNED,

    /** What investments add, at the assumed return. */
    GROWTH,

    /** Interest a loan costs. */
    INTEREST_COST,

    /** How much dearer something gets. */
    RISE,

    /** A bond's interest in one year. */
    YEARLY_INTEREST,

    /** What a buyer would pay for the bond today. */
    PRICE_TODAY,

    /** Everything a loan costs, the loan included. */
    TOTAL_PAID,

    /** What today's amount would buy by then, in today's prices. */
    BUYS_THEN,
}
