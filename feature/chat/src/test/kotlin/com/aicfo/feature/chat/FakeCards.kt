package com.aicfo.feature.chat

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardRepository
import com.aicfo.data.repository.ChatCardSaved
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * The chat's cards, answered when a test lets them (ADR-0094).
 * Why:    what can go wrong with a card is about *when* an answer, a save or a stored change arrives.
 * Result: a purchase card for `purchase_check`, else [opened]; [gate] holds an answer back, [saveGate] a
 *         save, and [failure] fails both. Changelog: 2026-12-29 — Out of `ChatViewModelTest`; [saveGate].
 */
internal class FakeCards : ChatCardRepository {
    val opened = ChatCardFixtures.fund()
    val answer = ChatCardFixtures.fund(steps = 20).answer
    var gate: CompletableDeferred<Unit>? = null
    var saveGate: CompletableDeferred<Unit>? = null
    var failure: AppError? = null
    var saves = 0
    var recalculations = 0
    val stored = MutableSharedFlow<ChatCardSaved>()

    override fun observeSaved(): Flow<ChatCardSaved> = stored

    override suspend fun cardsFor(calls: List<ToolCall>): List<ChatCard> =
        calls.map { if (it.tool == ToolName.PURCHASE_CHECK) ChatCardFixtures.purchase(left = 5_00L) else opened }

    override suspend fun answered(card: ChatCard): Result<ChatCard, AppError> {
        recalculations++
        gate?.await()
        return failure?.let { Err(it) } ?: Ok(answerTo(card))
    }

    private fun answerTo(card: ChatCard): ChatCard =
        when (card) {
            is ChatCard.EmergencyFund -> card.copy(answer = answer)
            is ChatCard.Purchase ->
                card.copy(verdict = card.verdict.copy(request = card.verdict.request.copy(price = card.price)))
            else -> card
        }

    override suspend fun save(card: ChatCard): Result<ChatCard, AppError> {
        saves++
        saveGate?.await()
        return failure?.let { Err(it) } ?: Ok(card)
    }
}
