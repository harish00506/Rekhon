package com.aicfo.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The add screen's line above Save, and its direction pills (screen review 2026-12-08).
 *
 * Why:  Save went grey with no reason given, and nothing restated the entry before it was filed.
 *       What only this layer can get wrong is the wording: a hint that names the wrong missing
 *       field, a sentence that says "spent" for income, a category shown for a split it no longer
 *       describes, or "today" for a day that is yesterday.
 * What: the two hints, the sentence for each direction and day, and the pills' choice and disabling.
 * Result: the line always says what Save would do, or what is missing, in words.
 * Changelog: 2026-12-08 — Created.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class AddTransactionSummaryTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.parse("2026-08-02")
    private val fuel = Category("category:fuel", "Fuel", CategoryNature.NEED)

    @Test
    fun `with no amount, the line says what Save is waiting for`() {
        setContent(loaded())

        compose.onNodeWithText("Type an amount to save.").assertIsDisplayed()
    }

    @Test
    fun `an expense with a category is restated in words`() {
        setContent(loaded("1250").copy(categories = listOf(fuel), selectedCategoryId = fuel.id))

        compose.onNodeWithText("₹1,250.00 spent on Fuel, today.").assertIsDisplayed()
    }

    @Test
    fun `an expense without a category, yesterday`() {
        setContent(loaded("250").copy(bookedOn = today.minusDays(1)))

        compose.onNodeWithText("₹250.00 spent, yesterday.").assertIsDisplayed()
    }

    @Test
    fun `a split does not claim the category it replaced`() {
        setContent(
            loaded("1000").copy(
                categories = listOf(fuel),
                selectedCategoryId = fuel.id,
                isSplit = true,
                splitLines = listOf(SplitLineInput("600"), SplitLineInput("400")),
            ),
        )

        compose.onNodeWithText("₹1,000.00 spent, today.").assertIsDisplayed()
    }

    @Test
    fun `income says received, on the day it was booked`() {
        val day = LocalDate.parse("2026-07-20")
        setContent(loaded("50000").copy(direction = TransactionDirection.INCOME, bookedOn = day))

        compose.onNodeWithText("₹50,000.00 received, ${TransactionLabels.dayHeader(day.toString())}.")
            .assertIsDisplayed()
    }

    @Test
    fun `a transfer with no destination asks for one, then names it`() {
        val transfer = twoAccounts("1000").copy(direction = TransactionDirection.TRANSFER)
        setContent(transfer)
        compose.onNodeWithText("Choose the account the money goes to.").assertIsDisplayed()
    }

    @Test
    fun `a transfer with a destination is restated with it`() {
        setContent(twoAccounts("1000").copy(direction = TransactionDirection.TRANSFER, toAccountId = "account:2"))

        compose.onNodeWithText("₹1,000.00 moved to Cash Wallet, today.").assertIsDisplayed()
    }

    @Test
    fun `nothing is said while the form is still loading`() {
        setContent(loaded().copy(isLoading = true))

        compose.onNodeWithText("Type an amount to save.").assertDoesNotExist()
    }

    @Test
    fun `the direction pills show the choice and hand up a new one`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(twoAccounts("250"), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_expense)).assertIsSelected()
        compose.onNodeWithText(text(R.string.add_txn_income)).performClick()

        assertEquals(
            listOf<AddTransactionEvent>(AddTransactionEvent.DirectionChanged(TransactionDirection.INCOME)),
            events,
        )
    }

    @Test
    fun `with one account the Transfer pill is off and does nothing`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(loaded("250"), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_transfer)).assertIsNotEnabled().performClick()

        assertEquals(emptyList<AddTransactionEvent>(), events)
    }

    private fun text(id: Int): String = compose.activity.getString(id)

    private fun loaded(amountText: String = "") =
        AddTransactionUiState(
            amountText = amountText,
            isLoading = false,
            accounts = listOf(account()),
            selectedAccountId = "account:1",
            todayInProfileZone = today,
        )

    private fun twoAccounts(amountText: String) =
        loaded(amountText).copy(
            accounts =
                listOf(
                    account { copy(id = "account:1", name = "HDFC Savings") },
                    account { copy(id = "account:2", name = "Cash Wallet") },
                ),
        )

    private fun setContent(
        state: AddTransactionUiState,
        onEvent: (AddTransactionEvent) -> Unit = {},
    ) {
        compose.setContent {
            CfoTheme { AddTransactionContent(uiState = state, onEvent = onEvent, onCancel = {}) }
        }
    }
}
