package com.aicfo.feature.advisor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.data.repository.DebtOverview
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What the debt overview shows (gap report 2026-11-28 §3.1; P-02, P-03, P-07).
 *
 * Why:  every figure on this screen is somebody's real debt, so each one has to be the number on
 *       file — the total, the minimums, the engine's months and interest, each debt's rate — with
 *       the engine named under the interest figure (P-02). And the screen's only action leads to
 *       the simulators, never to a payment (P-07).
 * What: the figures, the costliest-first order, the evidence line, the honest fallbacks when the
 *       engine has no plan, the debt-free state, and the button's destination.
 * Result: the working is on screen, in the app's own words.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 */
@RunWith(RobolectricTestRunner::class)
class DebtOverviewScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the total, the minimums and the minimums-only cost are the figures on file`() {
        show(DebtOverviewUiState(overview = FakeSimulatorRepository.OVERVIEW))

        // The headline is whole rupees (ADR-0085).
        composeRule.onNodeWithText("₹20,80,000").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹24,285.00").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("132 months").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Paying only the minimums costs ₹9,87,654.32 in interest before you are debt-free.")
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("How is this worked out?").performScrollTo().performClick()
        composeRule.onNodeWithText("From AI-SIM v1.0, RULE-PAYOFF-ORDER").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `each debt shows its own rate and minimum`() {
        show(DebtOverviewUiState(overview = FakeSimulatorRepository.OVERVIEW))

        composeRule.onNodeWithText("42% a year, minimum ₹4,000.00").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("9% a year, minimum ₹20,285.00").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `with no plan from the engine, no payoff date is invented`() {
        val withoutPlan = FakeSimulatorRepository.OVERVIEW.copy(minimumsOnly = null, provenance = null)
        show(DebtOverviewUiState(overview = withoutPlan))

        composeRule.onNodeWithText("Can't tell").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("A payoff date could not be worked out from these debts, so none is shown.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a household that owes nothing is told so, with nothing to press`() {
        show(DebtOverviewUiState(overview = DebtOverview.EMPTY))

        composeRule.onNodeWithText("Nothing is owed on any loan or card on file.").assertIsDisplayed()
        composeRule.onNodeWithText("Plan a faster payoff").assertDoesNotExist()
    }

    @Test
    fun `the only action leads to the simulators`() {
        var opened = 0
        show(DebtOverviewUiState(overview = FakeSimulatorRepository.OVERVIEW), onOpenSimulators = { opened++ })

        composeRule.onNodeWithText("Plan a faster payoff").performScrollTo().performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `a read failure is said out loud`() {
        show(DebtOverviewUiState(errorCode = "IOException"))

        composeRule.onNodeWithText("Your debts could not be read just now. What is shown may be out of date.")
            .assertIsDisplayed()
    }

    private fun show(
        uiState: DebtOverviewUiState,
        onOpenSimulators: () -> Unit = {},
    ) {
        composeRule.setContent {
            CfoTheme { DebtOverviewContent(uiState = uiState, onDone = {}, onOpenSimulators = onOpenSimulators) }
        }
    }
}
