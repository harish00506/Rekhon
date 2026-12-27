package com.aicfo.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.TransactionFilter
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What the ledger says to a screen reader, and what a short screen can still reach (§21.6).
 *
 * Why:  each of these was wrong until 2026-12-27 and looked right in every render: a day total
 *       announced without its figure, a selection and a filter shown by colour alone, and a detail
 *       sheet and filter sheet whose last controls were past the bottom edge.
 * Changelog: 2026-12-27 — Created.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h480dp")
class TransactionsAccessibilityTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a day total is announced with its figure`() {
        show { Ledger(listOf(TransactionListItem.DayHeader("2026-08-02", Money(-2_450_00L)))) }

        val label = text(R.string.transactions_day_total)
        compose.onNodeWithContentDescription("$label, -₹2,450.00").assertIsDisplayed()
    }

    @Test
    fun `while selecting, each row says whether it is selected`() {
        val rows =
            listOf("Chai" to true, "Bus" to false).map { (name, chosen) ->
                TransactionListItem.Row(TransactionRow.Single(transaction { copy(id = name, note = name) }), chosen)
            }
        show { Ledger(rows, TransactionsUiState(isLoading = false, selection = setOf("Chai"))) }

        compose.onNodeWithText("Chai").assertIsSelected()
        compose.onNodeWithText("Bus").assertIsNotSelected()
    }

    @Test
    fun `the filter button says when a filter is on`() {
        val filter = TransactionFilter(type = TransactionType.EXPENSE)
        show { Ledger(emptyList(), TransactionsUiState(isLoading = false, filter = filter)) }

        compose.onNodeWithContentDescription(text(R.string.transactions_filter)).assertIsSelected()
    }

    @Test
    fun `the detail sheet scrolls to its last action on a short screen`() {
        show { TransactionDetailContent(transaction = transaction(), accountNames = emptyMap(), onClose = {}) }

        compose.onNodeWithText(text(R.string.transactions_detail_close)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the filter sheet scrolls to the amount bounds past many accounts`() {
        val accounts = (1..12).associate { "account:$it" to "Savings account $it" }
        val state = TransactionsUiState(isLoading = false, accountNames = accounts)
        show { TransactionFilterContent(uiState = state, onEvent = {}) }

        compose.onNodeWithText(text(R.string.transactions_filter_max_amount)).performScrollTo().assertIsDisplayed()
    }

    /** Result: a string from this module's resources. Input: [id]. Output: the resolved text. */
    private fun text(id: Int): String = compose.activity.getString(id)

    /** Result: [content] under the theme. Input: [content]. Output: none. */
    private fun show(content: @Composable () -> Unit) = compose.setContent { CfoTheme { content() } }

    /** Result: the ledger screen. Input: [items]; [state]. Output: none. */
    @Composable
    private fun Ledger(
        items: List<TransactionListItem>,
        state: TransactionsUiState = TransactionsUiState(isLoading = false),
    ) {
        TransactionsContent(
            uiState = state,
            items = flowOf(PagingData.from(items, LOADED)).collectAsLazyPagingItems(),
        )
    }
}
