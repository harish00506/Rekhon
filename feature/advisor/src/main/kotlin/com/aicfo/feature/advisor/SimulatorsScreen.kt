package com.aicfo.feature.advisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoTopBar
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
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // Rekhon redesign (ADR-0083): the design's top bar replaces the button at the foot.
        CfoTopBar(title = stringResource(R.string.sim_title), onBack = onDone)
        Text(
            stringResource(R.string.sim_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrepayCard(uiState, onEvent)
        PayoffCard(uiState, onEvent)
        // A footnote, so body text in the muted colour. labelSmall is the tracked, semibold overline
        // style, which made a full sentence look like a heading (UI audit 2026-12-03).
        CfoFootnote(stringResource(R.string.sim_nothing_moved))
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
            Text(stringResource(R.string.sim_prepay_label), style = MaterialTheme.typography.titleSmall)
            // With no loan the fields could only produce a disabled button: say why and stop there
            // (UI audit 2026-12-03, Hick: no choices that cannot lead anywhere).
            if (uiState.loans.isEmpty()) {
                Text(stringResource(R.string.sim_prepay_none), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                uiState.loans.forEach { loan ->
                    FilterChip(
                        selected = uiState.selectedAccountId == loan.accountId,
                        onClick = { onEvent(SimulatorsEvent.LoanSelected(loan.accountId)) },
                        label = { Text(loan.name) },
                    )
                }
            }
            NumberField(uiState.lumpSumRupees, R.string.sim_lump_label) { onEvent(SimulatorsEvent.LumpSumChanged(it)) }
            NumberField(uiState.expectedReturnPercent, R.string.sim_return_label) {
                onEvent(SimulatorsEvent.ExpectedReturnChanged(it))
            }
            NumberField(uiState.taxPercent, R.string.sim_tax_label) { onEvent(SimulatorsEvent.TaxChanged(it)) }
            CfoButton(
                text = stringResource(if (uiState.isSimulating) R.string.sim_simulating else R.string.sim_prepay_run),
                onClick = { onEvent(SimulatorsEvent.SimulatePrepay) },
                enabled = uiState.canSimulatePrepay && !uiState.isSimulating,
            )
            uiState.prepay?.let { PrepayResult(it, prepayInputs(uiState)) }
        }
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
            Text(stringResource(R.string.sim_payoff_label), style = MaterialTheme.typography.titleSmall)
            // Nothing owed: the sentence, without a field and a button that cannot do anything.
            if (!uiState.canSimulatePayoff) {
                Text(stringResource(R.string.sim_payoff_none), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            NumberField(uiState.extraMonthlyRupees, R.string.sim_extra_label) {
                onEvent(SimulatorsEvent.ExtraMonthlyChanged(it))
            }
            CfoButton(
                text = stringResource(if (uiState.isSimulating) R.string.sim_simulating else R.string.sim_payoff_run),
                onClick = { onEvent(SimulatorsEvent.SimulatePayoff) },
                enabled = uiState.canSimulatePayoff && !uiState.isSimulating,
            )
            uiState.payoff?.let { PayoffResult(it, payoffInputs(uiState)) }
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

/** A whole-number field; paise and basis points are the ViewModel's business, not the user's. */
@Composable
private fun NumberField(
    value: String,
    labelRes: Int,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
