package com.aicfo.data.repository

import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus
import com.aicfo.domain.engines.emergencyfund.totals

/**
 * What is stored now and an open [ChatCard] was built from (ADR-0094 review).
 *
 * Why:  a card stays open while the same fund, bill or payday is changed on its own screen. Without this
 *       the card would show the old state, and its save button would put the old choice back.
 * Changelog: 2026-12-29 — Created.
 */
sealed interface ChatCardSaved {
    /** The emergency fund and its bills. Input: [plan]; [unconfirmed] — bills waiting for an answer. */
    data class Fund(val plan: EmergencyFundPlan, val unconfirmed: Int) : ChatCardSaved

    /** The payday. Input: [status]. */
    data class Salary(val status: PaydayStatus) : ChatCardSaved
}

/**
 * The card over a newer stored state.
 * Why:    only what the user moved and has not saved is theirs; everything else follows what is stored.
 * Result: the same card when nothing it shows has changed, or when the state is about another card. Its
 *         answer is not recalculated. Input: the receiver; [saved]. Output: [ChatCard].
 * Changelog: 2026-12-29 — Created after the ADR-0094 review.
 */
fun ChatCard.withSaved(saved: ChatCardSaved): ChatCard =
    when {
        this is ChatCard.EmergencyFund && saved is ChatCardSaved.Fund -> over(saved.plan)
        this is ChatCard.Bills && saved is ChatCardSaved.Fund -> over(saved)
        this is ChatCard.PaydayPick && saved is ChatCardSaved.Salary ->
            copy(status = saved.status, chosen = if (chosen == status.payday) saved.status.payday else chosen)
        else -> this
    }

/**
 * Whether two readings are the same fund.
 * Why:    each emission has a new time in its provenance, which is not a change anybody can see.
 * Input:  the receiver; [other]. Output: [Boolean]. Changelog: 2026-12-29 — Created.
 */
fun EmergencyFundPlan.isSameFundAs(other: EmergencyFundPlan): Boolean = copy(provenance = other.provenance) == other

/**
 * The fund half of [withSaved].
 * Why:    a fund that cannot be sized has no sliders to redraw. Input: the receiver; [newer].
 * Output: the card.
 */
private fun ChatCard.EmergencyFund.over(newer: EmergencyFundPlan): ChatCard =
    if (newer.status == EmergencyStatus.UNKNOWN || newer.isSameFundAs(plan)) {
        this
    } else {
        copy(
            plan = newer,
            choice = choice.movedFrom(plan.choice, onto = newer.choice),
            months = if (months == plan.multiplierMonths) newer.multiplierMonths else months,
        )
    }

/**
 * The bills half of [withSaved]; a bill that is gone is no longer imagined stopped.
 * Input: the receiver; [saved]. Output: the card.
 */
private fun ChatCard.Bills.over(saved: ChatCardSaved.Fund): ChatCard =
    copy(
        bills = saved.plan.bills,
        stopped = stopped intersect saved.plan.bills.map { it.id }.toSet(),
        total = saved.plan.bills.totals(),
        unconfirmed = saved.unconfirmed,
    )

/**
 * The switches the user moved, put on top of another stored choice.
 * Result: per part, the user's own setting when it differs from [stored], else the one in [onto].
 * Input:  the receiver — what the card holds; [stored] — what it was opened over; [onto] — what is stored
 *         now. Output: [EmergencyCoverChoice]. Changelog: 2026-12-29 — Created.
 */
private fun EmergencyCoverChoice.movedFrom(
    stored: EmergencyCoverChoice,
    onto: EmergencyCoverChoice,
): EmergencyCoverChoice =
    EmergencyCoverChoice(
        subscriptions = if (subscriptions == stored.subscriptions) onto.subscriptions else subscriptions,
        wants = if (wants == stored.wants) onto.wants else wants,
        investments = if (investments == stored.investments) onto.investments else investments,
    )
