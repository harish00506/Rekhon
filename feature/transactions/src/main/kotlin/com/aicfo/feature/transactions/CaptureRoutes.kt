package com.aicfo.feature.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoIconTile
import com.aicfo.core.designsystem.component.CfoIcons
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
 * Why:    **visible, side by side, and small.** The laws-of-UX review (ADR-0085) found them last,
 *         under Save — the fastest ways to record a spend were the ones least seen (serial-position
 *         effect). Since 2026-12-11 they are two icon chips centred under the amount, the way
 *         payment apps offer "scan" beside the keypad: still above the fold, but no longer two big
 *         buttons competing with the amount for the first look. FR-TXN-002's three-tap typed path is
 *         unchanged: the amount field takes focus on entry, so these cost it no tap.
 * Result: the composition. Input: [routes]. Output: the rendered actions.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *            2026-11-29 — Moved to the top as one row (ADR-0085).
 *            2026-12-11 — Two icon chips under the amount instead of two full-width buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CaptureAlternatives(routes: CaptureRoutes) {
    // FlowRow so the two chips stack, centred, at 200% font instead of squeezing each other.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth(),
    ) {
        AssistChip(
            onClick = routes.onScanReceipt,
            label = { CfoChipLabel(stringResource(R.string.add_txn_scan)) },
            leadingIcon = {
                Icon(
                    CfoIcons.Camera,
                    contentDescription = null,
                    Modifier.size(AssistChipDefaults.IconSize),
                )
            },
        )
        AssistChip(
            onClick = routes.onReviewSms,
            label = { CfoChipLabel(stringResource(R.string.add_txn_review_sms)) },
            leadingIcon = { Icon(CfoIcons.Sms, contentDescription = null, Modifier.size(AssistChipDefaults.IconSize)) },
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
 *            2026-12-11 — The link became a row of the details card.
 *            2026-12-27 — The keyboard's action key goes merchant → note → closed.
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
        OpenDetailsRow(label = stringResource(label), onClick = { open = true })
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
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OutlinedTextField(
        value = uiState.note,
        onValueChange = { onEvent(AddTransactionEvent.NoteChanged(it)) },
        label = { Text(stringResource(R.string.add_txn_note)) },
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
    SplitToggle(uiState = uiState, onEvent = onEvent)
    SplitEditor(uiState = uiState, onEvent = onEvent)
}

/**
 * The folded details, as the last row of the details card: a "+" tile, the label, a chevron.
 * Why:    a bare text link at the foot of the form read as an afterthought; a row with the same
 *         shape as the account and date rows above it reads as "one more thing you can set", as
 *         settings lists do (2026-12-11). The whole row is the target, not just the words.
 * Result: the row. Input: [label]; [onClick]. Output: none.
 * Changelog: 2026-12-11 — Created.
 */
@Composable
private fun OpenDetailsRow(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CfoDimens.radiusMd))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = CfoDimens.spaceXs),
    ) {
        CfoIconTile(icon = CfoIcons.Add)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(CfoIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
