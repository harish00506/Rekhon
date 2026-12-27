package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoSegmentedTabs
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * Capture one transaction (issue 3.1; FR-TXN-002, FR-TXN-001, ARC-004).
 *
 * Why:  FR-TXN-002 is a MUST with a number in it — reachable in one tap, completable in ≤ 3 for a
 *       common expense. **The layout is arranged around that budget, not around the fields.** The
 *       amount field takes focus on entry so the keypad is already up; the account is preselected by
 *       the ViewModel and its picker is hidden entirely when there is only one; the category row is
 *       hidden when the profile has no categories. What is left for the common expense is: type the
 *       amount, tap Save. One tap on the FAB to get here makes two.
 * What: a stateful entry point and a stateless body.
 * Result: a transaction is captured in two taps, and the third is spare for a category or income.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *
 * Input:  [onDone] — where to go once saved or cancelled; [onScanReceipt] — opens issue 3.8's
 *         receipt scanner, a *different destination* rather than a mode of this screen, because
 *         capture has its own three-stage flow and its own back behaviour; [onReviewSms] — issue
 *         3.9's bank-alert review, a separate destination for the same reason; [modifier]; [viewModel].
 * Output: the rendered screen.
 */
@Composable
fun AddTransactionScreen(
    onDone: () -> Unit,
    onScanReceipt: () -> Unit,
    onReviewSms: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddTransactionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Navigation is a side effect of state, not of the tap: a save that failed must not leave the
    // screen, and the ViewModel is the only thing that knows whether it succeeded. The
    // "Saved · Undo" confirmation is shown by the app, which outlives this screen (ADR-0085).
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onDone()
    }

    AddTransactionContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onCancel = onDone,
        captureRoutes = CaptureRoutes(onScanReceipt = onScanReceipt, onReviewSms = onReviewSms),
        modifier = modifier,
    )
}

/**
 * The add screen's body, with no dependencies of its own.
 * Why:    stateless so the tap-count test can drive it without Hilt, a database or a navigator —
 *         FR-TXN-002's budget is asserted against this function.
 * Result: the rendered content.
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [onCancel]; [onScanReceipt] — issue 3.8's
 *         [captureRoutes] — where the two automated alternatives go, defaulted to no-ops so the
 *         thirty existing call sites and previews are unchanged; [modifier].
 * Output: the composition.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-08-06 — Issue 3.8: the "Scan a receipt" action.
 *            2026-08-07 — Issue 3.9: the "From your bank messages" action.
 *            2026-11-29 — Laws-of-UX review (ADR-0085): capture first, Save pinned and full width,
 *            the Cancel button removed (the close control cancels), details folded.
 *            2026-12-08 — A summary or hint above Save; direction as pills; date chips; split folded.
 *            2026-12-11 — Familiar-app layout; the capture routes moved into [FormFields].
 *            2026-12-27 — A failed save scrolls its message into view.
 */
@Composable
fun AddTransactionContent(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    captureRoutes: CaptureRoutes = CaptureRoutes(),
) {
    // Laws-of-UX review (ADR-0085, Fitts's law): the form scrolls and Save stays pinned at the foot,
    // full width, where the thumb is — above the keypad thanks to imePadding on the outer column.
    val scroll = rememberScrollState()
    // The banner heads the form, and Save is pinned: a save that failed while the form was scrolled
    // down looked like a button that did nothing.
    LaunchedEffect(uiState.errorCode) { if (uiState.errorCode != null) scroll.animateScrollTo(0) }
    Column(modifier = modifier.fillMaxSize().imePadding()) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // Scrollable because at 200% font the form is taller than any phone, and the
                    // keypad takes half of what is left (§21.6's accessibility line). imePadding sits
                    // on the outer column: the app draws edge-to-edge, so without it Save would sit
                    // behind the keypad (found on the emulator, issue 3.1).
                    .verticalScroll(scroll)
                    .padding(CfoDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
        ) {
            // Rekhon redesign (ADR-0083): the capture bar — close on the left, title centred. The
            // close control is the only cancel (Jakob's law); the separate Cancel button went.
            CfoTopBar(
                title = stringResource(R.string.add_txn_title),
                onBack = onCancel,
                navigationIcon = CfoIcons.Close,
                navigationLabel = stringResource(R.string.add_txn_cancel),
            )
            uiState.errorCode?.let { code ->
                AddTransactionErrorBanner(code = code, onDismiss = { onEvent(AddTransactionEvent.DismissError) })
            }
            FormFields(uiState, onEvent, captureRoutes)
        }
        // Beside Save, not up in the form: what Save will do, or why it cannot yet (screen review
        // 2026-12-08; feedback, proximity).
        SaveSummary(uiState, modifier = Modifier.padding(horizontal = CfoDimens.spaceMd))
        CfoButton(
            text = stringResource(R.string.add_txn_save),
            onClick = { onEvent(AddTransactionEvent.Save) },
            enabled = uiState.canSave,
            modifier = Modifier.fillMaxWidth().padding(CfoDimens.spaceMd),
        )
    }
}

/**
 * The form, top to bottom in the order other finance apps use: type, amount, the two automatic
 * capture paths, categories, then one card of details.
 * Why:    split from [AddTransactionContent] for detekt's forty-line ceiling (§21.6). The order is
 *         the common-app layout the user asked for (2026-12-11): the type sits above the amount so
 *         the figure is read already knowing whether it is money in or out, and account, date and
 *         notes share one card instead of three bordered boxes. FR-TXN-002's path is unchanged —
 *         the amount still takes focus on entry, and a category is one tap below it.
 * Result: the composition. Input: [uiState]; [onEvent]; [captureRoutes]. Output: none.
 * Changelog: 2026-11-29 — Extracted when Save was pinned to the foot (ADR-0085).
 *            2026-12-11 — Familiar-app order: tabs first, hero amount, capture chips, details card.
 */
@Composable
private fun FormFields(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
    captureRoutes: CaptureRoutes,
) {
    DirectionToggle(uiState = uiState, onEvent = onEvent)
    AmountHero(uiState = uiState, onEvent = onEvent)
    CaptureAlternatives(captureRoutes)
    if (uiState.hasNoAccount) {
        Text(
            text = stringResource(R.string.add_txn_no_account),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    CategoryPicker(uiState = uiState, onEvent = onEvent)
    CfoCard {
        AccountPicker(uiState = uiState, onEvent = onEvent)
        DestinationPicker(uiState = uiState, onEvent = onEvent)
        // Issue 3.4: pre-filled with today so it costs the ≤ 3-tap path nothing (FR-TXN-002).
        ScheduleField(uiState = uiState, onEvent = onEvent)
        // The split switch lives in the fold since 2026-12-08: the rarest choice on the form.
        OptionalDetails(uiState = uiState, onEvent = onEvent)
    }
}

/**
 * Expense, income or transfer, as the app's pill tabs.
 * Why:    a toggle rather than asking the user to type a minus sign. For the two one-account
 *         directions this is where "250, expense" becomes −25000 paise; for a transfer it is where
 *         the form changes shape, because a transfer needs a second account and has no category.
 *         Expense stays the default and stays first, so FR-TXN-002's common path is untouched.
 *
 *         **Transfer is disabled with one account** (issue 3.2): there is nowhere to move money to,
 *         and a control that accepts a tap and then refuses to save explains nothing.
 *
 *         Pills, not radio buttons, since 2026-12-08: each option is a 48dp target rather than a
 *         20dp circle beside text, and it is the control Transactions and Accounts already use to
 *         choose between kinds (screen review 2026-12-08; Fitts, Jakob). The pills scroll sideways
 *         rather than wrap at 200% font.
 * Result: the composition. Input: [uiState], [onEvent]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-08-02 — Issue 3.2: a third option, and the boolean became `TransactionDirection`.
 *            2026-12-08 — Radio buttons became `CfoSegmentedTabs`.
 *            2026-12-11 — Centred above the amount.
 */
@Composable
private fun DirectionToggle(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
) {
    // Centred, as a payment app's type switch is (2026-12-11).
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CfoSegmentedTabs(
            labels = DIRECTION_LABELS.map { (_, label) -> stringResource(label) },
            selectedIndex = DIRECTION_LABELS.indexOfFirst { (direction, _) -> direction == uiState.direction },
            onSelect = { index -> onEvent(AddTransactionEvent.DirectionChanged(DIRECTION_LABELS[index].first)) },
            isEnabled = {
                    index ->
                DIRECTION_LABELS[index].first != TransactionDirection.TRANSFER || uiState.canTransfer
            },
        )
    }
}

/**
 * The three directions in the order the toggle offers them.
 *
 * Expense first because it is the default and the common case; a list rather than three copies of
 * the same `Row` so adding a direction cannot leave one of them styled differently.
 */
private val DIRECTION_LABELS =
    listOf(
        TransactionDirection.EXPENSE to R.string.add_txn_expense,
        TransactionDirection.INCOME to R.string.add_txn_income,
        TransactionDirection.TRANSFER to R.string.add_txn_transfer,
    )

/**
 * The add screen's error banner.
 * Why:    `liveRegion` so a screen reader announces a failure the user did not go looking for. The
 *         banner shows a message looked up from the code (§21.6) — never the code, and never
 *         anything the throwable said (P-01).
 * Result: the composition. Input: [code] — an `AppError.code`; [onDismiss]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-08-06 — Issue 3.8: made `internal` so the receipt review screen renders failures
 *            identically. One banner rather than two: the two screens surface the same
 *            `AppError.code`s and a second copy would drift in wording and in accessibility.
 */
@Composable
internal fun AddTransactionErrorBanner(
    code: String,
    onDismiss: () -> Unit,
) {
    CfoCard {
        Column(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            Text(
                text = stringResource(TransactionLabels.errorMessage(code)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            CfoSecondaryButton(text = stringResource(R.string.add_txn_error_dismiss), onClick = onDismiss)
        }
    }
}
