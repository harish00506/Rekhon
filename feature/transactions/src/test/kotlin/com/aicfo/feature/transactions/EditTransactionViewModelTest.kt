package com.aicfo.feature.transactions

import com.aicfo.core.common.AppError
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionSplit
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.MerchantEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * The edit sheet's ViewModel (FR-TXN-005; ARC-004).
 *
 * Why:  the ViewModel decides what an edit means — the name always, category and type only when
 *       changed — and that decision is what keeps a rename from flattening a payee's categories.
 * What: opening, counting, typing, the type lock on transfers and splits, saving and failing.
 * Result: every state the sheet can be in is pinned.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditTransactionViewModelTest {
    private val edits = FakeMerchantEditRepository(count = 4)
    private val transactions = FakeTransactionRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Opening fills the fields from the row and counts its payee's rows. */
    @Test
    fun `opening fills the fields and counts the payee's rows`() {
        transactions.setCategories(SUBS)
        val viewModel = EditTransactionViewModel(edits, transactions)

        viewModel.onEvent(EditTransactionEvent.Opened(playstore()))

        val state = viewModel.uiState.value
        assertEquals("playstore@ybl", state.name)
        assertEquals(TransactionType.EXPENSE, state.type)
        assertEquals(4, state.sameNameCount)
        assertEquals(3, state.otherRows)
        assertEquals(listOf(SUBS), state.categories)
    }

    /** A rename alone sends the name and nothing else. */
    @Test
    fun `a rename alone sends only the name`() {
        val viewModel = opened()

        viewModel.onEvent(EditTransactionEvent.NameChanged("  Claude "))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertEquals(listOf(MerchantEdit("txn:1", "Claude")), edits.applied)
        assertNull("the sheet closes on success", viewModel.uiState.value.transaction)
    }

    /** A changed category and type are sent with the name. */
    @Test
    fun `a changed category and type are sent`() {
        val viewModel = opened()

        viewModel.onEvent(EditTransactionEvent.NameChanged("Claude"))
        viewModel.onEvent(EditTransactionEvent.CategoryPicked(SUBS.id))
        viewModel.onEvent(EditTransactionEvent.TypePicked(TransactionType.INCOME))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertEquals(listOf(MerchantEdit("txn:1", "Claude", SUBS.id, TransactionType.INCOME)), edits.applied)
    }

    /** Tapping the chosen category again removes it, and that is sent; it used to be dropped as "unchanged". */
    @Test
    fun `a removed category is sent as removed`() {
        val viewModel = EditTransactionViewModel(edits, transactions)
        viewModel.onEvent(EditTransactionEvent.Opened(playstore().copy(categoryId = SUBS.id)))

        viewModel.onEvent(EditTransactionEvent.CategoryPicked(null))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertEquals(listOf(MerchantEdit("txn:1", "playstore@ybl", clearsCategory = true)), edits.applied)
    }

    /** A blank name cannot be saved. */
    @Test
    fun `a blank name cannot be saved`() {
        val viewModel = opened()

        viewModel.onEvent(EditTransactionEvent.NameChanged("  "))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertFalse(viewModel.uiState.value.canSave)
        assertTrue(edits.applied.isEmpty())
    }

    /** A failed save keeps the fields and shows the error code. */
    @Test
    fun `a failed save keeps the fields and shows the error`() {
        edits.failWith = AppError.Storage("IOException")
        val viewModel = opened()

        viewModel.onEvent(EditTransactionEvent.NameChanged("Claude"))
        viewModel.onEvent(EditTransactionEvent.Saved)

        val state = viewModel.uiState.value
        assertEquals("Claude", state.name)
        assertEquals("storage", state.errorCode)
        assertFalse(state.saving)
    }

    /** A transfer leg and a split parent offer no type, and a type event is ignored. */
    @Test
    fun `transfers and splits cannot change type`() {
        val transfer = playstore().copy(type = TransactionType.TRANSFER_OUT, transferId = "x:1")
        val split = playstore().copy(splits = listOf(TransactionSplit("s:1", "txn:1", Money(-199_00L))))
        assertNull(editableType(transfer))
        assertNull(editableType(split))
        assertEquals(TransactionType.INCOME, editableType(playstore().copy(type = TransactionType.INCOME)))

        val viewModel = EditTransactionViewModel(edits, transactions)
        viewModel.onEvent(EditTransactionEvent.Opened(transfer))
        viewModel.onEvent(EditTransactionEvent.TypePicked(TransactionType.INCOME))

        assertNull(viewModel.uiState.value.type)
        assertFalse(viewModel.uiState.value.typeEditable)
    }

    /** Dismissing closes the sheet and keeps the categories for next time. */
    @Test
    fun `dismissing closes the sheet and sends nothing`() {
        transactions.setCategories(SUBS)
        val viewModel = opened()

        viewModel.onEvent(EditTransactionEvent.Dismissed)

        assertNull(viewModel.uiState.value.transaction)
        assertEquals(listOf(SUBS), viewModel.uiState.value.categories)
        assertTrue(edits.applied.isEmpty())
    }

    /** A row edited alone reports no other rows. */
    @Test
    fun `a payee with one row reports no other rows`() {
        edits.count = 1
        assertEquals(0, opened().uiState.value.otherRows)
        assertEquals(0, EditTransactionUiState().otherRows)
    }

    /** The plan field opens with the row's tag and is sent only when it changed. */
    @Test
    fun `a plan is prefilled and sent only when changed`() {
        val viewModel = EditTransactionViewModel(edits, transactions)
        viewModel.onEvent(EditTransactionEvent.Opened(playstore().copy(recurringPlan = "Unlimited 28d")))
        assertEquals("Unlimited 28d", viewModel.uiState.value.plan)

        viewModel.onEvent(EditTransactionEvent.Saved)
        viewModel.onEvent(EditTransactionEvent.Opened(playstore()))
        viewModel.onEvent(EditTransactionEvent.PlanChanged(" ₹299 · 28 days "))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertEquals(listOf(null, "₹299 · 28 days"), edits.applied.map { it.plan })
    }

    /** Clearing a tagged plan sends an empty plan, which the repository reads as "untag". */
    @Test
    fun `clearing a plan sends an empty plan`() {
        val viewModel = EditTransactionViewModel(edits, transactions)
        viewModel.onEvent(EditTransactionEvent.Opened(playstore().copy(recurringPlan = "Unlimited 28d")))

        viewModel.onEvent(EditTransactionEvent.PlanChanged(""))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertEquals("", edits.applied.single().plan)
    }

    /** A transfer leg offers no plan. */
    @Test
    fun `a transfer offers no plan`() {
        val viewModel = EditTransactionViewModel(edits, transactions)
        viewModel.onEvent(
            EditTransactionEvent.Opened(playstore().copy(type = TransactionType.TRANSFER_OUT, transferId = "x:1")),
        )

        assertFalse(viewModel.uiState.value.planEditable)
        assertFalse(EditTransactionUiState().planEditable)
    }

    /** Opening shows the amount without a sign or commas, and the row's day. */
    @Test
    fun `opening fills the amount and the day`() {
        val state = opened().uiState.value

        assertEquals("199", state.amountText)
        assertEquals("2026-11-25", state.bookedOn)
    }

    /** A corrected amount and day are sent; an untouched pair is not (see the rename test). */
    @Test
    fun `a corrected amount and day are sent`() {
        val viewModel = opened()

        viewModel.onEvent(EditTransactionEvent.AmountChanged("19.90"))
        viewModel.onEvent(EditTransactionEvent.DateChanged("2026-11-24"))
        viewModel.onEvent(EditTransactionEvent.Saved)

        val sent = edits.applied.single()
        assertEquals(Money(19_90L), sent.amount)
        assertEquals(LocalDate.parse("2026-11-24"), sent.bookedOn)
    }

    /** An amount that is blank, zero or not a number cannot be saved. */
    @Test
    fun `an amount that is not above zero is not saved`() {
        listOf("", "0", "abc", "-5", "1.234").forEach { typed ->
            val viewModel = opened()
            viewModel.onEvent(EditTransactionEvent.AmountChanged(typed))
            assertFalse(typed, viewModel.uiState.value.canSave)
            viewModel.onEvent(EditTransactionEvent.Saved)
        }
        assertEquals(emptyList<MerchantEdit>(), edits.applied)
    }

    /** A row recorded with no payee can be corrected and saved without one. */
    @Test
    fun `an unnamed row can be saved without a name`() {
        val viewModel = EditTransactionViewModel(edits, transactions)
        viewModel.onEvent(EditTransactionEvent.Opened(playstore().copy(merchant = null)))
        viewModel.onEvent(EditTransactionEvent.AmountChanged("19"))
        viewModel.onEvent(EditTransactionEvent.Saved)

        assertEquals(listOf(MerchantEdit("txn:1", "", amount = Money(19_00L))), edits.applied)
    }

    /** Result: a ViewModel opened on the playstore row. Output: [EditTransactionViewModel]. */
    private fun opened(): EditTransactionViewModel =
        EditTransactionViewModel(edits, transactions).also {
            it.onEvent(EditTransactionEvent.Opened(playstore()))
        }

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

    private companion object {
        val SUBS = Category(id = "c:subs", name = "Subscriptions", nature = CategoryNature.WANT)
    }
}
