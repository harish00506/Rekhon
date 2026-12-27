package com.aicfo.feature.tax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * §38's regime comparison, on screen (ADR-0084; P-02, P-03, P-07).
 *
 * Why:  every salaried person picks a regime each year, and the free calculators disagree because
 *       they hide their assumptions. This screen shows the working — slab by slab, rebate and cess —
 *       and, as ADR-0072 §5 requires, puts what the estimate leaves out **before** the figures, so
 *       the omissions cannot be scrolled past. It compares; it does not choose (P-07).
 * What: the scope note, the salary and deductions form, then the comparison.
 * Result: an estimate the user can check line by line.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 *
 * Input:  [onDone] — back; [viewModel] — injected. Output: the screen.
 */
@Composable
fun TaxScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TaxViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TaxContent(uiState, viewModel::onEvent, onDone, modifier)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onEvent]; [onDone]; [modifier]. Output: none.
 * Changelog: 2026-12-27 — Padded for the keyboard; an answer or a refusal is scrolled to.
 */
@Composable
internal fun TaxContent(
    uiState: TaxUiState,
    onEvent: (TaxEvent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                // Before verticalScroll: six fields are taller than what the keyboard leaves.
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoTopBar(title = stringResource(R.string.tax_title), onBack = onDone)
        Text(
            stringResource(R.string.tax_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.errorCode?.let {
            ScrollHereWhen(trigger = it) { ErrorBanner(onDismiss = { onEvent(TaxEvent.DismissError) }) }
        }
        TaxForm(uiState, onEvent)
        uiState.estimate?.let { TaxResult(it) }
        CfoFootnote(stringResource(R.string.tax_nothing_filed))
    }
}

/** The salary and the deductions actually used — not the caps (§38.1). */
@Composable
private fun TaxForm(
    uiState: TaxUiState,
    onEvent: (TaxEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                stringResource(R.string.tax_form_label),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.tax_form_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TaxField.entries.forEach { field ->
                CfoAmountField(
                    value = uiState.valueOf(field),
                    label = stringResource(TaxLabels.field(field)),
                    onValueChange = { onEvent(TaxEvent.FieldChanged(field, it)) },
                    wholeRupees = true,
                )
            }
            CfoButton(
                text = stringResource(if (uiState.isEstimating) R.string.tax_estimating else R.string.tax_estimate_run),
                onClick = { onEvent(TaxEvent.Estimate) },
                enabled = uiState.canEstimate && !uiState.isEstimating,
            )
        }
    }
}

/** A refusal or failure, said plainly, with a way to clear it. */
@Composable
private fun ErrorBanner(onDismiss: () -> Unit) {
    CfoCard {
        Column {
            Text(
                stringResource(R.string.tax_error),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.tax_error_dismiss)) }
        }
    }
}
