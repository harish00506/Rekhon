package com.aicfo.feature.accounts

import androidx.lifecycle.SavedStateHandle
import com.aicfo.core.common.AppError
import com.aicfo.core.common.FakeClock
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * What Save does when the card or loan section is not right (UX review 2026-12-24).
 *
 * Why:    the account used to be written before its terms were checked, so a forgotten statement day
 *         left an account behind and the corrected Save made a second one, doubling the debt.
 * Result: a refused form writes nothing, and one form never makes two accounts.
 * Changelog: 2026-12-24 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountEditorSaveTest {
    private val repository = FakeAccountRepository()
    private val cards = FakeCreditCardRepository()
    private val loans = FakeLoanRepository()
    private val clock = FakeClock()
    private val viewModel by lazy {
        AccountEditorViewModel(repository, cards, loans, clock, SavedStateHandle(), FakeDemoModeRepository())
    }

    /** Input: none. Output: pins `viewModelScope` to a test dispatcher so writes run inline. */
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    /** Input: none. Output: releases the main dispatcher between tests. */
    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a card with no statement day writes nothing, and the corrected Save makes one account`() =
        runTest {
            start(AccountType.CREDIT_CARD, owed = "18240")
            card(CardField.LIMIT, "200000")
            card(CardField.DUE_DAY, "25")

            viewModel.onEvent(AccountEditorEvent.Save)

            assertEquals(emptyList<Any>(), accounts())
            assertEquals(mapOf(CardField.STATEMENT_DAY to FieldProblem.MISSING), viewModel.uiState.value.problems)

            card(CardField.STATEMENT_DAY, "5")
            viewModel.onEvent(AccountEditorEvent.Save)

            assertTrue(viewModel.uiState.value.isSaved)
            assertEquals(Money(-18_240_00L), accounts().single().balance)
            assertEquals(1, cards.saved.size)
        }

    /** Save used to say it was stored and keep the old terms. Changelog: 2027-01-02 — Created. */
    @Test
    fun `emptying a card's details removes them`() =
        runTest {
            val fields = mapOf(CardField.LIMIT to "200000", CardField.STATEMENT_DAY to "5", CardField.DUE_DAY to "25")
            start(AccountType.CREDIT_CARD, owed = "18240")
            fields.forEach { (field, value) -> card(field, value) }
            viewModel.onEvent(AccountEditorEvent.Save)
            assertEquals(1, cards.saved.size)

            fields.keys.forEach { card(it, "") }
            viewModel.onEvent(AccountEditorEvent.Save)

            assertTrue(cards.saved.isEmpty())
            assertEquals(1, accounts().size)
        }

    /** An empty section may be a failed read rather than the user's answer. Changelog: 2027-01-02 — Created. */
    @Test
    fun `details that could not be read are not removed by a save`() =
        runTest {
            start(AccountType.CREDIT_CARD, owed = "18240")
            mapOf(CardField.LIMIT to "200000", CardField.STATEMENT_DAY to "5", CardField.DUE_DAY to "25")
                .forEach { (field, value) -> card(field, value) }
            viewModel.onEvent(AccountEditorEvent.Save)
            cards.failOnFind = AppError.NotFound
            val handle = SavedStateHandle(mapOf(AccountEditorViewModel.ACCOUNT_ID_KEY to accounts().single().id))
            val reopened = AccountEditorViewModel(repository, cards, loans, clock, handle, FakeDemoModeRepository())

            reopened.onEvent(AccountEditorEvent.Save)

            assertTrue(reopened.uiState.value.isSaved)
            assertEquals(1, cards.saved.size)
        }

    /** As the card above. Changelog: 2027-01-02 — Created. */
    @Test
    fun `emptying a loan's details removes them`() =
        runTest {
            val fields =
                mapOf(
                    LoanField.PRINCIPAL to "500000",
                    LoanField.ANNUAL_RATE to "9",
                    LoanField.TENURE_MONTHS to "60",
                    LoanField.FIRST_EMI_DATE to "2026-01-05",
                )
            start(AccountType.LOAN, owed = "400000")
            fields.forEach { (field, value) -> loan(field, value) }
            viewModel.onEvent(AccountEditorEvent.Save)
            assertEquals(1, loans.saved.size)

            fields.keys.forEach { loan(it, "") }
            viewModel.onEvent(AccountEditorEvent.Save)

            assertTrue(loans.saved.isEmpty())
        }

    @Test
    fun `a half-filled loan is refused rather than saved without its terms`() =
        runTest {
            start(AccountType.LOAN, owed = "3000000")
            loan(LoanField.PRINCIPAL, "3000000")

            viewModel.onEvent(AccountEditorEvent.Save)

            assertFalse(viewModel.uiState.value.isSaved)
            assertEquals(emptyList<Any>(), accounts())
            assertEquals(
                listOf(LoanField.ANNUAL_RATE, LoanField.TENURE_MONTHS, LoanField.FIRST_EMI_DATE),
                viewModel.uiState.value.problems.keys.toList(),
            )
        }

    @Test
    fun `an EMI too small to repay the loan is shown on its field, and saving again updates the account`() =
        runTest {
            start(AccountType.LOAN, owed = "3000000")
            loan(LoanField.PRINCIPAL, "3000000")
            loan(LoanField.ANNUAL_RATE, "8.5")
            loan(LoanField.TENURE_MONTHS, "240")
            loan(LoanField.FIRST_EMI_DATE, "2026-09-05")
            loan(LoanField.EMI_OVERRIDE, "100")

            viewModel.onEvent(AccountEditorEvent.Save)

            val refused = viewModel.uiState.value
            assertEquals(mapOf(LoanField.EMI_OVERRIDE to FieldProblem.EMI_TOO_LOW), refused.problems)
            assertTrue("the account exists now, so this is an edit", refused.isEditing)
            assertNull("the balance did not change", refused.balanceChange())

            loan(LoanField.EMI_OVERRIDE, "")
            viewModel.onEvent(AccountEditorEvent.Save)

            assertTrue(viewModel.uiState.value.isSaved)
            assertEquals(1, accounts().size)
            assertEquals("the balance is not sent twice", listOf<Money?>(null), repository.updatedBalances)
            assertEquals(1, loans.saved.size)
        }

    @Test
    fun `editing a field clears its own problem and leaves the others`() =
        runTest {
            start(AccountType.CREDIT_CARD, owed = "0")
            card(CardField.LIMIT, "200000")
            viewModel.onEvent(AccountEditorEvent.Save)

            card(CardField.DUE_DAY, "25")
            assertEquals(setOf(CardField.STATEMENT_DAY), viewModel.uiState.value.problems.keys)

            card(CardField.STATEMENT_DAY, "5")
            assertTrue(viewModel.uiState.value.problems.isEmpty())
            assertNull(viewModel.uiState.value.errorCode)
        }

    @Test
    fun `each refused Save counts, so the form scrolls to the problem again`() =
        runTest {
            start(AccountType.BANK, owed = "abc")

            repeat(2) { viewModel.onEvent(AccountEditorEvent.Save) }

            assertEquals(2, viewModel.uiState.value.saveAttempts)
            assertEquals(mapOf(BalanceField to FieldProblem.AMOUNT), viewModel.uiState.value.problems)
        }

    @Test
    fun `a new balance is today's unless another day is chosen`() =
        runTest {
            start(AccountType.BANK, owed = "50000")
            assertEquals(clock.today().toString(), viewModel.uiState.value.balanceDateText)
            val earlier = clock.today().minusDays(3).toString()

            viewModel.onEvent(AccountEditorEvent.BalanceDateChanged(earlier))
            viewModel.onEvent(AccountEditorEvent.Save)

            assertEquals(earlier, repository.createdDrafts.single().statedOnIsoDate)
        }

    @Test
    fun `Save with no name points at the name instead of doing nothing`() =
        runTest {
            viewModel.onEvent(AccountEditorEvent.Save)

            assertEquals(mapOf(NameField to FieldProblem.MISSING), viewModel.uiState.value.problems)
            assertEquals(emptyList<Any>(), accounts())

            viewModel.onEvent(AccountEditorEvent.NameChanged("HDFC"))
            assertTrue(viewModel.uiState.value.problems.isEmpty())
        }

    @Test
    fun `leaving asks only after something was typed`() =
        runTest {
            assertFalse(viewModel.uiState.value.hasUnsavedEdits)
            viewModel.onEvent(AccountEditorEvent.Save)
            assertFalse("a refused Save is not an edit", viewModel.uiState.value.hasUnsavedEdits)

            viewModel.onEvent(AccountEditorEvent.NameChanged("H"))

            assertTrue(viewModel.uiState.value.hasUnsavedEdits)
        }

    /** Result: the accounts stored so far. Input: none. Output: the list. */
    private suspend fun accounts() = repository.observeAccounts(includeArchived = true).first()

    /** Names the account and sets its type and balance. Input: [type]; [owed]. Output: none. */
    private fun start(
        type: AccountType,
        owed: String,
    ) {
        viewModel.onEvent(AccountEditorEvent.NameChanged("Test"))
        viewModel.onEvent(AccountEditorEvent.TypeChanged(type))
        viewModel.onEvent(AccountEditorEvent.OpeningBalanceChanged(owed))
    }

    /** Types into a card field. Input: [field]; [value]. Output: none. */
    private fun card(
        field: CardField,
        value: String,
    ) = viewModel.onEvent(AccountEditorEvent.CardFieldChanged(field, value))

    /** Types into a loan field. Input: [field]; [value]. Output: none. */
    private fun loan(
        field: LoanField,
        value: String,
    ) = viewModel.onEvent(AccountEditorEvent.LoanFieldChanged(field, value))
}
