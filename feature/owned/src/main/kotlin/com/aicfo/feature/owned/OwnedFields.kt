package com.aicfo.feature.owned

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoLabelledField
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.theme.CfoDimens

// The controls this screen's forms share (ADR-0090). Changelog: 2026-12-23 — Created.

/** A one-line text field. Input: [value]; [label]; [onChange]. */
@Composable
internal fun NameField(
    value: String,
    @StringRes label: Int,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** A whole-number field: anything but digits is dropped, and the length is capped. */
@Composable
internal fun NumberField(
    value: String,
    @StringRes label: Int,
    onChange: (String) -> Unit,
    maxDigits: Int,
) {
    CfoLabelledField(stringResource(label)) { labelSlot, boxModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = { typed -> onChange(typed.filter(Char::isDigit).take(maxDigits)) },
            label = labelSlot,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = boxModifier.fillMaxWidth(),
        )
    }
}

/**
 * A rupee field: grouped as it is typed, whole rupees, and capped in length.
 * Result: digits only go up. Input: [value]; [label]; [onChange]. Output: none.
 * Changelog: 2026-12-25 — Created; these were plain digits, so a wrong zero was easy to miss.
 */
@Composable
internal fun RupeeField(
    value: String,
    @StringRes label: Int,
    onChange: (String) -> Unit,
) {
    CfoAmountField(
        value = value,
        label = stringResource(label),
        onValueChange = { typed -> onChange(typed.filter(Char::isDigit).take(MAX_RUPEE_DIGITS)) },
        wholeRupees = true,
    )
}

/**
 * One chip per option. Input: [options]; [selected]; [label] — an option's word; [onSelect].
 * Changelog: 2026-12-27 — The word keeps clear of the chip's edge at a large font.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(
    options: List<T>,
    selected: T,
    label: (T) -> Int,
    onSelect: (T) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { CfoChipLabel(stringResource(label(option))) },
            )
        }
    }
}

/** A form's two buttons. Input: [save] — the filled one's words; [enabled]; [onEvent]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FormButtons(
    @StringRes save: Int,
    enabled: Boolean,
    onEvent: (OwnedEvent) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CfoButton(text = stringResource(save), onClick = { onEvent(OwnedEvent.Save) }, enabled = enabled)
        CfoSecondaryButton(text = stringResource(R.string.owned_cancel), onClick = { onEvent(OwnedEvent.Close) })
    }
}

/** Nine digits of rupees: well inside a `Long` of paise. */
private const val MAX_RUPEE_DIGITS = 9
