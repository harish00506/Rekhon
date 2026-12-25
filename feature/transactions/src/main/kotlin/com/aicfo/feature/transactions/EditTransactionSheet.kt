package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.component.CfoSegmentedTabs
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import kotlin.math.abs

/**
 * The edit sheet: rename a payee and give it a category and a type (FR-TXN-005).
 *
 * Why:    a bottom sheet over the list, opened from the detail sheet, like the detail and filter
 *         sheets beside it, so editing never navigates away from the row the user was looking at.
 * Result: renders nothing while [uiState] has no transaction.
 * Input:  [uiState]; [onEvent] — every change goes up (ARC-004). Output: none.
 * Changelog: 2026-12-20 — Created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditTransactionSheet(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    if (uiState.transaction == null) return
    ModalBottomSheet(
        onDismissRequest = { onEvent(EditTransactionEvent.Dismissed) },
        // Skip the half-expanded stop: the keyboard opens on the name field at once.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        EditTransactionContent(uiState = uiState, onEvent = onEvent)
    }
}

/**
 * The sheet's content, stateless so a Compose test can render it without a bottom sheet.
 *
 * Why:    the order follows the screen-design moves: the title, the field the user came to change,
 *         then a meaning line saying how far the edit reaches, so a rename across the ledger is
 *         never a surprise. One filled button (Save); Cancel is text.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-20 — Created.
 *            2026-12-25 — The amount and the date.
 */
@Composable
internal fun EditTransactionContent(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        Text(text = stringResource(R.string.transactions_edit_title), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = uiState.name,
            onValueChange = { onEvent(EditTransactionEvent.NameChanged(it)) },
            label = { Text(stringResource(R.string.transactions_edit_name)) },
            singleLine = true,
            isError = !uiState.hasUsableName,
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        ScopeLine(uiState)
        AmountAndDate(uiState, onEvent)
        TypeRow(uiState, onEvent)
        CategoryRow(uiState, onEvent)
        PlanRow(uiState, onEvent)
        SaveActions(uiState, onEvent)
    }
}

/**
 * What was paid and on which day.
 * Why:    a mistyped amount could only be fixed by deleting the row and typing it again, which also
 *         lost its receipt, tags and goal link. The line under them says these two do not follow the
 *         payee, because the name above and the category below do.
 * Result: the fields, or nothing for a transfer, a split or a correction, whose amount is tied to
 *         another row. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-25 — Created.
 */
@Composable
private fun AmountAndDate(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    if (!uiState.typeEditable) return
    CfoAmountField(
        value = uiState.amountText,
        label = stringResource(R.string.transactions_edit_amount),
        onValueChange = { onEvent(EditTransactionEvent.AmountChanged(it)) },
        error = stringResource(R.string.transactions_edit_amount_error).takeIf { uiState.amount == null },
    )
    CfoDateField(isoDate = uiState.bookedOn, label = stringResource(R.string.transactions_edit_date)) {
        onEvent(EditTransactionEvent.DateChanged(it))
    }
    Text(
        text = stringResource(R.string.transactions_edit_one_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The error line, if any, then Save (the one filled button) and Cancel (text).
 * Why:    split from [EditTransactionContent] at detekt's 40-line limit; the actions are one unit.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-20 — Created.
 */
@Composable
private fun SaveActions(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    uiState.errorCode?.let { code ->
        Text(
            text = stringResource(TransactionLabels.errorMessage(code)),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    CfoButton(
        text = stringResource(R.string.add_txn_save),
        onClick = { onEvent(EditTransactionEvent.Saved) },
        enabled = uiState.canSave,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(onClick = { onEvent(EditTransactionEvent.Dismissed) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.add_txn_cancel))
    }
}

/**
 * The meaning line under the name: how many other rows, the recurring series and future SMS follow.
 * Why:    P-02 — the edit's reach is shown before the user saves, not discovered after.
 * Result: the line, or nothing for a row with no payee name. Input: [uiState]. Output: none.
 * Changelog: 2026-12-20 — Created.
 */
@Composable
private fun ScopeLine(uiState: EditTransactionUiState) {
    val original = uiState.transaction?.merchant?.takeIf { it.isNotBlank() } ?: return
    val text =
        if (uiState.otherRows > 0) {
            pluralStringResource(R.plurals.transactions_edit_scope, uiState.otherRows, uiState.otherRows, original)
        } else {
            stringResource(R.string.transactions_edit_scope_single, original)
        }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Expense or income, for a row whose type may change.
 * Why:    hidden for a transfer leg or a split parent, which keep their type (see `editableType`).
 *         Changing the type moves the balance, so a note says so when the choice differs.
 * Result: the row, or nothing. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-20 — Created.
 */
@Composable
private fun TypeRow(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    val type = uiState.type ?: return
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        Text(text = stringResource(R.string.transactions_edit_type), style = MaterialTheme.typography.titleSmall)
        CfoSegmentedTabs(
            labels = listOf(stringResource(R.string.add_txn_expense), stringResource(R.string.add_txn_income)),
            selectedIndex = EDITABLE_TYPES.indexOf(type),
            onSelect = { index -> onEvent(EditTransactionEvent.TypePicked(EDITABLE_TYPES[index])) },
        )
        if (type != uiState.transaction?.type) {
            Text(
                text = stringResource(R.string.transactions_edit_type_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The category tiles, shared with the add screen.
 * Result: the row, or nothing when the profile has no categories. Input: [uiState]; [onEvent].
 * Output: none.
 * Changelog: 2026-12-20 — Created.
 */
@Composable
private fun CategoryRow(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    if (uiState.categories.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        Text(text = stringResource(R.string.transactions_edit_category), style = MaterialTheme.typography.titleSmall)
        CategoryTileGrid(
            categories = uiState.categories,
            selectedId = uiState.categoryId,
            onSelect = { id -> onEvent(EditTransactionEvent.CategoryPicked(id)) },
        )
    }
}

/**
 * The recharge plan field, with a line saying which rows it reaches.
 * Why:    one payee can carry several recurring costs (Jio's 28- and 84-day plans, and add-ons).
 *         The detector splits them by price on its own; this field is the user's override, and it
 *         reaches every row of the payee at this exact amount, which the help line says before Save.
 *         The amount goes through `maskedWholeAmount`, so it honours Hide amounts.
 * Result: the row, or nothing for a transfer. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-20 — Created.
 */
@Composable
private fun PlanRow(
    uiState: EditTransactionUiState,
    onEvent: (EditTransactionEvent) -> Unit,
) {
    val transaction = uiState.transaction?.takeIf { uiState.planEditable } ?: return
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        OutlinedTextField(
            value = uiState.plan,
            onValueChange = { onEvent(EditTransactionEvent.PlanChanged(it)) },
            label = { Text(stringResource(R.string.transactions_edit_plan)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text =
                stringResource(
                    R.string.transactions_edit_plan_help,
                    maskedWholeAmount(uiState.amount ?: Money(abs(transaction.amount.minor))),
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The two types the sheet offers, in the order the tabs show them. */
private val EDITABLE_TYPES = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
