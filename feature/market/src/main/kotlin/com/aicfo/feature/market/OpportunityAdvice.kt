package com.aicfo.feature.market

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.data.repository.OpportunityView
import com.aicfo.domain.engines.marketsignal.AssessmentOutcome
import com.aicfo.domain.engines.marketsignal.CapacityGate

/*
 * What §30's card tells the household to do, as opposed to what the price did (P-07).
 * Why:  split from OpportunityScreen.kt at detekt's per-file limit, along the seam the screen review
 *       drew: advice about the person, and facts about the price, are two different answers.
 * Changelog: 2026-12-24 — Created (screen review).
 */

/**
 * The hold, and each gate that caused it, when the household is not ready to invest (§30.4; P-02).
 * Why:    the price verdict led the card, so a good price above a closed gate read as "invest" and
 *         "don't" at once. What the user should do comes first; the price verdict follows as a fact
 *         about the price alone.
 * Result: the hold and its reasons, or nothing when every gate is open or nothing was scored.
 * Input:  [view]. Output: none.
 * Changelog: 2026-12-24 — Split out of `TrancheLine` for the screen review.
 */
@Composable
internal fun HoldLine(view: OpportunityView) {
    val closed = view.closedGates()
    if (closed.isEmpty()) return
    Text(stringResource(R.string.market_hold), style = MaterialTheme.typography.headlineSmall)
    closed.forEach { gate ->
        Text(stringResource(gateLabel(gate.ruleId)), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Result: the gates that closed on a scored day; empty otherwise. Input: the receiver. */
internal fun OpportunityView.closedGates(): List<CapacityGate> =
    if (assessment.outcome == AssessmentOutcome.SCORED) assessment.tranches.gates.filter { !it.passed } else emptyList()

/** §30.4's suggested size, or that the day earns none. A closed gate is [HoldLine]'s to say. */
@Composable
internal fun TrancheLine(view: OpportunityView) {
    val plan = view.assessment.tranches
    if (plan.suggested > 0) {
        Text(
            pluralStringResource(R.plurals.market_tranches, plan.suggested, plan.suggested),
            style = MaterialTheme.typography.bodyMedium,
        )
    } else if (view.closedGates().isEmpty()) {
        Text(stringResource(R.string.market_tranches_none), style = MaterialTheme.typography.bodyMedium)
    }
}
