package com.aicfo.feature.chat

import com.aicfo.data.repository.ChatCardChange
import com.aicfo.data.repository.ChatTurn
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.ToolRegistry

/**
 * What §19's assistant screen shows (issue 10.5; ARC-004).
 *
 * Why:  one immutable data class per screen as a `StateFlow`, so the screen is a pure function of
 *       it and a test can assert the whole sequence including the moment between asking and
 *       answering — which for this screen is the interesting one.
 * What: the conversation, what is being typed, whether a question is in flight, and the chips.
 * Result: the screen renders this and nothing else.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-27 — [answeredId] and [hasAskFailed]: an ask that failed showed nothing.
 *
 * Input:  [turns] — oldest first; [typed] — the question being written; [isAsking] — true while the
 *         pipeline runs, so the screen can say it is thinking rather than looking broken;
 *         [chips] — what to offer (CHT-003); [errorCode] — the field a refusal named, or `null`;
 *         [canUndoClear] — the conversation was just deleted and can still be put back;
 *         [answeredId] — the turn that answered the last question asked here, or `null`;
 *         [hasAskFailed] — the last question got no answer at all; [extras] — the cards and the link
 *         under each answer given while this screen is open, by turn id (ADR-0094).
 * Output: an immutable value.
 */
data class ChatUiState(
    val turns: List<ChatTurn> = emptyList(),
    val typed: String = "",
    val isAsking: Boolean = false,
    val chips: List<ChatIntent> = DEFAULT_CHIPS,
    val errorCode: String? = null,
    val canUndoClear: Boolean = false,
    val answeredId: String? = null,
    val hasAskFailed: Boolean = false,
    val extras: Map<String, TurnExtras> = emptyMap(),
) {
    /** Whether the ask button does anything. */
    val canAsk: Boolean get() = typed.isNotBlank() && !isAsking

    companion object {
        /**
         * The chips a fresh conversation offers.
         * Why:    CHT-003 — chips drive discovery, and a blank box with a cursor is the worst way
         *         to introduce an assistant that can only answer a bounded set of questions. Read from
         *         the registry, so the list has one home (§6).
         * Changelog: 2026-12-29 — The registry's own; none of the old three led to a card with a control.
         */
        val DEFAULT_CHIPS: List<ChatIntent> = ToolRegistry.BUNDLED.routing.openingChips
    }
}

/**
 * Everything the user can do here (ARC-004: events flow up a sealed interface).
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
sealed interface ChatEvent {
    /** The question being typed. */
    data class Typed(val text: String) : ChatEvent

    /** Ask what has been typed. */
    data object Ask : ChatEvent

    /** Ask one of the suggested questions (CHT-003). */
    data class AskChip(val intent: ChatIntent) : ChatEvent

    /** A control on a card moved (ADR-0094). Saves nothing. */
    data class MoveCard(val key: CardKey, val change: ChatCardChange) : ChatEvent

    /** The user tapped a card's save button: the only thing in chat that writes (ADR-0094, P-07). */
    data class SaveCard(val key: CardKey) : ChatEvent

    /** Forget the conversation (CHT-004). */
    data object Clear : ChatEvent

    /** Put back the conversation just forgotten (ADR-0091). */
    data object UndoClear : ChatEvent
}
