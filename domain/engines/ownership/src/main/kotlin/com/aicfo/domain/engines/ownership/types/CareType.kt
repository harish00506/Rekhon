package com.aicfo.domain.engines.ownership.types

/**
 * What was done to an item (ADR-0090).
 *
 * Why:  only a repair counts against the "is it still worth repairing" limit; routine service is
 *       what an item is supposed to cost.
 * Result: one definition of the pair; the stored text is [name].
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
enum class CareType {
    /** Routine maintenance. */
    SERVICE,

    /** Something broke and was fixed. */
    REPAIR,
}
