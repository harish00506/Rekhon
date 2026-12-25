package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoIcons

/**
 * A row's ⋮ button and its menu.
 * Why:    shared by both row kinds so the delete action cannot end up on one and not the other.
 *         **Delete sits in a ⋮ menu, not as a bin on every row** (UI audit 2026-12-03, Fitts and
 *         Von Restorff): a solid black bin beside every amount made the app's one destructive
 *         control its most prominent shape, a thumb's slip from the figure being read. The same
 *         change the laws-of-UX review made on Categories (ADR-0085). The undo snackbar stays.
 * Result: a menu with one item, Delete; nothing in selection mode.
 * Input:  [selection] — the row's multi-select state; [onDelete]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.2, with the amount beside it.
 *            2026-12-03 — UI audit: moved out of TransactionsScreen.kt; the bin became a ⋮ menu.
 *            2026-12-25 — The menu alone; the amount is the row's trailing slot.
 */
@Composable
internal fun RowMenu(
    selection: RowSelection,
    onDelete: () -> Unit,
) {
    // Hidden in selection mode (issue 3.6): a per-row delete beside a bulk Delete is two
    // destructive controls on one screen, which is how a user deletes the wrong thing.
    if (!selection.showDelete) return
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(imageVector = CfoIcons.More, contentDescription = stringResource(R.string.transactions_row_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.transactions_delete)) },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}
