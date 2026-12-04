package com.aicfo.data.repository

import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.sum
import com.aicfo.domain.engines.simulator.PayoffPlan

/**
 * Everything owed, in one place (gap report 2026-11-28 §3.1; §40.2, P-02, P-03).
 *
 * Why:  the simulators screen answers "what if I paid more?", but nothing answered the question
 *       before it — "how much do I owe, and what does paying only the minimums cost me?". This is
 *       that answer. The two totals are plain sums of figures already on file; the time and interest
 *       of paying only the minimums come from AI-SIM's payoff simulator run with nothing extra, so
 *       no new arithmetic about interest exists anywhere outside the engine.
 * What: the debts, costliest rate first; what they add up to; and the minimums-only plan.
 * Result: an immutable value the debt screen draws without computing anything.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 *
 * Input:  [debts] — loans and cards, highest annual rate first; [totalOwed]; [totalMinimum] — the
 *         sum of every minimum payment, per month; [minimumsOnly] — AI-SIM's plan when only the
 *         minimums are paid, `null` when nothing is owed or the engine refused; [provenance] — the
 *         engine run behind [minimumsOnly], `null` with it.
 * Output: an immutable value.
 */
data class DebtOverview(
    val debts: List<SimulatableDebt>,
    val totalOwed: Money,
    val totalMinimum: Money,
    val minimumsOnly: PayoffPlan?,
    val provenance: EngineProvenance?,
) {
    /** Whether anything is owed at all. */
    val isDebtFree: Boolean get() = debts.isEmpty()

    /**
     * Builds the overview from the debts and the engine's answer.
     * Why:    one place does the ordering and the summing, so the repository orchestrates and the
     *         screen only draws.
     * Changelog: 2026-11-28 — Created for the debt overview screen.
     */
    companion object {
        /** Nothing owed: no debts, zero totals, no plan. */
        val EMPTY: DebtOverview = DebtOverview(emptyList(), Money.ZERO, Money.ZERO, null, null)

        /**
         * Result: the overview — debts sorted by annual rate, highest first (ties keep their order),
         *         with both totals summed exactly in paise (MNY-001).
         * Input:  [debts] — as the repository found them; [minimumsOnly] — AI-SIM's plan, or `null`;
         *         [provenance] — that plan's provenance, or `null`.
         * Output: [DebtOverview].
         */
        fun of(
            debts: List<SimulatableDebt>,
            minimumsOnly: PayoffPlan?,
            provenance: EngineProvenance?,
        ): DebtOverview =
            DebtOverview(
                debts = debts.sortedByDescending { it.annualRateBps },
                totalOwed = debts.map { it.outstanding }.sum(),
                totalMinimum = debts.map { it.minimumPayment }.sum(),
                minimumsOnly = minimumsOnly,
                provenance = provenance,
            )
    }
}
