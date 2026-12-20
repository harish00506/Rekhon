package com.aicfo.domain.engines.recurring

import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The 28-day recharge cycle (RULE-RECUR-DETECT 1.1, engine 1.1).
 *
 * Why:  before 1.1 a prepaid recharge every 28 days matched MONTHLY, because 28 sits inside the
 *       monthly tolerance, and its next due date drifted two or three days a month. The risk in
 *       fixing that is the reverse mistake: a bill on the 25th has a 28-day gap across February,
 *       and it must stay monthly. These tests pin both sides.
 * What: detection, tolerance on both edges, the February case, the projection, confidence and the
 *       rule's own validation.
 * Result: a 28-day series is proposed as one and projected 28 days on; a monthly bill never is.
 * Changelog: 2026-12-20 — Created.
 * Input: none. Output: JUnit results.
 */
class RecurringCycle28Test {
    private val engine = RecurringEngineFactory.create()

    /** Three recharges exactly 28 days apart are a 28-day series, projected 28 days on. */
    @Test
    fun `a recharge every 28 days is a 28-day series`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-29", "2026-10-27"))

        assertEquals(Cadence.EVERY_28_DAYS, series.cadence)
        assertEquals("2026-11-24", series.nextDueIsoDate)
        assertEquals(FULL_CONFIDENCE, series.provenance.confidenceBps)
    }

    /** A recharge a day early or late is still on the cycle: the tolerance is one day. */
    @Test
    fun `a recharge one day either side of the cycle still matches`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-28", "2026-10-27")) // 27, 29

        assertEquals(Cadence.EVERY_28_DAYS, series.cadence)
        assertEquals("2026-11-24", series.nextDueIsoDate)
    }

    /** Two days off the cycle is outside the one-day tolerance, so it is not a 28-day series. */
    @Test
    fun `a gap two days off the cycle is not a 28-day series`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-27", "2026-10-23")) // 26, 26

        assertNotEquals(Cadence.EVERY_28_DAYS, series.cadence)
    }

    /** A bill on the 25th crosses February with a 28-day gap and must stay monthly. */
    @Test
    fun `a monthly bill on the 25th stays monthly across February`() {
        val series = detectOne(recharges("2026-01-25", "2026-02-25", "2026-03-25")) // 31, 28

        assertEquals(Cadence.MONTHLY, series.cadence)
        assertEquals("2026-04-25", series.nextDueIsoDate)
    }

    /** Only two payments, 25 Feb and 25 Mar: 28 days, but the same day of the month, so monthly. */
    @Test
    fun `two payments on the same day of consecutive months are monthly even when 28 days apart`() {
        val series = detectOne(recharges("2026-02-25", "2026-03-25"))

        assertEquals(Cadence.MONTHLY, series.cadence)
    }

    /** Two recharges 28 days apart are not enough: one gap is also a monthly bill's slip. */
    @Test
    fun `two recharges are judged monthly until the third arrives`() {
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-09-01", "2026-09-29")).cadence)
        assertEquals(
            Cadence.EVERY_28_DAYS,
            detectOne(recharges("2026-09-01", "2026-09-29", "2026-10-27")).cadence,
        )
    }

    /** A monthly subscription a day early (5 Jun → 4 Jul, 29 days) stays monthly. */
    @Test
    fun `a monthly subscription that came a day early stays monthly`() {
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-06-05", "2026-07-04")).cadence)
    }

    /** A month-end bill (31 Jan → 28 Feb) is one calendar month apart, so it is monthly. */
    @Test
    fun `a month-end bill clamped into February is monthly`() {
        val series = detectOne(recharges("2026-01-31", "2026-02-28"))

        assertEquals(Cadence.MONTHLY, series.cadence)
    }

    /** One gap of 28 and one of 30 is not a fixed cycle; the calendar cadences decide it. */
    @Test
    fun `a series that is 28 days only once is not a 28-day series`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-29", "2026-10-29")) // 28, 30

        assertEquals(Cadence.MONTHLY, series.cadence)
    }

    /** The tolerance is injected (ADR-0005): widening it moves the engine with it. */
    @Test
    fun `a wider injected tolerance accepts a wider gap`() {
        val wide = RecurringRules(cycle28ToleranceDays = 2)
        val result = engine.detect(RecurringInput(recharges("2026-09-01", "2026-09-27", "2026-10-23"), wide, NOW))

        assertEquals(Cadence.EVERY_28_DAYS, result.expectOk().single().cadence)
    }

    /** A tolerance as wide as the cycle would call a zero-day gap a recharge; the rules refuse it. */
    @Test
    fun `a tolerance as wide as the cycle is refused`() {
        assertThrows(IllegalArgumentException::class.java) { RecurringRules(cycle28ToleranceDays = 28) }
    }

    /** The tolerance lookup returns the 28-day field for the 28-day cadence. */
    @Test
    fun `the tolerance lookup maps the 28-day cadence to its own field`() {
        assertEquals(3, RecurringRules(cycle28ToleranceDays = 3).toleranceDaysFor(Cadence.EVERY_28_DAYS))
        assertEquals(28, Cadence.EVERY_28_DAYS.periodDays)
    }

    // --- fixtures ------------------------------------------------------------------------------

    /** Result: one ₹299 recharge per date, ids in date order. Input: ISO dates. Output: candidates. */
    private fun recharges(vararg dates: String): List<RecurringCandidate> =
        dates.mapIndexed { index, date -> RecurringCandidate("t:$index", "Jio Prepaid", Money(-299_00L), date) }

    /** Result: the single series the engine proposes. Input: [candidates]. Output: [RecurringSeries]. */
    private fun detectOne(candidates: List<RecurringCandidate>): RecurringSeries =
        engine.detect(RecurringInput(candidates, RecurringRules(), NOW)).expectOk().single()

    /** Result: the value of an `Ok`, or a test failure naming the error. Output: the series. */
    private fun Result<List<RecurringSeries>, *>.expectOk(): List<RecurringSeries> =
        (this as? Ok)?.value ?: throw AssertionError("expected Ok, got $this")

    private companion object {
        /** A frozen instant (TIM-001). */
        const val NOW = 1_754_000_000_000L

        /** 10 000 bps: a perfectly regular series. */
        const val FULL_CONFIDENCE = 10_000
    }
}
