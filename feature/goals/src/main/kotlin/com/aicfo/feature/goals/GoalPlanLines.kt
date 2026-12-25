package com.aicfo.feature.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.domain.engines.goals.GoalAllocation
import com.aicfo.domain.engines.goals.GoalProjection

/**
 * The one sentence a goal card gives for its status (§15, P-02).
 *
 * Why:    the card said "Behind" and "Fully covered by this plan" together, because two comparisons
 *         were both true: the user's own monthly plan is short, and the month's spare money is not
 *         (screen review 2026-12-24). One sentence that holds both facts replaces the pair; every
 *         figure in it is an engine's (P-03).
 * What:   nothing for a finished goal; then the emergency fund, the plan's shortfall, the user's own
 *         plan, and the arrival date, in that order.
 * Result: the sentence, or `null` when the status already says it all.
 * Input:  [goal]; [allocation] — the plan's share, `null` before the first plan. Output: [String]?.
 * Changelog: 2026-12-24 — Created.
 */
@Composable
internal fun goalReason(
    goal: GoalProjection,
    allocation: GoalAllocation?,
): String? =
    when {
        goal.remaining == Money.ZERO -> null
        allocation?.blockedByEmergencyFund == true -> stringResource(R.string.goals_blocked)
        // Asked before the partial case: "covers ₹0.00 of this" is arithmetic, not an answer.
        allocation?.fullyFunded == false && allocation.allocatedMonthly == Money.ZERO ->
            stringResource(R.string.goals_reason_nothing_spare)
        allocation?.fullyFunded == false ->
            stringResource(R.string.goals_reason_partly, MoneyFormatter.format(allocation.allocatedMonthly))
        goal.onTrack || goal.plannedMonthly == Money.ZERO -> goalArrival(goal)
        allocation != null ->
            stringResource(R.string.goals_reason_raise, MoneyFormatter.format(goal.plannedMonthly))
        else -> stringResource(R.string.goals_shortfall, MoneyFormatter.format(goal.shortfallMonthly))
    }

/**
 * Where the user's own plan gets them.
 *
 * Why:    the absence is rendered rather than hidden. "No monthly plan set" is information; a blank
 *         line is not, and a made-up date would be worse than either (P-03).
 *
 *         **Three cases, not two.** The engine dates an already-funded goal *today*, which is true
 *         and reads absurdly beside a zero plan — "at ₹0.00 a month you get there 2026-08-30". Found
 *         by running the app, not by a test: every assertion about the figure passed. The engine is
 *         right; the sentence was wrong, so the branch is here rather than there.
 * Result: the sentence. Input: [goal]. Output: [String].
 * Changelog: 2026-08-30 — Created for issue 7.1.
 *            2026-12-24 — Moved from the goals list; returns the words, so the card and the page share it.
 */
@Composable
internal fun goalArrival(goal: GoalProjection): String {
    val eta = goal.etaIsoDate
    return when {
        goal.remaining == Money.ZERO -> stringResource(R.string.goals_eta_reached)
        eta == null -> stringResource(R.string.goals_eta_never)
        else ->
            stringResource(R.string.goals_eta, MoneyFormatter.format(goal.plannedMonthly), DateFormatter.day(eta))
    }
}

/**
 * Everything about the plan the goal card no longer carries: the monthly need, the user's own plan
 * against it, what the spare money covers, the dates, and the ways to close a gap.
 * Why:    the card names one reason; this page is where that reason can be checked (P-02) and acted
 *         on (FR-GOAL-003's levers).
 * Result: the composition. Input: [goal]; [allocation]. Output: none.
 * Changelog: 2026-12-24 — Created from the lines the goal card dropped.
 */
@Composable
internal fun GoalPlanCard(
    goal: GoalProjection,
    allocation: GoalAllocation?,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
            Text(
                text = stringResource(R.string.goals_required_monthly, MoneyFormatter.format(goal.requiredMonthly)),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(text = stringResource(R.string.goals_target_date, DateFormatter.day(goal.targetDateIso)))
            // "More than your own plan" needs a plan; without one, the line below says so.
            if (!goal.onTrack && goal.plannedMonthly > Money.ZERO) {
                Text(
                    text = stringResource(R.string.goals_shortfall, MoneyFormatter.format(goal.shortfallMonthly)),
                    color = CfoTheme.extendedColors.negative,
                )
            }
            Text(text = goalArrival(goal), style = MaterialTheme.typography.bodySmall)
            // What the shared surplus can give this goal: a different question from what the goal
            // needs, and the one the user can act on (7.3, FR-GOAL-003).
            allocation?.let { GoalAllocationLines(line = it) }
        }
    }
}
