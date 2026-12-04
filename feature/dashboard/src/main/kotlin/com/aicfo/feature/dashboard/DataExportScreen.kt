package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * Export and import, on a screen of its own (§5.10; ADR-0085).
 *
 * Why:  export/import is something a person does a few times a year, and it sat at the foot of the
 *       home screen — the last thing remembered on every visit (serial-position effect) and one more
 *       choice on a screen that had too many (Hick's law). It now lives under the You tab. The
 *       archive logic is unchanged: `ArchiveHost` and `ArchiveSection` moved here as they were,
 *       still driven by `DashboardViewModel`'s archive events.
 * What: the explanation (including that this is not the encrypted backup), the two actions, and
 *       the confirmation before an import replaces data.
 * Result: the same archive flow, reached from Settings.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 *
 * Input:  [onDone] — back; [viewModel] — injected. Output: the screen.
 */
@Composable
fun DataExportScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ArchiveHost(state = uiState.archive, onEvent = viewModel::onEvent) { onPickArchive ->
        DataExportContent(uiState.archive, viewModel::onEvent, onPickArchive, onDone, modifier)
    }
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [archive]; [onEvent]; [onPickArchive]; [onDone]; [modifier].
 * Output: none.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
@Composable
internal fun DataExportContent(
    archive: ArchiveUiState,
    onEvent: (DashboardEvent) -> Unit,
    onPickArchive: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoTopBar(title = stringResource(R.string.data_export_title), onBack = onDone)
        Text(
            stringResource(R.string.data_export_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ArchiveSection(state = archive, onEvent = onEvent, onPickArchive = onPickArchive)
    }
}
