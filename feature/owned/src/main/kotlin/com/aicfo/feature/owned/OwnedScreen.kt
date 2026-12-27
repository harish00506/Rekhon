package com.aicfo.feature.owned

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money

/**
 * The things you own (ADR-0090; §12, P-02, P-07).
 *
 * Why:  a headset, a fridge and a website domain all cost money at a time that could be known. The
 *       screen leads with how many of them need a decision now.
 * What: the count, the two add actions, the things, and the yearly renewals.
 * Result: suggestions with their figures. It ends by saying nothing was bought or renewed (P-07).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 *            2026-12-27 — Fields stay above the keyboard; an error, or an item opened for editing
 *            from a card further down, is scrolled to.
 * Input:  [onDone]; [onOpenBuyList] — the Purchase Advisor, through :app; [modifier]; [viewModel].
 */
@Composable
fun OwnedScreen(
    onDone: () -> Unit,
    onOpenBuyList: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OwnedViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OwnedContent(uiState, viewModel::onEvent, onDone, onOpenBuyList, modifier)
}

/**
 * What a card can ask the screen for.
 * Input:  [onEvent]; [confirm] — ask before removing; [onOpenBuyList]; [provenance] — AI-OWN's.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Immutable
internal data class OwnedActions(
    val onEvent: (OwnedEvent) -> Unit,
    val confirm: (RemovalQuestion) -> Unit,
    val onOpenBuyList: () -> Unit,
    val provenance: EngineProvenance? = null,
)

/**
 * A removal waiting for a yes. Input: [title]; [body]; [event] — sent on yes.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal data class RemovalQuestion(
    val title: String,
    val body: String,
    val event: OwnedEvent,
)

/** The screen as a function of its state (ARC-004). Input: as [OwnedScreen], with [uiState] and [onEvent]. */
@Composable
internal fun OwnedContent(
    uiState: OwnedUiState,
    onEvent: (OwnedEvent) -> Unit,
    onDone: () -> Unit,
    onOpenBuyList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by remember { mutableStateOf<RemovalQuestion?>(null) }
    val actions = OwnedActions(onEvent, { question = it }, onOpenBuyList, uiState.register?.provenance)
    Column(
        // Edge-to-edge, so the keyboard covers a field unless its inset is taken before the scroll.
        modifier =
            modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoTopBar(title = stringResource(R.string.owned_title), onBack = onDone)
        if (uiState.isEmpty) {
            Text(stringResource(R.string.owned_empty), style = MaterialTheme.typography.bodyMedium)
        } else if (uiState.register != null) {
            WaitingHero(uiState.waiting, uiState.register.yearlyRenewalCost)
        }
        if (uiState.hasError) ScrollHereWhen(trigger = Unit) { ErrorLine() }
        AddSection(uiState.form, onEvent)
        Register(uiState, actions)
        CfoFootnote(stringResource(R.string.owned_nothing_done))
    }
    question?.let { RemovalDialog(it, onEvent) { question = null } }
}

/**
 * What was refused, announced: the form that caused it can be a whole list below.
 * Result: one line in the error colour. Input: none. Output: none.
 * Changelog: 2026-12-27 — Split out of [OwnedContent] and announced.
 */
@Composable
private fun ErrorLine() {
    Text(
        stringResource(R.string.owned_error),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** The one answer: how many need a decision, and what the renewals cost a year. */
@Composable
private fun WaitingHero(
    waiting: Int,
    yearly: Money,
) {
    CfoHeroCard(label = stringResource(R.string.owned_hero_label), watermark = null) {
        Text(
            if (waiting == 0) {
                stringResource(R.string.owned_hero_none)
            } else {
                pluralStringResource(R.plurals.owned_hero_waiting, waiting, waiting)
            },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (yearly > Money.ZERO) {
            Text(
                stringResource(R.string.owned_hero_yearly, maskedWholeAmount(yearly)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The open add or edit form, or the two buttons that open one. Input: [form]; [onEvent]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSection(
    form: OwnedForm?,
    onEvent: (OwnedEvent) -> Unit,
) {
    when (form) {
        is OwnedForm.Item -> ScrollHereWhen(form.id, active = form.id != null) { ItemForm(form, onEvent) }
        is OwnedForm.Renewal -> ScrollHereWhen(form.id, active = form.id != null) { RenewalForm(form, onEvent) }
        else ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
                verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            ) {
                val addItem = { onEvent(OwnedEvent.Open(OwnedForm.Item())) }
                // One filled button at a time: a question open in a card has its own.
                if (form == null) {
                    CfoButton(text = stringResource(R.string.owned_add_item), onClick = addItem)
                } else {
                    CfoSecondaryButton(text = stringResource(R.string.owned_add_item), onClick = addItem)
                }
                CfoSecondaryButton(
                    text = stringResource(R.string.owned_add_renewal),
                    onClick = { onEvent(OwnedEvent.Open(OwnedForm.Renewal())) },
                )
            }
    }
}

/** The renewals, soonest first, then the things. Input: [uiState]; [actions]. */
@Composable
private fun Register(
    uiState: OwnedUiState,
    actions: OwnedActions,
) {
    val register = uiState.register ?: return
    if (register.renewals.isNotEmpty()) {
        CfoSectionHeader(stringResource(R.string.owned_section_renewals))
        register.renewals.forEach { RenewalCard(it, actions) }
    }
    if (register.items.isNotEmpty()) {
        CfoSectionHeader(stringResource(R.string.owned_section_items))
        register.items.forEach { ItemCard(it, uiState, actions) }
    }
}

/** Asks before anything is removed. Input: [question]; [onEvent]; [onClose]. */
@Composable
private fun RemovalDialog(
    question: RemovalQuestion,
    onEvent: (OwnedEvent) -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(question.title) },
        text = { Text(question.body) },
        confirmButton = {
            TextButton(onClick = {
                onEvent(question.event)
                onClose()
            }) { Text(stringResource(R.string.owned_remove)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.owned_cancel)) } },
    )
}
