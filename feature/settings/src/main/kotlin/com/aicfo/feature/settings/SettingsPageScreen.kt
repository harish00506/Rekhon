package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * One setting's own page.
 * Why:    see [SettingsPage]. Each page holds its own [SettingsViewModel]; they agree because every
 *         one reads the same stores.
 * Result: the composition. Input: [page]; [onDone] — pops back; [viewModel] — supplied by Hilt.
 * Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
fun SettingsPageScreen(
    page: SettingsPage,
    onDone: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackupFileHost(status = uiState.backup.status, onEvent = viewModel::onEvent) { onPickBackup ->
        SettingsPageContent(page, uiState, viewModel::onEvent, onDone, onPickBackup, paydayCard = { PaydayCard() })
    }
}

/**
 * The page, separated from Hilt so a test can drive it from a literal state.
 * Result: the page's cards under its title. Input: [page]; [uiState]; [onEvent]; [onDone];
 * [onPickBackup] — opens the system file picker; [paydayCard] — the connected payday card, a slot so
 * a test needs no Hilt. Output: none.
 * Changelog: 2026-12-25 — Created.
 *            2026-12-28 — The payday card on the monthly-money page (ADR-0094).
 */
@Composable
@Suppress("LongParameterList") // the state, its events and one slot per system dialog or connected card
internal fun SettingsPageContent(
    page: SettingsPage,
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onDone: () -> Unit,
    onPickBackup: () -> Unit = {},
    paydayCard: @Composable () -> Unit = {},
) {
    SettingsScaffold(stringResource(page.titleRes), uiState.errorCode, onEvent, onDone) {
        when (page) {
            SettingsPage.APP_LOCK -> AppLockSection(uiState = uiState, onEvent = onEvent)
            SettingsPage.MONTHLY_MONEY -> {
                MoneySection(uiState = uiState, onEvent = onEvent)
                paydayCard()
            }
            SettingsPage.APPEARANCE -> AppearanceSection(state = uiState.appearance, onEvent = onEvent)
            SettingsPage.LANGUAGE -> LanguageSection(uiState = uiState, onEvent = onEvent)
            SettingsPage.BACKUP -> {
                BackupSection(uiState = uiState, onEvent = onEvent)
                RestoreSection(state = uiState.restore, onEvent = onEvent, onPickBackup = onPickBackup)
            }
        }
    }
}

/**
 * The frame of the settings list and of every page: the bar, a failed save, then the content.
 * Why:    imePadding comes before verticalScroll because the app is edge-to-edge; without it the
 *         keyboard covers the backup's passphrase fields (issue 8.1).
 * Result: the composition. Input: [title]; [errorCode] — `null` when nothing failed; [onEvent];
 * [onDone]; [content]. Output: none.
 * Changelog: 2026-12-25 — Split out of `SettingsContent`, so the pages share it.
 *            2026-12-27 — A failed save is scrolled to and announced.
 */
@Composable
internal fun SettingsScaffold(
    title: String,
    errorCode: String?,
    onEvent: (SettingsEvent) -> Unit,
    onDone: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoTopBar(title = title, onBack = onDone)
        if (errorCode != null) {
            ScrollHereWhen(trigger = errorCode) {
                CfoCard {
                    Text(
                        text = stringResource(R.string.settings_error),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    CfoSecondaryButton(
                        text = stringResource(R.string.settings_dismiss),
                        onClick = { onEvent(SettingsEvent.DismissError) },
                    )
                }
            }
        }
        content()
    }
}
