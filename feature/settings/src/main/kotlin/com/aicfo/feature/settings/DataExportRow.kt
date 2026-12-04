package com.aicfo.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow

/**
 * The way to the plain-data export, moved here from the dashboard (ADR-0085; §5.10).
 * Why:    exporting is a rare, deliberate act; it belongs with the other "your data" settings rather
 *         than at the foot of the home screen.
 * Result: one row. Input: [onNavigateToDataExport]. Output: none.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
@Composable
internal fun DataExportRow(onNavigateToDataExport: () -> Unit) {
    CfoCard {
        CfoNavRow(
            title = stringResource(R.string.settings_data_export),
            icon = CfoIcons.Receipt,
            onClick = onNavigateToDataExport,
        )
    }
}
