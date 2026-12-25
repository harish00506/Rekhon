package com.aicfo.feature.accounts

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.fieldError
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The credit-card terms (issue 6.1; FR-ACC-002).
 *
 * Why:    shown only for `CREDIT_CARD`, because a limit and a statement day mean nothing on a
 *         savings account.
 *
 *         **The two days are separate fields rather than a date picker.** FR-ACC-002 stores days,
 *         not dates: a card bills on the 5th every month, and asking for a date would make the user
 *         answer a question about one particular month.
 * Result: the composition. Input: [uiState], [onEvent]. Output: none.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 *            2026-09-17 — The APR field (card APR follow-up to 7.5).
 *            2026-12-24 — Moved to its own file; each field shows its own problem.
 */
@Composable
internal fun CardFields(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    Text(
        text = stringResource(R.string.account_editor_card_section),
        style = MaterialTheme.typography.titleSmall,
    )
    CardAmountField(R.string.account_editor_card_limit, uiState, CardField.LIMIT, onEvent)
    Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        Box(Modifier.weight(1f)) {
            CardNumberField(R.string.account_editor_card_statement_day, uiState, CardField.STATEMENT_DAY, onEvent)
        }
        Box(Modifier.weight(1f)) {
            CardNumberField(R.string.account_editor_card_due_day, uiState, CardField.DUE_DAY, onEvent)
        }
    }
    CardAmountField(R.string.account_editor_card_last_statement, uiState, CardField.LAST_STATEMENT, onEvent)
    CardAmountField(R.string.account_editor_card_minimum_due, uiState, CardField.MINIMUM_DUE, onEvent)
    // The rate the order-of-operations screen ranks the card by (7.5). Percent, with a decimal pad —
    // Indian card APRs are quoted like "42.5".
    CardNumberField(R.string.account_editor_card_apr, uiState, CardField.APR, onEvent, KeyboardType.Decimal)
    // P-02: the user should know why three of these are asked for together and two are not.
    Text(
        text = stringResource(R.string.account_editor_card_help),
        style = MaterialTheme.typography.bodySmall,
    )
}

/**
 * One rupee amount in the card section.
 * Result: the field. Input: [label]; [uiState]; [field]; [onEvent]. Output: none.
 * Changelog: 2026-12-24 — Split from the one card field, for the ₹ and the commas.
 */
@Composable
private fun CardAmountField(
    @StringRes label: Int,
    uiState: AccountEditorUiState,
    field: CardField,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    EditorFieldFrame(uiState, field) { error ->
        CfoAmountField(
            value = uiState.cardText(field),
            label = stringResource(label),
            onValueChange = { onEvent(AccountEditorEvent.CardFieldChanged(field, it)) },
            error = error,
        )
    }
}

/**
 * One day or rate in the card section.
 * Result: the field. Input: [label]; [uiState]; [field]; [onEvent]; [keyboard] — whole numbers unless
 *         told otherwise. Output: none.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 *            2026-12-24 — Shows its own problem; amounts moved to [CardAmountField].
 */
@Composable
private fun CardNumberField(
    @StringRes label: Int,
    uiState: AccountEditorUiState,
    field: CardField,
    onEvent: (AccountEditorEvent) -> Unit,
    keyboard: KeyboardType = KeyboardType.Number,
) {
    EditorFieldFrame(uiState, field) { error ->
        OutlinedTextField(
            value = uiState.cardText(field),
            onValueChange = { onEvent(AccountEditorEvent.CardFieldChanged(field, it)) },
            label = { Text(stringResource(label)) },
            isError = error != null,
            supportingText = fieldError(error),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Result: what is typed in [field]. Input: the receiver; [field]. Output: [String]. */
private fun AccountEditorUiState.cardText(field: CardField): String =
    when (field) {
        CardField.LIMIT -> creditLimitText
        CardField.STATEMENT_DAY -> statementDayText
        CardField.DUE_DAY -> dueDayText
        CardField.LAST_STATEMENT -> lastStatementText
        CardField.MINIMUM_DUE -> minimumDueText
        CardField.APR -> aprText
    }
