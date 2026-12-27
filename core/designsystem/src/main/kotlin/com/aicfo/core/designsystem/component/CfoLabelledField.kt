package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * Puts a text field's label where it can be read at any font size.
 *
 * Why:    a Material label sits on the box's border. At a large font a long one wraps there and covers
 *         the border, the typed text or the field above. The amount, PIN, passphrase and number fields
 *         all need the same answer, so it is given once.
 * What: the label inside the box as Material draws it, or above the box at a large font.
 * Result: the field. TalkBack reads the label from the field either way, once.
 * Input:  [label]; [modifier]; [field] — draws the box, given the label slot (`null` when the label is
 *         above) and the modifier to put on the box. Output: none.
 * Changelog: 2026-12-27 — Extracted from [CfoAmountField] for every other kind of field.
 */
@Composable
fun CfoLabelledField(
    label: String,
    modifier: Modifier = Modifier,
    field: @Composable (labelSlot: (@Composable () -> Unit)?, boxModifier: Modifier) -> Unit,
) {
    if (!isLargeFont()) {
        field({ Text(label) }, modifier)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs), modifier = modifier) {
        // Silent: TalkBack reads the label from the field.
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
        field(null, Modifier.semantics { contentDescription = label })
    }
}
