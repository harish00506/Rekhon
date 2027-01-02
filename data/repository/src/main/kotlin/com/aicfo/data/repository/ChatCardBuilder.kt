package com.aicfo.data.repository

import com.aicfo.core.common.getOrNull
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus
import com.aicfo.domain.engines.emergencyfund.MonthlyBill
import com.aicfo.domain.engines.emergencyfund.totals
import com.aicfo.domain.engines.purchase.PurchasePriceSteps
import com.aicfo.domain.engines.purchase.PurchaseRequest
import kotlinx.coroutines.flow.first

/**
 * Opens the card for one tool a turn called (ADR-0094).
 *
 * Why:  opening a card and answering or saving an open one are separate jobs; [RepositoryChatCards] does
 *       the second. Result: a card over today's stored state, or none when there is nothing to show.
 * Input:  the six repositories the full screens read; [calculator]. Output: the builder.
 * Changelog: 2026-12-29 — Taken out of [RepositoryChatCards], unchanged but for the unconfirmed bills.
 */
@Suppress("LongParameterList") // one per screen a card stands for
internal class ChatCardBuilder(
    private val emergencyFund: EmergencyFundRepository,
    private val safeToSpend: SafeToSpendRepository,
    private val budgets: BudgetRepository,
    private val advisor: PurchaseAdvisorRepository,
    private val payday: PaydayRepository,
    private val bills: BillRepository,
    private val calculator: ChatCalculator,
) {
    /** Input: [call]. Output: its card, or `null`. */
    suspend fun cardFor(call: ToolCall): ChatCard? =
        when (call.tool) {
            ToolName.GET_EMERGENCY_FUND -> fundCard(emergencyFund.observeEmergencyFund().first())
            ToolName.GET_SUBSCRIPTIONS -> billsCard()
            ToolName.GET_BALANCE -> safeToSpend.observeSafeToSpend().first()?.let(ChatCard::SafeToSpendWorking)
            ToolName.GET_BUDGET_STATUS -> budgetsCard()
            ToolName.PURCHASE_CHECK -> purchaseCard(call)
            ToolName.GET_PAYDAY -> paydayCard()
            ToolName.CALCULATE -> calculator.card(call)
            else -> null
        }

    /**
     * The fund as saved, with the sliders at the saved months and nothing set aside.
     * Result: `null` while the fund cannot be sized: sliders over an unknown target would only move
     *         zeros. Input: [plan]. Output: the card.
     */
    private fun fundCard(plan: EmergencyFundPlan): ChatCard? =
        if (plan.status == EmergencyStatus.UNKNOWN) {
            null
        } else {
            emergencyFund.tryOut(plan, plan.choice, plan.multiplierMonths, 0).getOrNull()?.let {
                ChatCard.EmergencyFund(plan, plan.choice, plan.multiplierMonths, 0, it)
            }
        }

    /** Output: every confirmed bill, none stopped, and how many are not counted; `null` when there are none. */
    private suspend fun billsCard(): ChatCard? {
        val counted = emergencyFund.observeEmergencyFund().first().bills
        return if (counted.isEmpty()) {
            null
        } else {
            ChatCard.Bills(
                bills = counted,
                stopped = emptySet(),
                total = counted.totals(),
                saved = emptyList<MonthlyBill>().totals(),
                unconfirmed = bills.observeUnconfirmedCount().first(),
            )
        }
    }

    /** Output: the set budgets, least left first; `null` when none is set. */
    private suspend fun budgetsCard(): ChatCard? =
        budgets.observeBudgets().first()
            .filterNot { it.isUnbudgeted }
            .sortedBy { it.status.remaining }
            .takeIf { it.isNotEmpty() }
            ?.let(ChatCard::Budgets)

    /** Input: [call] — with the item and the price. Output: the card at the typed price, or `null`. */
    private suspend fun purchaseCard(call: ToolCall): ChatCard? {
        val typed = call.arguments[ToolCall.PRICE]?.toLongOrNull()?.let(::Money) ?: return null
        val request = PurchaseRequest(call.arguments[ToolCall.ITEM].orEmpty(), typed)
        return advisor.preview(request).getOrNull()?.let {
            ChatCard.Purchase(typed, PurchasePriceSteps.TYPED, typed, it)
        }
    }

    /** Output: the payday, pre-picked as saved; `null` with no salary to attach one to. */
    private suspend fun paydayCard(): ChatCard? =
        payday.observePayday().first().takeIf { it.hasSalary }?.let { ChatCard.PaydayPick(it, it.payday) }
}
