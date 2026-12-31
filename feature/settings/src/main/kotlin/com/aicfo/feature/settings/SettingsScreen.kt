package com.aicfo.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The screen that makes three frozen settings changeable again (FR-SET-001; P-01, SEC-002).
 *
 * Why:  monthly income, the per-feature consents and the app lock were all writable only by
 *       `:feature:onboarding`, which is unreachable after first run. The consent case is a golden
 *       rule violation rather than an inconvenience — **P-01 requires consent to be explicit,
 *       revocable and per-feature**, and revocation existed in the data layer with nothing able to
 *       trigger it. Five strings across three other modules used to point here before this existed.
 * What: a list in four groups; each row shows its current value and opens its own page.
 * Result: the dashboard's needs/wants/savings split and Safe-to-Spend's preferred income basis stop
 *       being permanently empty for anyone who skipped the optional onboarding step.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *   2026-09-18 — Issue 8.1 added the encrypted backup, below the lock.
 *   2026-12-25 — A list of rows instead of every form on one page.
 *
 * **The list shows no amount**, only whether the monthly figures are set. They are read on the page
 * that edits them, where a blur over a field being typed in would make it unusable.
 *
 * Input:  [onDone] — pops back; [actions] — where this screen can send the user (issue 11.4);
 *         [viewModel] — supplied by Hilt.
 * Output: the composition.
 */
@Composable
fun SettingsScreen(
    onDone: () -> Unit,
    actions: SettingsActions = SettingsActions(),
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(uiState = uiState, onEvent = viewModel::onEvent, onDone = onDone, actions = actions)
}

/**
 * The list, separated from Hilt so a test can drive it from a literal state.
 * Why:    grouped by what a person is looking for. Erasing sits in a card of its own at the end, away
 *         from the rows used every week.
 * Result: the composition. Input: [uiState]; [onEvent]; [onDone]; [actions] — where the screen can
 * send the user, all no-ops by default so a test or preview needs no Activity. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *   2026-11-29 — Sections reordered by use; the data export row arrived from the dashboard (ADR-0085).
 *   2026-12-25 — Rows that open pages, in four groups.
 *   2026-12-31 — "Take the tour".
 */
@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onDone: () -> Unit,
    actions: SettingsActions = SettingsActions(),
) {
    SettingsScaffold(stringResource(R.string.settings_title), uiState.errorCode, onEvent, onDone) {
        SettingsGroup(R.string.settings_group_privacy) {
            PageRow(SettingsPage.APP_LOCK, CfoIcons.Lock, lockValue(uiState), actions)
            HideAmountsRow(hidden = uiState.appearance.hideAmounts, onEvent = onEvent)
            CfoNavRow(
                title = stringResource(R.string.settings_consents_title),
                icon = CfoIcons.Shield,
                supporting = consentsValue(uiState),
                onClick = actions.onNavigateToConsents,
            )
        }
        SettingsGroup(R.string.settings_group_money) {
            PageRow(SettingsPage.MONTHLY_MONEY, CfoIcons.Money, moneyValue(uiState), actions)
            LinkRow(R.string.settings_categories, CfoIcons.Category, actions.onNavigateToCategories)
        }
        SettingsGroup(R.string.settings_group_display) {
            val theme = stringResource(themeLabel(uiState.appearance.theme))
            PageRow(SettingsPage.APPEARANCE, CfoIcons.Palette, theme, actions)
            PageRow(
                SettingsPage.LANGUAGE,
                CfoIcons.Language,
                stringResource(languageLabel(uiState.language)),
                actions,
            )
            LinkRow(R.string.settings_take_tour, CfoIcons.Insight, actions.onTakeTour)
        }
        SettingsGroup(R.string.settings_group_data) {
            PageRow(SettingsPage.BACKUP, CfoIcons.Backup, stringResource(R.string.settings_backup_value), actions)
            LinkRow(R.string.settings_data_export, CfoIcons.Receipt, actions.onNavigateToDataExport)
        }
        EraseCard(actions.onNavigateToErase)
    }
}

/**
 * The way out of this app, for a user who wants to leave nothing behind (issue 11.4; §34).
 * Why:    one row and a line of warning, never the erase itself: the gates live on its own screen,
 *         where there is room to say what cannot be undone.
 * Result: the card. Input: [onNavigateToErase]. Output: none.
 * Changelog: 2026-10-01 — Created for issue 11.4.
 */
@Composable
private fun EraseCard(onNavigateToErase: () -> Unit) {
    CfoCard(contentPadding = RowCardPadding) {
        CfoNavRow(
            title = stringResource(R.string.erase_title),
            icon = CfoIcons.Erase,
            supporting = stringResource(R.string.settings_erase_body),
            onClick = onNavigateToErase,
        )
    }
}

/**
 * A titled card of rows.
 * Result: the composition. Input: [titleRes]; [rows]. Output: none.
 * Changelog: 2026-12-25 — Created.
 */
@Composable
private fun SettingsGroup(
    @StringRes titleRes: Int,
    rows: @Composable () -> Unit,
) {
    CfoSectionHeader(title = stringResource(titleRes))
    CfoCard(contentPadding = RowCardPadding) { rows() }
}

/**
 * A row that opens a [SettingsPage] and shows what is set now.
 * Result: the row. Input: [page]; [icon]; [value] — `null` while it is being read; [actions].
 * Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
private fun PageRow(
    page: SettingsPage,
    icon: ImageVector,
    value: String?,
    actions: SettingsActions,
) {
    CfoNavRow(
        title = stringResource(page.titleRes),
        icon = icon,
        supporting = value,
        onClick = { actions.onOpenPage(page) },
    )
}

/**
 * A row that opens a screen with no value to show.
 * Result: the row. Input: [titleRes]; [icon]; [onClick]. Output: none.
 * Changelog: 2026-12-25 — Moved here from `SettingsLinkRows.kt`.
 */
@Composable
private fun LinkRow(
    @StringRes titleRes: Int,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    CfoNavRow(title = stringResource(titleRes), icon = icon, onClick = onClick)
}

/** Less padding above and below than a text card: the rows bring their own. */
private val RowCardPadding = PaddingValues(horizontal = CfoDimens.spaceMd, vertical = CfoDimens.spaceSm)
