package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoPaydayPicker
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Payday

/**
 * The payday card, connected to its ViewModel.
 * Result: the card. Input: [viewModel] — supplied by Hilt. Output: none.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 */
@Composable
internal fun PaydayCard(viewModel: PaydayViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PaydaySection(uiState = uiState, onChoose = viewModel::choose)
}

/**
 * When the salary arrives: the last working day, or a date.
 * Why:    quick setup assumes the 1st, and the forecast is wrong around every month end until the
 *         user can say otherwise. With no income saved there is nothing to attach a payday to, and
 *         the card says that instead of offering a control that fails.
 * Result: the composition. Input: [uiState]; [onChoose]. Output: none.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *            2026-12-29 — A failed save puts the slider back on the stored day; names the credit it reads.
 */
@Composable
internal fun PaydaySection(
    uiState: PaydayUiState,
    onChoose: (Payday) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.settings_payday_title), style = MaterialTheme.typography.titleMedium)
            if (uiState.status.hasSalary) {
                // The slider keeps the day it was left on; a day that never reached disk must not stay there.
                key(uiState.failedSaves) { CfoPaydayPicker(uiState.status.payday, onChoose) }
                uiState.status.nextIsoDate?.let {
                    QuietLine(stringResource(R.string.settings_payday_next, DateFormatter.day(it)))
                }
                // P-02: which credit the app took to be the salary, so a wrong guess can be seen.
                uiState.status.salaryFrom?.let { QuietLine(stringResource(R.string.settings_payday_from, it)) }
            } else {
                QuietLine(stringResource(R.string.settings_payday_needs_income))
            }
            if (uiState.saveFailed) QuietLine(stringResource(R.string.settings_payday_failed))
        }
    }
}

/** A muted line, announced when it changes. Input: [text]. Output: none. */
@Composable
private fun QuietLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
