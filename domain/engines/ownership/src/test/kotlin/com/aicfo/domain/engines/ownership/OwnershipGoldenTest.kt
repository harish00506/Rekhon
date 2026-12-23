package com.aicfo.domain.engines.ownership

import com.aicfo.core.common.GoldenFixture
import com.aicfo.core.common.GoldenRecord
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalKind
import com.aicfo.domain.engines.ownership.types.RenewalStage
import com.aicfo.domain.engines.ownership.types.RepairAdvice
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Holds AI-OWN to `ownership_oracle.py`, which reads the same knowledge file (ADR-0090; §21.5, P-08).
 *
 * Why:  the expected answers come from a second implementation, so a disagreement means one is wrong.
 * What: every item and renewal in the fixture, field by field, and that the fixture reaches every
 *       stage and every piece of advice.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
class OwnershipGoldenTest {
    private val engine = OwnershipEngineFactory.create()
    private val records = GoldenFixture.load(this, "/golden/ownership.txt")

    @Test
    fun `every item matches the oracle`() {
        items().forEach { record ->
            val answer = assess(record).items.single()
            val expected = LABELS.map { record.required(it) }
            val actual =
                listOf(
                    answer.ageMonths,
                    answer.endOfLifeIsoDate,
                    answer.stage,
                    text(answer.setAsideMonthly),
                    answer.warranty?.endsOnIsoDate ?: NONE,
                    answer.careSpent.minor,
                    answer.repair?.advice ?: NONE,
                    text(answer.repair?.spend),
                    text(answer.repair?.limit),
                ).map { it.toString() }
            assertEquals(record.heading, expected, actual)
        }
    }

    @Test
    fun `every renewal matches the oracle`() {
        renewals().forEach { record ->
            val overview = assess(record)
            val answer = overview.renewals.single()
            assertEquals(record.heading, record.int("expect_days"), answer.daysAway)
            assertEquals(record.heading, record.required("expect_stage"), answer.stage.name)
            assertEquals(record.heading, record.required("expect_next"), answer.nextDueIsoDate)
            assertEquals(record.heading, record.long("expect_yearly"), overview.yearlyRenewalCost.minor)
        }
    }

    @Test
    fun `the fixture reaches every stage and every piece of advice`() {
        assertEquals(LifeStage.entries.names(), items().map { it.required("expect_stage") }.toSet())
        assertEquals(RenewalStage.entries.names(), renewals().map { it.required("expect_stage") }.toSet())
        assertEquals(RepairAdvice.entries.names() + NONE, items().map { it.required("expect_advice") }.toSet())
    }

    private fun items() = records.filter { it.required("type") == "item" }

    private fun renewals() = records.filter { it.required("type") == "renewal" }

    /** Result: the engine's answer for one record. Input: [record]. Output: [OwnershipOverview]. */
    private fun assess(record: GoldenRecord): OwnershipOverview {
        val isItem = record.required("type") == "item"
        val input =
            OwnershipInput(
                todayIsoDate = record.required("today"),
                nowUtcMillis = 0L,
                items = if (isItem) listOf(itemOf(record)) else emptyList(),
                renewals = if (isItem) emptyList() else listOf(renewalOf(record)),
            )
        return (engine.assess(input) as Ok).value
    }

    private fun itemOf(record: GoldenRecord) =
        OwnedItem(
            id = "item",
            label = record.heading,
            kind = ItemKind.valueOf(record.required("kind")),
            purchasedOnIsoDate = record.required("bought"),
            price = record.longOrNull("price")?.let(::Money),
            lifeMonths = record.intOrNull("life"),
            warrantyMonths = record.intOrNull("warranty"),
            care = record.required("care").split("|").filter { it != NONE }.map(::careOf),
            repairQuote = record.longOrNull("quote")?.let(::Money),
        )

    private fun careOf(entry: String): CareRecord {
        val (date, type, cost) = entry.split(":")
        return CareRecord(date, CareType.valueOf(type), cost.toLongOrNull()?.let(::Money))
    }

    private fun renewalOf(record: GoldenRecord) =
        YearlyRenewal(
            id = "renewal",
            label = record.heading,
            kind = RenewalKind.DOMAIN,
            dueIsoDate = record.required("due"),
            cost = record.longOrNull("cost")?.let(::Money),
        )

    private fun text(amount: Money?): String = amount?.minor?.toString() ?: NONE

    private fun List<Enum<*>>.names(): Set<String> = map { it.name }.toSet()

    private companion object {
        const val NONE = "-"
        val LABELS =
            listOf(
                "expect_age",
                "expect_end",
                "expect_stage",
                "expect_aside",
                "expect_warranty",
                "expect_spent",
                "expect_advice",
                "expect_spend",
                "expect_limit",
            )
    }
}
