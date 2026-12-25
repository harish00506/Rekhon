package com.aicfo.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/*
 * What each settings row says is set now.
 * Why:    a row that shows its value answers "is the lock on?" without being opened. `null` until the
 *         settings have been read, so the list does not claim a value it does not know yet.
 * Changelog: 2026-12-25 — Created.
 */

/** Result: whether the lock is on, and how it opens. Input: [uiState]. Output: the text or `null`. */
@Composable
internal fun lockValue(uiState: SettingsUiState): String? =
    when {
        uiState.isLoading -> null
        !uiState.appLockEnabled -> stringResource(R.string.settings_value_off)
        uiState.biometricEnabled -> stringResource(R.string.settings_lock_value_fingerprint)
        else -> stringResource(R.string.settings_lock_value_pin)
    }

/**
 * Result: how many permissions are on, or that Sarvam still needs its key (ADR-0089).
 * Input: [uiState]. Output: the text or `null`.
 */
@Composable
internal fun consentsValue(uiState: SettingsUiState): String? {
    val on = uiState.consents.count { it.value }
    return when {
        uiState.isLoading -> null
        uiState.cloudKeyMissing -> stringResource(R.string.settings_cloud_key_missing)
        on == 0 -> stringResource(R.string.settings_consents_none_on)
        else -> stringResource(R.string.settings_consents_some_on, on, uiState.shownConsents.size)
    }
}

/** Result: whether the monthly figures are set, never the figures. Input: [uiState]. Output: text or `null`. */
@Composable
internal fun moneyValue(uiState: SettingsUiState): String? =
    when {
        uiState.isLoading -> null
        uiState.canSaveMoney -> stringResource(R.string.settings_money_value_set)
        else -> stringResource(R.string.settings_money_value_unset)
    }
