package com.aicfo.feature.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.component.CfoLabelledField
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.domain.engines.vehicle.VehicleClass

// The vehicle screen's input controls (issue 10.4; screen review 2026-12-08).
//
// Why:  the add form and the vehicle edit ask the same two questions, and the three log forms all
//       take a number. One definition each keeps them looking and behaving alike (Jakob, Similarity).
// What: a whole-number field and the name-and-class pair.
// Result: controls that hand the view model strings; parsing is its business.
// Changelog: 2026-12-08 — Created; NumberField moved here, the typed date field became a calendar.
//            2026-12-23 — The date field moved to the design system as CfoDateField (ADR-0090).

/** A whole-number field; kilometres are the ViewModel's business, not the user's. */
@Composable
internal fun NumberField(
    value: String,
    labelRes: Int,
    onChange: (String) -> Unit,
) {
    CfoLabelledField(stringResource(labelRes)) { labelSlot, boxModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = labelSlot,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = boxModifier.fillMaxWidth(),
        )
    }
}

/**
 * A whole-rupee field, grouped as it is typed.
 * Input: [value]; [labelRes]; [onChange]. Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
internal fun RupeeField(
    value: String,
    labelRes: Int,
    onChange: (String) -> Unit,
) {
    CfoAmountField(value = value, label = stringResource(labelRes), onValueChange = onChange, wholeRupees = true)
}

/**
 * The day something happened, so never a day after [today]: one typed ahead bent the prediction.
 * Input: [isoDate]; [labelRes]; [today] — ISO, or blank for no limit; [onDate]. Output: none.
 * Changelog: 2027-01-02 — Created.
 */
@Composable
internal fun PastDateField(
    isoDate: String,
    labelRes: Int,
    today: String,
    onDate: (String) -> Unit,
) {
    CfoDateField(
        isoDate = isoDate,
        label = stringResource(labelRes),
        latestIsoDate = today.ifBlank { null },
        onDateChosen = onDate,
    )
}

/**
 * The name and the class of a vehicle — what the add form and the edit both ask.
 * Input: [label]; [vehicleClass]; [onLabel]; [onClass]. Output: none.
 * Changelog: 2026-12-08 — Created from the add form, so the edit asks the same way.
 *            2026-12-27 — The kind keeps clear of its chip's edge at a large font.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VehicleDetailsFields(
    label: String,
    vehicleClass: VehicleClass,
    onLabel: (String) -> Unit,
    onClass: (VehicleClass) -> Unit,
) {
    OutlinedTextField(
        value = label,
        onValueChange = onLabel,
        label = { Text(stringResource(R.string.vehicles_add_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.vehicles_add_class), style = MaterialTheme.typography.bodyMedium)
    // A flow row, not a Row: five chips do not fit across a phone, and a chip that is off the edge
    // of the screen is unselectable however well it tests (issue 10.2's lesson).
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        VehicleClass.entries.forEach { option ->
            FilterChip(
                selected = vehicleClass == option,
                onClick = { onClass(option) },
                label = { CfoChipLabel(stringResource(labelFor(option))) },
            )
        }
    }
}

/** Result: the string resource naming a vehicle class. Input: [vehicleClass]. Output: a res id. */
internal fun labelFor(vehicleClass: VehicleClass): Int =
    when (vehicleClass) {
        VehicleClass.TWO_WHEELER -> R.string.vehicles_class_two_wheeler
        VehicleClass.HATCHBACK -> R.string.vehicles_class_hatchback
        VehicleClass.SEDAN -> R.string.vehicles_class_sedan
        VehicleClass.SUV -> R.string.vehicles_class_suv
        VehicleClass.ELECTRIC -> R.string.vehicles_class_electric
    }
