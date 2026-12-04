package com.aicfo.feature.onboarding

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoScreenHeader

/**
 * The currency: a choice when there is one to make, a statement when there is not.
 * Why:    v1 offers INR only, and a radio list of one option asks a question with one answer
 *         (onboarding walk 2026-12-04, Hick's Law, Occam's Razor). When a second currency ships the
 *         list comes back by itself.
 * Result: one line naming the currency, or the label and one row per option.
 * Input:  [uiState], [onEvent]. Output: none. Changelog: 2026-12-04 — Created.
 */
@Composable
private fun CurrencyChoice(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    val options = OnboardingOptions.currencies
    if (options.size == 1) {
        Text(
            text = stringResource(R.string.onboarding_profile_currency_only, options.single()),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }
    Text(
        text = stringResource(R.string.onboarding_profile_currency_label),
        style = MaterialTheme.typography.titleMedium,
    )
    options.forEach { code ->
        ChoiceRow(label = code, selected = code == uiState.currencyCode) {
            onEvent(OnboardingEvent.CurrencyChanged(code))
        }
    }
}

/**
 * Step 3 — display name, currency and time zone (FR-ONB-001, TIM-001).
 * Why:    the time zone is the consequential answer here: it decides when the user's day and month
 *         roll over, and until this step nothing in the app has ever written it, so every date
 *         resolved in the device zone by fallback.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-12-04 — Zones labelled by city; a lone currency stated, not offered.
 */
@Composable
internal fun ProfileStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    CfoScreenHeader(title = stringResource(R.string.onboarding_profile_title))
    Text(text = stringResource(R.string.onboarding_profile_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedTextField(
        value = uiState.displayName,
        onValueChange = { onEvent(OnboardingEvent.DisplayNameChanged(it)) },
        label = { Text(text = stringResource(R.string.onboarding_profile_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    CurrencyChoice(uiState, onEvent)
    Text(
        text = stringResource(R.string.onboarding_profile_time_zone_label),
        style = MaterialTheme.typography.titleMedium,
    )
    Text(text = stringResource(R.string.onboarding_profile_time_zone_help), style = MaterialTheme.typography.bodySmall)
    uiState.timeZoneOptions.forEach { zoneId ->
        ChoiceRow(label = OnboardingOptions.zoneLabel(zoneId), selected = zoneId == uiState.timeZoneId) {
            onEvent(OnboardingEvent.TimeZoneChanged(zoneId))
        }
    }
}
