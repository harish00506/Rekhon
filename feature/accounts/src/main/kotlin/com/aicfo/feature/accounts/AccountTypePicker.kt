package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.AccountType

/**
 * FR-ACC-001's eleven types, chunked under four headings.
 * Why:    the editor asks for the type first because it decides which fields follow. Eleven radio
 *         rows made that first question the longest thing on the form (Laws of UX review
 *         2026-12-03, Hick's Law, Chunking). Chips under [AccountTypeGroup] headings show every
 *         type at once, as the radio list did (nothing hidden behind a dropdown), in about a
 *         third of the height. A `FlowRow` wraps the chips at 200% font. Each chip announces its
 *         selected state to a screen reader.
 * Result: the composition. Input: [selected] — the current type; [onSelect] — called with the
 *         tapped type. Output: none.
 * Changelog: 2026-07-28 — Created as a radio list in `AccountEditorScreen` for issue 2.5.
 *            2026-12-04 — Moved to its own file; grouped chips replace the eleven radio rows.
 */
@Composable
internal fun AccountTypePicker(
    selected: AccountType,
    onSelect: (AccountType) -> Unit,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
    ) {
        Text(
            text = stringResource(R.string.account_editor_type),
            style = MaterialTheme.typography.titleSmall,
        )
        AccountTypeGroup.entries.forEach { group ->
            Text(
                text = stringResource(group.labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                group.types.forEach { type ->
                    FilterChip(
                        selected = type == selected,
                        onClick = { onSelect(type) },
                        label = { Text(stringResource(AccountLabels.typeLabel(type))) },
                    )
                }
            }
        }
    }
}
