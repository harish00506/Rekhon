package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money

/**
 * A row's amount and its actions menu.
 * Why:    shared by both row kinds so the delete action cannot end up on one and not the other.
 *         **Delete sits in a ⋮ menu, not as a bin on every row** (UI audit 2026-12-03, Fitts and
 *         Von Restorff): a solid black bin beside every amount made the app's one destructive
 *         control its most prominent shape, a thumb's slip from the figure being read. The same
 *         change the laws-of-UX review made on Categories (ADR-0085). The undo snackbar stays.
 * Result: the amount, then a ⋮ button whose menu holds Delete; no menu in selection mode.
 * Changelog: 2026-08-02 — Created for issue 3.2.
 *            2026-12-03 — UI audit: moved out of TransactionsScreen.kt (over 500 lines); the bin
 *            became a ⋮ menu.
 * Input:  [amount]; [onDelete]; [showSign] — `false` for a transfer; [selection] — the row's
 *         multi-select state. Output: none.
 */
@Composable
internal fun RowTrailing(
    amount: Money,
    onDelete: () -> Unit,
    showSign: Boolean = true,
    selection: RowSelection = RowSelection(),
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
    ) {
        CfoAmountText(amount = amount, showSign = showSign)
        // Hidden in selection mode (issue 3.6): a per-row delete beside a bulk Delete is two
        // destructive controls on one screen, which is how a user deletes the wrong thing.
        if (selection.showDelete) RowMenu(onDelete)
    }
}

/**
 * The ⋮ button and its menu.
 * Result: a menu with one item, Delete. Input: [onDelete]. Output: none.
 * Changelog: 2026-12-03 — Created for the UI audit.
 */
@Composable
private fun RowMenu(onDelete: () -> Unit) {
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
