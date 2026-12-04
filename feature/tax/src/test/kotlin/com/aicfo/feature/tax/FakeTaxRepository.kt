package com.aicfo.feature.tax

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.data.repository.TaxRepository
import com.aicfo.domain.engines.tax.Deductions
import com.aicfo.domain.engines.tax.SalaryIncome
import com.aicfo.domain.engines.tax.TaxEngineFactory
import com.aicfo.domain.engines.tax.TaxEstimate
import com.aicfo.domain.engines.tax.TaxInput

/**
 * A stand-in for the tax screen's data side (ADR-0084).
 *
 * Why:  the screen's tests are about what it asks for — in which units — and what it draws. Rather
 *       than hand-writing a [TaxEstimate] (a dozen nested figures that could silently disagree with
 *       each other), the fake runs the **real** AI-TAX at a fixed date, so every figure on screen in
 *       a test is one the engine actually produces.
 * Result: the real engine's answers, a record of every question, and an optional failure.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
class FakeTaxRepository : TaxRepository {
    /** Every question asked, as (salary, deductions). */
    val asked: MutableList<Pair<SalaryIncome, Deductions>> = mutableListOf()

    /** When set, every call fails with it. */
    var failure: AppError? = null

    override suspend fun estimate(
        salary: SalaryIncome,
        deductions: Deductions,
    ): Result<TaxEstimate, AppError> {
        asked += salary to deductions
        return failure?.let { Err(it) } ?: estimateOf(salary, deductions)
    }

    companion object {
        /** A fixed day inside FY2026-27, far from 31 March, so no year-end alert fires. */
        private const val TODAY = "2026-11-28"

        /**
         * Result: the real engine's estimate for [salary] and [deductions] on [TODAY].
         * Input:  [salary]; [deductions]. Output: `Result<TaxEstimate, AppError>`.
         */
        fun estimateOf(
            salary: SalaryIncome,
            deductions: Deductions = Deductions(),
        ): Result<TaxEstimate, AppError> = TaxEngineFactory.create().estimate(TaxInput(salary, TODAY, 0L, deductions))

        /** ₹18L with ₹1.5L of 80C and ₹25k of 80D — the new regime wins (ADR-0072 §4). */
        val TYPICAL: TaxEstimate =
            (
                estimateOf(
                    SalaryIncome(Money(18_00_000_00L)),
                    Deductions(section80C = Money(1_50_000_00L), section80D = Money(25_000_00L)),
                ) as Ok
            ).value

        /** ₹18L with ₹8L of deductions — enough for the old regime to win. */
        val OLD_WINS: TaxEstimate =
            (
                estimateOf(
                    SalaryIncome(Money(18_00_000_00L)),
                    Deductions(
                        section80C = Money(1_50_000_00L),
                        section80CcdOneB = Money(50_000_00L),
                        section80D = Money(1_00_000_00L),
                        homeLoanInterest = Money(2_00_000_00L),
                        hraExempt = Money(3_00_000_00L),
                    ),
                ) as Ok
            ).value

        /** ₹1.2 crore — above the surcharge threshold, so the engine flags what it left out. */
        val HIGH_INCOME: TaxEstimate =
            (estimateOf(SalaryIncome(Money(1_20_00_000_00L))) as Ok).value
    }
}
