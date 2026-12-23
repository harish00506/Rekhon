package com.aicfo.feature.owned

import com.aicfo.core.model.Money
import com.aicfo.data.repository.CareDraft
import com.aicfo.data.repository.ItemDraft
import com.aicfo.data.repository.RenewalDraft
import com.aicfo.domain.engines.ownership.OwnedItem
import com.aicfo.domain.engines.ownership.YearlyRenewal
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind

/**
 * The one form that may be open, holding what has been typed (ADR-0090; ARC-004).
 *
 * Why:  the screen has four forms and shows one at a time. One sealed value makes "two forms open"
 *       impossible to represent, and turns every keystroke into one event.
 * Result: each form knows whether it can be saved and what it becomes. Amounts are whole rupees as
 *       typed; [rupees] turns them into paise (MNY-001).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
sealed interface OwnedForm {
    /** Whether the form's button does anything. */
    val canSave: Boolean

    /** Adding a thing, or editing one when [id] is set. Blank fields are "not known". */
    data class Item(
        val id: String? = null,
        val label: String = "",
        val kind: ItemKind = ItemKind.HEADPHONES,
        val purchasedOn: String = "",
        val price: String = "",
        val lifeYears: String = "",
        val warrantyMonths: String = "",
    ) : OwnedForm {
        override val canSave get() = label.isNotBlank() && purchasedOn.isNotBlank()

        /** Result: what the repository stores. A life of 0 is refused there. Output: [ItemDraft]. */
        fun toDraft() =
            ItemDraft(
                id = id,
                label = label,
                kind = kind,
                purchasedOnIsoDate = purchasedOn,
                price = rupees(price),
                lifeMonths = lifeYears.toIntOrNull()?.times(MONTHS_PER_YEAR),
                warrantyMonths = warrantyMonths.toIntOrNull(),
            )
    }

    /** Adding a yearly renewal, or editing one when [id] is set. */
    data class Renewal(
        val id: String? = null,
        val label: String = "",
        val kind: RenewalKind = RenewalKind.DOMAIN,
        val dueOn: String = "",
        val cost: String = "",
    ) : OwnedForm {
        override val canSave get() = label.isNotBlank() && dueOn.isNotBlank()

        /** Result: what the repository stores. Output: [RenewalDraft]. */
        fun toDraft() = RenewalDraft(id, label, kind, dueOn, rupees(cost))
    }

    /** Recording a service or a repair to the item [itemId]. */
    data class Care(
        val itemId: String,
        val type: CareType = CareType.SERVICE,
        val doneOn: String = "",
        val cost: String = "",
        val note: String = "",
    ) : OwnedForm {
        override val canSave get() = doneOn.isNotBlank()

        /** Result: what the repository stores. Output: [CareDraft]. */
        fun toDraft() = CareDraft(itemId, type, doneOn, rupees(cost), note)
    }

    /** Asking whether a repair to [itemId] is worth [cost]. */
    data class Quote(
        val itemId: String,
        val cost: String = "",
    ) : OwnedForm {
        override val canSave get() = cost.isNotBlank()
    }

    companion object {
        /** Result: the edit form filled with what is on file. Input: [item]. */
        fun of(item: OwnedItem) =
            Item(
                id = item.id,
                label = item.label,
                kind = item.kind,
                purchasedOn = item.purchasedOnIsoDate,
                price = item.price.typed(),
                lifeYears = item.lifeMonths?.div(MONTHS_PER_YEAR)?.toString().orEmpty(),
                warrantyMonths = item.warrantyMonths?.toString().orEmpty(),
            )

        /** Result: the edit form filled with what is on file. Input: [renewal]. */
        fun of(renewal: YearlyRenewal) =
            Renewal(renewal.id, renewal.label, renewal.kind, renewal.dueIsoDate, renewal.cost.typed())
    }
}

/** Result: whole rupees as paise, or `null` for an empty field. Input: [typed] — digits. */
internal fun rupees(typed: String): Money? = typed.toLongOrNull()?.let { Money(it * PAISE_PER_RUPEE) }

/** Result: the amount as it would be typed, in whole rupees. */
private fun Money?.typed(): String = this?.minor?.div(PAISE_PER_RUPEE)?.toString().orEmpty()

private const val PAISE_PER_RUPEE = 100L
private const val MONTHS_PER_YEAR = 12
