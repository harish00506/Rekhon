package com.aicfo.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.aicfo.core.designsystem.component.CfoCategoryIcons
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A ledger row's category: its name and its picture (2026-12-25).
 * Why:    every row wore the same shop icon and a row with a merchant never said its category.
 * Result: the name shows once, never twice, and the picture follows the category.
 * Changelog: 2026-12-25 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class TransactionRowFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val names = RowNames(categories = mapOf(FUEL to "Fuel", OTHER to "Zzz"))

    @Test
    fun `a row named after its merchant says its category underneath`() {
        show(transaction { copy(merchant = "Indian Oil", categoryId = FUEL) })

        compose.onNodeWithText("Indian Oil").assertIsDisplayed()
        compose.onNodeWithText("Fuel").assertIsDisplayed()
    }

    @Test
    fun `a row already named after its category does not repeat it`() {
        show(transaction { copy(note = null, merchant = null, categoryId = FUEL) })

        compose.onAllNodesWithText("Fuel", substring = true).assertCountEquals(1)
    }

    @Test
    fun `the category comes before where the row came from`() {
        show(transaction { copy(merchant = "Indian Oil", categoryId = FUEL, source = TransactionSource.IMPORT) })

        val source = compose.activity.getString(R.string.transactions_source_import)
        compose.onNodeWithText("Fuel, $source").assertIsDisplayed()
    }

    @Test
    fun `the picture follows the category, and falls back to a shop`() {
        assertEquals(CfoCategoryIcons.Fuel, names.iconOf(transaction { copy(categoryId = FUEL) }))
        assertEquals(CfoIcons.Merchant, names.iconOf(transaction { copy(categoryId = OTHER) }))
        assertEquals(CfoIcons.Merchant, names.iconOf(transaction { copy(categoryId = null) }))
        assertEquals("a category that is gone", null, names.categoryOf(transaction { copy(categoryId = "gone") }))
    }

    /** Result: the one row under the theme. Input: [transaction]. Output: none. */
    private fun show(transaction: Transaction) {
        compose.setContent {
            CfoTheme { ListRow(row = TransactionRow.Single(transaction), names = names, onDelete = {}) }
        }
    }

    private companion object {
        const val FUEL = "local:category:fuel"
        const val OTHER = "local:category:3f2a9c"
    }
}
