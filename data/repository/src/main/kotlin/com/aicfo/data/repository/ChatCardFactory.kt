package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.domain.engines.calculator.CalculatorEngine

/**
 * Builds [ChatCardRepository] (ARC-003).
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *            2027-01-02 — A file of its own.
 */
object ChatCardFactory {
    /**
     * Input: the six repositories the cards read; [calculators] — AI-CALC; [clock]. Output: [ChatCardRepository].
     * Changelog: 2026-12-29 — The bills' own repository.
     *            2027-01-02 — The calculators (ADR-0099).
     */
    @Suppress("LongParameterList") // one per screen a card stands for
    fun create(
        emergencyFund: EmergencyFundRepository,
        safeToSpend: SafeToSpendRepository,
        budgets: BudgetRepository,
        advisor: PurchaseAdvisorRepository,
        payday: PaydayRepository,
        bills: BillRepository,
        calculators: CalculatorEngine,
        clock: Clock,
    ): ChatCardRepository {
        val calculator = ChatCalculator(calculators, clock)
        return RepositoryChatCards(
            builder = ChatCardBuilder(emergencyFund, safeToSpend, budgets, advisor, payday, bills, calculator),
            emergencyFund = emergencyFund,
            advisor = advisor,
            payday = payday,
            bills = bills,
            calculator = calculator,
        )
    }
}
