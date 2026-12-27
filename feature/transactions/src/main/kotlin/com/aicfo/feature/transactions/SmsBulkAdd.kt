package com.aicfo.feature.transactions

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.LocalCurrency
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.domain.engines.sms.SmsDirection

/**
 * The "Add all" card above the drafts, and its confirmation (2026-12-09).
 *
 * Why:  a year of re-read bank alerts is hundreds of drafts; the owner asked for one action that puts
 *       them in the ledger, with safeguards. The card says what it will do before it does it (Postel,
 *       error prevention): how many, into which account, and that flagged drafts and likely
 *       duplicates stay behind. Nothing is written until the dialog is confirmed.
 * What: a button with the count and account, and the [AddAllDialog] it opens.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-09 — Created.
 */
@Composable
internal fun AddAllCard(
    uiState: SmsDraftsUiState,
    onEvent: (SmsDraftsEvent) -> Unit,
) {
    val count = uiState.bulkEligible.size
    if (count == 0) return
    val account = uiState.accounts.firstOrNull { it.id == uiState.selectedAccountId }?.name.orEmpty()
    CfoCard {
        Text(
            text = stringResource(R.string.sms_add_all_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CfoButton(
            text = pluralStringResource(R.plurals.sms_add_all, count, count, account),
            onClick = { onEvent(SmsDraftsEvent.AddAllRequested) },
            enabled = uiState.canAddAll,
        )
    }
    if (uiState.isConfirmingAddAll) AddAllDialog(uiState = uiState, account = account, onEvent = onEvent)
}

/**
 * Asks once before writing hundreds of rows: the count, the money out and in, and the account.
 * Result: the composition. Input: [uiState]; [account] — its name; [onEvent]. Output: none.
 * Changelog: 2026-12-09 — Created.
 */
@Composable
private fun AddAllDialog(
    uiState: SmsDraftsUiState,
    account: String,
    onEvent: (SmsDraftsEvent) -> Unit,
) {
    val eligible = uiState.bulkEligible
    val out = total(uiState, SmsDirection.DEBIT)
    val into = total(uiState, SmsDirection.CREDIT)
    AlertDialog(
        onDismissRequest = { onEvent(SmsDraftsEvent.AddAllCancelled) },
        title = { Text(pluralStringResource(R.plurals.sms_add_all_title, eligible.size, eligible.size)) },
        text = {
            Text(
                stringResource(
                    R.string.sms_add_all_confirm_body,
                    MoneyFormatter.format(out, LocalCurrency.current),
                    MoneyFormatter.format(into, LocalCurrency.current),
                    account,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onEvent(SmsDraftsEvent.AddAllConfirmed) }) {
                Text(stringResource(R.string.sms_add_all_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SmsDraftsEvent.AddAllCancelled) }) {
                Text(stringResource(R.string.sms_add_all_cancel))
            }
        },
    )
}

/**
 * What the last "Add all" did, kept on screen after the list empties.
 * Result: the composition, or nothing before any "Add all". Input: [outcome]. Output: none.
 * Changelog: 2026-12-09 — Created.
 */
@Composable
internal fun BulkOutcomeLine(outcome: SmsBulkOutcome?) {
    if (outcome == null) return
    val added = pluralStringResource(R.plurals.sms_add_all_done, outcome.added, outcome.added)
    val left = pluralStringResource(R.plurals.sms_add_all_left, outcome.leftForReview, outcome.leftForReview)
    Text(text = "$added $left", style = MaterialTheme.typography.bodyMedium)
}

/** Result: the sum of the eligible drafts' amounts in one [direction]. Input: [uiState]; [direction]. */
private fun total(
    uiState: SmsDraftsUiState,
    direction: SmsDirection,
): Money =
    Money(
        uiState.bulkEligible
            .filter { it.direction == direction }
            .sumOf { (uiState.editedAmount(it) ?: it.amount).minor },
    )

/**
 * "Check messages", or a spinner while a scan runs.
 * Why:    shared by the empty card and the review list (2026-12-09): with drafts waiting there was
 *         no way to scan, so a re-read for a newer parser could not be started by hand.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-09 — Extracted from the empty card.
 *            2026-12-27 — TalkBack no longer reads out the test handle "sms-scanning".
 */
@Composable
internal fun ScanControl(
    uiState: SmsDraftsUiState,
    onEvent: (SmsDraftsEvent) -> Unit,
) {
    if (uiState.isScanning) {
        // Material announces an indeterminate indicator itself; the tag is only a test's handle.
        CircularProgressIndicator(modifier = Modifier.testTag(SCANNING_TAG))
    } else {
        CfoSecondaryButton(text = stringResource(R.string.sms_scan), onClick = { onEvent(SmsDraftsEvent.Scan) })
    }
}
