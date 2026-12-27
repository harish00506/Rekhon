package com.aicfo.feature.accounts

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money

/**
 * The balance field, the sentence under it, and what changing it will do.
 * Why:    the three belong together: the amount, what it means, and its consequence (P-02).
 *         Split from `AccountEditorScreen.kt` on 2026-12-24.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-24 — Created from `EditorFields` for the UX review.
 *            2026-12-27 — The sentence sits directly under the field.
 */
@Composable
internal fun BalanceField(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    // One block, so the sentence sits nearer its own field than the next one.
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
        EditorFieldFrame(uiState, BalanceField) { error ->
            CfoAmountField(
                value = uiState.openingBalanceText,
                label = stringResource(balanceLabel(uiState.type)),
                onValueChange = { onEvent(AccountEditorEvent.OpeningBalanceChanged(it)) },
                error = error,
            )
        }
        Text(
            text = stringResource(balanceHelp(uiState.type, uiState.isEditing)),
            style = MaterialTheme.typography.bodySmall,
        )
        uiState.balanceChange()?.let { BalanceChangeNote(uiState, it) }
    }
    if (uiState.showsBalanceDate) {
        CfoDateField(
            isoDate = uiState.balanceDateText,
            label = stringResource(R.string.account_editor_balance_date),
            latestIsoDate = uiState.todayIsoDate,
        ) { onEvent(AccountEditorEvent.BalanceDateChanged(it)) }
    }
}

/**
 * What saving the typed balance will do, before it is saved.
 * Why:    P-02 — an adjustment is a permanent row in the user's transactions, so its size is shown
 *         first. An account nothing has moved yet is only corrected, and the note says that instead.
 * Result: one sentence, after what is owed for a debt. Input: [uiState]; [change] — signed.
 * Output: none.
 * Changelog: 2026-12-24 — Created. 2026-12-25 — A debt says what is owed before and after.
 */
@Composable
private fun BalanceChangeNote(
    uiState: AccountEditorUiState,
    change: Money,
) {
    val held = uiState.loadedBalance
    if (uiState.type.isLiability && held != null) {
        OwedChange(before = uiState.type.signed(held), less = change)
    }
    val signed = (if (change > Money.ZERO) "+" else "") + maskedAmount(change)
    Text(
        text =
            when {
                !uiState.hasMovement -> stringResource(R.string.account_editor_change_corrects)
                // The debt sentence above already gives the size, in words that need no sign.
                uiState.type.isLiability -> stringResource(R.string.accounts_reconcile_explain)
                else -> stringResource(R.string.account_editor_change_adjusts, signed)
            },
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * What the balance field asks, by type.
 * Why:    nobody thinks of a card bill as a negative balance (screen review 2026-12-24).
 * Result: the label's resource. Input: [type]. Output: a string resource id.
 * Changelog: 2026-12-24 — Created.
 */
@StringRes
private fun balanceLabel(type: AccountType): Int =
    if (type.isLiability) R.string.account_editor_owed else R.string.account_editor_opening_balance

/**
 * The sentence under the balance field.
 * Why:    P-02 — the amount is today's, and only what is dated today or later moves it (ADR-0092).
 * Result: the sentence's resource. Input: [type]; [isEditing]. Output: a string resource id.
 * Changelog: 2026-08-17 — Extracted for issue 6.1.
 *            2026-12-24 — Chosen by type, and by whether the account already exists (ADR-0092).
 */
@StringRes
private fun balanceHelp(
    type: AccountType,
    isEditing: Boolean,
): Int =
    when {
        type.isLiability && isEditing -> R.string.account_editor_owed_help_edit
        type.isLiability -> R.string.account_editor_owed_help
        isEditing -> R.string.account_editor_opening_balance_help_edit
        else -> R.string.account_editor_opening_balance_help
    }
