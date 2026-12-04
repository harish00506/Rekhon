package com.aicfo.feature.budgets

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The empty Budgets screen's way out (Laws of UX, Flow).
 * Why:    the onboarding walk (2026-12-04) followed Home's "Set your first budget" here and found
 *         a sentence asking for a limit with no control to set one. A budget is set on a category
 *         being spent in, so the way forward is to record a spend.
 * What:   the button with a callback, its absence without one.
 * Result: the empty state always leads somewhere when the app wires it.
 * Changelog: 2026-12-04 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class BudgetsEmptyStateTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the empty state's button opens Add transaction`() {
        var opened = 0
        show(onRecordSpend = { opened++ })

        compose.onNodeWithText(compose.activity.getString(R.string.budgets_empty_action)).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `without a callback the empty state offers no dead button`() {
        show(onRecordSpend = null)

        compose.onNodeWithText(compose.activity.getString(R.string.budgets_empty_title)).assertIsDisplayed()
        compose.onNodeWithText(compose.activity.getString(R.string.budgets_empty_action)).assertDoesNotExist()
    }

    /** Input: [onRecordSpend] — the button's callback, or `null`. Output: the empty screen. */
    private fun show(onRecordSpend: (() -> Unit)?) {
        compose.setContent {
            CfoTheme {
                BudgetsContent(uiState = BudgetsUiState(isLoading = false), onEvent = {}, onRecordSpend = onRecordSpend)
            }
        }
    }
}
