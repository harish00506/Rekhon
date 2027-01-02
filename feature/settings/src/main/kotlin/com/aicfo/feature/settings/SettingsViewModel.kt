package com.aicfo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.toAppError
import com.aicfo.core.crypto.PinVerifier
import com.aicfo.core.datastore.AppLockStore
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentStore
import com.aicfo.core.datastore.LanguageSetting
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.data.repository.BackupRepository
import com.aicfo.data.repository.CloudAssistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the settings screen's state (FR-SET-001; ARC-003, ARC-004, P-01).
 *
 * Why:  three settings — monthly income, the per-feature consents and the app lock — were writable
 *       only by `:feature:onboarding`, which pops itself `inclusive = true` and is never reachable
 *       again. That froze all three at whatever was chosen in the first minute of the app's life.
 *       The consent case is the serious one: **P-01 requires consent to be explicit, revocable and
 *       per-feature**, and revocation was implemented in the data layer but had no way to be
 *       triggered. This ViewModel is that way.
 *
 *       **Every write goes through a store or a coordinator, never through a DAO** (ARC-005), and
 *       the money plan is derived by the quick-setup engine rather than split here (P-03).
 * What: exposes [uiState] and handles [SettingsEvent]s.
 * Result: a screen whose every state is reachable and assertable without a device.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *   2026-09-18 — Issue 8.1: the encrypted backup. Issue 8.2: restore; both now handled by
 *   `BackupActions`.
 *
 * Input:  [settingsStore] — the seeds this screen prefills from; [consentStore] — the ledger;
 *         [appLockStore] — the lock flag; [pinVerifier] — writes the PIN before the flag (SEC-002);
 *         [moneyPlan] — derives and persists the envelope plan; [backupRepository] — seals the
 *         encrypted backup (issue 8.1).
 * Output: an observable screen state.
 */
@HiltViewModel
@Suppress("LongParameterList") // one store or writer per section of the screen
class SettingsViewModel
    @Inject
    constructor(
        private val settingsStore: SettingsStore,
        private val consentStore: ConsentStore,
        private val appLockStore: AppLockStore,
        private val pinVerifier: PinVerifier,
        private val moneyPlan: MoneyPlanWriter,
        private val backupRepository: BackupRepository,
        private val cloudAssist: CloudAssistRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SettingsUiState())

        /** The screen's state; every field a `val`, replaced wholesale on each emission (ARC-004). */
        val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

        /** Backup and restore (issues 8.1, 8.2), split out to keep this class to its settings. */
        private val backupActions = BackupActions(backupRepository, _uiState, viewModelScope)

        /** Light/dark and the accent hex (Rekhon redesign, ADR-0083), split out the same way. */
        private val appearanceActions = AppearanceActions(settingsStore, _uiState, viewModelScope)

        init {
            observeSettings()
            observeConsents()
            // ADR-0089: for the "no key" warning under the Sarvam switch.
            cloudAssist.observeKeySaved()
                .onEach { saved -> _uiState.update { it.copy(cloudKeySaved = saved) } }
                .launchIn(viewModelScope)
            observeAppLock()
        }

        /**
         * Handles one event from the screen.
         * Why:    one entry point, so a control added later cannot reach a store directly.
         * Result: the state advances, and a write is launched where the event asks for one.
         * Input:  [event]. Output: none.
         * Changelog: 2026-08-29 — Created for FR-SET-001.
         */
        fun onEvent(event: SettingsEvent) {
            when (event) {
                is SettingsEvent.MonthlyIncomeChanged ->
                    _uiState.update { it.copy(monthlyIncomeText = event.value).moneyEdited() }

                is SettingsEvent.RentOrEmiChanged ->
                    _uiState.update {
                        it.copy(
                            rentOrEmiText = event.value,
                        ).moneyEdited()
                    }
                is SettingsEvent.TypicalSavingsChanged ->
                    _uiState.update {
                        it.copy(
                            typicalSavingsText = event.value,
                        ).moneyEdited()
                    }
                SettingsEvent.SaveMoneyPlan -> saveMoneyPlan()
                is SettingsEvent.ConsentToggled -> toggleConsent(event.feature, event.granted)
                is SettingsEvent.PinChanged -> _uiState.update { it.copy(pinText = event.value, fieldError = null) }
                is SettingsEvent.AppLockToggled -> toggleAppLock(event.enabled)
                is SettingsEvent.BiometricToggled -> toggleBiometric(event.enabled)
                SettingsEvent.DismissError -> _uiState.update { it.copy(errorCode = null, fieldError = null) }
                is SettingsEvent.LanguageChosen -> chooseLanguage(event.language)
                is SettingsEvent.Backup -> backupActions.onBackupEvent(event)
                is SettingsEvent.Restore -> backupActions.onRestoreEvent(event)
                is AppearanceEvent -> appearanceActions.onEvent(event)
            }
        }

        /**
         * Stores the chosen language (issue 10.8; SRS §3.5).
         * Why:    written to the store rather than held here, because a language that resets when
         *         the app is killed is not a setting — and because `AppLanguageViewModel`, which
         *         wraps the whole app, reads the same store. The screen does not update its own
         *         state: it re-reads what was written, so the picker can never show a choice that
         *         did not reach disk.
         * Result: the store is told; a failed write surfaces as the error banner.
         * Input:  [language]. Output: none (launches on `viewModelScope`).
         * Changelog: 2026-09-28 — Created for issue 10.8.
         */
        private fun chooseLanguage(language: LanguageSetting) {
            viewModelScope.launch {
                when (val result = settingsStore.setLanguage(language)) {
                    is Ok -> Unit
                    is Err -> _uiState.update { it.copy(errorCode = result.error::class.simpleName) }
                }
            }
        }

        /**
         * Prefills the three amounts from what is stored.
         * Why:    the screen must show what the user last said, not a blank form — a blank form
         *         invites them to overwrite a good plan with an empty one.
         * Result: [uiState] carries the stored seeds, rendered as plain rupee text.
         * Input:  none. Output: none (collects on `viewModelScope`).
         * Changelog: 2026-08-29 — Created for FR-SET-001.
         */
        private fun observeSettings() {
            settingsStore.observe()
                .onEach { result ->
                    val settings = (result as? Ok)?.value
                    appearanceActions.onStored(settings)
                    val seeds = settings?.quickSetup
                    _uiState.update { state ->
                        state.copy(
                            monthlyIncomeText = state.monthlyIncomeText.ifBlank { seeds?.monthlyIncome.plain() },
                            rentOrEmiText = state.rentOrEmiText.ifBlank { seeds?.rentOrEmi.plain() },
                            typicalSavingsText = state.typicalSavingsText.ifBlank { seeds?.typicalSavings.plain() },
                            isLoading = false,
                            // Read back rather than set optimistically: the picker shows what is on
                            // disk, so it cannot claim a choice that never got there (issue 10.8).
                            language = settings?.language ?: state.language,
                        )
                    }
                }
                .catch { cause -> raise(cause.toAppError()) }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the consent switches in step with the ledger (P-01).
         * Why:    read from the store rather than held locally, so a revocation made anywhere —
         *         including by a future consents dashboard — is reflected here without a reload.
         * Result: [uiState] carries every feature and whether it is granted.
         * Input:  none. Output: none.
         * Changelog: 2026-08-29 — Created for FR-SET-001.
         */
        private fun observeConsents() {
            consentStore.observeAll()
                .onEach { result ->
                    val granted =
                        (result as? Ok)?.value.orEmpty().mapValues { (_, state) -> state.granted }
                    // Every feature is listed, not only the granted ones: a consent the user has
                    // never touched still needs a switch, and absence is never consent.
                    val all = ConsentFeature.entries.associateWith { granted[it] == true }
                    _uiState.update { state ->
                        // A revoked backup consent also drops a sealed backup still waiting for the
                        // file picker: P-01's revocation stops the data path, including one already
                        // half-way out (issue 8.1).
                        val dropSealed =
                            all[ConsentFeature.CLOUD_BACKUP] != true && state.backup.status is BackupStatus.ReadyToWrite
                        state.copy(
                            consents = all,
                            isLoading = false,
                            backup = if (dropSealed) state.backup.copy(status = BackupStatus.Idle) else state.backup,
                        )
                    }
                }
                .catch { cause -> raise(cause.toAppError()) }
                .launchIn(viewModelScope)
        }

        /**
         * Keeps the lock and fingerprint switches in step with the stored flags.
         * Changelog: 2026-12-09 — also carries the fingerprint flag. Input: none. Output: none.
         */
        private fun observeAppLock() {
            appLockStore.observe()
                .onEach { result ->
                    val stored = (result as? Ok)?.value
                    _uiState.update {
                        it.copy(
                            appLockEnabled = stored?.enabled == true,
                            biometricEnabled = stored?.biometricEnabled == true,
                        )
                    }
                }
                .catch { cause -> raise(cause.toAppError()) }
                .launchIn(viewModelScope)
        }

        /**
         * Derives and stores the money plan.
         * Why:    this is what unfreezes the dashboard's needs/wants/savings split and Safe-to-Spend's
         *         preferred income basis — both read envelopes that only onboarding could write.
         * Result: on success the seeds and the envelopes are both stored and the screen confirms it;
         *         on refusal the refused field is marked rather than the banner raised, because it is
         *         input the user can fix.
         * Input:  none (reads [uiState]). Output: none.
         * Changelog: 2026-08-29 — Created for FR-SET-001.
         *            2027-01-02 — The mark goes on the field that was refused, not always the income.
         */
        private fun saveMoneyPlan() {
            val state = _uiState.value
            if (!state.canSaveMoney) {
                _uiState.update { it.copy(fieldError = INCOME_FIELD) }
                return
            }
            viewModelScope.launch {
                when (
                    val outcome =
                        moneyPlan.save(state.monthlyIncomeText, state.rentOrEmiText, state.typicalSavingsText)
                ) {
                    is Ok -> _uiState.update { it.copy(savedAtLeastOnce = true, fieldError = null, errorCode = null) }
                    is Err ->
                        when (val error = outcome.error) {
                            is AppError.Validation -> _uiState.update { it.copy(fieldError = error.field) }
                            else -> raise(error)
                        }
                }
            }
        }

        /**
         * Grants or revokes one consent (P-01).
         * Why:    the switch is not flipped optimistically. The store is the truth and
         *         [observeConsents] is already collecting it, so the UI moves when the write lands —
         *         which means a failed revocation never leaves a switch claiming the feature is off
         *         while it is still on. For a privacy control that lie is the whole risk.
         * Result: the ledger is updated and the collector re-emits.
         * Input:  [feature]; [granted] — the state the user asked for. Output: none.
         * Changelog: 2026-08-29 — Created for FR-SET-001.
         */
        private fun toggleConsent(
            feature: ConsentFeature,
            granted: Boolean,
        ) {
            viewModelScope.launch {
                val outcome = if (granted) consentStore.grant(feature) else consentStore.revoke(feature)
                if (outcome is Err) raise(outcome.error)
            }
        }

        /**
         * Turns the app lock on or off (SEC-002).
         * Why:    **the PIN is written before the flag, never the other way round** — the ordering
         *         `AppLockSetup` records for onboarding, and for the same reason: a lock switched on
         *         whose `setPin` then failed leaves the user at a prompt no PIN opens. Turning it off
         *         clears the PIN afterwards, so a re-enable cannot silently inherit an old one.
         * Result: the flag moves and the collector re-emits.
         * Input:  [enabled] — the state the user asked for. Output: none.
         * Changelog: 2026-08-29 — Created for FR-SET-001.
         */
        private fun toggleAppLock(enabled: Boolean) {
            val pin = _uiState.value.pinText
            if (enabled && pin.length < SettingsUiState.MIN_PIN_LENGTH) {
                _uiState.update { it.copy(fieldError = PIN_FIELD) }
                return
            }
            viewModelScope.launch {
                val outcome: Result<Unit, AppError> =
                    if (enabled) {
                        pinVerifier.setPin(pin).flatMap { appLockStore.setEnabled(true) }
                    } else {
                        appLockStore.setEnabled(false).flatMap { pinVerifier.clearPin() }
                    }
                when (outcome) {
                    is Ok -> _uiState.update { it.copy(pinText = "", fieldError = null, errorCode = null) }
                    is Err -> raise(outcome.error)
                }
            }
        }

        /**
         * Turns fingerprint unlock on or off (SEC-002).
         * Why:    not flipped optimistically, like [toggleConsent]: the switch moves when the stored
         *         flag does, so it never claims a state the lock screen is not using.
         * Result: the flag is written and [observeAppLock] re-emits; a failure raises the banner.
         * Input:  [enabled] — the state the user asked for. Output: none.
         * Changelog: 2026-12-09 — Created: nothing could turn fingerprint unlock on before.
         */
        private fun toggleBiometric(enabled: Boolean) {
            viewModelScope.launch {
                val outcome = appLockStore.setBiometricEnabled(enabled)
                if (outcome is Err) raise(outcome.error)
            }
        }

        /** Raises a failure into the banner. Input: [error]. Output: none. */
        private fun raise(error: AppError) {
            _uiState.update { it.copy(errorCode = error.code, isLoading = false) }
        }

        private companion object {
            const val PIN_FIELD = "pin"
        }
    }

/**
 * Renders a stored amount as text for a prefilled field.
 * Why:    `MoneyFormatter.editable` is what the holding editor prefills with, and
 *         `MoneyFormatter.parse` round-trips it — so the value the user sees is one they could have
 *         typed, and saving without editing cannot change it.
 * Result: the formatted amount, or `""` when it was never supplied (P-03 — absent, not zero, so an
 *         empty field rather than `₹0.00`, which the user would have to notice and delete).
 * Input:  the receiver, `null` when unsupplied. Output: the text.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *            2026-12-25 — No ₹ or commas: the field draws its own, so both were shown twice.
 */
private fun Money?.plain(): String = this?.let(MoneyFormatter::editable).orEmpty()

/**
 * The state once one of the monthly figures has changed.
 * Why:    "Saved" and an error both describe the figures as they were. Left up, "Saved" stood beside a
 *         rent that had been changed since and was not stored.
 * Result: both messages are gone. Input: the receiver. Output: [SettingsUiState].
 * Changelog: 2027-01-02 — Created.
 */
private fun SettingsUiState.moneyEdited(): SettingsUiState = copy(savedAtLeastOnce = false, fieldError = null)
