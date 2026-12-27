package com.aicfo.feature.owned

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.component.CfoStatusPill
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.EngineProvenance
import com.aicfo.data.repository.CareEntry
import com.aicfo.data.repository.OwnedEntry
import com.aicfo.data.repository.ServiceForecast
import com.aicfo.domain.engines.ownership.types.LifeStage

/**
 * One owned thing: how old it is, what it needs, and what has been done to it (ADR-0090; P-02).
 *
 * Input:  [entry]; [uiState] — for the form open on this item; [actions]. Output: the card.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Composable
internal fun ItemCard(
    entry: OwnedEntry,
    uiState: OwnedUiState,
    actions: OwnedActions,
) {
    val item = entry.assessment.item
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            ItemHeader(entry, actions)
            ItemAnswer(entry)
            if (entry.assessment.stage == LifeStage.PAST_LIFE) ReplaceAction(entry, uiState, actions)
            ItemQuestion(entry, uiState, actions)
            ItemButtons(item.id, actions)
            ItemWorking(entry, actions)
        }
    }
}

/** The form open on this item, if there is one. Input: [entry]; [uiState]; [actions]. */
@Composable
private fun ItemQuestion(
    entry: OwnedEntry,
    uiState: OwnedUiState,
    actions: OwnedActions,
) {
    val itemId = entry.assessment.item.id
    val form = uiState.form
    if (form is OwnedForm.Care && form.itemId == itemId) CareForm(form, actions.onEvent)
    if (form is OwnedForm.Quote && form.itemId == itemId) {
        RepairQuestion(form, uiState.verdict, actions.onEvent) {
            // An item past its life already shows this above.
            if (entry.assessment.stage != LifeStage.PAST_LIFE) ReplaceAction(entry, uiState, actions)
        }
    }
}

/** The name, what it is and when it was bought, and the ⋮ menu. Input: [entry]; [actions]. */
@Composable
private fun ItemHeader(
    entry: OwnedEntry,
    actions: OwnedActions,
) {
    val item = entry.assessment.item
    val question =
        RemovalQuestion(
            title = stringResource(R.string.owned_remove_title, item.label),
            body = stringResource(R.string.owned_remove_body),
            event = OwnedEvent.RemoveItem(item.id),
        )
    CfoListRow(
        title = item.label,
        supporting = boughtLine(entry.assessment),
        leadingIcon = CfoIcons.Category,
        menu = {
            CfoOverflowMenu(
                items =
                    listOf(
                        CfoMenuItem(stringResource(R.string.owned_edit)) {
                            actions.onEvent(OwnedEvent.Open(OwnedForm.of(item)))
                        },
                        CfoMenuItem(stringResource(R.string.owned_remove)) { actions.confirm(question) },
                    ),
                contentDescription = stringResource(R.string.owned_more_actions, item.label),
            )
        },
    )
}

/**
 * Its age, what to do about it, its warranty and its next service. Input: [entry].
 * Changelog: 2026-12-27 — Two pills that wrap no longer touch.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemAnswer(entry: OwnedEntry) {
    val answer = entry.assessment
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
    ) {
        when (answer.stage) {
            LifeStage.PAST_LIFE -> CfoStatusPill(stringResource(R.string.owned_pill_past), CfoTone.WARNING)
            LifeStage.PLAN_AHEAD -> CfoStatusPill(stringResource(R.string.owned_pill_plan), CfoTone.ACCENT)
            LifeStage.GOOD -> Unit
        }
        if (entry.service?.needsAttention == true) {
            CfoStatusPill(stringResource(R.string.owned_pill_service), CfoTone.WARNING)
        }
    }
    stageLine(answer)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    Text(ageLine(answer), style = MaterialTheme.typography.bodyMedium)
    answer.warranty?.let { warranty ->
        val words = if (warranty.isActive) R.string.owned_warranty_until else R.string.owned_warranty_ended
        Text(
            stringResource(words, DateFormatter.day(warranty.endsOnIsoDate)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    entry.service?.let { ServiceLine(it) }
}

/** When AI-APP expects the next service, and its usual price where one is known. Input: [service]. */
@Composable
private fun ServiceLine(service: ServiceForecast) {
    val day = DateFormatter.day(service.dueIsoDate)
    val low = service.low
    val high = service.high
    val words =
        if (low == null || high == null) {
            stringResource(R.string.owned_service_due, day)
        } else {
            stringResource(R.string.owned_service_next, day, maskedWholeAmount(low), maskedWholeAmount(high))
        }
    Text(words, style = MaterialTheme.typography.bodyMedium)
}

/**
 * Puts a replacement on the buy list, or says it is there.
 * Why:    "should I buy a new one?" is the Purchase Advisor's question, and the buy list is how it
 *         is asked. Without a price there is nothing to ask about, so the card says what is missing.
 * Input:  [entry]; [uiState]; [actions]. Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Composable
private fun ReplaceAction(
    entry: OwnedEntry,
    uiState: OwnedUiState,
    actions: OwnedActions,
) {
    val item = entry.assessment.item
    when {
        uiState.buyListedItemId == item.id -> {
            Text(stringResource(R.string.owned_buy_listed), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = actions.onOpenBuyList) { Text(stringResource(R.string.owned_open_buy_list)) }
        }
        item.price == null ->
            Text(stringResource(R.string.owned_buy_needs_price), style = MaterialTheme.typography.bodySmall)
        else ->
            TextButton(onClick = { actions.onEvent(OwnedEvent.PutOnBuyList(item.id)) }) {
                Text(stringResource(R.string.owned_buy_list))
            }
    }
}

/** The two everyday actions. Input: [itemId]; [actions]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemButtons(
    itemId: String,
    actions: OwnedActions,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        TextButton(onClick = { actions.onEvent(OwnedEvent.Open(OwnedForm.Care(itemId))) }) {
            Text(stringResource(R.string.owned_record_care))
        }
        TextButton(onClick = { actions.onEvent(OwnedEvent.Open(OwnedForm.Quote(itemId))) }) {
            Text(stringResource(R.string.owned_ask_repair))
        }
    }
}

/** The history and the rules behind the card, one tap away. Input: [entry]; [actions]. */
@Composable
private fun ItemWorking(
    entry: OwnedEntry,
    actions: OwnedActions,
) {
    CfoWorking {
        if (entry.care.isEmpty()) {
            Text(stringResource(R.string.owned_history_empty), style = MaterialTheme.typography.bodySmall)
        } else {
            Text(
                stringResource(R.string.owned_history_total, maskedWholeAmount(entry.assessment.careSpent)),
                style = MaterialTheme.typography.bodySmall,
            )
            entry.care.forEach { CareRow(it, actions) }
        }
        Text(stringResource(R.string.owned_life_note), style = MaterialTheme.typography.bodySmall)
        actions.provenance?.let { EvidenceLine(it) }
        entry.service?.let { EvidenceLine(it.provenance) }
    }
}

/** One service or repair, with a menu to delete it. Input: [care]; [actions]. */
@Composable
private fun CareRow(
    care: CareEntry,
    actions: OwnedActions,
) {
    val day = DateFormatter.day(care.record.onIsoDate)
    val question =
        RemovalQuestion(
            title = stringResource(R.string.owned_care_remove_title),
            body = stringResource(R.string.owned_care_remove_body),
            event = OwnedEvent.RemoveCare(care.id),
        )
    CfoListRow(
        title = day,
        supporting = careLine(care),
        menu = {
            CfoOverflowMenu(
                items = listOf(CfoMenuItem(stringResource(R.string.owned_remove)) { actions.confirm(question) }),
                contentDescription = stringResource(R.string.owned_more_actions, day),
            )
        },
    )
}

/** Which engine and rules answered (AI-ARC-003). Input: [provenance]. */
@Composable
internal fun EvidenceLine(provenance: EngineProvenance) {
    Text(
        stringResource(
            R.string.owned_evidence,
            provenance.engineId,
            provenance.engineVersion,
            provenance.evidence.joinToString(", ") { it.ruleId },
        ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
