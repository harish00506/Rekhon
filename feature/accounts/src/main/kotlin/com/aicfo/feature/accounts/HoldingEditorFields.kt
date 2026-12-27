package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.fieldError
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.AssetClass
import com.aicfo.core.model.LotKind

/**
 * The holding editor: what the instrument is, what it is worth, and every movement in it
 * (issue 6.3; §11, ARC-004).
 *
 * Why:  a sibling file rather than another section inside [AccountEditorScreen], the precedent
 *       `AccountEditorLoanFields.kt` set in issue 6.2 — the editor is already at detekt's function
 *       ceiling, and a holding's fields are a screen's worth on their own once the lots are in.
 *
 *       **The lots are edited inline, beneath the holding**, rather than on a screen of their own.
 *       A lot only means anything in the context of the instrument it belongs to, and a person
 *       entering a SIP has twelve of them to type; sending them through a separate screen twelve
 *       times would be the kind of flow that gets abandoned halfway.
 * What: the name, the asset class, the price and its date, and a repeating lot row.
 * Result: everything [HoldingsViewModel] needs to build a draft.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 *            2026-12-27 — A refused Save names each problem on its own field and scrolls to the first.
 *
 * Input:  [state] — the editor's contents as typed; [onEvent]. Output: the composition.
 */
@Composable
internal fun HoldingEditorFields(
    state: HoldingEditorState,
    onEvent: (HoldingsEvent) -> Unit,
) {
    // Only after a refused Save, never while the user is still filling the form in.
    val isRefused = state.fieldError != null
    val problems = if (isRefused) state.holdingProblems() else emptyMap()
    val lotProblems = state.lots.map { if (isRefused) it.lotProblems() else emptyMap() }
    val firstBadLot = if (problems.isEmpty()) lotProblems.indexOfFirst { it.isNotEmpty() } else NO_LOT
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        ScrollHereWhen(trigger = state.saveAttempts, active = HoldingField.NAME in problems) {
            NameInput(name = state.name, error = problems[HoldingField.NAME].sentence(), onEvent = onEvent)
        }
        AssetClassPicker(selected = state.assetClass, onEvent = onEvent)
        ScrollHereWhen(
            trigger = state.saveAttempts,
            active = problems.isNotEmpty() && HoldingField.NAME !in problems,
        ) { PriceFields(state = state, problems = problems, onEvent = onEvent) }

        state.lots.forEachIndexed { index, lot ->
            ScrollHereWhen(trigger = state.saveAttempts, active = index == firstBadLot) {
                LotEditorFields(index = index, lot = lot, problems = lotProblems[index], onEvent = onEvent)
            }
        }
        CfoSecondaryButton(
            text = stringResource(R.string.holdings_add_lot),
            onClick = { onEvent(HoldingsEvent.AddLot) },
        )

        CfoButton(
            text = stringResource(R.string.holdings_save),
            onClick = { onEvent(HoldingsEvent.SaveEditor) },
        )
        CfoSecondaryButton(
            text = stringResource(R.string.holdings_cancel),
            onClick = { onEvent(HoldingsEvent.CancelEditor) },
        )
    }
}

/**
 * The holding's name.
 * Result: the field. Input: [name]; [error] — the sentence under it, or `null`; [onEvent]. Output: none.
 * Changelog: 2026-12-27 — Split out of [HoldingEditorFields]; says what is wrong, not only in red.
 */
@Composable
private fun NameInput(
    name: String,
    error: String?,
    onEvent: (HoldingsEvent) -> Unit,
) {
    OutlinedTextField(
        value = name,
        onValueChange = { onEvent(HoldingsEvent.NameChanged(it)) },
        label = { Text(stringResource(R.string.holdings_name)) },
        singleLine = true,
        isError = error != null,
        supportingText = fieldError(error),
        // Done, not Next: a choice follows, not another field to type in.
        keyboardOptions = NameKeyboard.copy(imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Result: the problem's sentence, or `null`. Input: the receiver. Output: [String]?. */
@Composable
private fun FieldProblem?.sentence(): String? = this?.let { stringResource(it.message) }

/**
 * The asset-class choice.
 * Why:    split out to keep [HoldingEditorFields] under the 40-line limit (§21.6). The default the
 *         editor arrives with comes from the account's own type, and this is where the user
 *         overrules it — which is the whole reason the column exists (ADR-0027).
 * Result: the picker. Input: [selected]; [onEvent]. Output: none.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 *            2026-12-27 — One group for TalkBack.
 */
@Composable
private fun AssetClassPicker(
    selected: AssetClass,
    onEvent: (HoldingsEvent) -> Unit,
) {
    Text(
        text = stringResource(R.string.holdings_asset_class),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.semantics { heading() },
    )
    // A group of its own, so TalkBack counts the choices and the rows touch as one list.
    Column(modifier = Modifier.selectableGroup()) {
        AssetClass.entries.forEach { option ->
            AssetClassOption(
                option = option,
                selected = option == selected,
                onSelect = { onEvent(HoldingsEvent.AssetClassChanged(option)) },
            )
        }
    }
}

/**
 * The unit price and the day it was observed.
 * Why:    the two move together, and are rendered together so that stays visible. Blank is
 *         legitimate and means "not valued yet" (P-03); a price with no date has no terminal flow
 *         date, so the return would change by the day for a holding nobody touched (P-08).
 * Result: the two fields. Input: [state]; [problems] — after a refused Save; [onEvent]. Output: none.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 *            2026-12-27 — Each field shows its own problem.
 */
@Composable
private fun PriceFields(
    state: HoldingEditorState,
    problems: Map<HoldingField, FieldProblem>,
    onEvent: (HoldingsEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CfoAmountField(
            value = state.unitPrice,
            label = stringResource(R.string.holdings_unit_price),
            onValueChange = { onEvent(HoldingsEvent.UnitPriceChanged(it)) },
            error = problems[HoldingField.UNIT_PRICE].sentence(),
        )
        CfoDateField(
            isoDate = state.pricedOn,
            label = stringResource(R.string.holdings_priced_on_field),
            // A price and its day come and go together, so the day must be clearable too.
            isOptional = true,
            error = problems[HoldingField.PRICED_ON].sentence(),
        ) { onEvent(HoldingsEvent.PricedOnChanged(it)) }
    }
}

/**
 * One asset-class choice.
 * Why:    `selectable` with `Role.RadioButton` on the whole row rather than on the control, so the
 *         label is part of the target — the 48dp minimum applies to what a person actually taps.
 * Result: the option row. Input: [option]; [selected]; [onSelect]. Output: none.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 */
@Composable
private fun AssetClassOption(
    option: AssetClass,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    RadioRow(stringResource(AccountLabels.assetClassLabel(option)), selected, onSelect)
}

/**
 * One choice of a list: the radio button, then its label.
 * Why:    the button used to sit under its label, as near to the next choice's label as to its own.
 * Result: a 48dp row that is one target. Input: [label]; [selected]; [onSelect]. Output: none.
 * Changelog: 2026-12-25 — Created for the asset class and the lot kind.
 */
@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = CfoDimens.minTouchTarget)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label)
    }
}

/**
 * One movement in the holding: what it was, when, how many units and how much cash.
 * Why:    the kind is a choice rather than a signed amount, for the reason the stored row keeps it
 *         that way — two spellings of "sold ten units" is one too many, and a minus sign typed into
 *         an amount field is the easiest of all to get wrong.
 * Result: the lot row. Input: [index]; [lot]; [problems] — after a refused Save; [onEvent]. Output: none.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 *            2026-12-27 — Each field shows its own problem; every lot's date used to turn red.
 */
@Composable
private fun LotEditorFields(
    index: Int,
    lot: LotEditorState,
    problems: Map<LotField, FieldProblem>,
    onEvent: (HoldingsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
            LotKindPicker(index = index, lot = lot, onEvent = onEvent)

            CfoDateField(
                isoDate = lot.day,
                label = stringResource(R.string.holdings_lot_date),
                error = problems[LotField.DAY].sentence(),
            ) { onEvent(HoldingsEvent.LotChanged(index, lot.copy(day = it))) }
            OutlinedTextField(
                value = lot.units,
                onValueChange = { onEvent(HoldingsEvent.LotChanged(index, lot.copy(units = it))) },
                label = { Text(stringResource(R.string.holdings_lot_units)) },
                singleLine = true,
                isError = LotField.UNITS in problems,
                supportingText = fieldError(problems[LotField.UNITS].sentence()),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            CfoAmountField(
                value = lot.amount,
                label = stringResource(R.string.holdings_lot_amount),
                onValueChange = { onEvent(HoldingsEvent.LotChanged(index, lot.copy(amount = it))) },
                error = problems[LotField.AMOUNT].sentence(),
            )
            CfoSecondaryButton(
                text = stringResource(R.string.holdings_delete),
                onClick = { onEvent(HoldingsEvent.RemoveLot(index)) },
            )
        }
    }
}

/**
 * What one lot did: bought, sold, or paid out.
 * Why:    split out to keep [LotEditorFields] under the 40-line limit (§21.6). A choice rather than
 *         a signed amount, for the reason the stored row keeps it that way — two spellings of "sold
 *         ten units" is one too many, and a minus sign typed into an amount field is the easiest of
 *         all to get wrong.
 * Result: the picker. Input: [index]; [lot]; [onEvent]. Output: none.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 *            2026-12-27 — One group for TalkBack.
 */
@Composable
private fun LotKindPicker(
    index: Int,
    lot: LotEditorState,
    onEvent: (HoldingsEvent) -> Unit,
) {
    Text(
        text = stringResource(R.string.holdings_lot_kind),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.semantics { heading() },
    )
    Column(modifier = Modifier.selectableGroup()) {
        LotKind.entries.forEach { option ->
            RadioRow(stringResource(AccountLabels.lotKindLabel(option)), selected = option == lot.kind) {
                onEvent(HoldingsEvent.LotChanged(index, lot.copy(kind = option)))
            }
        }
    }
}

/** What `indexOfFirst` gives when no lot is at fault. */
private const val NO_LOT = -1
