package com.aicfo.domain.engines.ownership.types

/**
 * How far through its life an item is (ADR-0090; OWN-LIFE).
 * Result: what decides whether the app says anything about its age.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
enum class LifeStage {
    /** Nothing to plan yet. */
    GOOD,

    /** Within `plan_ahead_months` of the end of its life. */
    PLAN_AHEAD,

    /** Its life has passed: time to ask whether to repair or replace. */
    PAST_LIFE,
}
