package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Result
import com.aicfo.domain.engines.tax.Deductions
import com.aicfo.domain.engines.tax.SalaryIncome
import com.aicfo.domain.engines.tax.TaxEngine
import com.aicfo.domain.engines.tax.TaxEstimate
import com.aicfo.domain.engines.tax.TaxInput
import kotlinx.coroutines.withContext

/**
 * The old-versus-new regime comparison, for a salary the user typed (ADR-0084; §38, P-02, P-03).
 *
 * Why:  AI-TAX is pure — it takes "today" as an input so it stays deterministic (P-08). Something
 *       has to read the injected clock in the profile's time zone and hand the engine a date, so
 *       the financial year it applies is the user's, not the device's guess. That is all this does:
 *       it stores nothing, because a salary typed to compare regimes is a question, not a record.
 * What: one call — the salary and deductions in, both regimes out.
 * Result: a ViewModel gets a [TaxEstimate] and never touches the clock or the engine (ARC-005).
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
interface TaxRepository {
    /**
     * Estimates the year's tax under both regimes.
     * Result: `Ok(TaxEstimate)`, with its limitations; `Err(AppError.Validation)` naming the field
     *         when the engine refuses the input (a deduction larger than income, for example).
     * Input:  [salary] — gross annual salary, in paise; [deductions] — the old regime's deductions,
     *         in paise. Output: `Result<TaxEstimate, AppError>`.
     */
    suspend fun estimate(
        salary: SalaryIncome,
        deductions: Deductions,
    ): Result<TaxEstimate, AppError>
}

/**
 * [TaxRepository] over AI-TAX and the profile clock.
 * Input:  [engine]; [clock] — the profile clock, whose `today()` picks the financial year;
 *         [dispatchers]. Output: the repository.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
internal class EngineTaxRepository(
    private val engine: TaxEngine,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : TaxRepository {
    override suspend fun estimate(
        salary: SalaryIncome,
        deductions: Deductions,
    ): Result<TaxEstimate, AppError> =
        withContext(dispatchers.default) {
            engine.estimate(
                TaxInput(
                    salary = salary,
                    todayIsoDate = clock.today().toString(),
                    nowUtcMillis = clock.nowUtcMillis(),
                    deductions = deductions,
                ),
            )
        }
}
