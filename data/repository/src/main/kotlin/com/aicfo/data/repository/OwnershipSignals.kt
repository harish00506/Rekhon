package com.aicfo.data.repository

import com.aicfo.domain.engines.insight.AgedItemSignal
import com.aicfo.domain.engines.insight.HouseholdSignals
import com.aicfo.domain.engines.insight.RenewalSignal
import com.aicfo.domain.engines.insight.ServiceSignal
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalStage

/**
 * What the register tells the rest of the app (ADR-0090; §7.2, §9).
 *
 * Why:  the feed and the forecast each want a part of the register in their own terms.
 * Result: only what needs a person goes to the feed, and only dated, priced, future costs go to the
 *         forecast. Nothing is computed here.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal object OwnershipSignals {
    /** Result: the feed's signals. Input: [register]. Output: [HouseholdSignals]. */
    fun household(register: OwnedRegister) =
        HouseholdSignals(
            agedItems =
                register.items.filter { it.assessment.stage == LifeStage.PAST_LIFE }.map { entry ->
                    val answer = entry.assessment
                    AgedItemSignal(answer.item.id, answer.item.label, answer.endOfLifeIsoDate, register.provenance)
                },
            services =
                register.items.mapNotNull { entry ->
                    entry.service?.takeIf { it.needsAttention }?.let { service ->
                        val item = entry.assessment.item
                        // The feed's card states a price, so without one the item's own pill says it.
                        val low = service.low ?: return@mapNotNull null
                        val high = service.high ?: return@mapNotNull null
                        ServiceSignal(
                            itemId = item.id,
                            label = item.label,
                            dueIsoDate = service.dueIsoDate,
                            low = low,
                            high = high,
                            provenance = service.provenance,
                        )
                    }
                },
            renewals =
                register.renewals.filter { it.stage != RenewalStage.LATER }.map { answer ->
                    RenewalSignal(
                        renewalId = answer.renewal.id,
                        label = answer.renewal.label,
                        dueIsoDate = answer.renewal.dueIsoDate,
                        cost = answer.renewal.cost,
                        provenance = register.provenance,
                        daysLate = answer.daysAway.takeIf { it < 0 }?.let { -it },
                    )
                },
        )

    /** Result: services and renewals with a price and a date still ahead. Input: [register]. */
    fun outflows(register: OwnedRegister): List<OwnedOutflow> {
        val services =
            register.items.mapNotNull { entry ->
                val service = entry.service
                service?.expected?.let { OwnedOutflow(entry.assessment.item.label, service.dueIsoDate, it) }
            }
        val renewals =
            register.renewals.filter { it.stage != RenewalStage.OVERDUE }.mapNotNull { answer ->
                answer.renewal.cost?.let { OwnedOutflow(answer.renewal.label, answer.renewal.dueIsoDate, it) }
            }
        return services + renewals
    }
}
