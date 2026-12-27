package com.aicfo.feature.accounts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.AccountType

/**
 * The account's type: every choice for a new account, one line for an existing one.
 * Why:    a type is chosen once and rarely changed, yet the eleven chips took half the edit screen and
 *         pushed the balance down (UX review 2026-12-24, Pareto). A new account still sees them all,
 *         because the type decides which fields follow.
 * Result: the picker, or "Bank account · Change", which opens it. Choosing a type closes it again.
 * Input:  [uiState]; [onEvent]. Output: none. Changelog: 2026-12-24 — Created.
 */
@Composable
internal fun AccountTypeField(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    if (uiState.isEditing && !isChoosing) {
        TypeSummary(type = uiState.type, onChange = { isChoosing = true })
        return
    }
    AccountTypePicker(selected = uiState.type) { type ->
        isChoosing = false
        onEvent(AccountEditorEvent.TypeChanged(type))
    }
}

/**
 * The one-line type of an existing account.
 * Result: a row that is one button, read out as the type and "Change".
 * Input:  [type]; [onChange]. Output: none. Changelog: 2026-12-24 — Created.
 */
@Composable
private fun TypeSummary(
    type: AccountType,
    onChange: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onChange)
                .defaultMinSize(minHeight = CfoDimens.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.account_editor_type),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = stringResource(AccountLabels.typeLabel(type)), style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            text = stringResource(R.string.account_editor_type_change),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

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
private fun AccountTypePicker(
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
                        label = { CfoChipLabel(stringResource(AccountLabels.typeLabel(type))) },
                    )
                }
            }
        }
    }
}
