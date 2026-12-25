package com.aicfo.feature.accounts

import androidx.annotation.StringRes
import com.aicfo.core.common.AppError
import com.aicfo.core.model.Account
import com.aicfo.core.model.FIRST_DAY_OF_MONTH
import com.aicfo.core.model.LAST_DAY_OF_MONTH
import com.aicfo.core.model.MAX_TENURE_MONTHS
import com.aicfo.core.model.MIN_TENURE_MONTHS
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter

/**
 * A field of the account editor that can be wrong.
 * Why:    one key type for the balance, the card terms and the loan terms, so a problem names the
 *         field it belongs to and the screen can show it there (UX review 2026-12-24, Proximity).
 * Result: [NameField], [BalanceField], a [CardField] or a [LoanField]. Changelog: 2026-12-24 — Created.
 */
sealed interface EditorField

/** The account's name, the one field every account needs. */
data object NameField : EditorField

/** The "Current balance" or "How much do you owe?" field. */
data object BalanceField : EditorField

/**
 * What is wrong with one field, as the sentence that says how to fix it.
 * Input:  [message] — the string resource. Changelog: 2026-12-24 — Created.
 */
enum class FieldProblem(
    @StringRes val message: Int,
) {
    /** Blank, while the section it belongs to was started. */
    MISSING(R.string.account_editor_problem_missing),

    /** Not an amount the app can hold exactly, or not one that makes sense here. */
    AMOUNT(R.string.account_editor_problem_amount),

    /** Not a day of the month. */
    DAY(R.string.account_editor_problem_day),

    /** Not a percentage. */
    RATE(R.string.account_editor_problem_rate),

    /** Not a loan length the schedule can run for. */
    MONTHS(R.string.account_editor_problem_months),

    /** An EMI that never pays the loan off. */
    EMI_TOO_LOW(R.string.account_editor_problem_emi),
}

/**
 * Every problem on the form, in the order the fields appear.
 * Why:    Save checks the whole form at once and before writing, so one tap shows everything that
 *         needs fixing and nothing is stored half done.
 * Result: empty when the form can be saved. A wholly blank card or loan section is fine: "no terms
 *         yet" is a supported state.
 * Input:  the receiver. Output: an ordered map. Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.findProblems(): Map<EditorField, FieldProblem> {
    val found =
        buildList {
            add(NameField to FieldProblem.MISSING.takeIf { name.isBlank() })
            add(BalanceField to FieldProblem.AMOUNT.takeIf { parsedOpeningBalance() == null })
            if (showsCardFields && (hasCardTerms || hasPartialCardTerms)) addAll(cardProblems())
            if (showsLoanFields && hasLoanInput) addAll(loanProblems())
        }
    return found.mapNotNull { (field, problem) -> problem?.let { field to it } }.toMap()
}

/** Result: each card field with its problem, or `null`. Input: the receiver. Output: pairs. */
private fun AccountEditorUiState.cardProblems(): List<Pair<EditorField, FieldProblem?>> =
    listOf(
        CardField.LIMIT to required(creditLimitText, FieldProblem.AMOUNT, ::isPositiveAmount),
        CardField.STATEMENT_DAY to required(statementDayText, FieldProblem.DAY, ::isDayOfMonth),
        CardField.DUE_DAY to required(dueDayText, FieldProblem.DAY, ::isDayOfMonth),
        CardField.LAST_STATEMENT to
            optional(lastStatementText, FieldProblem.AMOUNT) { MoneyFormatter.parse(it) != null },
        CardField.MINIMUM_DUE to
            optional(minimumDueText, FieldProblem.AMOUNT) { text ->
                MoneyFormatter.parse(text)?.let { it >= Money.ZERO } ?: false
            },
        CardField.APR to optional(aprText, FieldProblem.RATE) { parseRateBps(it) != null },
    )

/** Result: each loan field with its problem, or `null`. Input: the receiver. Output: pairs. */
private fun AccountEditorUiState.loanProblems(): List<Pair<EditorField, FieldProblem?>> =
    listOf(
        LoanField.PRINCIPAL to required(principalText, FieldProblem.AMOUNT, ::isPositiveAmount),
        LoanField.ANNUAL_RATE to required(annualRateText, FieldProblem.RATE) { parseRateBps(it) != null },
        LoanField.TENURE_MONTHS to
            required(tenureMonthsText, FieldProblem.MONTHS) { text ->
                text.trim().toIntOrNull()?.let { it in MIN_TENURE_MONTHS..MAX_TENURE_MONTHS } ?: false
            },
        // Picked from a calendar, so it can be missing but never malformed.
        LoanField.FIRST_EMI_DATE to required(firstEmiDateText, FieldProblem.MISSING) { true },
        LoanField.EMI_OVERRIDE to optional(emiOverrideText, FieldProblem.AMOUNT, ::isPositiveAmount),
    )

/** Result: missing, [problem], or `null` when fine. Input: [text]; [problem]; [isValid]. */
private fun required(
    text: String,
    problem: FieldProblem,
    isValid: (String) -> Boolean,
): FieldProblem? = if (text.isBlank()) FieldProblem.MISSING else optional(text, problem, isValid)

/** Result: [problem], or `null` when [text] is blank or valid. Input: [text]; [problem]; [isValid]. */
private fun optional(
    text: String,
    problem: FieldProblem,
    isValid: (String) -> Boolean,
): FieldProblem? = problem.takeUnless { text.isBlank() || isValid(text) }

/** Result: whether [text] is an amount above zero. Input: [text]. Output: [Boolean]. */
private fun isPositiveAmount(text: String): Boolean = MoneyFormatter.parse(text)?.let { it > Money.ZERO } ?: false

/** Result: whether [text] is a day from 1 to 31. Input: [text]. Output: [Boolean]. */
private fun isDayOfMonth(text: String): Boolean =
    text.trim().toIntOrNull()?.let { it in FIRST_DAY_OF_MONTH..LAST_DAY_OF_MONTH } ?: false

/**
 * The form after a Save it refused.
 * Result: the problems on their fields, and one more attempt so the screen scrolls to the first.
 * Input:  the receiver; [found]. Output: [AccountEditorUiState]. Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.refused(found: Map<EditorField, FieldProblem>): AccountEditorUiState =
    copy(
        isSaving = false,
        problems = found,
        errorCode = AccountEditorViewModel.VALIDATION_ERROR_CODE,
        saveAttempts = saveAttempts + 1,
    )

/**
 * The form after [field] was edited: its problem goes, because the user is fixing it.
 * Result: the state; the error goes too with the last problem. Input: the receiver; [field].
 * Output: [AccountEditorUiState]. Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.without(field: EditorField): AccountEditorUiState {
    if (field !in problems) return this
    val left = problems - field
    return copy(problems = left, errorCode = errorCode.takeIf { left.isNotEmpty() })
}

/**
 * The form when the account was stored but its card or loan terms were refused.
 * Why:    the account exists now, so the form becomes an edit of it: the next Save updates it. The one
 *         refusal the form cannot see for itself is an EMI too small to ever repay the loan, which only
 *         the loan engine works out.
 * Result: the state, with the problem on the EMI field when that is the cause.
 * Input:  the receiver; [saved]; [error]. Output: [AccountEditorUiState].
 * Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.savedWithoutTerms(
    saved: Account,
    error: AppError,
): AccountEditorUiState {
    val editing =
        copy(
            id = saved.id,
            loadedBalance = saved.balance,
            hasMovement = saved.balance != saved.openingBalance,
        )
    val emiRefused = error is AppError.Validation && showsLoanFields && emiOverrideText.isNotBlank()
    return if (emiRefused) {
        editing.refused(mapOf(LoanField.EMI_OVERRIDE to FieldProblem.EMI_TOO_LOW))
    } else {
        editing.copy(isSaving = false, errorCode = error.code, saveAttempts = saveAttempts + 1)
    }
}
