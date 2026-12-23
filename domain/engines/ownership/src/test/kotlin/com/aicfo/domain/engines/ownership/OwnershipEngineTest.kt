package com.aicfo.domain.engines.ownership

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import com.aicfo.core.model.sum
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind
import com.aicfo.domain.engines.ownership.types.RepairAdvice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the golden file does not say about AI-OWN (ADR-0090; §21.5).
 *
 * Why:  ordering, refusals, provenance and the money identities hold for any input, not one fixture.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
class OwnershipEngineTest {
    private val engine = OwnershipEngineFactory.create()

    @Test
    fun `an empty register is an empty answer that cites nothing`() {
        val overview = assess()

        assertTrue(overview.items.isEmpty() && overview.renewals.isEmpty())
        assertEquals(Money.ZERO, overview.yearlyRenewalCost)
        assertTrue(overview.provenance.evidence.isEmpty())
    }

    @Test
    fun `items come oldest-ending first and renewals soonest first`() {
        val overview =
            assess(
                items = listOf(ITEM.copy(id = "new", purchasedOnIsoDate = "2026-01-01"), ITEM),
                renewals = listOf(RENEWAL, RENEWAL.copy(id = "late", dueIsoDate = "2026-12-01")),
            )

        assertEquals(listOf("headset", "new"), overview.items.map { it.item.id })
        assertEquals(listOf("late", "domain"), overview.renewals.map { it.renewal.id })
    }

    @Test
    fun `the yearly cost adds up only the renewals that have a price`() {
        val overview = assess(renewals = listOf(RENEWAL, RENEWAL.copy(id = "b", cost = null), RENEWAL.copy(id = "c")))

        assertEquals(Money(2_398_00L), overview.yearlyRenewalCost)
    }

    @Test
    fun `the answer names the engine and only the rules that ran`() {
        val quoted = ITEM.copy(repairQuote = Money(1_00L))
        val provenance = assess(items = listOf(quoted), renewals = listOf(RENEWAL)).provenance

        assertEquals("AI-OWN", provenance.engineId)
        assertEquals(listOf("OWN-LIFE", "OWN-REPAIR", "OWN-RENEWAL"), provenance.evidence.map { it.ruleId })
        assertEquals(listOf("OWN-LIFE"), assess(items = listOf(ITEM)).provenance.evidence.map { it.ruleId })
    }

    @Test
    fun `the user's own life replaces the usual one, and the answer says which was used`() {
        assertTrue(assess(items = listOf(ITEM)).items.single().lifeIsUsual)
        val own = assess(items = listOf(ITEM.copy(lifeMonths = 96))).items.single()

        assertFalse(own.lifeIsUsual)
        assertEquals(96, own.lifeMonths)
    }

    @Test
    fun `without a quote there is no verdict, and without a price nothing to set aside`() {
        val ageing = ITEM.copy(purchasedOnIsoDate = "2024-03-01", price = null)

        assertNull(assess(items = listOf(ageing)).items.single().repair)
        assertNull(assess(items = listOf(ageing)).items.single().setAsideMonthly)
    }

    @Test
    fun `setting aside the monthly amount always reaches the price`() {
        // Property: whatever the price and the months left, the shares cover it and overshoot by
        // less than one paisa a month.
        for (paise in listOf(1L, 99L, 4_999_00L, 1_234_567L)) {
            for (bought in listOf("2023-07-15", "2023-08-15", "2023-09-15", "2023-10-15", "2023-11-15")) {
                val item = ITEM.copy(purchasedOnIsoDate = bought, lifeMonths = 42, price = Money(paise))
                val answer = assess(items = listOf(item)).items.single()
                val months = OwnershipDates.monthsBetween(TODAY, answer.endOfLifeIsoDate).coerceAtLeast(1)
                val saved = List(months) { answer.setAsideMonthly!! }.sum()
                assertTrue("$paise over $months", saved.minor - paise in 0 until months)
            }
        }
    }

    @Test
    fun `a dearer repair never turns replace back into repair`() {
        val advice =
            (0L..500L).map { rupees ->
                val item = ITEM.copy(repairQuote = Money(rupees * 10_00L))
                assess(items = listOf(item)).items.single().repair!!.advice
            }
        val firstReplace = advice.indexOf(RepairAdvice.REPLACE)

        assertTrue(advice.take(firstReplace).all { it == RepairAdvice.REPAIR })
        assertTrue(advice.drop(firstReplace).all { it == RepairAdvice.REPLACE })
    }

    @Test
    fun `the same input gives the same answer`() {
        assertEquals(assess(listOf(ITEM), listOf(RENEWAL)), assess(listOf(ITEM), listOf(RENEWAL)))
    }

    @Test
    fun `an item bought tomorrow is new, not refused`() {
        // The phone moved west, so its "today" is the day before the purchase.
        assertEquals(0, assess(items = listOf(ITEM.copy(purchasedOnIsoDate = "2026-12-24"))).items.single().ageMonths)
    }

    @Test
    fun `what cannot be true is refused by field`() {
        val service = CareRecord("2026-02-30", CareType.SERVICE)
        val cases =
            mapOf(
                input(items = listOf(ITEM.copy(purchasedOnIsoDate = "soon"))) to "ownership.purchasedOn",
                input(items = listOf(ITEM.copy(care = listOf(service)))) to "ownership.care",
                input(items = listOf(ITEM.copy(price = Money(-1L)))) to "ownership.cost",
                input(items = listOf(ITEM.copy(repairQuote = Money(-1L)))) to "ownership.cost",
                input(items = listOf(ITEM.copy(lifeMonths = 0))) to "ownership.life",
                input(items = listOf(ITEM.copy(warrantyMonths = -1))) to "ownership.warranty",
                input(renewals = listOf(RENEWAL.copy(dueIsoDate = ""))) to "ownership.renewalDate",
                input(renewals = listOf(RENEWAL.copy(cost = Money(-1L)))) to "ownership.cost",
                input().copy(todayIsoDate = "today") to "ownership.today",
            )
        cases.forEach { (input, field) -> assertEquals(Err(AppError.Validation(field)), engine.assess(input)) }
    }

    private fun input(
        items: List<OwnedItem> = emptyList(),
        renewals: List<YearlyRenewal> = emptyList(),
    ) = OwnershipInput(TODAY, 0L, items, renewals)

    private fun assess(
        items: List<OwnedItem> = emptyList(),
        renewals: List<YearlyRenewal> = emptyList(),
    ): OwnershipOverview = (engine.assess(input(items, renewals)) as Ok).value

    private companion object {
        const val TODAY = "2026-12-23"
        val ITEM = OwnedItem("headset", "Headset", ItemKind.HEADPHONES, "2023-11-02", Money(4_999_00L))
        val RENEWAL = YearlyRenewal("domain", "example.in", RenewalKind.DOMAIN, "2027-01-13", Money(1_199_00L))
    }
}
