package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.tax.Deductions
import com.aicfo.domain.engines.tax.SalaryIncome
import com.aicfo.domain.engines.tax.TaxEngine
import com.aicfo.domain.engines.tax.TaxEngineFactory
import com.aicfo.domain.engines.tax.TaxEstimate
import com.aicfo.domain.engines.tax.TaxInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * The regime comparison's data side (ADR-0084; §38, P-08, TIM-001).
 *
 * Why:  the tax arithmetic is proven in `:domain:engines:tax`. What only this layer can get wrong is
 *       the date: AI-TAX picks the financial year and the 31 March countdown from `todayIsoDate`, and
 *       a repository that read the date in UTC rather than the profile zone would hand the engine
 *       *yesterday* for five and a half hours every night in India — and on 1 April, the wrong year.
 * What: the date and instant handed over, the inputs passed through untouched, the engine's answer
 *       and its refusal returned as they came.
 * Result: the screen gets the engine's own estimate, for the user's own day.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaxRepositoryTest {
    private val dispatcher = UnconfinedTestDispatcher()

    // 20:00 UTC on 31 March is already 1 April in India — the instant where a UTC date is wrong.
    private val clock = FakeClock(Instant.parse("2026-03-31T20:00:00Z").toEpochMilli(), ZoneId.of("Asia/Kolkata"))

    @Test
    fun `the engine is given the profile's date, not the UTC one`() =
        runTest(dispatcher) {
            val recording = RecordingEngine()

            EngineTaxRepository(recording, clock, TestDispatchers(dispatcher)).estimate(SALARY, DEDUCTIONS)

            val input = recording.asked.single()
            assertEquals("2026-04-01", input.todayIsoDate)
            assertEquals(clock.nowUtcMillis(), input.nowUtcMillis)
        }

    @Test
    fun `the salary and deductions reach the engine untouched`() =
        runTest(dispatcher) {
            val recording = RecordingEngine()

            EngineTaxRepository(recording, clock, TestDispatchers(dispatcher)).estimate(SALARY, DEDUCTIONS)

            val input = recording.asked.single()
            assertEquals(SALARY, input.salary)
            assertEquals(DEDUCTIONS, input.deductions)
            assertTrue("a typed salary has no capital gains", input.realisedGains.isEmpty())
        }

    @Test
    fun `the real engine's estimate comes back with both regimes`() =
        runTest(dispatcher) {
            val result =
                EngineTaxRepository(TaxEngineFactory.create(), clock, TestDispatchers(dispatcher))
                    .estimate(SALARY, DEDUCTIONS)

            val estimate = (result as Ok).value
            assertEquals(SALARY.grossAnnual, estimate.old.grossIncome)
            assertEquals(SALARY.grossAnnual, estimate.new.grossIncome)
        }

    @Test
    fun `a refusal from the engine is returned, not swallowed`() =
        runTest(dispatcher) {
            val result =
                EngineTaxRepository(TaxEngineFactory.create(), clock, TestDispatchers(dispatcher))
                    .estimate(SalaryIncome(Money(-1L)), Deductions())

            assertTrue((result as Err).error is AppError.Validation)
        }

    /** An engine that records what it was asked and refuses, so only the input is under test. */
    private class RecordingEngine : TaxEngine {
        val asked: MutableList<TaxInput> = mutableListOf()

        override fun estimate(input: TaxInput): Result<TaxEstimate, AppError> {
            asked += input
            return Err(AppError.Validation("recorded"))
        }
    }

    private companion object {
        val SALARY = SalaryIncome(grossAnnual = Money(18_00_000_00L))
        val DEDUCTIONS = Deductions(section80C = Money(1_50_000_00L), section80D = Money(25_000_00L))
    }
}
