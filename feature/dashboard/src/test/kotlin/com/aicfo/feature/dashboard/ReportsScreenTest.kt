package com.aicfo.feature.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
 * The Reports tab (ADR-0085).
 *
 * Why:  the tab named "Reports" used to open the category editor. These tests pin that it now shows
 *       the month's analysis — the sections that left the dashboard — and still reaches the editor.
 * What: the title, the moved sections, the categories row, and the loading state.
 * Result: the tab says what its name says.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
@RunWith(RobolectricTestRunner::class)
class ReportsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the moved analysis sections are here`() {
        show(populatedDashboardState())

        compose.onNodeWithText("Reports").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.dashboard_cash_flow_label)).performScrollTo().assertIsDisplayed()
        // The figure is the plan, so its card says so; "This month" beside "This month, actually"
        // did not (screen review 2026-12-24).
        compose.onNodeWithText("This month's plan").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `manage categories opens the editor`() {
        var opened = 0
        show(populatedDashboardState(), onManage = { opened++ })

        compose.onNodeWithText("Manage categories").performScrollTo().performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `while loading nothing is half drawn`() {
        show(DashboardUiState(isLoading = true))

        compose.onNodeWithText("Manage categories").assertDoesNotExist()
    }

    private fun text(id: Int): String = compose.activity.getString(id)

    private fun show(
        state: DashboardUiState,
        onManage: () -> Unit = {},
    ) {
        compose.setContent { CfoTheme { ReportsContent(uiState = state, onManageCategories = onManage) } }
    }
}
