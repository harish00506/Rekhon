package com.aicfo.feature.owned

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind

// The forms that write to the register (ADR-0090). Each shows [OwnedForm]'s fields and sends the
// changed form back up; the view model keeps it. Changelog: 2026-12-23 — Created.

/** Adds or edits a thing: only its name and purchase date are required. Input: [form]; [onEvent]. */
@Composable
internal fun ItemForm(
    form: OwnedForm.Item,
    onEvent: (OwnedEvent) -> Unit,
) {
    val change = { next: OwnedForm.Item -> onEvent(OwnedEvent.Change(next)) }
    FormCard(if (form.id == null) R.string.owned_add_item else R.string.owned_edit_item) {
        NameField(form.label, R.string.owned_item_name) { change(form.copy(label = it)) }
        ChoiceChips(ItemKind.entries, form.kind, ItemKind::label) { change(form.copy(kind = it)) }
        CfoDateField(form.purchasedOn, stringResource(R.string.owned_item_bought)) {
            change(form.copy(purchasedOn = it))
        }
        RupeeField(form.price, R.string.owned_item_price, { change(form.copy(price = it)) })
        NumberField(
            value = form.warrantyMonths,
            label = R.string.owned_item_warranty,
            onChange = { change(form.copy(warrantyMonths = it)) },
            maxDigits = WARRANTY_DIGITS,
        )
        NumberField(form.lifeYears, R.string.owned_item_life, { change(form.copy(lifeYears = it)) }, LIFE_DIGITS)
        FormButtons(R.string.owned_save, form.canSave, onEvent)
    }
}

/** Adds or edits a yearly renewal. Input: [form]; [onEvent]. */
@Composable
internal fun RenewalForm(
    form: OwnedForm.Renewal,
    onEvent: (OwnedEvent) -> Unit,
) {
    val change = { next: OwnedForm.Renewal -> onEvent(OwnedEvent.Change(next)) }
    FormCard(if (form.id == null) R.string.owned_add_renewal else R.string.owned_edit_renewal) {
        NameField(form.label, R.string.owned_renewal_name) { change(form.copy(label = it)) }
        ChoiceChips(RenewalKind.entries, form.kind, RenewalKind::label) { change(form.copy(kind = it)) }
        CfoDateField(form.dueOn, stringResource(R.string.owned_renewal_due)) { change(form.copy(dueOn = it)) }
        RupeeField(form.cost, R.string.owned_renewal_cost, { change(form.copy(cost = it)) })
        FormButtons(R.string.owned_save, form.canSave, onEvent)
    }
}

/** Records a service or a repair, inside the item's own card. Input: [form]; [onEvent]. */
@Composable
internal fun CareForm(
    form: OwnedForm.Care,
    onEvent: (OwnedEvent) -> Unit,
) {
    val change = { next: OwnedForm.Care -> onEvent(OwnedEvent.Change(next)) }
    ChoiceChips(CareType.entries, form.type, CareType::label) { change(form.copy(type = it)) }
    CfoDateField(form.doneOn, stringResource(R.string.owned_care_date)) { change(form.copy(doneOn = it)) }
    RupeeField(form.cost, R.string.owned_care_cost, { change(form.copy(cost = it)) })
    NameField(form.note, R.string.owned_care_note) { change(form.copy(note = it)) }
    FormButtons(R.string.owned_save, form.canSave, onEvent)
}

/**
 * A titled card around a form's fields. Input: [title]; [content].
 * Changelog: 2026-12-27 — The title is a heading for TalkBack.
 */
@Composable
private fun FormCard(
    title: Int,
    content: @Composable () -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

/** 999 months and 99 years: longer than anything a household owns is covered for or lasts. */
private const val WARRANTY_DIGITS = 3
private const val LIFE_DIGITS = 2
