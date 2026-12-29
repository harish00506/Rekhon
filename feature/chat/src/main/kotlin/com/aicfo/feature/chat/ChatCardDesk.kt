package com.aicfo.feature.chat

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.data.repository.ChatCardRepository
import com.aicfo.data.repository.ChatCardSaved
import com.aicfo.data.repository.ChatTurn
import com.aicfo.data.repository.isSameFundAs
import com.aicfo.data.repository.moved
import com.aicfo.data.repository.withSaved
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Runs the interactive cards for the chat view model (ADR-0094; ARC-004, P-03, P-07).
 *
 * Why:  asking a question and moving a slider under an old answer are separate jobs; the view model
 *       already does the first. The control moves at once and the engine's answer follows. A newer
 *       movement cancels the older recalculation, so a slow answer can never land under a control that
 *       has moved on.
 *       An open card also follows what is stored: the fund or the payday may be changed on its own
 *       screen, and a card that did not notice would save the old state back.
 * Result: the `extras` of [ChatUiState], kept up to date. It computes nothing itself.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — Open cards follow the stored fund, bills and payday (ADR-0094 review).
 *            2026-12-29 — A move waits out a save, and a changed fund has open purchases judged again.
 *
 * Input:  [repository]; [state] — the screen's state; [scope] — the view model's (ARC-006). Output: it.
 */
internal class ChatCardDesk(
    private val repository: ChatCardRepository,
    private val state: MutableStateFlow<ChatUiState>,
    private val scope: CoroutineScope,
) {
    private val recalculating = mutableMapOf<CardKey, Job>()

    /** The saves still being written; a newer stored state waits for them instead of cancelling them. */
    private val saving = mutableMapOf<CardKey, Job>()

    /** Watches what is stored, from the first card that needs it until [clear]. */
    private var watching: Job? = null

    /** The last stored fund seen, which the open purchase verdicts were judged against. */
    private var fund: EmergencyFundPlan? = null

    /**
     * Puts the cards and the link under a new answer.
     * Why:    a refusal gets the link but no card: the screen it names is where the missing data goes.
     * Result: the turn's extras. Input: [turn]. Output: none.
     */
    suspend fun open(turn: ChatTurn) {
        val calls = turn.reply.calls
        val extras =
            TurnExtras(
                cards = if (turn.reply.answered) repository.cardsFor(calls).map(::LiveCard) else emptyList(),
                link = calls.firstNotNullOfOrNull { ChatLink.behind(it.tool) },
            )
        state.update { it.copy(extras = it.extras + (turn.id to extras)) }
        if (extras.cards.any { it.card.followsWhatIsStored() }) watch()
    }

    /**
     * Moves a control.
     * Why:    a move during a save would drop the save's result, and one that puts a switch back would
     *         then be lost without a trace. So a card does not move while it is being written.
     * Result: the control moves now, its answer follows. Input: [key]; [change]. Output: none.
     * Changelog: 2026-12-29 — Ignored while the card is being saved.
     */
    fun move(
        key: CardKey,
        change: ChatCardChange,
    ) {
        if (saving[key]?.isActive == true) return
        val moved = cardAt(key)?.moved(change) ?: return
        replace(key) { LiveCard(moved, isOutdated = it.isOutdated) }
        run(key) { repository.answered(moved) }
    }

    /** Result: the card is saved, or says that it was not. Input: [key]. Output: none. */
    fun save(key: CardKey) {
        val card = cardAt(key) ?: return
        run(key, saves = true) { repository.save(card) }
        recalculating[key]?.let { saving[key] = it }
    }

    /** Result: every card is gone, with its work and the watch. Input: none. Output: none. */
    fun clear() {
        watching?.cancel()
        watching = null
        fund = null
        saving.clear()
        recalculating.values.forEach { it.cancel() }
        recalculating.clear()
        state.update { it.copy(extras = emptyMap()) }
    }

    /**
     * Follows what is stored while a card needs it.
     * Why:    one watch for every card, started once. A failed read ends it and the cards stay as they are;
     *         the next answer with such a card starts it again.
     * Input: none. Output: none. Changelog: 2026-12-29 — Created.
     */
    private fun watch() {
        if (watching?.isActive == true) return
        watching =
            repository.observeSaved()
                .onEach { saved ->
                    // A list of its own, because refreshing a card changes the state.
                    state.value.openCards().forEach { refresh(it, saved) }
                    if (saved is ChatCardSaved.Fund) judgeAgain(saved.plan)
                }
                .catch { }
                .launchIn(scope)
    }

    /**
     * Brings one card up to a newer stored state.
     * Why:    most emissions change nothing the card shows; those must not clear "Saved." or recalculate.
     * Result: the card over the new state, then its answer. Input: [key]; [saved]. Output: none.
     */
    private suspend fun refresh(
        key: CardKey,
        saved: ChatCardSaved,
    ) {
        saving[key]?.join()
        val card = cardAt(key) ?: return
        val newer = card.withSaved(saved)
        if (newer == card) return
        replace(key) { it.copy(card = newer) }
        run(key) { repository.answered(newer) }
    }

    /**
     * Has the open purchases judged against a changed fund.
     * Why:    a verdict given against the old target may be wrong advice now. One change in the app can
     *         arrive as several funds; each restarts the short wait, so the engine is asked once.
     * Result: the old verdicts are hidden at once and new ones follow; nothing for the first fund seen or
     *         an unchanged one. Input: [newer] — the fund stored now. Output: none.
     * Changelog: 2026-12-29 — Created.
     */
    private fun judgeAgain(newer: EmergencyFundPlan) {
        val hasChanged = fund?.isSameFundAs(newer) == false
        fund = newer
        if (!hasChanged) return
        state.value.openCards().forEach { key ->
            val card = cardAt(key) as? ChatCard.Purchase ?: return@forEach
            replace(key) { it.copy(hasFailed = false, isOutdated = true) }
            run(key) {
                delay(SETTLE_MILLIS)
                repository.answered(card)
            }
        }
    }

    /**
     * Runs one card's work, replacing whatever that card was still doing.
     * Result: the new card, or the old one marked as failed. Input: [key]; [saves]; [work]. Output: none.
     */
    private fun run(
        key: CardKey,
        saves: Boolean = false,
        work: suspend () -> Result<ChatCard, AppError>,
    ) {
        recalculating[key]?.cancel()
        recalculating[key] =
            scope.launch {
                when (val result = work()) {
                    is Ok -> replace(key) { LiveCard(result.value, isSaved = saves) }
                    is Err -> replace(key) { it.copy(hasFailed = true, isSaved = false) }
                }
            }
    }

    /** Input: [key]. Output: the card there now, or `null` when it is gone. */
    private fun cardAt(key: CardKey): ChatCard? = state.value.extras[key.turnId]?.cards?.getOrNull(key.index)?.card

    /** Result: one card changed in the state. Input: [key]; [change]. Output: none. */
    private fun replace(
        key: CardKey,
        change: (LiveCard) -> LiveCard,
    ) = state.update { current ->
        val extras = current.extras[key.turnId] ?: return@update current
        current.copy(extras = current.extras + (key.turnId to extras.withCard(key.index, change)))
    }

    private companion object {
        /** How long the stored fund must be quiet before a purchase is judged again. */
        const val SETTLE_MILLIS = 300L
    }
}
