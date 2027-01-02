package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.domain.engines.calculator.CalculatorEngine

/**
 * Builds the executor (ADR-0089).
 * Why:    `RepositoryFactory` is at detekt's size limit, so chat's tools get a factory beside them,
 *         as `CloudAssistFactory` did. Result: a [ChatToolExecutor].
 * Changelog: 2026-12-22 — Moved here from `RepositoryFactory`.
 */
object ChatToolsFactory {
    /**
     * The tools chat may run (issue 10.5; §19.2).
     * Result: a [ChatToolExecutor] over the repositories the app already has.
     * Input:  the repositories it reads. Output: the executor.
     * Changelog: 2026-09-26 — Created for issue 10.5.
     *            2026-12-22 — ADR-0089: the advisor, the budgets and the debt simulators.
     *            2026-12-28 — ADR-0094: the emergency fund and the payday.
     *            2026-12-29 — The bills waiting to be confirmed.
     *            2027-01-02 — The calculators (ADR-0099).
     */
    @Suppress("LongParameterList") // one per tool served; the length is the registry's
    fun create(
        safeToSpend: SafeToSpendRepository,
        forecast: ForecastRepository,
        goals: GoalRepository,
        health: HealthScoreRepository,
        buyList: BuyListRepository,
        vehicles: VehicleRepository,
        advisor: PurchaseAdvisorRepository,
        budgets: BudgetRepository,
        simulators: SimulatorRepository,
        emergencyFund: EmergencyFundRepository,
        payday: PaydayRepository,
        bills: BillRepository,
        calculators: CalculatorEngine,
        clock: Clock,
    ): ChatToolExecutor =
        RepositoryChatToolExecutor(
            safeToSpend = safeToSpend,
            forecast = forecast,
            goals = goals,
            health = health,
            buyList = buyList,
            vehicles = vehicles,
            advisor = advisor,
            budgets = budgets,
            simulators = simulators,
            emergencyFund = emergencyFund,
            payday = payday,
            bills = bills,
            calculator = ChatCalculator(calculators, clock),
        )
}
