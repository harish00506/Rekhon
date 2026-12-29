package com.aicfo.domain.engines.recurring

import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Steady N-day cycles — prepaid recharges (RULE-RECUR-DETECT 1.2, engine 1.2).
 *
 * Why:  Jio, Airtel and Vi plans run for a fixed number of days (28, 56, 84…), so their gaps are
 *       steady and the day of the month drifts. Before 1.1 a 28-day plan matched MONTHLY and
 *       drifted; 1.1 knew only 28. The risk in generalising is the reverse mistake: a bill on the
 *       25th has a 28-day gap across February, and a monthly bill that wobbles a day has steady-ish
 *       30/31-day gaps. These tests pin both sides.
 * What: 28-, 56- and 84-day plans, tolerance edges, the February and wobble cases, weekly and yearly
 *       kept by name, the range limits, the projection, confidence and the rules' own validation.
 * Result: a plan is proposed with its real cycle and next date; a monthly bill never becomes one.
 * Changelog: 2026-12-20 — Created (as RecurringCycle28Test); generalised to N days for 1.2.
 * Input: none. Output: JUnit results.
 */
class RecurringCycleTest {
    private val engine = RecurringEngineFactory.create()

    /** Three recharges exactly 28 days apart are a 28-day cycle, projected 28 days on. */
    @Test
    fun `a recharge every 28 days is a 28-day cycle`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-29", "2026-10-27"))

        assertEquals(Cadence.EVERY_N_DAYS to 28, series.cadence to series.everyDays)
        assertEquals("2026-11-24", series.nextDueIsoDate)
        assertEquals("every_28_days", series.cadenceCode)
        assertEquals(FULL_CONFIDENCE, series.provenance.confidenceBps)
    }

    /** An 84-day plan is found with its own length. */
    @Test
    fun `an 84-day plan is an 84-day cycle`() {
        val series = detectOne(recharges("2026-01-10", "2026-04-04", "2026-06-27"))

        assertEquals(Cadence.EVERY_N_DAYS to 84, series.cadence to series.everyDays)
        assertEquals("2026-09-19", series.nextDueIsoDate)
    }

    /** A 56-day plan too. */
    @Test
    fun `a 56-day plan is a 56-day cycle`() {
        assertEquals(56, detectOne(recharges("2026-01-01", "2026-02-26", "2026-04-23")).everyDays)
    }

    /** A recharge a day early or late is still on the cycle: the tolerance is one day. */
    @Test
    fun `a recharge one day either side of the cycle still matches`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-28", "2026-10-27")) // 27, 29

        assertEquals(Cadence.EVERY_N_DAYS to 28, series.cadence to series.everyDays)
        assertEquals("centred on the midpoint of the gaps", "2026-11-24", series.nextDueIsoDate)
    }

    /** Three days of wobble is not a steady cycle; the calendar cadences decide it. */
    @Test
    fun `a series that wobbles three days is judged by the calendar`() {
        val series = detectOne(recharges("2026-09-01", "2026-09-29", "2026-10-30")) // 28, 31

        assertEquals(Cadence.MONTHLY, series.cadence)
        assertNull(series.everyDays)
    }

    /** A bill on the 25th crosses February with a 28-day gap and must stay monthly. */
    @Test
    fun `a monthly bill on the 25th stays monthly across February`() {
        val series = detectOne(recharges("2026-01-25", "2026-02-25", "2026-03-25")) // 31, 28

        assertEquals(Cadence.MONTHLY, series.cadence)
        assertEquals("2026-04-25", series.nextDueIsoDate)
    }

    /** A bill that lands on the 3rd or the 4th has steady 30/31-day gaps, and is still monthly. */
    @Test
    fun `a monthly bill that wobbles a day stays monthly`() {
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-06-03", "2026-07-04", "2026-08-03")).cadence)
    }

    /** Two recharges are not enough: one gap is also a monthly bill that came a day early. */
    @Test
    fun `two recharges are judged by the calendar until the third arrives`() {
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-09-01", "2026-09-29")).cadence)
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-06-05", "2026-07-04")).cadence)
    }

    /** A steady 7 is weekly and a steady 365 is yearly: the familiar names are kept. */
    @Test
    fun `steady weekly and yearly cycles keep their names`() {
        assertEquals(Cadence.WEEKLY, detectOne(recharges("2026-09-01", "2026-09-08", "2026-09-15")).cadence)
        assertEquals(Cadence.YEARLY, detectOne(recharges("2023-03-01", "2024-02-29", "2025-03-01")).cadence)
    }

    /** A steady 3-day gap is below the range and is not a plan. */
    @Test
    fun `a gap below the range is not a cycle`() {
        val result =
            engine.detect(
                RecurringInput(recharges("2026-09-01", "2026-09-04", "2026-09-07"), RecurringRules(), NOW),
            )

        assertEquals(emptyList<RecurringSeries>(), result.expectOk())
    }

    /** The tolerance is injected (ADR-0005): widening it moves the engine with it. */
    @Test
    fun `a wider injected tolerance accepts a wider wobble`() {
        val wide = RecurringRules(fixedCycleToleranceDays = 2)
        val rows = recharges("2026-09-01", "2026-09-27", "2026-10-25") // 26, 28

        assertEquals(Cadence.EVERY_N_DAYS, engine.detect(RecurringInput(rows, wide, NOW)).expectOk().single().cadence)
    }

    /** Rules that would call a zero-day gap a cycle, or an empty range, are refused. */
    @Test
    fun `nonsensical fixed-cycle rules are refused`() {
        assertThrows(IllegalArgumentException::class.java) { RecurringRules(fixedCycleToleranceDays = 5) }
        assertThrows(
            IllegalArgumentException::class.java,
        ) { RecurringRules(fixedCycleMinDays = 50, fixedCycleMaxDays = 40) }
        assertThrows(IllegalArgumentException::class.java) { RecurringRules(fixedCycleMinGaps = 0) }
        assertEquals(3, RecurringRules(fixedCycleToleranceDays = 3).toleranceDaysFor(Cadence.EVERY_N_DAYS))
    }

    /** Stored codes round-trip, the 1.1 code reads back, and an unknown code is refused. */
    @Test
    fun `cadence codes round-trip and old codes still read`() {
        assertEquals("monthly", CadenceCode.encode(Cadence.MONTHLY, null))
        assertEquals(Cadence.EVERY_N_DAYS to 84, CadenceCode.decode(CadenceCode.encode(Cadence.EVERY_N_DAYS, 84)))
        assertEquals("written by detector 1.1", Cadence.EVERY_N_DAYS to 28, CadenceCode.decode("every_28_days"))
        assertEquals(Cadence.WEEKLY to null, CadenceCode.decode("WEEKLY"))
        assertNull(CadenceCode.decode("fortnightly"))
        assertNull(CadenceCode.decode("every_0_days"))
        assertNull(CadenceCode.decode("every_n_days"))
        assertThrows(IllegalArgumentException::class.java) { CadenceCode.encode(Cadence.EVERY_N_DAYS, null) }
    }

    /** A salary on the last working day is named as one, and the next payday is the real one. */
    @Test
    fun `a salary on each month's last working day is projected to the next one`() {
        // 31 Oct 2026 is a Saturday, so October paid on the 30th.
        val series = detectOne(recharges("2026-09-30", "2026-10-30", "2026-11-30", "2026-12-31"))

        assertEquals(Cadence.MONTHLY_LAST_WORKING_DAY, series.cadence)
        assertEquals("monthly_last_working_day", series.cadenceCode)
        assertEquals("31 January 2027 is a Sunday", "2027-01-29", series.nextDueIsoDate)
        assertEquals(FULL_CONFIDENCE, series.provenance.confidenceBps)
    }

    /** A bill on the 30th that happens to fall on month ends has not shown it follows them. */
    @Test
    fun `the same day every month stays monthly`() {
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-09-30", "2026-10-30", "2026-11-30")).cadence)
    }

    /** Two months are not enough, and one payment off the last working day breaks the pattern. */
    @Test
    fun `too few months or one early payment is not a last-working-day series`() {
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-11-30", "2026-12-31")).cadence)
        assertEquals(Cadence.MONTHLY, detectOne(recharges("2026-10-30", "2026-11-27", "2026-12-31")).cadence)
        assertThrows(IllegalArgumentException::class.java) { RecurringRules(monthEndMinOccurrences = 1) }
    }

    /** One early salary long ago does not block the months since (review finding A6). */
    @Test
    fun `an early payment before the latest three months does not block the pattern`() {
        // 31 August was the last working day; that month was paid on the 28th.
        val dates = arrayOf("2026-08-28", "2026-10-30", "2026-11-30", "2026-12-31")

        val series = detectOne(recharges(*dates))

        assertEquals(Cadence.MONTHLY_LAST_WORKING_DAY, series.cadence)
        assertEquals("2027-01-29", series.nextDueIsoDate)
    }

    /** A second payment inside the run means something else is going on. */
    @Test
    fun `another payment inside the latest months refuses the pattern`() {
        val dates = arrayOf("2026-10-30", "2026-11-13", "2026-11-30", "2026-12-31")
        val result = engine.detect(RecurringInput(recharges(*dates), RecurringRules(), NOW)).expectOk()

        assertEquals(emptyList<RecurringSeries>(), result)
    }

    /** The salary the user typed is matched loosely; a tenant's rent is not a salary. */
    @Test
    fun `a monthly credit of at least half the declared salary is that salary`() {
        val declared = Money(80_000_00L)

        assertEquals(true, Money(81_000_00L).isSameSalaryAs(declared))
        assertEquals("a 30% raise", true, Money(1_04_000_00L).isSameSalaryAs(declared))
        assertEquals("72% of gross", true, Money(57_600_00L).isSameSalaryAs(declared))
        assertEquals(true, Money(40_000_00L).isSameSalaryAs(declared))
        assertEquals(false, Money(39_999_99L).isSameSalaryAs(declared))
        assertEquals(false, Money(10_000_00L).isSameSalaryAs(declared))
        assertThrows(IllegalArgumentException::class.java) { RecurringRules(salaryMinPctOfDeclared = 0) }
        assertThrows(IllegalArgumentException::class.java) { RecurringRules(salaryMinPctOfDeclared = 101) }
    }

    /** The new code round-trips like the others. */
    @Test
    fun `the last-working-day code round-trips`() {
        assertEquals(
            Cadence.MONTHLY_LAST_WORKING_DAY to null,
            CadenceCode.decode(CadenceCode.encode(Cadence.MONTHLY_LAST_WORKING_DAY, null)),
        )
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
