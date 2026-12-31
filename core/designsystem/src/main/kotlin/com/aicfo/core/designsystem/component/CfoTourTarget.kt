package com.aicfo.core.designsystem.component

/**
 * The controls the Home tour can point at.
 *
 * Why:  the controls live in two modules (`:app` and `:feature:dashboard`) that must not know each
 *       other (ARC-001), so the names they share live here.
 * What: a closed set; a control claims its name with [cfoTourTarget].
 * Result: the tour finds a control by name, never by its place on screen.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
enum class CfoTourTarget {
    /** The round add button in the bottom bar. */
    CREATE,

    /** Recent activity's header, whose "See all" opens the searchable list. */
    SEARCH,

    /** The Reports tab. */
    REPORTS,

    /** The You button in Home's header, which opens Settings. */
    SETTINGS,
}
