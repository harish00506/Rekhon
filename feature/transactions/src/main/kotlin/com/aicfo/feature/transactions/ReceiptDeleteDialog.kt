package com.aicfo.feature.transactions

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Asks before a receipt photo is erased (FR-OCR-005; ADR-0091).
 *
 * Why:  every other delete in the app offers Undo. This one cannot: the encrypted file is destroyed
 *       first, so that a photo the user deleted can never be left behind. The question therefore has
 *       to come before the tap that does it, and has to say that it is final.
 * What: a dialog that says what goes and what stays, with Delete and Cancel.
 * Result: a photo is never lost to a single tap.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 * Input:  [onConfirm] — runs on Delete; [onClose] — runs after either answer. Output: the dialog.
 */
@Composable
internal fun ReceiptDeleteDialog(
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.transactions_receipt_delete_title)) },
        text = { Text(stringResource(R.string.transactions_receipt_delete_body)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onClose()
                },
            ) { Text(stringResource(R.string.transactions_receipt_delete_confirm)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.receipt_cancel)) } },
    )
}
