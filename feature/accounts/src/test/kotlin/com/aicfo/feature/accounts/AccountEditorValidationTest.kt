package com.aicfo.feature.accounts

import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Which field is wrong, and what a changed balance will do (UX review 2026-12-24).
 * Changelog: 2026-12-24 — Created.
 */
class AccountEditorValidationTest {
    private val card =
        AccountEditorUiState(
            name = "Test",
            type = AccountType.CREDIT_CARD,
            creditLimitText = "200000",
            statementDayText = "5",
            dueDayText = "25",
        )
    private val loan =
        AccountEditorUiState(
            name = "Test",
            type = AccountType.LOAN,
            principalText = "3000000",
            annualRateText = "8.5",
            tenureMonthsText = "240",
            firstEmiDateText = "2026-09-05",
        )

    @Test
    fun `complete sections and wholly blank ones have no problems`() {
        listOf(
            card,
            loan,
            AccountEditorUiState(name = "Test", type = AccountType.CREDIT_CARD),
            AccountEditorUiState(name = "Test", type = AccountType.LOAN),
            AccountEditorUiState(name = "Test", type = AccountType.BANK),
        ).forEach { assertEquals(emptyMap<EditorField, FieldProblem>(), it.findProblems()) }
    }

    @Test
    fun `each card field names its own problem`() {
        mapOf(
            card.copy(creditLimitText = "0") to (CardField.LIMIT to FieldProblem.AMOUNT),
            card.copy(statementDayText = "32") to (CardField.STATEMENT_DAY to FieldProblem.DAY),
            card.copy(dueDayText = "0") to (CardField.DUE_DAY to FieldProblem.DAY),
            card.copy(lastStatementText = "x") to (CardField.LAST_STATEMENT to FieldProblem.AMOUNT),
            card.copy(minimumDueText = "-1") to (CardField.MINIMUM_DUE to FieldProblem.AMOUNT),
            card.copy(aprText = "x") to (CardField.APR to FieldProblem.RATE),
        ).forEach { (state, expected) -> assertEquals(mapOf(expected), state.findProblems()) }
    }

    @Test
    fun `each loan field names its own problem`() {
        mapOf(
            loan.copy(principalText = "-5") to (LoanField.PRINCIPAL to FieldProblem.AMOUNT),
            loan.copy(annualRateText = "x") to (LoanField.ANNUAL_RATE to FieldProblem.RATE),
            loan.copy(tenureMonthsText = "601") to (LoanField.TENURE_MONTHS to FieldProblem.MONTHS),
            loan.copy(firstEmiDateText = "") to (LoanField.FIRST_EMI_DATE to FieldProblem.MISSING),
            loan.copy(emiOverrideText = "0") to (LoanField.EMI_OVERRIDE to FieldProblem.AMOUNT),
        ).forEach { (state, expected) -> assertEquals(mapOf(expected), state.findProblems()) }
    }

    @Test
    fun `a loan with only an EMI typed counts as started`() {
        val started = AccountEditorUiState(name = "Loan", type = AccountType.LOAN, emiOverrideText = "26000")
        val found = started.findProblems()

        assertEquals(LoanField.PRINCIPAL, found.keys.first())
    }

    @Test
    fun `terms typed for another type are not checked`() {
        assertEquals(
            emptyMap<EditorField, FieldProblem>(),
            card.copy(type = AccountType.BANK, dueDayText = "99").findProblems(),
        )
    }

    @Test
    fun `the balance change is signed, and absent when nothing would change`() {
        val bank = AccountEditorUiState(id = "a", loadedBalance = Money(1_000_00L), openingBalanceText = "500")
        val owed = bank.copy(type = AccountType.CREDIT_CARD, loadedBalance = Money(-1_000_00L))

        assertEquals(Money(-500_00L), bank.balanceChange())
        assertEquals("owing less is a gain", Money(500_00L), owed.balanceChange())
        assertNull(bank.copy(openingBalanceText = "1000").balanceChange())
        assertNull(bank.copy(openingBalanceText = "").balanceChange())
        assertNull(bank.copy(openingBalanceText = "abc").balanceChange())
        assertNull("a new account has nothing to change", bank.copy(id = null, loadedBalance = null).balanceChange())
    }
}
