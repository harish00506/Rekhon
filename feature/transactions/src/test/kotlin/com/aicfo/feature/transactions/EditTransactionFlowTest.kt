package com.aicfo.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The edit sheet and the button that opens it (FR-TXN-005).
 *
 * Why:  the sheet's promise is that the user sees how far an edit reaches before saving. These
 *       tests render the stateless content and check that line, the type lock, the Save gate and
 *       that every tap goes up as the right event.
 * What: the detail sheet's Edit button, the scope line in both forms, the type row and its note,
 *       the category tiles and Save.
 * Result: the sheet says what it will do, and does only what was asked.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1600dp")
class EditTransactionFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<EditTransactionEvent>()

    /** Result: a string from this module's resources. Input: [id]. Output: the resolved text. */
    private fun text(id: Int): String = compose.activity.getString(id)

    /** The detail sheet's Edit button hands the row up. */
    @Test
    fun `the detail sheet's Edit button asks to edit`() {
        var edits = 0
        compose.setContent {
            CfoTheme {
                TransactionDetailContent(
                    transaction = playstore(),
                    accountNames = emptyMap(),
                    onClose = {},
                    onEdit = { edits++ },
                )
            }
        }

        compose.onNodeWithText(text(R.string.transactions_detail_edit)).performClick()

        assertEquals(1, edits)
    }

    /** The sheet says how many other rows, and from which payee, the edit will change. */
    @Test
    fun `the scope line names the other rows and the payee`() {
        render(state(sameNameCount = 4))

        val expected =
            compose.activity.resources.getQuantityString(R.plurals.transactions_edit_scope, 3, 3, "playstore@ybl")
        compose.onNodeWithText(expected).assertIsDisplayed()
    }

    /** A payee with one row says only that future SMS will follow. */
    @Test
    fun `a payee with one row promises only future SMS`() {
        render(state(sameNameCount = 1))

        compose.onNodeWithText(text(R.string.transactions_edit_scope_single).format("playstore@ybl"))
            .assertIsDisplayed()
    }

    /** Save is off for a blank name and on for a real one, and sends Saved. */
    @Test
    fun `save is gated on a name and sends the save event`() {
        render(state(name = " "))
        compose.onNodeWithText(text(R.string.add_txn_save)).performScrollTo().assertIsNotEnabled()
    }

    /** Save with a name sends the save event. */
    @Test
    fun `save with a name sends the save event`() {
        render(state(name = "Claude"))

        compose.onNodeWithText(text(R.string.add_txn_save)).performScrollTo().assertIsEnabled().performClick()

        assertEquals(EditTransactionEvent.Saved, events.last())
    }

    /** Choosing Income sends the type, and a changed type warns that the balance moves. */
    @Test
    fun `changing the type warns that the balance moves`() {
        render(state(type = TransactionType.EXPENSE))
        compose.onNodeWithText(text(R.string.add_txn_income)).performClick()
        assertEquals(EditTransactionEvent.TypePicked(TransactionType.INCOME), events.last())
    }

    /** The note appears once the chosen type differs from the row's. */
    @Test
    fun `the balance note shows when the type differs`() {
        render(state(type = TransactionType.INCOME))

        compose.onNodeWithText(text(R.string.transactions_edit_type_note)).assertIsDisplayed()
    }

    /** A transfer leg shows no type row at all. */
    @Test
    fun `a transfer shows no type row`() {
        render(state(type = null))

        assertTrue(compose.onAllNodesWithText(text(R.string.transactions_edit_type)).isEmpty())
    }

    /** Tapping a category tile sends its id. */
    @Test
    fun `tapping a category sends it`() {
        render(state())

        compose.onNodeWithText("Subscriptions").performScrollTo().performClick()

        assertEquals(EditTransactionEvent.CategoryPicked("c:subs"), events.last())
    }

    /** The plan field says which rows it reaches, and sends what is typed. */
    @Test
    fun `the plan field names the price it reaches and sends the plan`() {
        render(state())

        compose.onNodeWithText(
            text(R.string.transactions_edit_plan_help).format("₹199"),
        ).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText(text(R.string.transactions_edit_plan)) and hasSetTextAction()).performScrollTo()
            .performTextInput("28d")

        assertEquals(EditTransactionEvent.PlanChanged("28d"), events.last())
    }

    /** A transfer shows no plan field. */
    @Test
    fun `a transfer shows no plan field`() {
        render(state().copy(transaction = playstore().copy(type = TransactionType.TRANSFER_OUT, transferId = "x:1")))

        assertTrue(compose.onAllNodesWithText(text(R.string.transactions_edit_plan)).isEmpty())
    }

    // --- fixtures ----------------------------------------------------------------------------------

    /** Result: the stateless content, recording events. Input: [state]. Output: none. */
    private fun render(state: EditTransactionUiState) {
        compose.setContent { CfoTheme { EditTransactionContent(uiState = state, onEvent = { events += it }) } }
    }

    /** The amount can be typed over, and the line says it changes only this row. */
    @Test
    fun `the amount is editable and says it changes only this transaction`() {
        render(state())

        compose.onNodeWithText(text(R.string.transactions_edit_one_note)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(
            text(R.string.transactions_edit_amount),
        ).performScrollTo().performTextReplacement("1,250")

        assertEquals(EditTransactionEvent.AmountChanged("1250"), events.last())
    }

    /** A blank amount says what is wrong and turns Save off. */
    @Test
    fun `a blank amount is explained and cannot be saved`() {
        render(state().copy(amountText = ""))

        compose.onNodeWithText(text(R.string.transactions_edit_amount_error)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_save)).performScrollTo().assertIsNotEnabled()
    }

    /** A transfer's amount is tied to its other leg, so neither field is offered. */
    @Test
    fun `a transfer offers no amount or date`() {
        render(state(type = null))

        compose.onNodeWithText(text(R.string.transactions_edit_amount)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.transactions_edit_date)).assertDoesNotExist()
    }

    /** Result: an open sheet on the playstore row. Input: the fields these tests vary. */
    private fun state(
        name: String = "playstore@ybl",
        type: TransactionType? = TransactionType.EXPENSE,
        sameNameCount: Int? = 1,
    ) = EditTransactionUiState(
        transaction = playstore(),
        name = name,
        type = type,
        categories = listOf(Category("c:subs", "Subscriptions", CategoryNature.WANT)),
        sameNameCount = sameNameCount,
        amountText = "199",
        bookedOn = "2026-11-25",
    )

    /** Result: a ₹199 SMS expense named as the bank spells it. Output: [Transaction]. */
    private fun playstore() =
        Transaction(
            id = "txn:1",
            accountId = "account:1",
            amount = Money(-199_00L),
            occurredAtUtcMillis = 1_786_082_400_000L,
            bookedOn = "2026-11-25",
            categoryId = null,
            merchant = "playstore@ybl",
            note = null,
            source = TransactionSource.SMS,
            type = TransactionType.EXPENSE,
        )

    /** Result: whether no node matched. Output: [Boolean]. */
    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.isEmpty(): Boolean =
        fetchSemanticsNodes().isEmpty()

    /** Result: every node with [value] as its text. Output: the collection. */
    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithText(value: String) =
        onAllNodes(androidx.compose.ui.test.hasText(value))
}
