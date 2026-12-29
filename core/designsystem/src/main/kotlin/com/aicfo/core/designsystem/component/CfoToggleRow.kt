package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A labelled switch, announced as one node.
 * Why:    a label and a switch announced separately are two fragments a screen-reader user has to
 *         reassemble. The whole row is the target, not only the switch (Fitts).
 * Result: the composition. Input: [label]; [checked]; [onCheckedChange]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-04 — The label wraps instead of pushing the switch off screen.
 *            2026-12-25 — Tapping the label works too.
 *            2026-12-28 — Moved from settings to the design system: chat and the emergency fund use it.
 */
@Composable
fun CfoToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = CfoDimens.minTouchTarget)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}
