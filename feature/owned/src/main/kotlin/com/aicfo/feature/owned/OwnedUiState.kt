package com.aicfo.feature.owned

import com.aicfo.data.repository.OwnedRegister
import com.aicfo.domain.engines.ownership.RepairVerdict
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalStage

/**
 * The "things you own" screen's state (ADR-0090; ARC-004).
 *
 * Input:  [register] — `null` until loaded; [form] — the open form, if any; [verdict] — the answer to
 *         the open quote; [buyListedItemId] — the item just put on the buy list; [hasError] — the
 *         last write or read was refused.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnedUiState(
    val register: OwnedRegister? = null,
    val form: OwnedForm? = null,
    val verdict: RepairVerdict? = null,
    val buyListedItemId: String? = null,
    val hasError: Boolean = false,
) {
    /** Whether the register has loaded and holds nothing. */
    val isEmpty: Boolean get() = register != null && register.items.isEmpty() && register.renewals.isEmpty()

    /** The screen's one answer: how many things and renewals are waiting for a decision. */
    val waiting: Int
        get() =
            register?.let { all ->
                all.items.count { it.assessment.stage == LifeStage.PAST_LIFE || it.service?.needsAttention == true } +
                    all.renewals.count { it.stage != RenewalStage.LATER }
            } ?: 0
}

/**
 * What the user can do here (ADR-0090; ARC-004).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
sealed interface OwnedEvent {
    /** Open [form] in place of any other. */
    data class Open(val form: OwnedForm) : OwnedEvent

    /** Something was typed or chosen in the open form. */
    data class Change(val form: OwnedForm) : OwnedEvent

    /** Close the form and drop what was typed. */
    data object Close : OwnedEvent

    /** Save the open form, or ask its question. */
    data object Save : OwnedEvent

    data class RemoveItem(val itemId: String) : OwnedEvent

    data class RemoveCare(val careId: String) : OwnedEvent

    data class RemoveRenewal(val renewalId: String) : OwnedEvent

    /** The user renewed it; its date moves on a year. */
    data class MarkRenewed(val renewalId: String) : OwnedEvent

    /** Put a replacement on the buy list at the price paid for the old one. */
    data class PutOnBuyList(val itemId: String) : OwnedEvent
}
