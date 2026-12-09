package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.theme.CfoDimens

/*
 * The add screen's capture shortcuts and its optional details (ADR-0085).
 *
 * Why:  split out of AddTransactionScreen.kt when the laws-of-UX rework took it past the 500-line
 *       limit. The seam is real: the main file is the required form and its commit; this one is the
 *       two ways around typing, and the two fields nobody has to fill.
 * Changelog: 2026-11-29 — Created (moved from AddTransactionScreen.kt); named after CaptureRoutes,
 *            its one top-level class, as detekt's MatchingDeclarationName requires.
 */

/**
 * Where the add screen's two automated alternatives go (issues 3.8, 3.9).
 *
 * Why:    one value rather than two more lambdas, because the second one took
 *         [AddTransactionContent] past detekt's six-parameter ceiling (§21.6) — and the grouping is
 *         real: both are "leave this form for a capture path that fills it in for you", both are
 *         separate destinations, and a screen adding a third would add it here rather than widening
 *         the signature again. Defaulted to no-ops so the existing call sites and previews are
 *         unchanged.
 * Result: the argument to [AddTransactionContent].
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *
 * Input:  [onScanReceipt] — issue 3.8's scanner; [onReviewSms] — issue 3.9's bank-alert review.
 * Output: an immutable value.
 */
data class CaptureRoutes(
    val onScanReceipt: () -> Unit = {},
    val onReviewSms: () -> Unit = {},
)

/**
 * The two ways to have the form filled in for you (issues 3.8, 3.9).
 * Why:    **first, side by side, and small.** The laws-of-UX review (ADR-0085) found them last,
 *         under Save — the fastest ways to record a spend were the ones least seen (serial-position
 *         effect). They now sit above the amount as one compact row. FR-TXN-002's three-tap typed
 *         path is unchanged: the amount field still takes focus on entry, so these cost it no tap.
 * Result: the composition. Input: [routes]. Output: the rendered actions.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *            2026-11-29 — Moved to the top as one row (ADR-0085).
 */
@Composable
internal fun CaptureAlternatives(routes: CaptureRoutes) {
    Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm), modifier = Modifier.fillMaxWidth()) {
        CfoSecondaryButton(
            text = stringResource(R.string.add_txn_scan),
            onClick = routes.onScanReceipt,
            modifier = Modifier.weight(1f),
        )
        CfoSecondaryButton(
            text = stringResource(R.string.add_txn_review_sms),
            onClick = routes.onReviewSms,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The optional merchant, note and split, folded away until asked for (ADR-0085; Hick's law).
 * Why:    two optional fields on every entry made a four-field form look like a six-field one. They
 *         open with one tap, and stay open when either already holds text (an edit, or a draft
 *         filled from a receipt), so nothing typed is ever hidden. The split switch joined them on
 *         2026-12-08: it is the rarest choice on the form and sat in the main column on every
 *         categorised expense (progressive disclosure). It stays open while a split is on.
 * Result: the toggle, or the fields. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1 (as NoteFieldAndActions).
 *            2026-11-29 — Folded behind "Add merchant or note"; the buttons moved out (ADR-0085).
 *            2026-12-08 — The split switch and editor moved in; the link names split when offered.
 */
@Composable
internal fun OptionalDetails(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    // Stays open whenever it holds something, so nothing typed or switched on is ever hidden.
    val holdsSomething = uiState.merchant.isNotEmpty() || uiState.note.isNotEmpty() || uiState.isSplit
    if (!open && !holdsSomething) {
        val label = if (uiState.canSplit) R.string.add_txn_details_split else R.string.add_txn_details
        TextButton(onClick = { open = true }) { Text(stringResource(label)) }
        return
    }
    // FR-TXN-001's payee/merchant. **Hidden for a transfer** — moving money between your own
    // accounts has no payee, which is why `TransferDraft` has no field to carry one.
    if (uiState.hasMerchant) {
        OutlinedTextField(
            value = uiState.merchant,
            onValueChange = { onEvent(AddTransactionEvent.MerchantChanged(it)) },
            label = { Text(stringResource(R.string.add_txn_merchant)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OutlinedTextField(
        value = uiState.note,
        onValueChange = { onEvent(AddTransactionEvent.NoteChanged(it)) },
        label = { Text(stringResource(R.string.add_txn_note)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    SplitToggle(uiState = uiState, onEvent = onEvent)
    SplitEditor(uiState = uiState, onEvent = onEvent)
}
