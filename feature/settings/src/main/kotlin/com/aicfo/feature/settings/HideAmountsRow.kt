package com.aicfo.feature.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.LocalCurrency

/**
 * The "Hide amounts" switch (issue 5.3; §23, FR-PRIV-*, P-01).
 * Why:    the blur's only control was the eye in the header, and a user looking for it where every
 *         other app keeps such a preference — Settings — found nothing (2026-12-11). This writes the
 *         **same** stored flag, so the eye and the switch always agree; it adds a second door, not a
 *         second setting. The whole row is the target, with the switch's state announced.
 * Result: a row with the label, a line saying what it does, and the switch.
 * Changelog: 2026-12-11 — Created.
 *            2026-12-25 — A row in the privacy group, not a card.
 *
 * Input:  [hidden] — whether amounts are hidden now; [onEvent]. Output: the row.
 */
@Composable
internal fun HideAmountsRow(
    hidden: Boolean,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoListRow(
        title = stringResource(R.string.settings_hide_amounts_title),
        supporting = stringResource(R.string.settings_hide_amounts_body, LocalCurrency.current.symbol.toString()),
        leadingIcon = if (hidden) CfoIcons.AmountsHidden else CfoIcons.AmountsVisible,
        // `menu`, not `trailing`: it stays at the right edge at a large font instead of dropping below.
        menu = { Switch(checked = hidden, onCheckedChange = null) },
        modifier =
            Modifier
                .toggleable(
                    value = hidden,
                    role = Role.Switch,
                    onValueChange = { onEvent(AppearanceEvent.HideAmountsChanged(it)) },
                ).testTag(TAG_HIDE_AMOUNTS),
    )
}

/** Test tag for the switch row. */
internal const val TAG_HIDE_AMOUNTS = "settings_hide_amounts"
