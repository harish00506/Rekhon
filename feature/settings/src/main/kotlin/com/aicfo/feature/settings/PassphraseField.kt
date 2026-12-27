package com.aicfo.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.aicfo.core.designsystem.component.CfoLabelledField

/**
 * One passphrase field, for making a backup and for opening one.
 * Why:    masked, because a passphrase on screen defeats the shoulder-surfing threat the same way a
 *         visible PIN would (`CfoPinField` records the argument); a password keyboard, so the IME
 *         neither suggests nor learns it. At a large font the label goes above the box, as in
 *         `CfoAmountField`: "Backup passphrase (at least 12 characters)" wrapped to four lines on the
 *         border and covered the consent switch's label.
 * Result: the composition. Input: [value]; [label]; [imeAction] — what the keyboard's action key
 *         does; [onValueChange]. Output: none.
 * Changelog: 2026-09-18 — Created for issue 8.1.
 *            2026-12-27 — Own file, shared with the restore card; [imeAction], because the last field
 *            offered "next" with no next field; the label above the box at a large font.
 */
@Composable
internal fun PassphraseField(
    value: String,
    label: String,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
) {
    CfoLabelledField(label) { labelSlot, boxModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = labelSlot,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions =
                KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = imeAction,
                ),
            modifier = boxModifier.fillMaxWidth(),
        )
    }
}
