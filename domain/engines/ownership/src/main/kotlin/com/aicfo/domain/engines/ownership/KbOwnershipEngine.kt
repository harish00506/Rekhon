package com.aicfo.domain.engines.ownership

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.core.model.sum
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalStage
import com.aicfo.domain.engines.ownership.types.RepairAdvice

/**
 * AI-OWN 1.0 over [OwnershipKnowledge] (ADR-0090; P-03, P-08).
 *
 * Why:  every threshold is the knowledge file's; this class only applies them.
 * Result: the same input always gives the same overview. No clock, no I/O.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 * Input:  [knowledge]. Output: an [OwnershipEngine].
 */
internal class KbOwnershipEngine(
    private val knowledge: OwnershipKnowledge = OwnershipKnowledge.BUNDLED,
) : OwnershipEngine {
    override fun assess(input: OwnershipInput): Result<OwnershipOverview, AppError> {
        OwnershipChecks.refusal(input)?.let { return Err(AppError.Validation(it)) }
        return Ok(
            OwnershipOverview(
                items =
                    input.items
                        .map { item(it, input.todayIsoDate) }
                        .sortedWith(compareBy({ it.endOfLifeIsoDate }, { it.item.id })),
                renewals =
                    input.renewals
                        .map { renewal(it, input.todayIsoDate) }
                        .sortedWith(compareBy({ it.daysAway }, { it.renewal.id })),
                yearlyRenewalCost = input.renewals.mapNotNull { it.cost }.sum(),
                provenance = provenance(input),
            ),
        )
    }

    /** Result: one item's answer. Input: [item]; [today]. Output: [ItemAssessment]. */
    private fun item(
        item: OwnedItem,
        today: String,
    ): ItemAssessment {
        val life = item.lifeMonths ?: knowledge.usualLifeMonths.getValue(item.kind)
        val end = OwnershipDates.plusMonths(item.purchasedOnIsoDate, life)
        val stage = stage(end, today)
        val warranty = warranty(item, today)
        return ItemAssessment(
            item = item,
            ageMonths = OwnershipDates.monthsBetween(item.purchasedOnIsoDate, today).coerceAtLeast(0),
            lifeMonths = life,
            lifeIsUsual = item.lifeMonths == null,
            endOfLifeIsoDate = end,
            stage = stage,
            warranty = warranty,
            careSpent = item.care.mapNotNull { it.cost }.sum(),
            setAsideMonthly = item.price?.takeIf { stage == LifeStage.PLAN_AHEAD }?.let { setAside(it, today, end) },
            repair = item.repairQuote?.let { repair(item, it, stage, warranty, today) },
        )
    }

    /** Result: the stage for an item ending on [end]. Input: two ISO dates. Output: [LifeStage]. */
    private fun stage(
        end: String,
        today: String,
    ): LifeStage =
        when {
            today >= end -> LifeStage.PAST_LIFE
            today >= OwnershipDates.plusMonths(end, -knowledge.planAheadMonths) -> LifeStage.PLAN_AHEAD
            else -> LifeStage.GOOD
        }

    /** Result: the warranty, or `null` when its length is unknown. Input: [item]; [today]. */
    private fun warranty(
        item: OwnedItem,
        today: String,
    ): WarrantyStanding? =
        item.warrantyMonths?.let { months ->
            val ends = OwnershipDates.plusMonths(item.purchasedOnIsoDate, months)
            WarrantyStanding(ends, isActive = today <= ends)
        }

    /**
     * What to put by each month.
     * Why:    `Money.split` gives the first share the odd paise, so saving that much never falls short.
     * Result: the largest equal share of [price] over the months left, at least one.
     * Input:  [price]; [today]; [end]. Output: [Money].
     */
    private fun setAside(
        price: Money,
        today: String,
        end: String,
    ): Money = price.split(OwnershipDates.monthsBetween(today, end).coerceAtLeast(1)).first()

    /**
     * Repair or replace (OWN-REPAIR).
     * Result: the advice with the two figures compared. A live warranty wins; no price means no
     *         comparison. Input: [item]; [quote]; [stage]; [warranty]; [today]. Output: [RepairVerdict].
     */
    private fun repair(
        item: OwnedItem,
        quote: Money,
        stage: LifeStage,
        warranty: WarrantyStanding?,
        today: String,
    ): RepairVerdict {
        val spend = quote + recentRepairs(item, today)
        val share = if (stage == LifeStage.PAST_LIFE) knowledge.lateMaxRepairBps else knowledge.maxRepairBps
        val limit = item.price?.percentOf(share)
        val advice =
            when {
                warranty?.isActive == true -> RepairAdvice.CLAIM_WARRANTY
                limit == null -> RepairAdvice.NEEDS_PRICE
                spend > limit -> RepairAdvice.REPLACE
                else -> RepairAdvice.REPAIR
            }
        return RepairVerdict(advice, spend, limit)
    }

    /** Result: what repairs cost in the recent window. Input: [item]; [today]. Output: [Money]. */
    private fun recentRepairs(
        item: OwnedItem,
        today: String,
    ): Money {
        val since = OwnershipDates.plusMonths(today, -knowledge.recentRepairMonths)
        return item.care.filter { it.type == CareType.REPAIR && it.onIsoDate > since }.mapNotNull { it.cost }.sum()
    }

    /** Result: one renewal's answer. Input: [renewal]; [today]. Output: [RenewalAssessment]. */
    private fun renewal(
        renewal: YearlyRenewal,
        today: String,
    ): RenewalAssessment {
        val days = OwnershipDates.daysBetween(today, renewal.dueIsoDate)
        val stage =
            when {
                days < 0 -> RenewalStage.OVERDUE
                days <= knowledge.renewalDueSoonDays -> RenewalStage.DUE_SOON
                else -> RenewalStage.LATER
            }
        return RenewalAssessment(renewal, days, stage, OwnershipDates.nextAnniversary(renewal.dueIsoDate, today))
    }

    /** Result: AI-ARC-003's provenance, citing only the rules that ran. Input: [input]. */
    private fun provenance(input: OwnershipInput): EngineProvenance {
        val fired =
            listOfNotNull(
                RULE_LIFE.takeIf { input.items.isNotEmpty() },
                RULE_REPAIR.takeIf { input.items.any { it.repairQuote != null } },
                RULE_RENEWAL.takeIf { input.renewals.isNotEmpty() },
            )
        return EngineProvenance(
            engineId = ENGINE_ID,
            engineVersion = ENGINE_VERSION,
            computedAtUtcMillis = input.nowUtcMillis,
            evidence = fired.map { RuleCitation(it, knowledge.version) },
            inputWindow = input.todayIsoDate,
        )
    }

    private companion object {
        const val ENGINE_ID = "AI-OWN"
        const val ENGINE_VERSION = "1.0"
        const val RULE_LIFE = "OWN-LIFE"
        const val RULE_REPAIR = "OWN-REPAIR"
        const val RULE_RENEWAL = "OWN-RENEWAL"
    }
}
