package com.aicfo.feature.accounts

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Asks before a half-filled account form is thrown away.
 * Why:    a loan has eight fields, and Cancel or the phone's Back used to drop them all without a word
 *         (UX review 2026-12-25). Shown only when something was typed.
 * Result: the user's choice. Dismissing the dialog keeps the form, the safe answer.
 * Input:  [onDiscard] — leave; [onKeep] — stay. Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
internal fun DiscardDialog(
    onDiscard: () -> Unit,
    onKeep: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.account_editor_discard_title)) },
        text = { Text(stringResource(R.string.account_editor_discard_body)) },
        confirmButton = {
            TextButton(onClick = onDiscard) { Text(stringResource(R.string.account_editor_discard_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onKeep) { Text(stringResource(R.string.account_editor_discard_keep)) }
        },
    )
}
