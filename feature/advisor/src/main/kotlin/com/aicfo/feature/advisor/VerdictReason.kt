package com.aicfo.feature.advisor

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.domain.engines.purchase.GateId
import com.aicfo.domain.engines.purchase.GateOutcome
import com.aicfo.domain.engines.purchase.GateResult
import com.aicfo.domain.engines.purchase.PaymentMethod
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard

/**
 * Why the verdict is what it is, in one sentence (§13.2, P-02).
 *
 * Why:    "This breaks something below" sent the reader hunting through a table for the one line
 *         that mattered (screen review 2026-12-24). The engine already knows which check objected.
 * What:   the first check that failed, or else the first that warned, said with its own figure.
 *         An urgent purchase can be "comfortable" with a warning, so the verdict alone is not proof
 *         that everything passed — the checks are.
 * Result: the sentence; "All checks passed." only when they all did. Input: [card]. Output: [String].
 * Changelog: 2026-12-24 — Created.
 */
@Composable
internal fun verdictReason(card: PurchaseVerdictCard): String {
    val decisive =
        card.gates.firstOrNull { it.outcome == GateOutcome.FAIL }
            ?: card.gates.firstOrNull { it.outcome == GateOutcome.WARN }
            ?: return stringResource(R.string.advisor_reason_all_passed)
    return objection(decisive, card.request.method)
}

/**
 * Result: one check's objection as a sentence.
 * Why:    a `when` over the checks, so a new one cannot reach a user without words.
 * Input:  [gate] — a check that did not pass; [method] — instalments are judged against the month,
 *         cash against the emergency fund. Output: [String].
 * Changelog: 2026-12-24 — Created.
 *            2026-12-30 — An unknown income is said, not judged.
 */
@Composable
private fun objection(
    gate: GateResult,
    method: PaymentMethod,
): String {
    val failed = gate.outcome == GateOutcome.FAIL
    return when (gate.gate) {
        GateId.AFFORDABILITY -> {
            val isInstalment = method == PaymentMethod.EMI
            // The engine leaves spare money out when it does not know what comes in.
            val isIncomeUnknown = isInstalment && gate.figures.none { it.key == "monthlySurplusAfter" }
            stringResource(
                if (isIncomeUnknown) R.string.advisor_reason_income_unknown else moneyObjection(failed, isInstalment),
            )
        }
        GateId.CASH_FLOW ->
            stringResource(if (failed) R.string.advisor_reason_cash_fail else R.string.advisor_reason_cash_warn)
        GateId.OBLIGATIONS -> {
            val percent = gate.figures.firstOrNull { it.key == "obligationsAfter" }?.bps?.div(BPS_PER_PERCENT) ?: 0
            stringResource(R.string.advisor_reason_obligations, percent)
        }
        GateId.GOAL_IMPACT -> {
            val days = gate.figures.firstOrNull { it.key == AdvisorLabels.GOAL_DELAY_DAYS }?.count ?: 0
            pluralStringResource(R.plurals.advisor_reason_goals, days, days)
        }
        GateId.BUDGET_FIT -> stringResource(R.string.advisor_reason_budget)
        GateId.TIMING -> stringResource(R.string.advisor_reason_timing)
        // Context only: the engine never lets this one object (RULE-PA-OPPCOST).
        GateId.OPPORTUNITY_COST -> stringResource(R.string.advisor_reason_invest)
    }
}

/** Result: the money check's words. Input: [failed]; [isInstalment]. Output: a string resource id. */
private fun moneyObjection(
    failed: Boolean,
    isInstalment: Boolean,
): Int =
    when {
        isInstalment && failed -> R.string.advisor_reason_emi_fail
        isInstalment -> R.string.advisor_reason_emi_warn
        failed -> R.string.advisor_reason_money_fail
        else -> R.string.advisor_reason_money_warn
    }

/** The engine speaks basis points; a reader reads percent (MNY-002). */
private const val BPS_PER_PERCENT = 100
