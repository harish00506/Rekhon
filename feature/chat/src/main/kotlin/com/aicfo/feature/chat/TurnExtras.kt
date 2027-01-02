package com.aicfo.feature.chat

import com.aicfo.data.repository.ChatCard

/**
 * What goes under one answer besides its words (ADR-0094).
 * Why:    held by the screen and not stored: a card is a live tool over today's figures, and replaying
 *         last month's sliders from history would show numbers that are no longer true.
 * Input:  [cards]; [link] — the full screen, or `null`. Output: immutable.
 * Changelog: 2026-12-28 — Created.
 */
data class TurnExtras(
    val cards: List<LiveCard> = emptyList(),
    val link: ChatLink? = null,
) {
    /** Result: the extras with one card replaced. Input: [index]; [change]. Output: a copy. */
    fun withCard(
        index: Int,
        change: (LiveCard) -> LiveCard,
    ): TurnExtras = copy(cards = cards.mapIndexed { at, live -> if (at == index) change(live) else live })
}

/**
 * Whether a card shows, or was judged against, something stored that can change on another screen.
 * Input: the receiver. Output: [Boolean]. Changelog: 2026-12-29 — Created; a purchase follows the fund.
 */
internal fun ChatCard.followsWhatIsStored(): Boolean =
    when (this) {
        is ChatCard.EmergencyFund, is ChatCard.Bills, is ChatCard.PaydayPick, is ChatCard.Purchase -> true
        is ChatCard.SafeToSpendWorking, is ChatCard.Budgets, is ChatCard.Calculator -> false
    }

/**
 * One card and how its last action went.
 * Input:  [card]; [hasFailed] — the last recalculation or save did not work; [isSaved] — the last tap on
 *         its button did; [isOutdated] — what its answer was judged against has changed since, so the
 *         answer must not be shown. Output: immutable.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *            2026-12-29 — [isOutdated], for a purchase judged against an older fund.
 */
data class LiveCard(
    val card: ChatCard,
    val hasFailed: Boolean = false,
    val isSaved: Boolean = false,
    val isOutdated: Boolean = false,
)

/**
 * Which card an event is about.
 * Input:  [turnId]; [index] — its place under that answer. Output: immutable.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 */
data class CardKey(
    val turnId: String,
    val index: Int,
)

/** Output: where every open card is, as a list of its own. Input: the receiver — the screen's state. */
internal fun ChatUiState.openCards(): List<CardKey> =
    extras.flatMap { (turnId, under) -> under.cards.indices.map { CardKey(turnId, it) } }
