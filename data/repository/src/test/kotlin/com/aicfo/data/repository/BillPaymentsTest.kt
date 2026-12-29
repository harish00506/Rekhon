package com.aicfo.data.repository

import com.aicfo.core.common.FakeClock
import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.BillCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/**
 * Which payments paid a bill (ADR-0094).
 * Why:  taking out too much shrinks the emergency fund and too little counts a bill twice; neither looks
 *       wrong on a screen. Changelog: 2026-12-29 — Created.
 */
class BillPaymentsTest {
    /** Output: a yearly plan takes its own payment only, in the month it was charged. */
    @Test
    fun `a yearly bill leaves the other months alone`() {
        val prime = BillCharge(BillPrice("amazon", null, Money(1_499_00L)), BillCycle.Months(12))
        val groceries = row("g", 800_00L, "Amazon")

        assertEquals(listOf("g"), listOf(groceries).withoutBills(listOf(prime), JULY).ids())
        val charged = listOf(row("p", 1_499_00L, "amazon "), groceries)
        assertEquals(listOf("g"), charged.withoutBills(listOf(prime), JULY).ids())
    }

    /** Output: a split payment is judged on its total and leaves whole. */
    @Test
    fun `split lines leave together`() {
        val bill = BillCharge(BillPrice("amazon", null, Money(1_499_00L)), BillCycle.Months(12))
        val lines = listOf(row("a", 1_000_00L, "Amazon", of = "t"), row("b", 499_00L, "Amazon", of = "t"))
        val alone = row("c", 499_00L, "Amazon")

        assertEquals(listOf("c"), (lines + alone).withoutBills(listOf(bill), JULY).ids())
        assertEquals(listOf("c"), (lines + alone).withoutStopped(listOf(ended("Amazon", 1_499_00L))).ids())
    }

    /** Output: a monthly bill takes one payment, the older lower price when that is all there is. */
    @Test
    fun `a monthly bill takes one payment a month`() {
        val rent = BillCharge(BillPrice("landlord", null, Money(12_000_00L)), BillCycle.Months(1))
        val old = row("old", 10_000_00L, "Landlord")
        val current = row("new", 12_000_00L, "Landlord")

        assertEquals(emptyList<String>(), listOf(old).withoutBills(listOf(rent), JULY).ids())
        assertEquals(listOf("old"), listOf(old, current).withoutBills(listOf(rent), JULY).ids())
        assertEquals(listOf("big"), listOf(row("big", 15_000_00L, "Landlord")).withoutBills(listOf(rent), JULY).ids())
    }

    /** Output: a short cycle takes as many as the month can hold, and no more. */
    @Test
    fun `a weekly bill takes up to five payments`() {
        val milk = BillCharge(BillPrice("dairy", null, Money(300_00L)), BillCycle.Days(7))
        val six = (1..6).map { row("m$it", 300_00L, "Dairy") }

        assertEquals(1, six.withoutBills(listOf(milk), JULY).size)
    }

    /** Output: a tag settles which bill a payment paid; a stopped bill also needs its own price. */
    @Test
    fun `a tagged plan is matched by its tag, and stopped at its price`() {
        val label = "Jio · Unlimited 28d"
        val bill = BillCharge(checkNotNull(rule(label, -299_00L).billPrice()), BillCycle.Days(28))
        val rows =
            listOf(
                row("risen", 349_00L, "Jio", plan = "Unlimited 28d"),
                row("other", 299_00L, "Jio", plan = "Data pack"),
                row("same", 299_00L, "Jio", plan = "unlimited 28d"),
            )

        assertEquals(listOf("other"), rows.withoutBills(listOf(bill), JULY).ids())
        assertEquals(listOf("risen", "other"), rows.withoutStopped(listOf(ended(label, 299_00L))).ids())
    }

    /** Output: money in, rows with no payee and other payees are never touched. */
    @Test
    fun `only outgoing payments to the payee count`() {
        val stopped = listOf(ended("Gym", 2_000_00L))
        val rows = listOf(row("refund", -2_000_00L, "Gym"), row("none", 2_000_00L, null), row("x", 2_000_00L, "Spa"))

        assertEquals(rows, rows.withoutStopped(stopped))
        assertEquals(rows, rows.withoutStopped(emptyList()))
        assertNull(rule("Salary", 2_000_00L).billPrice())
        assertNull(rule(" ", -2_000_00L).billPrice())
    }

    /** Output: the stop day is still the old bill's; the day after is not (rows are booked 10 July). */
    @Test
    fun `a payment after the stop stays`() {
        val rows = listOf(row("rent", 12_000_00L, "Landlord"))

        assertEquals(0, rows.withoutStopped(listOf(ended("Landlord", 12_000_00L, "2026-07-10"))).size)
        assertEquals(rows, rows.withoutStopped(listOf(ended("Landlord", 12_000_00L, "2026-07-09"))))
    }

    /** Output: the stop day is the profile's: 20:00 UTC on the 9th is the 10th in India. */
    @Test
    fun `the stop day is read in the profile's zone`() {
        val clock = FakeClock(0L, ZoneId.of("Asia/Kolkata"))
        val stoppedAt = Instant.parse("2026-07-09T20:00:00Z").toEpochMilli()
        val rule = rule("Gym", -2_000_00L)

        assertEquals("2026-07-10", rule.copy(deletedAtUtcMillis = stoppedAt).endedBill(clock)?.lastIsoDate)
        assertNull("a live rule has not ended", rule.endedBill(clock))
    }

    /** A stopped bill. Input: [label]; [paise] — positive; [lastIsoDate]. Output: [EndedBill]. */
    private fun ended(
        label: String,
        paise: Long,
        lastIsoDate: String = "2026-07-31",
    ) = EndedBill(checkNotNull(rule(label, -paise).billPrice()), lastIsoDate)

    private fun List<NatureCandidateRow>.ids(): List<String> = map { it.id }

    /** A ledger row. Input: [paid] — positive when money went out; [of] — the parent when split. */
    private fun row(
        id: String,
        paid: Long,
        merchant: String?,
        plan: String? = null,
        of: String = id,
    ) = NatureCandidateRow(
        id = id,
        transactionId = of,
        bookedOnIsoDate = "2026-07-10",
        type = "expense",
        amountMinor = -paid,
        overrideNature = null,
        merchant = merchant,
        categoryId = null,
        categoryNature = null,
        accountType = "bank",
        counterpartAccountType = null,
        recurringPlan = plan,
    )

    /** A confirmed monthly rule. Input: [name]; [amountMinor] — signed paise. Output: the row. */
    private fun rule(
        name: String,
        amountMinor: Long,
    ) = RecurringRuleEntity(
        id = name,
        profileId = "local",
        name = name,
        amountMinor = amountMinor,
        cadence = "monthly",
        nextDueIsoDate = "2026-08-10",
        source = "detected",
        isConfirmed = true,
        createdAtUtcMillis = 0L,
        updatedAtUtcMillis = 0L,
    )

    private companion object {
        val JULY: YearMonth = YearMonth.of(2026, 7)
    }
}
