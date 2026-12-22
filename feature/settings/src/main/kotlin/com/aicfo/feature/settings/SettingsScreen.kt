package com.aicfo.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoPinField
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The screen that makes three frozen settings changeable again (FR-SET-001; P-01, SEC-002).
 *
 * Why:  monthly income, the per-feature consents and the app lock were all writable only by
 *       `:feature:onboarding`, which is unreachable after first run. The consent case is a golden
 *       rule violation rather than an inconvenience — **P-01 requires consent to be explicit,
 *       revocable and per-feature**, and revocation existed in the data layer with nothing able to
 *       trigger it. Five strings across three other modules used to point here before this existed.
 * What: the money plan, the consent ledger, the app lock and the encrypted backup, in that order.
 * Result: the dashboard's needs/wants/savings split and Safe-to-Spend's preferred income basis stop
 *       being permanently empty for anyone who skipped the optional onboarding step.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *   2026-09-18 — Issue 8.1 added the encrypted backup, below the lock.
 *
 * **No amounts are masked here**, unlike every other screen: these are fields the user is editing,
 * and a privacy blur over an input you are typing into would make it unusable. The screen shows
 * only what the user themselves just entered.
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

    BackupFileHost(status = uiState.backup.status, onEvent = viewModel::onEvent) { onPickBackup ->
        SettingsContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            onDone = onDone,
            actions = actions.copy(onPickBackup = onPickBackup),
        )
    }
}

/**
 * The screen, separated from Hilt so a test can drive it from a literal state.
 * Result: the composition. Input: [uiState]; [onEvent]; [onDone]; [actions] — where the screen can
 * send the user, all no-ops by default so a test or preview needs no Activity. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *   2026-09-18 — Issue 8.2 added the restore card and its file picker.
 *   2026-10-01 — Issue 11.4: the three navigation lambdas became [SettingsActions], because the
 *   erase page made this a seven-parameter function.
 *   2026-11-29 — Sections reordered by use; the data export row arrived from the dashboard (ADR-0085).
 *   2026-12-03 — UI audit: a back arrow in a top bar replaces the tab header and the Done button.
 */
@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onDone: () -> Unit,
    actions: SettingsActions = SettingsActions(),
) {
    Column(
        // imePadding before verticalScroll, for the reason AddTransactionScreen records: the app is
        // edge-to-edge, so without it the keyboard covers the backup's passphrase fields (issue 8.1).
        modifier =
            Modifier.fillMaxWidth().imePadding().verticalScroll(
                rememberScrollState(),
            ).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // A back arrow, not a tab header: Settings is opened from Home now, not from the bar. It
        // replaces the Done button that used to close the page (UI audit 2026-12-03).
        CfoTopBar(title = stringResource(R.string.settings_title), onBack = onDone)

        uiState.errorCode?.let {
            CfoCard {
                Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                    Text(text = stringResource(R.string.settings_error))
                    CfoSecondaryButton(
                        text = stringResource(R.string.settings_dismiss),
                        onClick = { onEvent(SettingsEvent.DismissError) },
                    )
                }
            }
        }

        // Laws-of-UX review (ADR-0085, Pareto): ordered by how often each is needed — safety and
        // money first, display choices next, things done once or rarely after, the destructive
        // one last. Language was first; it is chosen once, and the phone's language is the default.
        AppLockSection(uiState = uiState, onEvent = onEvent)
        // Beside the lock: both keep figures from other eyes (issue 5.3; added 2026-12-11).
        HideAmountsSection(hidden = uiState.appearance.hideAmounts, onEvent = onEvent)
        MoneySection(uiState = uiState, onEvent = onEvent)
        ConsentSection(uiState = uiState, onEvent = onEvent, onNavigateToConsents = actions.onNavigateToConsents)
        // Rekhon redesign (ADR-0083): light/dark and the accent hex, beside the other display choice.
        AppearanceSection(state = uiState.appearance, onEvent = onEvent)
        LanguageSection(uiState = uiState, onEvent = onEvent)
        BackupSection(uiState = uiState, onEvent = onEvent)
        RestoreSection(state = uiState.restore, onEvent = onEvent, onPickBackup = actions.onPickBackup)
        DataExportRow(onNavigateToDataExport = actions.onNavigateToDataExport)
        EraseSection(onNavigateToErase = actions.onNavigateToErase)
    }
}

/**
 * The three seeds the quick-setup engine splits into envelopes.
 * Why:    this is the section that closes the reported defect. Until it existed the envelopes could
 *         only be written once, at onboarding, so a user who skipped the optional step saw "no
 *         budget yet" for ever.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 */
@Composable
private fun MoneySection(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.settings_money_title), style = MaterialTheme.typography.titleMedium)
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
 */
@Composable
private fun MoneyFields(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    AmountField(
        value = uiState.monthlyIncomeText,
        label = stringResource(R.string.settings_monthly_income),
        onValueChange = { onEvent(SettingsEvent.MonthlyIncomeChanged(it)) },
    )
    if (uiState.fieldError == INCOME_FIELD) {
        Text(
            text = stringResource(R.string.settings_income_required),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    AmountField(
        value = uiState.rentOrEmiText,
        label = stringResource(R.string.settings_rent_or_emi),
        onValueChange = { onEvent(SettingsEvent.RentOrEmiChanged(it)) },
    )
    AmountField(
        value = uiState.typicalSavingsText,
        label = stringResource(R.string.settings_typical_savings),
        onValueChange = { onEvent(SettingsEvent.TypicalSavingsChanged(it)) },
    )
}

/**
 * One switch per consent (P-01).
 * Why:    every feature is listed, including the ones the user has never touched, because a consent
 *         with no switch is a consent that cannot be revoked — which is the defect this closes.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 */
@Composable
private fun ConsentSection(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onNavigateToConsents: () -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.settings_consents_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.settings_consents_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ConsentFeature.entries.forEach { feature ->
                ToggleRow(
                    label = stringResource(feature.label()),
                    checked = uiState.consents[feature] == true,
                    onCheckedChange = { onEvent(SettingsEvent.ConsentToggled(feature, it)) },
                )
                if (feature == ConsentFeature.CLOUD_LLM && uiState.cloudKeyMissing) {
                    Text(
                        text = stringResource(R.string.settings_cloud_key_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            // Issue 11.3: the switches stay — they are the shortcut for the common case — and the
            // dashboard is where the record lives: what each consent is for, what stops without it,
            // and when it was given. Both write through the same store, so they cannot disagree.
            // Rekhon redesign (ADR-0083, rule 4): a row that opens a screen, not a button.
            CfoNavRow(
                title = stringResource(R.string.consents_open),
                icon = CfoIcons.Shield,
                onClick = onNavigateToConsents,
            )
        }
    }
}

/**
 * The app lock, and the PIN it needs before it can be turned on (SEC-002).
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-09 — The fingerprint switch, shown while the lock is on.
 */
@Composable
private fun AppLockSection(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.settings_lock_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.settings_lock_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // The PIN field is shown only while the lock is off, because that is the only direction
            // that needs one: turning the lock off clears the PIN rather than asking for it again.
            if (!uiState.appLockEnabled) {
                CfoPinField(
                    value = uiState.pinText,
                    onValueChange = { onEvent(SettingsEvent.PinChanged(it)) },
                    label = stringResource(R.string.settings_pin),
                )
                if (uiState.fieldError == PIN_FIELD) {
                    Text(
                        text = stringResource(R.string.settings_pin_required),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            ToggleRow(
                label = stringResource(R.string.settings_lock_toggle),
                checked = uiState.appLockEnabled,
                onCheckedChange = { onEvent(SettingsEvent.AppLockToggled(it)) },
            )
            // Only while the lock is on: with no lock there is nothing for a fingerprint to open.
            if (uiState.appLockEnabled) {
                ToggleRow(
                    label = stringResource(R.string.settings_biometric_toggle),
                    checked = uiState.biometricEnabled,
                    onCheckedChange = { onEvent(SettingsEvent.BiometricToggled(it)) },
                )
            }
        }
    }
}

/**
 * A labelled switch, announced as one node.
 * Why:    a label and a switch announced separately are two fragments a screen-reader user has to
 *         reassemble, the same argument the accounts row makes for its utilisation bar.
 * Result: the composition. Input: [label]; [checked]; [onCheckedChange]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-04 — The label wraps instead of pushing the switch off screen.
 */
@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = label },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // weight(1f): without it a long label at 200% font took the whole width and pushed the
        // switch off the card's edge (screen review 2026-12-04).
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * A rupee amount field.
 * Why:    a decimal keyboard, because every one of these is money and a text keyboard invites input
 *         `MoneyFormatter.parse` will reject.
 * Result: the composition. Input: [value]; [label]; [onValueChange]. Output: none.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 */
@Composable
private fun AmountField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * The string each consent is labelled with.
 * Why:    a `when` rather than a map, so adding a `ConsentFeature` fails to compile until somebody
 *         writes its label — a consent shown with a blank name is one nobody can make a decision
 *         about (P-01).
 * Result: the label's resource id. Input: the receiver. Output: the id.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 */
internal fun ConsentFeature.label(): Int =
    when (this) {
        ConsentFeature.SMS_PARSING -> R.string.consent_sms_parsing
        ConsentFeature.MARKET_DATA -> R.string.consent_market_data
        ConsentFeature.CLOUD_LLM -> R.string.consent_cloud_llm
        ConsentFeature.CLOUD_BACKUP -> R.string.consent_cloud_backup
        ConsentFeature.ACCOUNT_AGGREGATOR -> R.string.consent_account_aggregator
    }

/** The field name the ViewModel reports when the income is missing or unparseable. */
private const val INCOME_FIELD = "monthlyIncome"

/** The field name the ViewModel reports when the PIN is too short to enable the lock. */
private const val PIN_FIELD = "pin"

/**
 * The way out of this app, for a user who wants to leave nothing behind (issue 11.4; §34).
 * Why:    §34's right to erasure needs a door, and the door belongs in settings next to the
 *         consents — the same part of the app that answers "what do you hold about me?" should
 *         answer "stop holding it". It is one line of warning and a secondary button, never the
 *         erase itself: the gates live on their own destination, where there is room to say what
 *         cannot be undone.
 * Result: the composition. Input: [onNavigateToErase]. Output: none.
 * Changelog: 2026-10-01 — Created for issue 11.4.
 */
@Composable
private fun EraseSection(onNavigateToErase: () -> Unit) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.erase_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.settings_erase_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CfoNavRow(title = stringResource(R.string.erase_open), icon = CfoIcons.Erase, onClick = onNavigateToErase)
        }
    }
}
