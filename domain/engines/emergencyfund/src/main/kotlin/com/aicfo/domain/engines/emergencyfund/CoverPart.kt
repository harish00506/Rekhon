package com.aicfo.domain.engines.emergencyfund

/**
 * One part of a month the emergency fund can cover (ADR-0094, `RULE-EMF-COVER`).
 * Why:  an enum, not a label: the domain says which part, a feature module words it (§21.6).
 * Changelog: 2026-12-28 — Created.
 */
enum class CoverPart {
    /** Everything classified as a need. Always counted. */
    NEEDS,

    /** Confirmed recurring bills, each spread to a monthly figure. */
    SUBSCRIPTIONS,

    /** Spending classified as a want. */
    WANTS,

    /** Money moved into investments. */
    INVESTMENTS,
}
