package com.aicfo.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.model.AppCurrency

/**
 * The currency amounts are shown in.
 * Why:    every figure from here on is written in it, and nothing converts, so the step says that
 *         the choice is for good (ADR-0093).
 * Result: the label, one row per currency, and that note.
 * Input:  [uiState], [onEvent]. Output: none. Changelog: 2026-12-04 — Created.
 *         2026-12-26 — A real choice again: rupees or dollars.
 *         2026-12-27 — The label is a heading, for TalkBack.
 */
@Composable
private fun CurrencyChoice(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    Text(
        text = stringResource(R.string.onboarding_profile_currency_label),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    ChoiceGroup {
        OnboardingOptions.currencies.forEach { currency ->
            ChoiceRow(
                label = stringResource(currencyName(currency)),
                selected = currency.code == uiState.currencyCode,
            ) {
                onEvent(OnboardingEvent.CurrencyChanged(currency.code))
            }
        }
    }
    // Said before the choice is made, because there is no switch for it afterwards (ADR-0093).
    Text(
        text = stringResource(R.string.onboarding_profile_currency_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Result: the currency as a person names it. Input: [currency]. Output: a string resource id. */
@StringRes
private fun currencyName(currency: AppCurrency): Int =
    when (currency) {
        AppCurrency.INR -> R.string.onboarding_currency_inr
        AppCurrency.USD -> R.string.onboarding_currency_usd
    }

/**
 * Step 3 — display name, currency and time zone (FR-ONB-001, TIM-001).
 * Why:    the time zone is the consequential answer here: it decides when the user's day and month
 *         roll over, and until this step nothing in the app has ever written it, so every date
 *         resolved in the device zone by fallback.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-12-04 — Zones labelled by city; a lone currency stated, not offered.
 *            2026-12-27 — The keyboard capitalises a name; the help text is muted.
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
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
    CurrencyChoice(uiState, onEvent)
    Text(
        text = stringResource(R.string.onboarding_profile_time_zone_label),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = stringResource(R.string.onboarding_profile_time_zone_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ChoiceGroup {
        uiState.timeZoneOptions.forEach { zoneId ->
            ChoiceRow(label = OnboardingOptions.zoneLabel(zoneId), selected = zoneId == uiState.timeZoneId) {
                onEvent(OnboardingEvent.TimeZoneChanged(zoneId))
            }
        }
    }
}
