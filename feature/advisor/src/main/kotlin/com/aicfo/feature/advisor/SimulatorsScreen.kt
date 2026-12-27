package com.aicfo.feature.advisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoLabelledField
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money

/**
 * §36's and §40.2's simulators, on screen (issue 10.3; P-02, P-07).
 *
 * Why:  both answers are comparisons, so both are shown as comparisons — the two figures, the gap
 *       between them, and the point at which the answer would change. The screen ends by saying
 *       that nothing was paid, because a simulator that looked like a payment screen would be a
 *       cruel misunderstanding waiting to happen.
 * What: pick a loan and a sum, or name what is spare each month, and read what follows.
 * Result: arithmetic the user can act on, or ignore.
 * Changelog: 2026-09-26 — Created for issue 10.3.
 *            2026-12-03 — UI audit: the "nothing moved" footnote is muted body text.
 *            2026-12-25 — A failure is said beside the button it concerns.
 *            2026-12-27 — Loans wrap instead of running off the edge; fields stay above the keyboard;
 *            an answer is scrolled to; one filled button at a time.
 *
 * Input:  [onDone]; [viewModel] — injected. Output: the screen.
 */
@Composable
fun SimulatorsScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SimulatorsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SimulatorsContent(uiState, viewModel::onEvent, onDone, modifier)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onEvent]; [onDone]; [modifier]. Output: none.
 */
@Composable
internal fun SimulatorsContent(
    uiState: SimulatorsUiState,
    onEvent: (SimulatorsEvent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        // Edge-to-edge, so the keyboard covers a field unless its inset is taken before the scroll.
        modifier =
            modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // Rekhon redesign (ADR-0083): the design's top bar replaces the button at the foot.
        CfoTopBar(title = stringResource(R.string.sim_title), onBack = onDone)
        Text(
            stringResource(R.string.sim_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.failure == SimulatorFailure.DEBTS) FailureLine(R.string.sim_debts_error)
        // Unread debts are not "no debts": the cards would say nothing is owed, which is not known.
        if (uiState.debts.isNotEmpty() || uiState.failure != SimulatorFailure.DEBTS) {
            PrepayCard(uiState, onEvent)
            PayoffCard(uiState, onEvent)
        }
        // A footnote, so body text in the muted colour. labelSmall is the tracked, semibold overline
        // style, which made a full sentence look like a heading (UI audit 2026-12-03).
        // Only with something to calculate: with no debt it reassured about nothing.
        if (uiState.canSimulatePayoff) CfoFootnote(stringResource(R.string.sim_nothing_moved))
    }
}

/** §36: the loan, the spare money, and the two outcomes. */
@Composable
private fun PrepayCard(
    uiState: SimulatorsUiState,
    onEvent: (SimulatorsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            CardTitle(R.string.sim_prepay_label)
            // With no loan the fields could only produce a disabled button: say why and stop there
            // (UI audit 2026-12-03, Hick: no choices that cannot lead anywhere).
            if (uiState.loans.isEmpty()) {
                Text(stringResource(R.string.sim_prepay_none), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            LoanChips(uiState, onEvent)
            RupeeField(uiState.lumpSumRupees, R.string.sim_lump_label) { onEvent(SimulatorsEvent.LumpSumChanged(it)) }
            NumberField(uiState.expectedReturnPercent, R.string.sim_return_label, ImeAction.Next) {
                onEvent(SimulatorsEvent.ExpectedReturnChanged(it))
            }
            NumberField(uiState.taxPercent, R.string.sim_tax_label, ImeAction.Done) {
                onEvent(SimulatorsEvent.TaxChanged(it))
            }
            CfoButton(
                text = stringResource(if (uiState.isSimulating) R.string.sim_simulating else R.string.sim_prepay_run),
                onClick = { onEvent(SimulatorsEvent.SimulatePrepay) },
                enabled = uiState.canSimulatePrepay && !uiState.isSimulating,
            )
            if (uiState.failure == SimulatorFailure.PREPAY) FailureLine(R.string.sim_error)
            uiState.prepay?.let { ScrollHereWhen(trigger = it) { PrepayResult(it, prepayInputs(uiState)) } }
        }
    }
}

/**
 * The loans a prepayment could go to, one chip each.
 * Why:    they were on one line, so on a narrow phone at a large font the second loan broke
 *         mid-word and the third could not be seen or chosen.
 * Result: chips that wrap. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-27 — Split out of [PrepayCard]; a flow row.
 */
@Composable
private fun LoanChips(
    uiState: SimulatorsUiState,
    onEvent: (SimulatorsEvent) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        uiState.loans.forEach { loan ->
            FilterChip(
                selected = uiState.selectedAccountId == loan.accountId,
                onClick = { onEvent(SimulatorsEvent.LoanSelected(loan.accountId)) },
                label = { CfoChipLabel(loan.name) },
            )
        }
    }
}

/**
 * Compares the two payoff orders.
 * Why:    one filled button at a time. With a loan on file the card above has it; with only a card
 *         owed, this is the one thing to do here.
 * Result: the button. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-27 — Split out of [PayoffCard].
 */
@Composable
private fun PayoffButton(
    uiState: SimulatorsUiState,
    onEvent: (SimulatorsEvent) -> Unit,
) {
    val text = stringResource(if (uiState.isSimulating) R.string.sim_simulating else R.string.sim_payoff_run)
    val enabled = uiState.canSimulatePayoff && !uiState.isSimulating
    val run = { onEvent(SimulatorsEvent.SimulatePayoff) }
    if (uiState.loans.isEmpty()) {
        CfoButton(text = text, onClick = run, enabled = enabled)
    } else {
        CfoSecondaryButton(text = text, onClick = run, enabled = enabled)
    }
}

/** §40.2: what is spare, and the two ways to spend it. */
@Composable
private fun PayoffCard(
    uiState: SimulatorsUiState,
    onEvent: (SimulatorsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            CardTitle(R.string.sim_payoff_label)
            // Nothing owed: the sentence, without a field and a button that cannot do anything.
            if (!uiState.canSimulatePayoff) {
                Text(stringResource(R.string.sim_payoff_none), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            RupeeField(uiState.extraMonthlyRupees, R.string.sim_extra_label) {
                onEvent(SimulatorsEvent.ExtraMonthlyChanged(it))
            }
            PayoffButton(uiState, onEvent)
            if (uiState.failure == SimulatorFailure.PAYOFF) FailureLine(R.string.sim_error)
            uiState.payoff?.let { ScrollHereWhen(trigger = it) { PayoffResult(it, payoffInputs(uiState)) } }
        }
    }
}

/**
 * The sentence restating what a prepay result was worked out from.
 * Why:    the fields stay editable above the answer, so the answer carries its own inputs (Laws of
 *         UX review 2026-12-03, Working Memory). Any edit clears the result, so these are always
 *         the values that produced it.
 * Result: "For ₹5,00,000.00 against Home loan, at 12% return and 30% tax:", or `null` when no
 *         loan is chosen or no sum typed.
 * Input:  [uiState]. Output: [String] or `null`. Changelog: 2026-12-04 — Created.
 */
@Composable
private fun prepayInputs(uiState: SimulatorsUiState): String? {
    // Nothing to restate without a sum and a loan; a line reading "For ₹0.00 against ," would be
    // worse than none (screen review 2026-12-04).
    val loan = uiState.selectedLoanName ?: return null
    if (uiState.lumpSum <= Money.ZERO) return null
    return stringResource(
        R.string.sim_prepay_inputs,
        maskedAmount(uiState.lumpSum),
        loan,
        uiState.expectedReturnPercent.toIntOrNull() ?: 0,
        uiState.taxPercent.toIntOrNull() ?: 0,
    )
}

/**
 * The sentence restating the spare money a payoff result assumed.
 * Result: "With ₹5,000.00 extra a month:", or the no-extra sentence for a blank or zero field.
 * Input:  [uiState]. Output: [String]. Changelog: 2026-12-04 — Created.
 */
@Composable
private fun payoffInputs(uiState: SimulatorsUiState): String =
    if (uiState.extraMonthly > Money.ZERO) {
        stringResource(R.string.sim_payoff_inputs, maskedAmount(uiState.extraMonthly))
    } else {
        stringResource(R.string.sim_payoff_inputs_none)
    }

/**
 * What went wrong, beside the control it concerns.
 * Result: one line in the error colour, announced when it appears. Input: [textRes]. Output: none.
 * Changelog: 2026-12-25 — Created; a failed calculation used to show nothing.
 */
@Composable
private fun FailureLine(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** A whole-percent field; basis points are the ViewModel's business, not the user's. */
@Composable
private fun NumberField(
    value: String,
    labelRes: Int,
    imeAction: ImeAction,
    onChange: (String) -> Unit,
) {
    CfoLabelledField(stringResource(labelRes)) { labelSlot, boxModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = labelSlot,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            modifier = boxModifier.fillMaxWidth(),
        )
    }
}
