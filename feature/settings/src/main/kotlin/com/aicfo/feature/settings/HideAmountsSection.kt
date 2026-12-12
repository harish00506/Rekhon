package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIconTile
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The "Hide amounts" switch (issue 5.3; §23, FR-PRIV-*, P-01).
 * Why:    the blur's only control was the eye in the header, and a user looking for it where every
 *         other app keeps such a preference — Settings — found nothing (2026-12-11). This writes the
 *         **same** stored flag, so the eye and the switch always agree; it adds a second door, not a
 *         second setting. The whole row is the target, with the switch's state announced.
 * Result: a card with the label, a line saying what it does, and the switch.
 * Changelog: 2026-12-11 — Created.
 *
 * Input:  [hidden] — whether amounts are hidden now; [onEvent]. Output: the card.
 */
@Composable
internal fun HideAmountsSection(
    hidden: Boolean,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = hidden,
                        role = Role.Switch,
                        onValueChange = { onEvent(AppearanceEvent.HideAmountsChanged(it)) },
                    ).testTag(TAG_HIDE_AMOUNTS),
        ) {
            CfoIconTile(icon = if (hidden) CfoIcons.AmountsHidden else CfoIcons.AmountsVisible)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_hide_amounts_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_hide_amounts_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = hidden, onCheckedChange = null)
        }
    }
}

/** Test tag for the switch row. */
internal const val TAG_HIDE_AMOUNTS = "settings_hide_amounts"
