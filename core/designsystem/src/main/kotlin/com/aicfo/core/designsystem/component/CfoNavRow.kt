package com.aicfo.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role

/**
 * A list row that opens another screen: icon tile, label, chevron (Rekhon redesign).
 *
 * Why:  the design replaces stacks of outlined buttons ("Accounts", "Goals", "Emergency fund")
 *       with list rows inside a card — the shape the Profile and Home screens use. One component
 *       keeps the tile, chevron and touch target identical wherever a row navigates.
 * What: a clickable [CfoListRow] with a trailing chevron.
 * Result: `CfoNavRow("Goals", CfoIcons.Goal, onClick = …)`.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *            2026-12-25 — The chevron keeps its place at a large font.
 *
 * Input:  [title]; [icon]; [onClick]; [modifier]; [supporting] — optional second line.
 * Output: the rendered row, announced as a button with its title.
 */
@Composable
fun CfoNavRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    CfoListRow(
        title = title,
        supporting = supporting,
        leadingIcon = icon,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        // `menu`, so at a large font the chevron stays at the edge instead of dropping below the text.
        menu = {
            Icon(
                imageVector = CfoIcons.Chevron,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}
