package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.orderofoperations.OrderOfOperations
import com.aicfo.domain.engines.orderofoperations.StageOutcome

/**
 * FOO-002's Home half: the single top waterfall action (issue 7.5; §36, AI-FOO).
 *
 * Why:  §36 says "the Home dashboard ... MUST surface the single top waterfall action". The whole
 *       ranking lives on its own screen; this card is the one line a user sees on payday without
 *       asking — the stage, why it is first, what it would take, and the rule that put it there.
 * What: three states, drawn differently on purpose:
 *       - **not worked out yet** (`null`) — nothing drawn. Until 2026-12-19 this was a pending
 *         line, which a new profile saw indefinitely, with a "See all steps" into an empty ranking
 *         (fourth Home review, rule C). "Nothing shown" still never means "nothing to do": that
 *         has its own state below;
 *       - **nothing to do** — no stage asks for money; any idle surplus is named;
 *       - **a top action** — its name, its reason, an amount when one is suggested, the rule.
 * Result: the card, always with a way through to the full order — or nothing before a ranking.
 * Changelog: 2026-09-17 — Created for issue 7.5.
 *            2026-12-19 — Fourth Home review (ADR-0085): no pending state (rule C); "See all steps"
 *            is a text button (rule B); amounts in whole rupees (rule G).
 *            2026-12-27 — "See all steps" starts on the card's text edge.
 *
 * Every amount goes through [maskedWholeAmount], so the privacy blur (issue 5.3) hides this card like
 * every other figure on the dashboard. Nothing is computed here (P-03): the amount, the need and the
 * leftover are the engine's.
 *
 * Input:  [ranking] — the engine's result, or `null` before the first emission; [onOpen] — to the
 *         full-order screen. Output: the composition.
 */
@Composable
internal fun NextBestRupeeCard(
    ranking: OrderOfOperations?,
    onOpen: () -> Unit,
) {
    if (ranking == null) return
    CfoCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.dashboard_foo_title), style = MaterialTheme.typography.titleMedium)
            val top = ranking.topAction
            if (top == null) NothingToDo(unallocated = ranking.unallocated) else TopAction(top)
            InlineTextButton(text = stringResource(R.string.dashboard_foo_open), onClick = onOpen)
        }
    }
}

/**
 * The top action itself.
 * Why:    split out of [NextBestRupeeCard] to keep each composable short (§21.6).
 * Result: the stage name, its reason, the suggested amount — or, with no surplus to pour, what the
 *         stage still needs — and the stage's own rule citation (P-02).
 * Input:  [top]. Output: the composition.
 */
@Composable
private fun TopAction(top: StageOutcome) {
    Text(text = stringResource(OrderOfOperationsLabels.stage(top.stage)), style = MaterialTheme.typography.bodyLarge)
    val need = top.need
    when {
        top.amountMonthly > Money.ZERO ->
            Text(text = stringResource(R.string.dashboard_foo_amount, maskedWholeAmount(top.amountMonthly)))
        need != null && need > Money.ZERO ->
            Text(text = stringResource(R.string.dashboard_foo_need, maskedWholeAmount(need)))
    }
    // The step and the amount stay in view; the reason and the rule fold behind a tap (UI audit
    // 2026-12-03: "text heavy").
    CfoWorking {
        Text(
            text = stringResource(OrderOfOperationsLabels.reason(top.reason)),
            style = MaterialTheme.typography.bodyMedium,
        )
        val citation = top.citations.first()
        Text(
            text = stringResource(R.string.dashboard_reason_rule, citation.ruleId, citation.ruleVersion),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * No stage asks for money.
 * Result: says so, and names any idle surplus — §36's cue that money is sitting unused.
 * Input:  [unallocated]. Output: the composition.
 */
@Composable
private fun NothingToDo(unallocated: Money) {
    Text(text = stringResource(R.string.dashboard_foo_nothing))
    if (unallocated > Money.ZERO) {
        Text(text = stringResource(R.string.dashboard_foo_idle, maskedWholeAmount(unallocated)))
    }
}
