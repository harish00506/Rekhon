package com.aicfo.feature.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which setup steps are done, derived from the dashboard's own state (ADR-0085).
 *
 * Why:  the checklist must never disagree with the cards below it — "add your income" listed while
 *       safe-to-spend shows a figure would be a contradiction on one screen. These tests pin each
 *       step to the exact field it reads, and the order the steps appear in.
 * What: a fresh household, a fully set-up one, each step on its own, and the empty-list edge.
 * Result: the checklist appears exactly when something is open, and lists only what is open.
 * Changelog: 2026-11-29 — Created for the laws-of-UX review.
 */
class SetupProgressTest {
    private val fresh = DashboardUiState(isLoading = false)

    @Test
    fun `a fresh household has every step open, in order`() {
        val progress = SetupProgress.of(fresh)

        assertEquals(listOf(SetupStep.INCOME, SetupStep.BUDGET, SetupStep.FIRST_TRANSACTION), progress.remaining)
        assertTrue(progress.done.isEmpty())
        assertEquals(3, progress.total)
        assertFalse(progress.isComplete)
    }

    @Test
    fun `a set-up household is complete and the checklist disappears`() {
        val progress = SetupProgress.of(populatedDashboardState())

        assertTrue(progress.isComplete)
        assertEquals(3, progress.done.size)
    }

    @Test
    fun `income is done exactly when safe-to-spend exists`() {
        val progress = SetupProgress.of(fresh.copy(safeToSpend = populatedDashboardState().safeToSpend))

        assertEquals(listOf(SetupStep.INCOME), progress.done)
    }

    @Test
    fun `a budget is done exactly when budget totals exist`() {
        val withBudget = fresh.copy(budgets = populatedDashboardState().budgets)

        assertEquals(listOf(SetupStep.BUDGET), SetupProgress.of(withBudget).done)
    }

    @Test
    fun `an empty activity list is not a first transaction`() {
        assertFalse(SetupStep.FIRST_TRANSACTION in SetupProgress.of(fresh.copy(recentActivity = emptyList())).done)
        val withOne = fresh.copy(recentActivity = populatedDashboardState().recentActivity)
        assertEquals(listOf(SetupStep.FIRST_TRANSACTION), SetupProgress.of(withOne).done)
    }
}
