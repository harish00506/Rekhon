package com.aicfo.domain.engines.ownership.types

/**
 * How close a yearly renewal is (ADR-0090; OWN-RENEWAL).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
enum class RenewalStage {
    /** Further away than the lead time. */
    LATER,

    /** Within `due_soon_days`, today included. */
    DUE_SOON,

    /** The date has passed and nobody has marked it renewed. */
    OVERDUE,
}
