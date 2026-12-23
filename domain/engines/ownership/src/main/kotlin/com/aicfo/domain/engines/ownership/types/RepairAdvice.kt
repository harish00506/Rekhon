package com.aicfo.domain.engines.ownership.types

/**
 * What the rule suggests for a broken item (ADR-0090; OWN-REPAIR, P-07: a suggestion, never an order).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
enum class RepairAdvice {
    /** Still in warranty: ask the maker before paying anyone. */
    CLAIM_WARRANTY,

    /** The repair is within the limit. */
    REPAIR,

    /** The repair is over the limit. */
    REPLACE,

    /** No price is on file, so there is nothing to compare the repair with. */
    NEEDS_PRICE,
}
