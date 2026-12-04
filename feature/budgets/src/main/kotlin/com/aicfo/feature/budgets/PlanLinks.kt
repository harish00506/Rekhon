package com.aicfo.feature.budgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoSectionHeader

/**
 * Where the Plan tab can send the user beyond budgets (ADR-0085; ARC-001).
 *
 * Why:  the laws-of-UX review (2026-11-29) found the Plan tab held budgets only, while goals, the
 *       emergency fund and the calculators were reachable from the home screen alone — so the tab
 *       named "Plan" did not hold the planning. Lambdas, not a NavController, so this module still
 *       knows no sibling feature exists; each is `null` when that destination is not offered.
 * What: one optional callback per planning destination.
 * Result: the Plan tab becomes the planning hub; nothing is shown for a destination left `null`.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 *
 * Input:  [onOpenGoals]; [onOpenEmergencyFund]; [onOpenTax] — `null` while `TaxMode` is off;
 *         [onOpenCalculator] — the loan & debt calculator (simulators); [onOpenOpportunity] — §30.
 * Output: an immutable value.
 */
data class PlanLinks(
    val onOpenGoals: (() -> Unit)? = null,
    val onOpenEmergencyFund: (() -> Unit)? = null,
    val onOpenTax: (() -> Unit)? = null,
    val onOpenCalculator: (() -> Unit)? = null,
    val onOpenOpportunity: (() -> Unit)? = null,
) {
    /** Whether any destination is offered. */
    val isEmpty: Boolean
        get() =
            listOf(
                onOpenGoals,
                onOpenEmergencyFund,
                onOpenTax,
                onOpenCalculator,
                onOpenOpportunity,
            ).all { it == null }
}

/**
 * The "More planning" card at the foot of the Plan tab (ADR-0085).
 * Result: nothing when [links] is empty; otherwise one row per offered destination.
 * Input:  [links]. Output: none.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
@Composable
internal fun PlanLinksCard(links: PlanLinks) {
    if (links.isEmpty) return
    CfoSectionHeader(title = stringResource(R.string.plan_more_label))
    CfoCard {
        links.onOpenGoals?.let { CfoNavRow(stringResource(R.string.plan_goals), CfoIcons.Goal, it) }
        links.onOpenEmergencyFund?.let { CfoNavRow(stringResource(R.string.plan_emergency_fund), CfoIcons.Savings, it) }
        links.onOpenTax?.let { CfoNavRow(stringResource(R.string.plan_tax), CfoIcons.Calculator, it) }
        links.onOpenCalculator?.let { CfoNavRow(stringResource(R.string.plan_calculator), CfoIcons.Calculator, it) }
        links.onOpenOpportunity?.let { CfoNavRow(stringResource(R.string.plan_opportunity), CfoIcons.Insight, it) }
    }
}
