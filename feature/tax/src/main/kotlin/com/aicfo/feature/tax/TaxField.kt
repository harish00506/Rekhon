package com.aicfo.feature.tax

/**
 * The figures a person types to compare the two regimes (ADR-0084; §38.1).
 *
 * Why:  one closed set, so the form, the event and the state cannot disagree about which fields
 *       exist — a new deduction is a new member here, and the compiler finds every place that must
 *       learn about it.
 * What: gross salary plus the five old-regime deductions AI-TAX accepts.
 * Result: each field has exactly one definition.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
enum class TaxField {
    /** Gross annual salary — the only required field. */
    SALARY,

    /** Section 80C: PPF, ELSS, EPF, life insurance, principal on a home loan. */
    SECTION_80C,

    /** Section 80CCD(1B): the employee's own extra NPS contribution. */
    SECTION_80CCD_1B,

    /** Section 80D: health insurance premiums. */
    SECTION_80D,

    /** Interest on a home loan for a self-occupied house. */
    HOME_LOAN_INTEREST,

    /** The HRA exemption, as the payslip states it. */
    HRA_EXEMPT,
}
