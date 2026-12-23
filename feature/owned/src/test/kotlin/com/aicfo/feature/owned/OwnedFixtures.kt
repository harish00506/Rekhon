package com.aicfo.feature.owned

import com.aicfo.core.common.Ok
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.data.repository.CareEntry
import com.aicfo.data.repository.OwnedEntry
import com.aicfo.data.repository.OwnedRegister
import com.aicfo.data.repository.ServiceForecast
import com.aicfo.domain.engines.ownership.CareRecord
import com.aicfo.domain.engines.ownership.OwnedItem
import com.aicfo.domain.engines.ownership.OwnershipEngineFactory
import com.aicfo.domain.engines.ownership.OwnershipInput
import com.aicfo.domain.engines.ownership.RepairVerdict
import com.aicfo.domain.engines.ownership.YearlyRenewal
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind

/**
 * One register for this module's tests, answered by the real AI-OWN (ADR-0090; P-03).
 * Why:    the screenshots, the UI test and the view-model test should all look at the same things.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal object OwnedFixtures {
    const val HEADSET_ID = "headset"
    const val FRIDGE_ID = "fridge"
    const val DOMAIN_ID = "domain"

    private const val TODAY = "2026-12-23"
    private const val NOW = 1_782_000_000_000L

    val headset =
        OwnedItem(HEADSET_ID, "Sony headset", ItemKind.HEADPHONES, "2023-11-02", Money(4_999_00L), null, 12)
    private val repair = CareRecord("2026-08-10", CareType.REPAIR, Money(900_00L))
    private val fridge = OwnedItem(FRIDGE_ID, "Fridge", ItemKind.REFRIGERATOR, "2025-02-14", null)
    private val domain =
        YearlyRenewal(DOMAIN_ID, "example.in", RenewalKind.DOMAIN, "2027-01-13", Money(1_199_00L))

    /** Result: a headset past its life, a fridge with a service due, and a domain due soon. */
    fun register(): OwnedRegister {
        val overview = assess(listOf(headset.copy(care = listOf(repair)), fridge), listOf(domain))
        val service =
            ServiceForecast(
                dueIsoDate = "2026-12-14",
                needsAttention = true,
                low = Money(500_00L),
                high = Money(1_500_00L),
                expected = null,
                provenance = EngineProvenance("AI-APP", "1.0", NOW, listOf(RuleCitation("APP-KB.service", "1.0"))),
            )
        return OwnedRegister(
            items =
                overview.items.map { answer ->
                    when (answer.item.id) {
                        HEADSET_ID -> OwnedEntry(answer, listOf(CareEntry("care", repair, "New cable")))
                        else -> OwnedEntry(answer, service = service)
                    }
                },
            renewals = overview.renewals,
            yearlyRenewalCost = overview.yearlyRenewalCost,
            provenance = overview.provenance,
        )
    }

    /** Result: nothing recorded. */
    fun emptyRegister(): OwnedRegister = register().copy(items = emptyList(), renewals = emptyList())

    /** Result: the engine's answer to a repair of the headset. Input: [quote]. */
    fun verdict(quote: Money): RepairVerdict =
        assess(listOf(headset.copy(care = listOf(repair), repairQuote = quote)), emptyList()).items.single().repair!!

    private fun assess(
        items: List<OwnedItem>,
        renewals: List<YearlyRenewal>,
    ) = (OwnershipEngineFactory.create().assess(OwnershipInput(TODAY, NOW, items, renewals)) as Ok).value
}
