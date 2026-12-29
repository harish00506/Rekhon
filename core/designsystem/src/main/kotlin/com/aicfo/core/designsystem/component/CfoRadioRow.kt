package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * One choice in a list where exactly one is in use.
 * Why:    `selectable` with a `RadioButton` rather than a row of buttons, so the whole row is the
 *         target (48dp, ACC-*) and TalkBack announces it as one selectable item in a group rather
 *         than as a label and an unlabelled control.
 * Result: the composition. Input: [label]; [selected]; [onSelect]. Output: none.
 * Changelog: 2026-09-28 — Created for issue 10.8, as the language list's row.
 *            2026-12-27 — Shared with the light/dark choice, whose own rows were 32dp tall.
 *            2026-12-28 — Moved from settings to the design system: chat and the emergency fund use it.
 */
@Composable
fun CfoRadioRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = CfoDimens.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = CfoDimens.spaceSm),
        )
    }
}
