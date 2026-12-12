package com.aicfo.feature.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The dashboard's flow after the laws-of-UX review (ADR-0085).
 *
 * Why:  the review found a new user's dashboard full of dead ends — cards that said what was
 *       missing and offered no way to fix it. The fix is a rule, and a rule needs a test: **no
 *       empty state without an action**, a checklist while setup is open and none after, the
 *       working one tap away rather than gone, and the analysis no longer on this screen.
 * What: the checklist and its destinations; each empty state's button; the collapsed working; the
 *       moved sections' absence; the tax row's presence following its flag.
 * Result: the home screen leads somewhere from every state it can be in.
 * Changelog: 2026-11-29 — Created for the laws-of-UX review.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardFlowLawsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()

    @Test
    fun `a fresh household sees the checklist with every open step`() {
        show(DashboardUiState(isLoading = false))

        compose.onNodeWithText("Finish setting up").assertIsDisplayed()
        compose.onNodeWithText("0 of 3 steps done").assertIsDisplayed()
        compose.onNodeWithText("Set your first budget").performScrollTo().performClick()
        assertEquals(listOf("budgets"), opened)
    }

    /**
     * Input:  a household with exactly one setup step done (its first transaction).
     * Output: asserts the count reads "1 of 3 steps done".
     *
     * Why:    the English plural used to agree with the done count, which rendered "1 of 3 step
     *         done" (UI audit 2026-12-03). The noun agrees with the total.
     */
    @Test
    fun `one step done still reads as steps`() {
        show(DashboardUiState(isLoading = false, recentActivity = populatedDashboardState().recentActivity))

        compose.onNodeWithText("1 of 3 steps done").assertIsDisplayed()
        compose.onNodeWithText("1 of 3 step done").assertDoesNotExist()
    }

    @Test
    fun `a set-up household sees no checklist`() {
        show(populatedDashboardState())

        compose.onNodeWithText("Finish setting up").assertDoesNotExist()
    }

    @Test
    fun `every empty state's action is offered once, by the checklist`() {
        show(DashboardUiState(isLoading = false))

        // Once each: the checklist rows. The hero's duplicate went on 2026-12-04, the budget and
        // recent-activity empty states' duplicates on 2026-12-09 (Hick's law).
        assertEquals(1, compose.onAllNodesWithText("Add this month's income").fetchSemanticsNodes().size)
        compose.onNodeWithText("Set a budget").assertDoesNotExist()
        compose.onNodeWithText("Add a transaction").assertDoesNotExist()
        compose.onNodeWithText("No budgets set yet.").assertDoesNotExist()
        compose.onNodeWithText("Record your first spend").performScrollTo().performClick()
        assertEquals(listOf("add"), opened)
    }

    @Test
    fun `a set-up household reaches budgets from the budget card`() {
        show(populatedDashboardState())

        // 2026-12-09: "See all" on the budget card, as on Recent activity (internal consistency).
        compose.onAllNodesWithText("See all")[0].performScrollTo().performClick()
        assertEquals(listOf("budgets"), opened)
    }

    @Test
    fun `the working is one tap away, not gone`() {
        show(populatedDashboardState())

        compose.onNodeWithText("Income", substring = true).assertDoesNotExist()
        // Several folds share the label since the UI audit (2026-12-03); the hero's comes first.
        compose.onAllNodesWithText("How is this worked out?")[0].performClick()
        compose.onNodeWithText("Income", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the analysis lives on the Reports tab, not here`() {
        show(populatedDashboardState())

        compose.onNodeWithText("Net worth", substring = true, ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Refresh", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the tax row follows its flag`() {
        show(populatedDashboardState(), withTax = false)
        compose.onNodeWithText("Old or new tax regime?").assertDoesNotExist()
    }

    @Test
    fun `the tax row is offered when the flag is on`() {
        show(populatedDashboardState(), withTax = true)
        compose.onNodeWithText("Old or new tax regime?").performScrollTo().performClick()
        assertEquals(listOf("tax"), opened)
    }

    private fun show(
        state: DashboardUiState,
        withTax: Boolean = true,
    ) {
        val actions =
            DashboardActions(
                onNavigateToTransactions = { opened += "transactions" },
                onNavigateToAddTransaction = { opened += "add" },
                onNavigateToBudgets = { opened += "budgets" },
                onNavigateToGoals = { opened += "goals" },
                onNavigateToEmergencyFund = { opened += "emergency" },
                onNavigateToOrderOfOperations = { opened += "order" },
                onNavigateToPurchaseAdvisor = { opened += "advisor" },
                onNavigateToChat = { opened += "chat" },
                onNavigateToDebts = { opened += "debts" },
                onNavigateToTax = if (withTax) ({ opened += "tax" }) else null,
            )
        compose.setContent { CfoTheme { DashboardContent(uiState = state, onEvent = {}, actions = actions) } }
    }
}
