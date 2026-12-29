package com.aicfo.data.repository

import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Payday
import com.aicfo.domain.engines.purchase.PurchasePriceSteps

/**
 * One movement of a control on a [ChatCard] (ADR-0094).
 * Why:  a closed set, so a control the screen adds must say what it changes. None of these saves
 *       anything: saving is its own tap (P-07).
 * Changelog: 2026-12-28 — Created.
 */
sealed interface ChatCardChange {
    /** The emergency fund's optional parts. */
    data class CoverParts(val choice: EmergencyCoverChoice) : ChatCardChange

    /** How many months to hold. */
    data class CoverMonths(val months: Int) : ChatCardChange

    /** How far along the monthly set-aside slider. */
    data class SetAside(val steps: Int) : ChatCardChange

    /** Imagine a bill stopped, or put it back. Input: [billId] — `MonthlyBill.id`; [stopped]. */
    data class StopBill(val billId: String, val stopped: Boolean) : ChatCardChange

    /** Another price for the same thing. */
    data class PriceStep(val step: Int) : ChatCardChange

    /** Another payday. */
    data class PickPayday(val payday: Payday) : ChatCardChange
}

/**
 * The card with the control moved and its answer not yet recalculated.
 * Why:    the control has to follow the finger; the answer may need the database. A change meant for
 *         another kind of card leaves this one as it was.
 * Result: the card. Input: the receiver; [change]. Output: [ChatCard]. Changelog: 2026-12-28 — ADR-0094.
 */
fun ChatCard.moved(change: ChatCardChange): ChatCard =
    when (this) {
        is ChatCard.EmergencyFund -> moved(change)
        is ChatCard.Bills ->
            if (change is ChatCardChange.StopBill) {
                copy(stopped = if (change.stopped) stopped + change.billId else stopped - change.billId)
            } else {
                this
            }
        is ChatCard.Purchase ->
            if (change is ChatCardChange.PriceStep) {
                copy(step = change.step, price = PurchasePriceSteps.priceAt(typed, change.step))
            } else {
                this
            }
        is ChatCard.PaydayPick -> if (change is ChatCardChange.PickPayday) copy(chosen = change.payday) else this
        is ChatCard.SafeToSpendWorking, is ChatCard.Budgets -> this
    }

/** The emergency-fund half of [moved]. Input: the receiver; [change]. Output: the card. */
private fun ChatCard.EmergencyFund.moved(change: ChatCardChange): ChatCard =
    when (change) {
        is ChatCardChange.CoverParts -> copy(choice = change.choice)
        is ChatCardChange.CoverMonths -> copy(months = change.months)
        is ChatCardChange.SetAside -> copy(setAsideSteps = change.steps)
        else -> this
    }
