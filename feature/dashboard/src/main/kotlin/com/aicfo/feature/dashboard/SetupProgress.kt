package com.aicfo.feature.dashboard

/**
 * One step of first-run setup the dashboard can see (ADR-0085).
 *
 * Why:  a closed set, so the checklist, its labels and its tests agree on which steps exist.
 * Changelog: 2026-11-29 — Created for the laws-of-UX review.
 */
enum class SetupStep {
    /** This month's income is recorded, so safe-to-spend can be worked out. */
    INCOME,

    /** At least one budget exists. */
    BUDGET,

    /** At least one transaction exists. */
    FIRST_TRANSACTION,
}

/**
 * How far through setup the household is (ADR-0085; Zeigarnik and goal-gradient effects).
 *
 * Why:  a new user who skips onboarding's optional steps meets a dashboard of "not worked out yet"
 *       cards and no idea which of them to fix first. Listing the open steps, with how many are done,
 *       gives them a next action and a sense of how close a working app is. It is derived purely from
 *       what the dashboard already loaded, so it needs no new data and can never disagree with the
 *       cards below it.
 * What: the steps done and the steps left, in the order they unlock value.
 * Result: an immutable value; [isComplete] hides the checklist for good once everything is done.
 * Changelog: 2026-11-29 — Created for the laws-of-UX review.
 *
 * Input:  [done] — completed steps, in order; [remaining] — open steps, in order.
 * Output: an immutable value.
 */
data class SetupProgress(
    val done: List<SetupStep>,
    val remaining: List<SetupStep>,
) {
    /** Whether every step is done. */
    val isComplete: Boolean get() = remaining.isEmpty()

    /** How many steps there are in all. */
    val total: Int get() = done.size + remaining.size

    /**
     * Derives progress from the dashboard's state.
     * Changelog: 2026-11-29 — Created for the laws-of-UX review.
     */
    companion object {
        /**
         * Result: the progress — income is done when safe-to-spend exists, a budget when budget
         *         totals exist, the first transaction when recent activity is non-empty.
         * Input:  [uiState] — the dashboard's state after loading. Output: [SetupProgress].
         */
        fun of(uiState: DashboardUiState): SetupProgress {
            val status =
                linkedMapOf(
                    SetupStep.INCOME to (uiState.safeToSpend != null),
                    SetupStep.BUDGET to (uiState.budgetTotals != null),
                    SetupStep.FIRST_TRANSACTION to !uiState.recentActivity.isNullOrEmpty(),
                )
            return SetupProgress(
                done = status.filterValues { it }.keys.toList(),
                remaining = status.filterValues { !it }.keys.toList(),
            )
        }
    }
}
