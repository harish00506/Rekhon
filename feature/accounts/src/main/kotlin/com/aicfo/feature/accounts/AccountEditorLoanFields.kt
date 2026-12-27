package com.aicfo.feature.accounts

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.component.fieldError

// The account editor's loan section (issue 6.2; FR-ACC-003).
//
// A file of its own rather than three more composables in `AccountEditorScreen.kt`, which was
// already at detekt's ceiling for functions in one file. The seam is a good one regardless: these
// three are the only composables in the module that know what a tenure or a basis point is, and the
// editor beside them stays about the fields all eleven types share.

/**
 * The loan's terms (issue 6.2; FR-ACC-003).
 *
 * Why:    shown only for `LOAN`, the argument [CardFields] makes for its own type. A sibling of
 *         that composable rather than a second branch inside it: the two sections share no field,
 *         and the day one of them grows a row the other must not have to be read to be sure.
 *
 *         **The first EMI is a full date, unlike a card's two day-of-month fields.** A card bills
 *         on the 5th of every month for ever; a loan's schedule is anchored — instalment 47 falls
 *         on a specific day of a specific year, and a day number alone cannot say which month the
 *         loan started in.
 *
 *         **The rate is typed in percent**, because that is what the sanction letter says. It
 *         becomes basis points in `toLoan` (MNY-002), once, at save.
 * Result: the composition. Input: [uiState], [onEvent]. Output: none.
 * Changelog: 2026-08-20 — Created for issue 6.2.
 *            2026-12-27 — The rate and tenure stack at a large font; the section title is a heading.
 */
@Composable
internal fun LoanFields(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    Text(
        text = stringResource(R.string.account_editor_loan_section),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { heading() },
    )
    LoanAmountField(
        R.string.account_editor_loan_principal,
        uiState.principalText,
        uiState,
        LoanField.PRINCIPAL,
        onEvent,
    )
    FieldPair(
        first = { LoanTermField(R.string.account_editor_loan_rate, uiState, LoanField.ANNUAL_RATE, onEvent) },
        second = { LoanTermField(R.string.account_editor_loan_tenure, uiState, LoanField.TENURE_MONTHS, onEvent) },
    )
    LoanDateAndOverride(uiState = uiState, onEvent = onEvent)
}

/**
 * The loan section's last two fields and the sentence explaining them.
 * Why:    split from [LoanFields] purely to stay inside the 40-line function limit (§21.6). The
 *         seam is the two terms every loan has against the one it may not — a lender's own EMI —
 *         and the prose that says why that one is optional (P-02).
 * Result: the composition. Input: [uiState], [onEvent]. Output: none.
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
@Composable
private fun LoanDateAndOverride(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    EditorFieldFrame(uiState, LoanField.FIRST_EMI_DATE) { error ->
        CfoDateField(
            isoDate = uiState.firstEmiDateText,
            label = stringResource(R.string.account_editor_loan_first_emi),
            error = error,
        ) { onEvent(AccountEditorEvent.LoanFieldChanged(LoanField.FIRST_EMI_DATE, it)) }
    }
    LoanAmountField(
        R.string.account_editor_loan_emi_override,
        uiState.emiOverrideText,
        uiState,
        LoanField.EMI_OVERRIDE,
        onEvent,
    )
    Text(
        text = stringResource(R.string.account_editor_loan_help),
        style = MaterialTheme.typography.bodySmall,
    )
}

/**
 * One rupee amount in the loan section.
 * Result: the field. Input: [label]; [value]; [uiState]; [field]; [onEvent]. Output: none.
 * Changelog: 2026-12-24 — Split from [LoanTermField], for the ₹ and the commas.
 */
@Composable
private fun LoanAmountField(
    @StringRes label: Int,
    value: String,
    uiState: AccountEditorUiState,
    field: LoanField,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    EditorFieldFrame(uiState, field) { error ->
        CfoAmountField(
            value = value,
            label = stringResource(label),
            onValueChange = { onEvent(AccountEditorEvent.LoanFieldChanged(field, it)) },
            error = error,
        )
    }
}

/**
 * The rate or the tenure.
 * Result: the field. Input: [label]; [uiState]; [field] — [LoanField.ANNUAL_RATE], or the tenure,
 *         which gets a plain number pad; [onEvent]. Output: none.
 * Changelog: 2026-08-20 — Created for issue 6.2.
 *            2026-12-24 — Shows its own problem; amounts moved to [LoanAmountField].
 *            2026-12-27 — The rate's keyboard goes on to the tenure; the tenure's closes.
 */
@Composable
private fun LoanTermField(
    @StringRes label: Int,
    uiState: AccountEditorUiState,
    field: LoanField,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    val isRate = field == LoanField.ANNUAL_RATE
    EditorFieldFrame(uiState, field) { error ->
        OutlinedTextField(
            value = if (isRate) uiState.annualRateText else uiState.tenureMonthsText,
            onValueChange = { onEvent(AccountEditorEvent.LoanFieldChanged(field, it)) },
            label = { Text(stringResource(label)) },
            isError = error != null,
            supportingText = fieldError(error),
            keyboardOptions = if (isRate) RateKeyboard else TenureKeyboard,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The rate: digits and a point, then on to the tenure. */
private val RateKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)

/** The tenure: the keyboard closes, because the date after it is picked, not typed. */
private val TenureKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
