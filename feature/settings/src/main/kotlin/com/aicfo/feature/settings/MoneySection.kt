package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The three seeds the quick-setup engine splits into envelopes.
 * Why:    this is the section that closes the reported defect. Until it existed the envelopes could
 *         only be written once, at onboarding, so a user who skipped the optional step saw "no
 *         budget yet" for ever.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-25 — On its own page, whose bar carries the title.
 *            2026-12-27 — "Saved" is announced.
 */
@Composable
internal fun MoneySection(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.settings_money_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MoneyFields(uiState = uiState, onEvent = onEvent)
            CfoButton(
                text = stringResource(R.string.settings_money_save),
                onClick = { onEvent(SettingsEvent.SaveMoneyPlan) },
            )
            if (uiState.savedAtLeastOnce) {
                Text(
                    text = stringResource(R.string.settings_money_saved),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

/**
 * The three amount fields, and the income's validation message.
 * Why:    split out of [MoneySection] to keep it under the 40-line limit (§21.6) — the same
 *         pressure that split the account editor's type-specific forms out.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-27 — The income's problem is the field's own error: red box, announced.
 */
@Composable
private fun MoneyFields(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoAmountField(
        value = uiState.monthlyIncomeText,
        label = stringResource(R.string.settings_monthly_income),
        onValueChange = { onEvent(SettingsEvent.MonthlyIncomeChanged(it)) },
        error = if (uiState.fieldError == INCOME_FIELD) stringResource(R.string.settings_income_required) else null,
    )
    CfoAmountField(
        value = uiState.rentOrEmiText,
        label = stringResource(R.string.settings_rent_or_emi),
        onValueChange = { onEvent(SettingsEvent.RentOrEmiChanged(it)) },
        error = if (uiState.fieldError == RENT_FIELD) stringResource(R.string.settings_amount_unreadable) else null,
    )
    CfoAmountField(
        value = uiState.typicalSavingsText,
        label = stringResource(R.string.settings_typical_savings),
        onValueChange = { onEvent(SettingsEvent.TypicalSavingsChanged(it)) },
        error = if (uiState.fieldError == SAVINGS_FIELD) stringResource(R.string.settings_amount_unreadable) else null,
    )
}
