package com.aicfo.core.designsystem.component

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
import androidx.compose.ui.Modifier

/**
 * A ⋮ button that opens a menu of an item's actions.
 * Why:    cards on Accounts, Holdings and Goals carried up to four full-width buttons each, Delete
 *         among them as large as Edit (screen review 2026-12-04; Laws of UX: Von Restorff, Hick).
 *         Transactions and Categories already used a ⋮ menu. One component keeps the three screens
 *         and those two alike (Jakob, Similarity).
 * What:   an icon button with the caller's accessible label; tapping it lists [items]; choosing
 *         one closes the menu and runs its action.
 * Result: the button, and the menu while open. Nothing at all when [items] is empty.
 * Changelog: 2026-12-04 — Created.
 * Input:  [items] — the actions, in menu order; [contentDescription] — what TalkBack reads for the
 *         button, naming the item ("More actions for HDFC Savings"); [modifier]. Output: none.
 */
@Composable
fun CfoOverflowMenu(
    items: List<CfoMenuItem>,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { open = true }) {
            Icon(imageVector = CfoIcons.More, contentDescription = contentDescription)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    onClick = {
                        open = false
                        item.onClick()
                    },
                )
            }
        }
    }
}
