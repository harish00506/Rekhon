package com.aicfo.domain.engines.insight

import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import java.time.LocalDate

/**
 * Raises the cards for owned things and yearly renewals (ADR-0090; RULE-INS-DEDUP).
 *
 * Why:  beside [RankedInsightEngine] rather than in it, which is at its size limit.
 * What: one card per signal. Its period is the date the engine below gave, so the same service or
 *       renewal is one card until that date moves.
 * Result: unranked insights; the engine sorts them with the rest.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal object HouseholdInsights {
    /** Result: every card these signals raise. Input: [signals]. Output: `List<Insight>`. */
    fun from(signals: HouseholdSignals): List<Insight> =
        signals.agedItems.map {
            card(InsightType.ITEM_PAST_LIFE, it.itemId, it.label, it.endOfLifeIsoDate, it.provenance)
        } +
            signals.services.map {
                card(InsightType.ITEM_SERVICE_DUE, it.itemId, it.label, it.dueIsoDate, it.provenance)
                    .copy(amount = it.low, secondary = it.high)
            } +
            signals.renewals.map {
                card(InsightType.RENEWAL_DUE, it.renewalId, it.label, it.dueIsoDate, it.provenance)
                    .copy(amount = it.cost, quantity = it.daysLate)
            }

    /** Result: whether a figure is one that cannot be. Input: [signals]. Output: [Boolean]. */
    fun hasImpossibleFigure(signals: HouseholdSignals): Boolean =
        signals.services.any { it.low < Money.ZERO || it.high < it.low } ||
            signals.renewals.any { it.cost != null && it.cost < Money.ZERO }

    /** Result: a card dated [isoDate], carrying [from]'s provenance. */
    private fun card(
        type: InsightType,
        subject: String,
        label: String,
        isoDate: String,
        from: EngineProvenance,
    ) = Insight(
        type = type,
        subject = subject,
        subjectLabel = label,
        period = isoDate,
        amount = null,
        date = LocalDate.parse(isoDate),
        confidenceBps = from.confidenceBps,
        citations = from.evidence,
        sourceEngineId = from.engineId,
        sourceEngineVersion = from.engineVersion,
    )
}
