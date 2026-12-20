package com.aicfo.domain.engines.recurring

import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * One payee, several recurring costs: price tiers and tagged plans (engine 1.2).
 *
 * Why:  the owner's case — Jio sells plans at several prices and validities, and data add-ons in
 *       between. One group per payee demanded every amount sit within 5% of one median, so a single
 *       ₹19 add-on rejected the whole payee and nothing was tracked. These tests pin the split.
 * What: an add-on no longer hides a plan; two plans become two series; a tagged plan survives a
 *       price rise; money in and money out never share a tier; the label and order.
 * Result: each recurring cost of a payee is proposed on its own.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
class RecurringTiersTest {
    private val engine = RecurringEngineFactory.create()

    /** A ₹19 add-on between ₹299 recharges is ignored instead of hiding the plan. */
    @Test
    fun `an add-on no longer hides the plan`() {
        val rows =
            listOf(
                jio("a", -299_00L, "2026-09-01"),
                jio("b", -19_00L, "2026-09-12"),
                jio("c", -299_00L, "2026-09-29"),
                jio("d", -299_00L, "2026-10-27"),
            )

        val series = detect(rows).single()

        assertEquals(Money(-299_00L), series.medianAmount)
        assertEquals(listOf("a", "c", "d"), series.occurrences.map { it.transactionId })
        assertEquals(28, series.everyDays)
    }

    /** A 28-day ₹299 plan and an 84-day ₹719 plan on one payee are two series. */
    @Test
    fun `two plans on one payee are two series`() {
        val rows =
            listOf("2026-01-01", "2026-01-29", "2026-02-26").mapIndexed { i, d -> jio("s$i", -299_00L, d) } +
                listOf("2025-07-01", "2025-09-23", "2025-12-16").mapIndexed { i, d -> jio("l$i", -719_00L, d) }

        val series = detect(rows)

        assertEquals(listOf(Money(-299_00L), Money(-719_00L)), series.map { it.medianAmount })
        assertEquals(listOf(28, 84), series.map { it.everyDays })
        assertEquals("an automatic tier carries no plan", listOf(null, null), series.map { it.plan })
    }

    /** A tagged plan stays one series through a price rise that would split it into two tiers. */
    @Test
    fun `a tagged plan survives a price rise`() {
        val rows =
            listOf(
                jio("a", -239_00L, "2026-05-01", plan = "Unlimited 28d"),
                jio("b", -239_00L, "2026-05-29", plan = "unlimited 28D "),
                jio("c", -299_00L, "2026-06-26", plan = "Unlimited 28d"),
            )

        val series = detect(rows).single()

        assertEquals("Unlimited 28d", series.plan)
        assertEquals("Jio${PLAN_SEPARATOR}Unlimited 28d", series.label)
        assertEquals(3, series.occurrences.size)
    }

    /** Untagged, the same price rise is two tiers, neither long enough to be a series. */
    @Test
    fun `untagged, a price rise splits the tiers`() {
        val rows =
            listOf(
                jio("a", -239_00L, "2026-05-01"),
                jio("b", -239_00L, "2026-05-29"),
                jio("c", -299_00L, "2026-06-26"),
            )

        val series = detect(rows)

        assertEquals("only the ₹239 pair is left, a monthly-looking two", 1, series.size)
        assertEquals(Money(-239_00L), series.single().medianAmount)
    }

    /** A refund and a charge of the same size never share a tier. */
    @Test
    fun `money in and money out never share a tier`() {
        val rows =
            listOf(
                jio("o1", -299_00L, "2026-09-01"),
                jio("i1", 299_00L, "2026-09-02"),
                jio("o2", -299_00L, "2026-09-29"),
            )

        val series = detect(rows).single()

        assertEquals(listOf("o1", "o2"), series.occurrences.map { it.transactionId })
    }

    /** A plain payee with one tier keeps its bare name as its label, as before 1.2. */
    @Test
    fun `a single-tier payee keeps its name as the label`() {
        val series =
            detect(listOf(jio("a", -649_00L, "2026-06-05"), jio("b", -649_00L, "2026-07-05"))).single()

        assertEquals("Jio", series.label)
        assertNull(series.plan)
    }

    // --- fixtures ------------------------------------------------------------------------------

    /** Result: one Jio row. Input: id, signed paise, ISO date, optional plan. Output: a candidate. */
    private fun jio(
        id: String,
        minor: Long,
        date: String,
        plan: String? = null,
    ) = RecurringCandidate(id, "Jio", Money(minor), date, plan)

    /** Result: the engine's proposals. Input: [rows]. Output: the series. */
    private fun detect(rows: List<RecurringCandidate>): List<RecurringSeries> =
        engine.detect(RecurringInput(rows, RecurringRules(), NOW)).expectOk()

    /** Result: the value of an `Ok`, or a test failure. Output: the series. */
    private fun Result<List<RecurringSeries>, *>.expectOk(): List<RecurringSeries> =
        (this as? Ok)?.value ?: throw AssertionError("expected Ok, got $this")

    private companion object {
        /** A frozen instant (TIM-001). */
        const val NOW = 1_754_000_000_000L
    }
}
