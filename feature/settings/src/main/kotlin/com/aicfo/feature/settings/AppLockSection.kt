package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoPinField
import com.aicfo.core.designsystem.component.CfoToggleRow
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The app lock, and the PIN it needs before it can be turned on (SEC-002).
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-09 — The fingerprint switch, shown while the lock is on.
 *            2026-12-25 — On its own page, whose bar carries the title.
 *            2026-12-27 — The refusal is announced.
 */
@Composable
internal fun AppLockSection(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.settings_lock_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // The PIN field is shown only while the lock is off, because that is the only direction
            // that needs one: turning the lock off clears the PIN rather than asking for it again.
            if (!uiState.appLockEnabled) {
                CfoPinField(
                    value = uiState.pinText,
                    onValueChange = { onEvent(SettingsEvent.PinChanged(it)) },
                    label = stringResource(R.string.settings_pin),
                )
                if (uiState.fieldError == PIN_FIELD) {
                    Text(
                        text = stringResource(R.string.settings_pin_required),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            CfoToggleRow(
                label = stringResource(R.string.settings_lock_toggle),
                checked = uiState.appLockEnabled,
                onCheckedChange = { onEvent(SettingsEvent.AppLockToggled(it)) },
            )
            // Only while the lock is on: with no lock there is nothing for a fingerprint to open.
            if (uiState.appLockEnabled) {
                CfoToggleRow(
                    label = stringResource(R.string.settings_biometric_toggle),
                    checked = uiState.biometricEnabled,
                    onCheckedChange = { onEvent(SettingsEvent.BiometricToggled(it)) },
                )
            }
        }
    }
}

/** The field name the ViewModel reports when the PIN is too short to enable the lock. */
private const val PIN_FIELD = "pin"
