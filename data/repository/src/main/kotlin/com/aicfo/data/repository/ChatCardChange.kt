package com.aicfo.data.repository

import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.core.model.Payday
import com.aicfo.domain.engines.calculator.CalculatorSteps
import com.aicfo.domain.engines.calculator.CalculatorTerms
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

    /** Another number in a calculator, or another calculator (ADR-0099). */
    sealed interface Calculation : ChatCardChange {
        /** The amount, as typed. */
        data class Amount(val text: String) : Calculation

        /** What is already saved towards a goal, as typed. */
        data class Saved(val text: String) : Calculation

        /** The yearly rate, as a `CalculatorSteps` stop. */
        data class Rate(val step: Int) : Calculation

        /** What new bonds pay, as a `CalculatorSteps` stop. */
        data class MarketRate(val step: Int) : Calculation

        /** How long, as a `CalculatorSteps` stop. */
        data class Time(val step: Int) : Calculation

        /** Another calculator, on its own starting values. */
        data class Kind(val kind: CalculatorKind) : Calculation
    }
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
        is ChatCard.Calculator -> if (change is ChatCardChange.Calculation) moved(change) else this
        is ChatCard.SafeToSpendWorking, is ChatCard.Budgets -> this
    }

/**
 * The calculator half of [moved].
 * Why:    an amount that cannot be read becomes zero, which the card reports as not usable; it is never
 *         guessed at. Input: the receiver; [change]. Output: the card. Changelog: 2027-01-02 — ADR-0099.
 */
private fun ChatCard.Calculator.moved(change: ChatCardChange.Calculation): ChatCard =
    when (change) {
        is ChatCardChange.Calculation.Amount ->
            copy(amountText = change.text, terms = terms.copy(amount = typed(change.text)))
        is ChatCardChange.Calculation.Saved ->
            copy(savedText = change.text, terms = terms.copy(saved = typed(change.text)))
        is ChatCardChange.Calculation.Rate -> copy(terms = terms.copy(rateBps = CalculatorSteps.rateAt(change.step)))
        is ChatCardChange.Calculation.MarketRate ->
            copy(terms = terms.copy(marketRateBps = CalculatorSteps.rateAt(change.step)))
        is ChatCardChange.Calculation.Time -> copy(terms = terms.copy(months = CalculatorSteps.monthsAt(change.step)))
        is ChatCardChange.Calculation.Kind ->
            ChatCard.Calculator.opening(CalculatorTerms.startOf(change.kind), answer = null)
    }

/** Input: [text] — as typed. Output: the amount, or nothing when it is not one. */
private fun typed(text: String): Money = MoneyFormatter.parse(text) ?: Money.ZERO

/** The emergency-fund half of [moved]. Input: the receiver; [change]. Output: the card. */
private fun ChatCard.EmergencyFund.moved(change: ChatCardChange): ChatCard =
    when (change) {
        is ChatCardChange.CoverParts -> copy(choice = change.choice)
        is ChatCardChange.CoverMonths -> copy(months = change.months)
        is ChatCardChange.SetAside -> copy(setAsideSteps = change.steps)
        else -> this
    }
