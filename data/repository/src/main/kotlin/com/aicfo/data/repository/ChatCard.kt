package com.aicfo.data.repository

import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.domain.engines.emergencyfund.BillTotals
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyFundRules
import com.aicfo.domain.engines.emergencyfund.EmergencyWhatIf
import com.aicfo.domain.engines.emergencyfund.MonthlyBill
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.safetospend.SafeToSpend

/**
 * One interactive card under a chat answer (ADR-0094; §19, P-02, P-07).
 *
 * Why:  a sentence answers one question; a decision needs the next three ("what if six months? what
 *       without the gym?"). A card holds the user's own settings and an engine's answer to them. The
 *       app picks the card from the tool that ran: a model never chooses one or fills one (P-03).
 * What: each kind keeps **what the user set** apart from **what an engine answered**, so a control moves
 *       at once and the answer follows.
 * Result: immutable values the screen draws as they are.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — Bills are told apart by id; a purchase knows whether its verdict is for its price.
 */
sealed interface ChatCard {
    /**
     * Build an emergency fund. Input: [plan] — the fund as saved; [choice], [months], [setAsideSteps] —
     * what the user is trying; [answer] — the engine's reply to exactly those.
     */
    data class EmergencyFund(
        val plan: EmergencyFundPlan,
        val choice: EmergencyCoverChoice,
        val months: Int,
        val setAsideSteps: Int,
        val answer: EmergencyWhatIf,
    ) : ChatCard {
        /** Whether the parts being tried are not the saved ones. */
        val hasChanges: Boolean get() = choice != plan.choice

        companion object {
            private val RULES = EmergencyFundRules()

            /** The months a fund may be sized for (`RULE-RUNWAY-M`). */
            val MONTHS = RULES.runwayMinMonths..RULES.runwayMaxMonths

            /** The set-aside slider's steps (`RULE-EMF-COVER`). */
            val STEPS = 0..RULES.whatIfSteps
        }
    }

    /**
     * What the recurring bills cost, and what stopping some would save. Input: [bills]; [stopped] — the
     * `MonthlyBill.id`s being imagined away, because two plans of one company share a name; [total];
     * [saved] — what the stopped ones come to; [unconfirmed] — payments that look recurring and are in
     * none of these figures.
     */
    data class Bills(
        val bills: List<MonthlyBill>,
        val stopped: Set<String>,
        val total: BillTotals,
        val saved: BillTotals,
        val unconfirmed: Int = 0,
    ) : ChatCard

    /** How the safe-to-spend figure adds up. Input: [figure] — AI-STS's own lines. */
    data class SafeToSpendWorking(val figure: SafeToSpend) : ChatCard

    /** How each budget stands, fullest first. Input: [rows] — the budgets that are set. */
    data class Budgets(val rows: List<CategoryBudget>) : ChatCard

    /**
     * The same purchase at another price. Input: [typed] — the price asked about; [step] — a
     * `PurchasePriceSteps` step; [price] — what that step comes to; [verdict] — AI-PA's card for it.
     */
    data class Purchase(
        val typed: Money,
        val step: Int,
        val price: Money,
        val verdict: PurchaseVerdictCard,
    ) : ChatCard {
        /** Whether [verdict] was given for [price]. A verdict for another price must not be shown. */
        val isJudged: Boolean get() = verdict.request.price == price
    }

    /** When the salary arrives. Input: [status] — as saved; [chosen] — what the user picked here. */
    data class PaydayPick(
        val status: PaydayStatus,
        val chosen: Payday?,
    ) : ChatCard {
        /** Whether there is a pick that is not the saved one. */
        val hasChanges: Boolean get() = chosen != null && chosen != status.payday
    }
}
