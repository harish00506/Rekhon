package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoDayOfMonthSlider
import com.aicfo.core.designsystem.component.CfoRadioRow
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.data.repository.RentKind

/** The rent card with its ViewModel. Input: [viewModel]. Output: none. Changelog: 2026-12-30 — Created. */
@Composable
internal fun RentCardRoute(viewModel: RentCardViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RentCard(uiState, viewModel::choose, viewModel::chooseDay, viewModel::count)
}

/**
 * "Your rent is not counted yet" (ADR-0097; P-02, P-07).
 *
 * Why:  Home's headline said "after bills" while the rent typed at setup was still inside it. The app
 *       cannot know the day, or whether it is rent or a loan, so it asks both and counts it only then.
 * Result: nothing when there is no rent waiting; otherwise the question. The button waits for a choice.
 * Input:  [uiState]; [onChoose]; [onDay]; [onCount]. Output: none. Changelog: 2026-12-30 — Created.
 */
@Composable
internal fun RentCard(
    uiState: RentCardUiState,
    onChoose: (RentKind) -> Unit,
    onDay: (Int) -> Unit,
    onCount: () -> Unit,
) {
    val amount = uiState.amount ?: return
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.dashboard_rent_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.dashboard_rent_body, maskedAmount(amount)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(modifier = Modifier.selectableGroup()) {
                RentKind.entries.forEach { kind ->
                    CfoRadioRow(stringResource(kind.label()), uiState.kind == kind, onSelect = { onChoose(kind) })
                }
            }
            CfoDayOfMonthSlider(day = uiState.day, onChoose = onDay)
            Button(
                onClick = onCount,
                enabled = uiState.kind != null && !uiState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.dashboard_rent_count)) }
            if (uiState.saveFailed) {
                Text(
                    text = stringResource(R.string.dashboard_rent_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

/** Result: what a choice is called. Output: a string resource. */
private fun RentKind.label(): Int =
    when (this) {
        RentKind.RENT -> R.string.dashboard_rent_kind_rent
        RentKind.EMI -> R.string.dashboard_rent_kind_emi
    }
