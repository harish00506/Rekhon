package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.getOrNull
import com.aicfo.core.common.map
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.emergencyfund.totals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/**
 * The cards behind a chat answer (ADR-0094; §19, ARC-005).
 *
 * Why:  the chat screen may not reach an engine, and a card's figures must be the ones the user finds on
 *       the full screen. Every card is therefore built from the repository that screen reads.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — [observeSaved], so an open card follows what is stored.
 */
interface ChatCardRepository {
    /**
     * The cards for the tools a turn called.
     * Result: at most one per tool, in order; none for a tool that has no card or nothing to show.
     * Input:  [calls]. Output: `List<ChatCard>`.
     */
    suspend fun cardsFor(calls: List<ToolCall>): List<ChatCard>

    /**
     * Asks the engine again after a control moved. Saves nothing (P-07).
     * Result: the card with an answer that matches its controls; `Err` when a read failed.
     * Input:  [card] — already [moved]. Output: `Result<ChatCard, AppError>`.
     */
    suspend fun answered(card: ChatCard): Result<ChatCard, AppError>

    /**
     * Watches the stored state the open cards were built from.
     * Result: the fund with its bills, and the payday, each on its own change; apply one with [withSaved].
     * Input:  none. Output: `Flow<ChatCardSaved>`. Changelog: 2026-12-29 — Created.
     */
    fun observeSaved(): Flow<ChatCardSaved>

    /**
     * Saves what the card holds. Called only by the user's own tap on its button (P-07).
     * Why:    the fund is read again first, and only the switches this card moved are put on top of it, so
     *         a choice saved on another screen is never undone from here.
     * Result: the card as saved; `Err(Validation)` for a card with nothing to save.
     * Input:  [card]. Output: `Result<ChatCard, AppError>`.
     */
    suspend fun save(card: ChatCard): Result<ChatCard, AppError>

    companion object {
        /** The key for "this card has nothing to save". */
        const val NOTHING_TO_SAVE = "chat.card"
    }
}

/**
 * [ChatCardRepository] over the repositories the full screens read (ADR-0094).
 * Input:  [builder] — opens a card; [emergencyFund]; [advisor]; [payday]; [bills] — how many still wait
 *         to be confirmed. Output: the repository.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — [bills]; a save applies only the switches that were moved (ADR-0094 review).
 */
internal class RepositoryChatCards(
    private val builder: ChatCardBuilder,
    private val emergencyFund: EmergencyFundRepository,
    private val advisor: PurchaseAdvisorRepository,
    private val payday: PaydayRepository,
    private val bills: BillRepository,
) : ChatCardRepository {
    override suspend fun cardsFor(calls: List<ToolCall>): List<ChatCard> =
        // A card is an extra: a failed read leaves the checked answer standing without it.
        calls.mapNotNull { call -> runCatchingToResult { builder.cardFor(call) }.getOrNull() }

    override suspend fun answered(card: ChatCard): Result<ChatCard, AppError> =
        when (card) {
            is ChatCard.EmergencyFund ->
                emergencyFund.tryOut(card.plan, card.choice, card.months, card.setAsideSteps)
                    .map { card.copy(answer = it) }
            is ChatCard.Bills -> Ok(card.copy(saved = card.bills.filter { it.id in card.stopped }.totals()))
            is ChatCard.Purchase ->
                advisor.preview(card.verdict.request.copy(price = card.price)).map { card.copy(verdict = it) }
            is ChatCard.PaydayPick, is ChatCard.SafeToSpendWorking, is ChatCard.Budgets -> Ok(card)
        }

    override fun observeSaved(): Flow<ChatCardSaved> =
        merge(
            combine(emergencyFund.observeEmergencyFund(), bills.observeUnconfirmedCount()) { plan, unconfirmed ->
                ChatCardSaved.Fund(plan, unconfirmed)
            },
            payday.observePayday().map { ChatCardSaved.Salary(it) },
        )

    override suspend fun save(card: ChatCard): Result<ChatCard, AppError> =
        when (card) {
            is ChatCard.EmergencyFund -> saveFund(card)
            is ChatCard.PaydayPick ->
                card.chosen?.let { chosen ->
                    payday.setPayday(chosen).map { card.copy(status = payday.observePayday().first()) }
                } ?: nothingToSave()
            else -> nothingToSave()
        }

    /**
     * Stores the switches this card moved, over whatever is stored now.
     * Result: the card over the fund as saved, which is what its sliders are now measured against.
     * Input:  [card]. Output: `Result<ChatCard, AppError>`. Changelog: 2026-12-29 — Created.
     */
    private suspend fun saveFund(card: ChatCard.EmergencyFund): Result<ChatCard, AppError> {
        val current = storedFund(card)
        return emergencyFund.saveChoice(current.choice).flatMap { answered(storedFund(current)) }
    }

    /** Result: [card] over the fund stored now, its moved controls kept. Input: [card]. Output: the card. */
    private suspend fun storedFund(card: ChatCard.EmergencyFund): ChatCard.EmergencyFund {
        val stored = ChatCardSaved.Fund(emergencyFund.observeEmergencyFund().first(), unconfirmed = 0)
        return card.withSaved(stored) as ChatCard.EmergencyFund
    }

    /** Output: the refusal a card with no save button gets. */
    private fun nothingToSave() = Err(AppError.Validation(ChatCardRepository.NOTHING_TO_SAVE))
}

/** Builds [ChatCardRepository] (ARC-003). Changelog: 2026-12-28 — Created for ADR-0094. */
object ChatCardFactory {
    /**
     * Input: the six repositories the cards read. Output: [ChatCardRepository].
     * Changelog: 2026-12-29 — The bills' own repository.
     */
    @Suppress("LongParameterList") // one per screen a card stands for
    fun create(
        emergencyFund: EmergencyFundRepository,
        safeToSpend: SafeToSpendRepository,
        budgets: BudgetRepository,
        advisor: PurchaseAdvisorRepository,
        payday: PaydayRepository,
        bills: BillRepository,
    ): ChatCardRepository =
        RepositoryChatCards(
            builder = ChatCardBuilder(emergencyFund, safeToSpend, budgets, advisor, payday, bills),
            emergencyFund = emergencyFund,
            advisor = advisor,
            payday = payday,
            bills = bills,
        )
}
