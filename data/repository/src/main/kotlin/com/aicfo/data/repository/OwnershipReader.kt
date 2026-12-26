package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.map
import com.aicfo.core.database.entity.ApplianceEntity
import com.aicfo.core.database.entity.ApplianceServiceEntity
import com.aicfo.core.database.entity.YearlyRenewalEntity
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.appliance.Appliance
import com.aicfo.domain.engines.appliance.ApplianceAlertKind
import com.aicfo.domain.engines.appliance.ApplianceClass
import com.aicfo.domain.engines.appliance.ApplianceEngine
import com.aicfo.domain.engines.appliance.ApplianceInput
import com.aicfo.domain.engines.appliance.ApplianceOutflowLabel
import com.aicfo.domain.engines.appliance.AppliancePrediction
import com.aicfo.domain.engines.appliance.ApplianceServiceRecord
import com.aicfo.domain.engines.ownership.CareRecord
import com.aicfo.domain.engines.ownership.OwnedItem
import com.aicfo.domain.engines.ownership.OwnershipEngine
import com.aicfo.domain.engines.ownership.OwnershipInput
import com.aicfo.domain.engines.ownership.OwnershipOverview
import com.aicfo.domain.engines.ownership.YearlyRenewal
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind

/**
 * Turns stored rows into the register (ADR-0090).
 *
 * Why:  reading and writing change for different reasons, and [StoredOwnershipRepository] is the
 *       writing half. This is the only place the two engines meet: AI-OWN for age, repairs and
 *       renewals, AI-APP for the service date of the five kinds it knows.
 * Result: no arithmetic here; every date and figure is an engine's (P-03).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 * Input:  [ownership]; [appliances]; [clock] — the profile's own today (TIM-001).
 */
internal class OwnershipReader(
    private val ownership: OwnershipEngine,
    private val appliances: ApplianceEngine,
    private val clock: Clock,
) {
    /**
     * Result: the register, or AI-OWN's refusal.
     * Input:  [items]; [care]; [renewals] — one profile's live rows; [currency] — the profile's.
     * Output: `Result<OwnedRegister, AppError>`.
     */
    fun register(
        items: List<ApplianceEntity>,
        care: List<ApplianceServiceEntity>,
        renewals: List<YearlyRenewalEntity>,
        currency: AppCurrency = AppCurrency.DEFAULT,
    ): Result<OwnedRegister, AppError> {
        val careByItem = care.groupBy { it.applianceId }
        val owned = items.map { itemOf(it, careByItem[it.id].orEmpty()) }
        return assess(owned, renewals.map(::renewalOf)).map { overview ->
            OwnedRegister(
                items =
                    overview.items.map { answer ->
                        OwnedEntry(
                            answer,
                            careByItem[answer.item.id].orEmpty().map(::entryOf),
                            service(answer.item, currency),
                        )
                    },
                renewals = overview.renewals,
                yearlyRenewalCost = overview.yearlyRenewalCost,
                provenance = overview.provenance,
            )
        }
    }

    /** Result: AI-OWN's answer in the profile's today. Input: [items]; [renewals]. */
    fun assess(
        items: List<OwnedItem> = emptyList(),
        renewals: List<YearlyRenewal> = emptyList(),
    ): Result<OwnershipOverview, AppError> =
        ownership.assess(OwnershipInput(clock.today().toString(), clock.nowUtcMillis(), items, renewals))

    /** Result: the engine's item. A kind this build does not know reads as OTHER. Input: [row]; [care]. */
    fun itemOf(
        row: ApplianceEntity,
        care: List<ApplianceServiceEntity>,
    ) = OwnedItem(
        id = row.id,
        label = row.label,
        kind = ItemKind.entries.firstOrNull { it.name == row.applianceClass } ?: ItemKind.OTHER,
        purchasedOnIsoDate = row.purchasedOnIsoDate,
        price = row.purchasePriceMinor?.let(::Money),
        lifeMonths = row.lifeMonths,
        warrantyMonths = row.warrantyMonths,
        care = care.map { entryOf(it).record },
    )

    /** Result: the engine's renewal. Input: [row]. */
    fun renewalOf(row: YearlyRenewalEntity) =
        YearlyRenewal(
            id = row.id,
            label = row.label,
            kind = RenewalKind.entries.firstOrNull { it.name == row.kind } ?: RenewalKind.OTHER,
            dueIsoDate = row.dueIsoDate,
            cost = row.costMinor?.let(::Money),
        )

    /** Result: one history line. Input: [row]. */
    private fun entryOf(row: ApplianceServiceEntity) =
        CareEntry(
            id = row.id,
            record =
                CareRecord(
                    onIsoDate = row.servicedIsoDate,
                    type = CareType.entries.firstOrNull { it.name == row.careType } ?: CareType.SERVICE,
                    cost = row.costMinor?.let(::Money),
                ),
            note = row.note,
        )

    /** Result: AI-APP's next service, or `null` for a kind it does not know. Input: [item]; [currency]. */
    private fun service(
        item: OwnedItem,
        currency: AppCurrency,
    ): ServiceForecast? {
        val applianceClass = ApplianceClass.entries.firstOrNull { it.name == item.kind.name } ?: return null
        val input =
            ApplianceInput(
                appliance = Appliance(item.id, item.label, applianceClass, item.purchasedOnIsoDate),
                todayIsoDate = clock.today().toString(),
                nowUtcMillis = clock.nowUtcMillis(),
                services =
                    item.care
                        .filter { it.type == CareType.SERVICE }
                        .map { ApplianceServiceRecord(it.onIsoDate, it.cost) },
            )
        return (appliances.predict(input) as? Ok)?.value?.let { forecastOf(it, currency) }
    }

    /**
     * The part of AI-APP's answer the register shows.
     * Why:    its price list is in rupees, so another currency keeps the date and drops the price
     *         (ADR-0093): "about $600" for a ₹600 filter would be an invented figure (P-03).
     * Result: the forecast. Input: [prediction]; [currency]. Output: [ServiceForecast].
     * Changelog: 2026-12-26 — Takes the currency.
     */
    private fun forecastOf(
        prediction: AppliancePrediction,
        currency: AppCurrency,
    ): ServiceForecast {
        val cost = prediction.predictedCost.takeIf { currency == AppCurrency.INR }
        return ServiceForecast(
            dueIsoDate = prediction.nextService.dueIsoDate,
            needsAttention = prediction.alerts.any { it.kind in SERVICE_ALERTS },
            low = cost?.low,
            high = cost?.high,
            expected =
                cost?.let { prediction.scheduled.firstOrNull { it.label == ApplianceOutflowLabel.SERVICE }?.amount },
            provenance = prediction.provenance,
        )
    }

    private companion object {
        val SERVICE_ALERTS = setOf(ApplianceAlertKind.SERVICE_DUE, ApplianceAlertKind.SERVICE_OVERDUE)
    }
}
