package com.aicfo.domain.engines.ownership

import com.aicfo.core.model.Money

/**
 * What AI-OWN refuses to work on (ADR-0090).
 *
 * Why:  a date that does not exist or a negative price would still produce an answer, and a wrong
 *       one. Kept apart from [KbOwnershipEngine] so checking and deciding stay separate jobs.
 * Result: the first field that cannot be true, by name.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal object OwnershipChecks {
    private const val FIELD_TODAY = "ownership.today"
    private const val FIELD_PURCHASED = "ownership.purchasedOn"
    private const val FIELD_CARE = "ownership.care"
    private const val FIELD_COST = "ownership.cost"
    private const val FIELD_LIFE = "ownership.life"
    private const val FIELD_WARRANTY = "ownership.warranty"
    private const val FIELD_RENEWAL = "ownership.renewalDate"

    /** Result: the first field that cannot be true, or `null`. Input: [input]. Output: `String?`. */
    fun refusal(input: OwnershipInput): String? =
        when {
            !OwnershipDates.isIsoDate(input.todayIsoDate) -> FIELD_TODAY
            else ->
                input.items.firstNotNullOfOrNull(::refusalOf)
                    ?: input.renewals.firstNotNullOfOrNull(::refusalOf)
        }

    /**
     * Result: what is wrong with one item, or `null`. Input: [item]. Output: `String?`.
     * A purchase after today is allowed: "today" can step back when the phone changes time zone.
     */
    private fun refusalOf(item: OwnedItem): String? {
        val costs = item.care.map { it.cost } + item.price + item.repairQuote
        return when {
            !OwnershipDates.isIsoDate(item.purchasedOnIsoDate) -> FIELD_PURCHASED
            item.care.any { !OwnershipDates.isIsoDate(it.onIsoDate) } -> FIELD_CARE
            costs.filterNotNull().any { it < Money.ZERO } -> FIELD_COST
            item.lifeMonths?.let { it <= 0 } == true -> FIELD_LIFE
            item.warrantyMonths?.let { it < 0 } == true -> FIELD_WARRANTY
            else -> null
        }
    }

    /** Result: what is wrong with one renewal, or `null`. Input: [renewal]. Output: `String?`. */
    private fun refusalOf(renewal: YearlyRenewal): String? =
        when {
            !OwnershipDates.isIsoDate(renewal.dueIsoDate) -> FIELD_RENEWAL
            renewal.cost?.let { it < Money.ZERO } == true -> FIELD_COST
            else -> null
        }
}
