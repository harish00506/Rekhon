package com.aicfo.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoBubbleSide
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoChatBubble
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTileButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.data.repository.ChatTurn
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.RefusalReason
import com.aicfo.domain.engines.chat.ReplyAuthor

/**
 * §19's assistant, on screen (issue 10.5; P-02, P-03, P-07).
 *
 * Why:  the screen's job is to make clear where the words came from. Every answer carries the model
 *       that wrote it and the rules behind its figures, a refusal says which kind of refusal it is
 *       rather than hiding behind "sorry", and the screen ends by saying the assistant never moves
 *       money — because an app that answers questions about money in sentences is exactly the one a
 *       user might expect to act on them (P-07).
 * What: the conversation, the chips, the input, and the clear.
 * Result: an assistant a user can check.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-27 — Shows that it is working, says when an ask failed, and announces both and
 *            the answer; the question box stays above the keyboard.
 *
 * Input:  [onDone]; [modifier]; [viewModel] — injected. Output: the screen.
 */
@Composable
fun ChatScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChatContent(uiState, viewModel::onEvent, onDone, modifier)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onEvent]; [onDone]; [modifier]. Output: none.
 */
@Composable
internal fun ChatContent(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        // Rekhon redesign (ADR-0083): the design's top bar — back on the left, "forget this
        // conversation" as the tile on the right once there is one.
        CfoTopBar(
            title = stringResource(R.string.chat_title),
            onBack = onDone,
            action =
                if (uiState.turns.isNotEmpty()) {
                    { CfoTileButton(CfoIcons.Erase, stringResource(R.string.chat_clear), { onEvent(ChatEvent.Clear) }) }
                } else {
                    null
                },
        )
        Text(
            stringResource(R.string.chat_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.canUndoClear) ForgottenCard(hasFailed = uiState.errorCode != null, onEvent = onEvent)
        if (uiState.turns.isEmpty() && !uiState.isAsking && !uiState.hasAskFailed) {
            Text(stringResource(R.string.chat_empty), style = MaterialTheme.typography.bodyMedium)
        }
        uiState.turns.forEach { turn ->
            val isNew = turn.id == uiState.answeredId
            ScrollHereWhen(trigger = isNew, active = isNew) { TurnCard(turn, isNew) }
        }
        if (uiState.isAsking) ScrollHereWhen(trigger = Unit) { ThinkingBubble() }
        if (uiState.hasAskFailed) ScrollHereWhen(trigger = Unit) { AskFailedBubble() }
        SuggestedQuestions(uiState, onEvent)
        AskBox(uiState, onEvent)
    }
}

/**
 * The suggested questions (CHT-003).
 * Result: one chip each, off while an answer is on its way, because the view model ignores a second
 *         question then. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-27 — Split out of [ChatContent]; off while asking; the label keeps clear of the
 *            chip's edge at a large font.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestedQuestions(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
) {
    // A flow row, not a Row: three questions do not fit across a phone, and a chip off the edge
    // of the screen is untappable however well it tests (issue 10.2's lesson).
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        uiState.chips.forEach { intent ->
            SuggestionChip(
                onClick = { onEvent(ChatEvent.AskChip(intent)) },
                enabled = !uiState.isAsking,
                label = { CfoChipLabel(stringResource(chipLabel(intent))) },
            )
        }
    }
}

/**
 * What was just deleted, with the tap that puts it back (ADR-0091).
 * Why:    the bin is one tap beside the title, and a conversation cannot be typed again.
 * Result: the card. Input: [hasFailed] — the last try did not work; [onEvent]. Output: none.
 * Changelog: 2026-12-24 — Created.
 */
@Composable
private fun ForgottenCard(
    hasFailed: Boolean,
    onEvent: (ChatEvent) -> Unit,
) {
    CfoCard {
        Text(stringResource(R.string.chat_forgotten), style = MaterialTheme.typography.bodyMedium)
        if (hasFailed) Text(stringResource(R.string.chat_undo_failed), color = MaterialTheme.colorScheme.error)
        CfoSecondaryButton(
            text = stringResource(R.string.chat_undo),
            onClick = { onEvent(ChatEvent.UndoClear) },
        )
    }
}

/**
 * The question box, the clear, and the standing promise underneath it.
 * Why:    split from the conversation above it because the two change for different reasons — and
 *         because the promise that the assistant never moves money belongs on screen, not in a
 *         help page nobody opens (P-07).
 * Result: the footer. Input: [uiState]; [onEvent]. Output: none.
 */
@Composable
private fun AskBox(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
) {
    // Rekhon redesign (ADR-0083): the design's input bar — the field and the send button on one line.
    Row(
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = uiState.typed,
            onValueChange = { onEvent(ChatEvent.Typed(it)) },
            label = { Text(stringResource(R.string.chat_input_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (uiState.canAsk) onEvent(ChatEvent.Ask) }),
            modifier = Modifier.weight(1f),
        )
        CfoButton(
            text = stringResource(R.string.chat_send),
            onClick = { onEvent(ChatEvent.Ask) },
            enabled = uiState.canAsk,
        )
    }
    CfoFootnote(stringResource(R.string.chat_nothing_moved))
}

/**
 * One exchange: what was asked, what was said, and where it came from.
 * Result: the two bubbles. Input: [turn]; [isNew] — it answers the question just asked, so it is
 *         announced; turns read back from the store are not. Output: none.
 * Changelog: 2026-12-27 — [isNew]; the question says whose it is, which only its side showed.
 */
@Composable
private fun TurnCard(
    turn: ChatTurn,
    isNew: Boolean,
) {
    val asked = "${stringResource(R.string.chat_you)}: ${turn.question}"
    // Rekhon redesign (ADR-0083): a conversation, as the design draws it — the question on the
    // right in ink, the answer on the left. The answer's words are exactly what the guardrail
    // passed (AI-ARC-004); only the frame changed.
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd)) {
        CfoChatBubble(side = CfoBubbleSide.USER) {
            Text(
                turn.question,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { contentDescription = asked },
            )
        }
        CfoChatBubble(side = CfoBubbleSide.ASSISTANT) {
            val refusal = turn.reply.refusal
            Text(
                if (refusal == null) turn.reply.text else stringResource(refusalLabel(refusal)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = if (isNew) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
            )
            ReplyEvidence(turn)
        }
    }
}

/**
 * The fine print under an answer: what it read and how many figures were checked.
 * Result: zero to three muted lines. Input: [turn]. Output: none.
 * Changelog: 2026-11-25 — Split out of [TurnCard] for the bubble layout.
 *            2026-12-04 — Rule ids in plain words; the raw input window left out.
 *            2026-12-22 — ADR-0089: who worded the answer, first.
 */
@Composable
private fun ReplyEvidence(turn: ChatTurn) {
    if (turn.reply.answered) {
        Text(
            stringResource(authorLabel(turn.wordedBy)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (turn.reply.citations.isNotEmpty()) {
        CfoWorking {
            Text(
                stringResource(
                    R.string.chat_evidence,
                    // The rule ids only. The provenance's input window ("model=template, tools=1") is
                    // for the audit trail, not for a person (screen review 2026-12-04); it stays stored.
                    turn.reply.citations.joinToString(", "),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (turn.reply.verified.isNotEmpty()) {
        Text(
            stringResource(
                R.string.chat_evidence_checked,
                pluralStringResource(R.plurals.chat_figures, turn.reply.verified.size, turn.reply.verified.size),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Result: the string resource for a refusal — §21.6 keeps the words here, not in an engine.
 * Why:    a `when`, so a new refusal reason fails to compile until it has words a user can read.
 * Input:  [reason]. Output: a resource id.
 */
internal fun refusalLabel(reason: RefusalReason): Int =
    when (reason) {
        RefusalReason.OUT_OF_SCOPE -> R.string.chat_refusal_out_of_scope
        RefusalReason.NOT_UNDERSTOOD -> R.string.chat_refusal_not_understood
        RefusalReason.NEEDS_PRICE -> R.string.chat_refusal_needs_price
        RefusalReason.NO_DATA -> R.string.chat_refusal_no_data
        RefusalReason.NO_MODEL -> R.string.chat_refusal_no_model
        RefusalReason.GUARDRAIL_BLOCKED -> R.string.chat_refusal_guardrail
    }

/**
 * Result: the line naming who worded an answer (P-02, CHT-005). Input: [author]. Output: a resource id.
 * Why:    a cloud failure falls back silently, so without this line nobody can tell Sarvam from the
 *         template. Changelog: 2026-12-22 — Created for ADR-0089.
 */
internal fun authorLabel(author: ReplyAuthor): Int =
    when (author) {
        ReplyAuthor.TEMPLATE -> R.string.chat_worded_on_phone
        ReplyAuthor.ON_DEVICE_MODEL -> R.string.chat_worded_by_phone_model
        ReplyAuthor.CLOUD_MODEL -> R.string.chat_worded_by_sarvam
    }

/**
 * Result: the words on a chip. Input: [intent]. Output: a resource id.
 * Why:    a `when` again — an intent added to the registry cannot ship without a question a person
 *         would actually type.
 */
internal fun chipLabel(intent: ChatIntent): Int =
    when (intent) {
        ChatIntent.SPEND -> R.string.chat_chip_spend
        ChatIntent.BALANCE -> R.string.chat_chip_balance
        ChatIntent.FORECAST -> R.string.chat_chip_forecast
        ChatIntent.BUDGET -> R.string.chat_chip_budget
        ChatIntent.GOALS -> R.string.chat_chip_goals
        ChatIntent.AFFORD -> R.string.chat_chip_afford
        ChatIntent.HEALTH -> R.string.chat_chip_health
        ChatIntent.DEBT -> R.string.chat_chip_debt
        ChatIntent.BUYLIST -> R.string.chat_chip_buylist
        ChatIntent.VEHICLE -> R.string.chat_chip_vehicle
    }
