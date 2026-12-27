package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Account
import com.aicfo.core.model.Money

/**
 * FR-ACC-006's reconciliation panel (issue 2.7; P-02, ARC-004).
 *
 * Why:  balances in this app are derived, never stored as typed (DB-001, ADR-0007). When the app and
 *       the bank disagree, the sanctioned fix is to post an **adjustment transaction**, and this is
 *       where the user decides to post one.
 *
 *       **Everything P-02 asks for is on screen before the user commits** — what the app holds,
 *       what they typed, the difference between them, and the rule that produced it, spelled out
 *       rather than implied. The adjustment becomes a permanent row in their history; a control
 *       offering only "Confirm" would be asking them to sign something unread.
 * What: the current balance, the statement field, the live adjustment, and the two actions.
 * Result: a correction the user can see the whole of before it is written.
 * Changelog: 2026-08-02 — Created for issue 2.7.
 *
 * **An inline card, not a modal dialog** — this began as an `AlertDialog` and was changed for two
 * reasons that pointed the same way. A `Dialog` opens its own window, which Robolectric never
 * drives to idle, so all four rendered tests hung for sixty seconds each and the screen would have
 * been covered only when an emulator happened to be attached. And a modal holding a text field,
 * five lines of explanation and two buttons is exactly the shape that gets clipped at 200% font —
 * the class of defect issue 2.5 found on a device and could not reproduce in a test. Inline, it
 * scrolls with the page and is checked on every `unitTests` run.
 *
 * **No money maths here.** [ReconcileState.delta] does the subtraction with `Money`'s
 * overflow-checked arithmetic, and the repository does it again — authoritatively — against a
 * freshly derived balance before writing. This composable only renders (P-03).
 *
 * Input:  [state] — the open panel's state; [onEvent] — events up (ARC-004).
 * Output: the rendered panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReconcilePanel(
    state: ReconcileState,
    onEvent: (AccountsEvent) -> Unit,
) {
    CfoCard {
        Column(
            // Announced when it opens: the user tapped a row's button and the panel appears
            // elsewhere on the page, which a screen reader would otherwise pass over in silence.
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            Text(
                text = stringResource(R.string.accounts_reconcile_title, state.account.name),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            AppBalance(state.account)
            StatementField(state = state, onEvent = onEvent)
            Trace(state = state)
            state.errorCode?.let { code -> PanelError(code) }
            // FlowRow for the same reason `AccountRow`'s actions use one: at 200% font two labelled
            // buttons do not share a line, and a plain Row pushes the second off the right edge.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
                verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
            ) {
                CfoButton(
                    text = stringResource(R.string.accounts_reconcile_confirm),
                    onClick = { onEvent(AccountsEvent.ConfirmReconcile) },
                    enabled = state.canConfirm,
                )
                CfoSecondaryButton(
                    text = stringResource(R.string.accounts_reconcile_cancel),
                    onClick = { onEvent(AccountsEvent.CancelReconcile) },
                )
            }
        }
    }
}

/**
 * The one thing the user has to supply: the balance printed on their statement.
 * Why:    split from [ReconcilePanel] to keep it inside detekt's 40-line function limit. The help
 *         line travels with the field rather than sitting loose in the panel, because it is about
 *         *this input*. A card or a loan is asked what is owed; the state adds the minus.
 * Result: the composition.
 * Input:  [state] — the statement as typed, and its account's type; [onEvent] —
 *         events up (ARC-004). Output: none.
 * Changelog: 2026-08-02 — Created for issue 2.7.
 *            2026-12-24 — [isOwed]: no more "enter it as a negative amount".
 */
@Composable
private fun StatementField(
    state: ReconcileState,
    onEvent: (AccountsEvent) -> Unit,
) {
    val isOwed = state.account.type.isLiability
    CfoAmountField(
        value = state.statementText,
        label =
            stringResource(
                if (isOwed) R.string.accounts_reconcile_owed else R.string.accounts_reconcile_statement,
            ),
        onValueChange = { onEvent(AccountsEvent.StatementChanged(it)) },
        error = state.problem?.let { stringResource(it.message) },
    )
    Text(
        text =
            stringResource(
                if (isOwed) R.string.accounts_reconcile_owed_help else R.string.accounts_reconcile_statement_help,
            ),
        style = MaterialTheme.typography.bodySmall,
    )
}

/**
 * P-02's two lines: the rule that fired, and what confirming will actually do.
 *
 * Why:    "show the work" is not satisfied by the numbers alone — a user looking at three amounts
 *         still has to guess how the third came from the first two, and whether pressing the button
 *         adds one row or none. Both sentences are stated rather than implied. Split from
 *         [ReconcilePanel] to keep it inside detekt's 40-line function limit without deleting the
 *         reasoning above them.
 *
 *         **The rule line is always shown; the outcome line only once there is a delta.** Found by
 *         driving the app: on an untouched form the panel announced "this adds one adjustment
 *         transaction" while Confirm was disabled and nothing could be added — a promise about an
 *         action the screen was simultaneously refusing. No unit test caught it, because every one
 *         asserted a state where an amount had already been typed.
 * Result: the composition.
 * Input:  [state] — its `delta` is `null` while the statement is not yet an amount. A debt gets a
 *         sentence instead of a signed figure and a rule ([OwedChange]).
 * Output: none.
 * Changelog: 2026-08-02 — Created for issue 2.7.
 */
@Composable
private fun Trace(state: ReconcileState) {
    val delta = state.delta
    val type = state.account.type
    if (type.isLiability) {
        delta?.let { OwedChange(before = type.signed(state.account.balance), less = it) }
    } else {
        if (delta != null) {
            FigureRow(label = stringResource(R.string.accounts_reconcile_adjustment), amount = delta)
        }
        Text(
            text = stringResource(R.string.accounts_reconcile_rule),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (delta == null) return
    Text(
        // Says plainly which of the two things is about to happen. A user who has typed the figure
        // the app already holds should not be left wondering whether confirming will duplicate it.
        text =
            stringResource(
                if (delta == Money.ZERO) {
                    R.string.accounts_reconcile_in_step
                } else {
                    R.string.accounts_reconcile_explain
                },
            ),
        style = MaterialTheme.typography.bodySmall,
    )
}

/**
 * What the app holds for the account, or what it says is owed.
 * Why:    shown plain, as the list shows it: a green "+" made a balance look like money coming in, and
 *         a debt is compared with a field that asks what is owed (UX review 2026-12-25).
 * Result: one row. Input: [account]. Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
private fun AppBalance(account: Account) {
    val isOwed = account.type.isLiability
    FigureRow(
        label =
            stringResource(
                if (isOwed) R.string.accounts_reconcile_app_owed else R.string.accounts_reconcile_app_balance,
            ),
        amount = account.type.signed(account.balance),
        showSign = false,
    )
}

/**
 * One labelled figure in the panel.
 * Why:    an amount is never cut short: when the two do not fit on one line, at a large font or in
 *         crores, the amount goes under its label. [CfoAmountText] already owns the formatting, the
 *         explicit sign and the no-wrap rule — re-implementing any of that here is how two screens
 *         come to render the same amount differently.
 * Result: the composition.
 * Input:  [label] — localised wording; [amount] — MNY-001 paise; [showSign] — off for a balance,
 *         which is not a gain. Output: none.
 * Changelog: 2026-08-02 — Created for issue 2.7.
 *            2026-12-27 — Wraps instead of cutting the amount; read out once, label first.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FigureRow(
    label: String,
    amount: Money,
    showSign: Boolean = true,
) {
    FlowRow(
        // The label is the screen reader's context, so the two are read as one. Joined here rather than
        // repeated in the amount's description, which the privacy blur drops.
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(end = CfoDimens.spaceSm),
        )
        CfoAmountText(amount = amount, showSign = showSign)
    }
}

/**
 * Why the correction could not be saved, beside the button that was tapped.
 * Why:    it used to appear at the top of the page, out of sight of a panel further down (UX review
 *         2026-12-25).
 * Result: the sentence, announced by the panel's live region. Input: [code] — an `AppError.code`.
 * Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
private fun PanelError(code: String) {
    Text(
        text = stringResource(AccountLabels.errorMessage(code)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}
