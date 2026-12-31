package com.aicfo.feature.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.aicfo.core.designsystem.component.CfoTourAnchors
import com.aicfo.core.designsystem.component.CfoTourTarget
import com.aicfo.core.designsystem.component.LocalPrivacyBlur
import com.aicfo.core.designsystem.component.LocalTourAnchors
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The seven Home rules from the fourth review (ADR-0085, fourth pass; docs/design/rekhon-principles.md).
 *
 * Why:  each rule fixes something a full-height render showed, and a rule only holds if a test
 *       fails when it is broken: an empty accent card coming back, a second filled button, a block
 *       with no heading, a warning said twice, the budget total losing its bar, a paise figure
 *       inside a sentence.
 * What: rules A, B, C, E, F and G on the rendered screen, and the state getters behind E and F.
 *       Rule D (the insight card) is pinned in [InsightFeedSectionTest].
 * Result: a regression on any of them fails `unitTests`.
 * Changelog: 2026-12-19 — Created for the fourth Home review.
 *            2026-12-27 — What TalkBack hears, the pull indicator, and figures that always fit.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardHomeRulesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()

    // --- rule A: the hero exists only with a figure, and says what the figure means ----------

    /** Input: a new profile. Output: no "Safe to spend" card at all; the checklist leads. */
    @Test
    fun `with no figure there is no hero`() {
        show(DashboardUiState(isLoading = false))

        compose.onAllNodesWithText("Safe to spend").assertCountEquals(0)
        compose.onAllNodesWithText("Ask Rekhon").assertCountEquals(0)
        compose.onNodeWithText("Add this month's income").assertIsDisplayed()
    }

    /** Input: the populated state, window 1–31 Aug. Output: the meaning line under the figure. */
    @Test
    fun `the figure carries a line saying what it means`() {
        show(populatedDashboardState())

        compose.onNodeWithText(
            "Yours to spend until 31 Aug 2026, after bills, loan payments, planned savings and your buffer.",
        ).assertIsDisplayed()
    }

    /** Input: a month ₹4,000 past its plan. Output: the shortfall is said; "Yours to spend" is not. */
    @Test
    fun `a month past its plan says by how much`() {
        show(populatedDashboardState().copy(safeToSpend = overspentFigure()))

        compose.onNodeWithText("Nothing left to spend. You are ₹4,000.00 beyond the plan.").assertIsDisplayed()
        compose.onAllNodesWithText("Yours to spend", substring = true).assertCountEquals(0)
    }

    // --- rule B: one filled button on the page ------------------------------------------------

    /** Input: the populated state. Output: Ask Rekhon still opens the chat, as a text button. */
    @Test
    fun `ask Rekhon is a text button that still opens the chat`() {
        show(populatedDashboardState())

        compose.onNodeWithText("Ask Rekhon").performClick()
        compose.onNodeWithText("Can I afford this?").performClick()
        assertEquals(listOf("chat", "advisor"), opened)
    }

    // --- rule C: every block has a heading ----------------------------------------------------

    /** Input: a ranking and insights. Output: one "What needs attention" heading covers both. */
    @Test
    fun `the spare-money card sits under the attention heading`() {
        show(populatedDashboardState())

        compose.onAllNodesWithText("What needs attention").assertCountEquals(1)
        compose.onNodeWithText("Where should spare money go?").performScrollTo().assertIsDisplayed()
    }

    /** Input: no ranking and no insights. Output: neither the heading nor the card. */
    @Test
    fun `with nothing to say the attention block draws nothing`() {
        show(DashboardUiState(isLoading = false))

        compose.onAllNodesWithText("What needs attention").assertCountEquals(0)
        compose.onAllNodesWithText("Where should spare money go?").assertCountEquals(0)
    }

    /** Input: insights but no ranking yet. Output: the heading and the insights, no pending card. */
    @Test
    fun `insights alone still get their heading`() {
        show(populatedDashboardState().copy(orderOfOperations = null))

        compose.onAllNodesWithText("What needs attention").assertCountEquals(1)
        compose.onAllNodesWithText("Where should spare money go?").assertCountEquals(0)
    }

    // --- rule E: nothing said twice -----------------------------------------------------------

    /** Input: a Dining alert while the feed has "Dining is over its budget". Output: no alert line. */
    @Test
    fun `an alert the feed already raised is not repeated`() {
        show(stateWithAlertOn(DINING_ID))

        compose.onAllNodesWithText("1 category needs attention").assertCountEquals(0)
    }

    /** Input: the fixture's Groceries alert, which no insight covers. Output: the line stays. */
    @Test
    fun `an alert no insight covers is still shown`() {
        show(populatedDashboardState())

        compose.onNodeWithText("1 category needs attention").performScrollTo().assertIsDisplayed()
    }

    /** Input: alerts on Dining and Groceries, an insight on Dining. Output: only Groceries kept. */
    @Test
    fun `the filter keeps uncovered alerts in order`() {
        val base = populatedDashboardState()
        val groceries = base.budgetAlerts.first()
        val dining = groceries.copy(category = groceries.category.copy(id = DINING_ID))
        val state = base.copy(budgetAlerts = listOf(dining, groceries))

        assertEquals(listOf(groceries), state.budgetAlertsNotInFeed)
    }

    /** Input: no insights. Output: every alert kept. */
    @Test
    fun `with no insights every alert is kept`() {
        val base = populatedDashboardState()
        assertEquals(base.budgetAlerts, base.copy(insights = emptyList()).budgetAlertsNotInFeed)
    }

    // --- rule F: "This month" is cards, a bar and icon rows -----------------------------------

    /** Input: ₹8,000 of ₹10,000. Output: a progress bar on the budget card, read by TalkBack. */
    @Test
    fun `the budget total is drawn as a bar`() {
        show(populatedDashboardState())

        val described = listOf("₹8,000 of ₹10,000 spent")
        val bar =
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo) and
                SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, described)
        assertEquals(1, compose.onAllNodes(bar).fetchSemanticsNodes().size)
    }

    /** Input: totals at, under, over and with nothing budgeted. Output: the drawn fill and the flag. */
    @Test
    fun `the bar's fill is spent over budgeted, clamped`() {
        assertEquals(0.8f, BudgetTotals(budgeted = Money(10_000_00L), spent = Money(8_000_00L)).fillFraction(), 0.0001f)
        assertEquals(1f, BudgetTotals(budgeted = Money(10_000_00L), spent = Money(12_000_00L)).fillFraction(), 0f)
        assertEquals(0f, BudgetTotals(budgeted = Money(10_000_00L), spent = Money.ZERO).fillFraction(), 0f)
        assertEquals(1f, BudgetTotals(budgeted = Money.ZERO, spent = Money(1L)).fillFraction(), 0f)
        assertEquals(0f, BudgetTotals(budgeted = Money.ZERO, spent = Money.ZERO).fillFraction(), 0f)
        assertTrue(BudgetTotals(budgeted = Money(100L), spent = Money(101L)).isOver)
        assertFalse(BudgetTotals(budgeted = Money(100L), spent = Money(100L)).isOver)
    }

    // --- rule G: whole rupees inside a sentence -----------------------------------------------

    /** Input: the populated state. Output: no ".00" figure in any Home sentence; the row keeps paise. */
    @Test
    fun `sentences use whole rupees and the ledger row keeps paise`() {
        show(populatedDashboardState())

        compose.onNodeWithText("₹8,000 of ₹10,000 spent").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Suggested this month: ₹16,000").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("-₹2,450.00").performScrollTo().assertIsDisplayed()
    }

    // --- what a screen reader hears (2026-12-27) ----------------------------------------------

    /** Input: the figure shown. Output: its name and its amount; it used to be the name alone. */
    @Test
    fun `the hero's figure is read out`() {
        show(populatedDashboardState())

        compose.onNodeWithContentDescription("Safe to spend this month, ₹34,600").assertIsDisplayed()
    }

    /** Input: Hide amounts on. Output: the figure is announced as hidden, never read (P-01). */
    @Test
    fun `the hidden figure is not read out`() {
        show(populatedDashboardState(), blurred = true)

        compose.onNodeWithContentDescription("₹34,600", substring = true).assertDoesNotExist()
        assertTrue(compose.onAllNodes(hasText("₹•••••••")).fetchSemanticsNodes().isNotEmpty())
    }

    /** Input: a new profile. Output: the checklist's title is a heading (rule C). */
    @Test
    fun `the checklist title is a heading`() {
        show(DashboardUiState(isLoading = false))

        compose.onNode(hasText("Finish setting up") and isHeading()).assertIsDisplayed()
    }

    // --- the Home tour ------------------------------------------------------------------------

    /** Input: Home with and without a ledger. Output: the tour can point at "See all" only when it is drawn. */
    @Test
    fun `the tour finds recent activity only when there is some`() {
        val anchors = CfoTourAnchors()
        var state by mutableStateOf(DashboardUiState(isLoading = false))
        compose.setContent {
            CompositionLocalProvider(LocalTourAnchors provides anchors) {
                CfoTheme { DashboardContent(uiState = state, onEvent = {}, actions = actions()) }
            }
        }
        compose.runOnIdle { assertFalse(CfoTourTarget.SEARCH in anchors.present) }

        state = populatedDashboardState()

        compose.runOnIdle { assertTrue(CfoTourTarget.SEARCH in anchors.present) }
    }

    // --- pull to refresh ----------------------------------------------------------------------

    /**
     * Input:  a full pull while the refreshing flag never turns true, as on Home.
     * Output: the refresh runs once and the indicator is fully hidden again.
     */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `the pull indicator goes away after an instant refresh`() {
        var refreshed = 0
        lateinit var state: PullToRefreshState
        compose.setContent {
            state = rememberPullToRefreshState()
            RefreshBox(isRefreshing = false, onRefresh = { refreshed++ }, state = state) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("page"))
            }
        }

        compose.onNodeWithTag("page").performTouchInput { swipeDown() }
        compose.waitForIdle()

        assertEquals(1, refreshed)
        assertEquals(0f, state.distanceFraction, 0f)
    }

    // --- fixtures -----------------------------------------------------------------------------

    /** The populated state with its one alert moved onto [categoryId]. */
    private fun stateWithAlertOn(categoryId: String): DashboardUiState {
        val base = populatedDashboardState()
        val alert = base.budgetAlerts.first()
        return base.copy(budgetAlerts = listOf(alert.copy(category = alert.category.copy(id = categoryId))))
    }

    /** Result: actions that record where each control went. Output: [DashboardActions]. */
    private fun actions() =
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
        )

    private fun show(
        state: DashboardUiState,
        blurred: Boolean = false,
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalPrivacyBlur provides blurred) {
                CfoTheme { DashboardContent(uiState = state, onEvent = {}, actions = actions()) }
            }
        }
    }

    private companion object {
        /** The fixture feed's over-budget insight names this category as its subject. */
        const val DINING_ID = "dining"
    }
}
