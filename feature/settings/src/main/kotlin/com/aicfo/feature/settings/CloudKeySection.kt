package com.aicfo.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.model.CloudKeyCheck

/**
 * The Sarvam key field and call count, on the cloud-assistant consent card (ADR-0088; CHT-005).
 *
 * Why:  the user chose to paste their own key here rather than build one into the APK. The field
 *       masks what is typed, and once saved the key is never shown again — only "saved" and a way
 *       to remove it. The call count is CHT-005's promise made visible: how many times something
 *       left the phone.
 * What: either a masked field and a save button, or a saved line and a remove button; then the
 *       count.
 * Result: the composition. Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Input:  [state]; [onEvent] — events up (ARC-004). Output: none.
 */
@Composable
internal fun CloudKeySection(
    state: CloudKeyUiState,
    onEvent: (ConsentsEvent) -> Unit,
) {
    if (state.saved) {
        Text(stringResource(R.string.cloud_key_saved), style = MaterialTheme.typography.bodyMedium)
        state.check?.let { Text(stringResource(it.label()), style = MaterialTheme.typography.bodySmall) }
        CfoSecondaryButton(
            text = stringResource(R.string.cloud_key_remove),
            onClick = { onEvent(ConsentsEvent.CloudKeyRemoved) },
        )
    } else {
        KeyField(state, onEvent)
    }
    Text(
        text = pluralStringResource(R.plurals.cloud_key_calls, state.calls, state.calls),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The masked field, its hint or error, and the save button.
 * Result: the composition. Input: [state]; [onEvent]. Output: none.
 * Changelog: 2026-12-22 — Created.
 */
@Composable
private fun KeyField(
    state: CloudKeyUiState,
    onEvent: (ConsentsEvent) -> Unit,
) {
    KeyHint(state)
    OutlinedTextField(
        value = state.draft,
        onValueChange = { onEvent(ConsentsEvent.CloudKeyChanged(it)) },
        label = { Text(text = stringResource(R.string.cloud_key_label)) },
        singleLine = true,
        isError = state.invalid || state.check == CloudKeyCheck.REJECTED,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = stringResource(if (state.checking) R.string.cloud_key_checking else R.string.cloud_key_check_notice),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CfoSecondaryButton(
        text = stringResource(R.string.cloud_key_save),
        onClick = { onEvent(ConsentsEvent.CloudKeySaved) },
        enabled = !state.checking,
    )
}

/**
 * The line above the field: how to get a key, or what is wrong with this one.
 * Result: the composition. Input: [state]. Output: none.
 * Changelog: 2026-12-22 — Extracted from [KeyField] when ADR-0089 added the refused case.
 *            2026-12-27 — A problem is announced.
 */
@Composable
private fun KeyHint(state: CloudKeyUiState) {
    val rejected = state.check == CloudKeyCheck.REJECTED
    Text(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        text =
            stringResource(
                when {
                    state.invalid -> R.string.cloud_key_invalid
                    rejected -> R.string.cloud_key_rejected
                    else -> R.string.cloud_key_missing
                },
            ),
        style = MaterialTheme.typography.bodySmall,
        color =
            if (state.invalid || rejected) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
    )
}

/**
 * Result: what Sarvam said about the key, in words. Input: the receiver. Output: a resource id.
 * Why:    a `when`, so a new outcome cannot ship without a sentence.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
internal fun CloudKeyCheck.label(): Int =
    when (this) {
        CloudKeyCheck.ACCEPTED -> R.string.cloud_key_accepted
        CloudKeyCheck.REJECTED -> R.string.cloud_key_rejected
        CloudKeyCheck.NO_CREDIT -> R.string.cloud_key_no_credit
        CloudKeyCheck.UNREACHABLE -> R.string.cloud_key_unreachable
    }
