package com.aicfo.data.repository

/**
 * What the one "rent or EMI" figure typed at setup turned out to be (ADR-0097).
 * Why:    rent is a need and an EMI is a loan payment; Safe to spend shows them on different lines, and
 *         an EMI must not be counted again when its loan is also on record.
 * Input:  [categoryKey] — the seeded category it is filed under. Changelog: 2026-12-30 — Created.
 */
enum class RentKind(internal val categoryKey: String) {
    RENT("rent"),
    EMI("emi"),
}
