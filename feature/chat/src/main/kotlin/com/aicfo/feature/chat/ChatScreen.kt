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
import androidx.compose.ui.platform.LocalFocusManager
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
 *            2026-12-28 — Interactive cards and a way to the full screen under an answer (ADR-0094).
 *
 * Input:  [onDone]; [onOpen] — goes to the screen behind an answer; [modifier]; [viewModel] — injected.
 * Output: the screen.
 */
@Composable
fun ChatScreen(
    onDone: () -> Unit,
    onOpen: (ChatLink) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChatContent(uiState, viewModel::onEvent, onDone, modifier, onOpen)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onEvent]; [onDone]; [modifier]; [onOpen].
 * Output: none.
 */
@Composable
internal fun ChatContent(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (ChatLink) -> Unit = {},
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
        Conversation(uiState, onEvent, onOpen)
        SuggestedQuestions(uiState, onEvent)
        AskBox(uiState, onEvent)
    }
}

/**
 * Every exchange with what goes under it, then what is happening to the last question.
 * Result: laid out by the caller's column. Input: [uiState]; [onEvent]; [onOpen]. Output: none.
 * Changelog: 2026-12-28 — Split out of [ChatContent].
 */
@Composable
private fun Conversation(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
    onOpen: (ChatLink) -> Unit,
) {
    uiState.turns.forEach { turn ->
        val isNew = turn.id == uiState.answeredId
        ScrollHereWhen(trigger = isNew, active = isNew) { TurnCard(turn, isNew) }
        uiState.extras[turn.id]?.let { TurnExtrasView(turn.id, it, onEvent, onOpen) }
    }
    if (uiState.isAsking) ScrollHereWhen(trigger = Unit) { ThinkingBubble() }
    if (uiState.hasAskFailed) ScrollHereWhen(trigger = Unit) { AskFailedBubble() }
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
 * Changelog: 2027-01-02 — Asking puts the keyboard away (ADR-0099).
 */
@Composable
private fun AskBox(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
) {
    // The keyboard would cover the card that answers, so asking puts it away (ADR-0099).
    val focus = LocalFocusManager.current
    val ask = {
        focus.clearFocus()
        onEvent(ChatEvent.Ask)
    }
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
            keyboardActions = KeyboardActions(onSend = { if (uiState.canAsk) ask() }),
            modifier = Modifier.weight(1f),
        )
        CfoButton(
            text = stringResource(R.string.chat_send),
            onClick = ask,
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
