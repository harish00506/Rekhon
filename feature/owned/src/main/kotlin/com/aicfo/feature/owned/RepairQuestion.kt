package com.aicfo.feature.owned

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.domain.engines.ownership.RepairVerdict
import com.aicfo.domain.engines.ownership.types.RepairAdvice

/**
 * "Is this repair worth it?", asked and answered inside the item's card (ADR-0090; P-02, P-07).
 *
 * Why:  the answer is a suggestion with both figures in it, so a person can disagree. Taking it
 *       further is a separate tap: record the repair, or put a new one on the buy list.
 * Input:  [form]; [verdict] — `null` until asked; [onEvent]; [replace] — the buy-list action.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 *            2026-12-27 — The answer is announced and brought above the keyboard.
 */
@Composable
internal fun RepairQuestion(
    form: OwnedForm.Quote,
    verdict: RepairVerdict?,
    onEvent: (OwnedEvent) -> Unit,
    replace: @Composable () -> Unit,
) {
    RupeeField(form.cost, R.string.owned_quote_cost, { onEvent(OwnedEvent.Change(form.copy(cost = it))) })
    FormButtons(R.string.owned_quote_ask, form.canSave, onEvent)
    if (verdict == null) return
    ScrollHereWhen(trigger = verdict) {
        Text(
            verdictLine(verdict),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    when (verdict.advice) {
        RepairAdvice.REPAIR ->
            TextButton(onClick = { onEvent(OwnedEvent.Open(OwnedViewModel.repairFrom(form))) }) {
                Text(stringResource(R.string.owned_record_repair))
            }
        RepairAdvice.REPLACE -> replace()
        RepairAdvice.CLAIM_WARRANTY, RepairAdvice.NEEDS_PRICE -> Unit
    }
    CfoWorking {
        Text(stringResource(R.string.owned_quote_working), style = MaterialTheme.typography.bodySmall)
    }
}
