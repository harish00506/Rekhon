package com.aicfo.feature.budgets

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.component.CfoCategoryIcons
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The shorter budget card (2026-12-25): its menu, its band and its picture.
 * Why:    Change and Remove moved out of sight into a ⋮ menu, so a test must show both are still
 *         reachable and still send the same events.
 * Result: the card's own behaviour, apart from the screen's ([BudgetsFlowTest]).
 * Changelog: 2026-12-25 — Created.
 *            2026-12-27 — What TalkBack reads, the whole-row switch, and the sheet scrolling into view.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class BudgetCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<BudgetsEvent>()

    @Test
    fun `the menu changes and removes the budget it belongs to`() {
        val budget = budgetRow(id = "budget:9", name = "Groceries")
        show(BudgetsUiState(isLoading = false, budgets = listOf(budget)))
        val menu = compose.activity.getString(R.string.budgets_more, "Groceries")

        compose.onNodeWithContentDescription(menu).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.budgets_edit)).performClick()
        compose.onNodeWithContentDescription(menu).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.budgets_delete)).performClick()

        assertEquals(
            listOf(BudgetsEvent.EditClicked(budget.category.id), BudgetsEvent.DeleteClicked("budget:9")),
            events.toList(),
        )
    }

    @Test
    fun `an overspent budget says so even with no alert computed`() {
        val over = budgetRow(name = "Dining", budgeted = Money(400_000L), spent = Money(460_000L))

        show(BudgetsUiState(isLoading = false, budgets = listOf(over)))

        compose.onNodeWithText(compose.activity.getString(R.string.budgets_band_exceeded)).assertIsDisplayed()
    }

    @Test
    fun `a category has its own picture, and an unknown one a receipt`() {
        assertEquals(CfoCategoryIcons.Fuel, Category("c:1", "Petrol", CategoryNature.NEED).icon())
        assertEquals(CfoIcons.Receipt, Category("c:2", "Zzz", CategoryNature.WANT).icon())
    }

    @Test
    fun `an amount is announced as a figure, and a suggested one says what it is`() {
        // The label used to replace the amount, so TalkBack never read a rupee of it (2026-12-27).
        show(
            BudgetsUiState(
                isLoading = false,
                budgets = listOf(budgetRow(name = "Dining", spent = Money(460_000L))),
                suggestions = listOf(suggestionRow(amount = Money(690_000L))),
            ),
        )
        val suggested = compose.activity.getString(R.string.budgets_suggested_description)

        compose.onNodeWithContentDescription("₹4,600.00").assertIsDisplayed()
        compose.onNodeWithContentDescription("$suggested, ₹6,900.00").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the carry-over label is the switch`() {
        show(BudgetsUiState(isLoading = false, editing = BudgetEditorState("c:1", "Groceries")))

        compose.onNodeWithText(compose.activity.getString(R.string.budget_editor_rollover)).assertIsOff().performClick()

        assertEquals(listOf<BudgetsEvent>(BudgetsEvent.RolloverChanged(true)), events.toList())
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp")
    fun `the amount sheet comes into view when a row far down the list opens it`() {
        val rows = List(8) { budgetRow(id = "budget:$it", name = "Row $it") }
        var state by mutableStateOf(BudgetsUiState(isLoading = false, budgets = rows))
        compose.setContent { CfoTheme { BudgetsContent(uiState = state, onEvent = { }) } }
        compose.onNodeWithText("Row 7").performScrollTo()

        state = state.copy(editing = BudgetEditorState("c:7", "Row 7"))

        compose.onNodeWithText(compose.activity.getString(R.string.budget_editor_title, "Row 7")).assertIsDisplayed()
    }

    /** Result: the screen under the theme, its events kept in [events]. Input: [state]. Output: none. */
    private fun show(state: BudgetsUiState) {
        compose.setContent { CfoTheme { BudgetsContent(uiState = state, onEvent = { events += it }) } }
    }
}
