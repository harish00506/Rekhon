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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.aicfo.core.designsystem.component.CfoSecondaryButton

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
    Text(
        text = stringResource(if (state.invalid) R.string.cloud_key_invalid else R.string.cloud_key_missing),
        style = MaterialTheme.typography.bodySmall,
        color = if (state.invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = state.draft,
        onValueChange = { onEvent(ConsentsEvent.CloudKeyChanged(it)) },
        label = { Text(text = stringResource(R.string.cloud_key_label)) },
        singleLine = true,
        isError = state.invalid,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        modifier = Modifier.fillMaxWidth(),
    )
    CfoSecondaryButton(
        text = stringResource(R.string.cloud_key_save),
        onClick = { onEvent(ConsentsEvent.CloudKeySaved) },
    )
}
