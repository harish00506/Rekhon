package com.aicfo.feature.budgets

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The Plan tab's "More planning" card (ADR-0085).
 *
 * Why:  the tab named Plan held budgets only; these tests pin that it now reaches the rest of
 *       planning, that a destination left `null` is not offered, and that an empty budget list
 *       does not hide the card (a new user needs it most).
 * What: isEmpty; each row's destination; the tax row's absence when off; the card on an empty plan.
 * Result: the Plan tab holds what its name says.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
@RunWith(RobolectricTestRunner::class)
class PlanLinksTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `no destinations means nothing to show`() {
        assertTrue(PlanLinks().isEmpty)
        assertFalse(PlanLinks(onOpenGoals = {}).isEmpty)
    }

    @Test
    fun `each row goes where it says, even with no budgets yet`() {
        val opened = mutableListOf<String>()
        show(
            PlanLinks(
                onOpenGoals = { opened += "goals" },
                onOpenEmergencyFund = { opened += "emergency" },
                onOpenTax = { opened += "tax" },
                onOpenCalculator = { opened += "calculator" },
                onOpenOpportunity = { opened += "opportunity" },
            ),
        )

        listOf(
            "Goals",
            "Emergency fund",
            "Old or new tax regime?",
            "Loan & debt calculator",
            "Is today a good day to invest?",
        )
            .forEach { compose.onNodeWithText(it).performScrollTo().performClick() }

        assertEquals(listOf("goals", "emergency", "tax", "calculator", "opportunity"), opened)
    }

    @Test
    fun `a destination left null is not offered`() {
        show(PlanLinks(onOpenGoals = {}))

        compose.onNodeWithText("Old or new tax regime?").assertDoesNotExist()
    }

    private fun show(links: PlanLinks) {
        compose.setContent {
            CfoTheme { BudgetsContent(uiState = BudgetsUiState(isLoading = false), onEvent = {}, planLinks = links) }
        }
    }
}
