package com.aicfo.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import com.aicfo.core.model.AccountType

// What survives process death during first run. Moved out of `OnboardingViewModel.kt` on 2026-12-25,
// which was at 500 lines.

/**
 * Saves the answers so far.
 * Why:    process death mid-onboarding must not cost the user their answers — they are several
 *         screens in and nothing has reached disk yet by design.
 * Result: writes each field to [SavedStateHandle]. Input: [state]. Output: none.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-07-26 — Issue 2.2: the app-lock toggle is saved; the **PIN deliberately is not**.
 *
 * **The PIN is not written here, and that is the point.** This bundle is persisted by the platform,
 * so a PIN in it would be a plaintext credential on disk — which is exactly what verifying against
 * a Keystore-bound MAC exists to avoid. Losing a half-typed PIN to process death is the right trade.
 */
internal fun SavedStateHandle.persist(state: OnboardingUiState) {
    this[KEY_STEP] = state.step.name
    this[KEY_APP_LOCK] = state.appLockEnabled
    this[KEY_SMS_CONSENT] = state.smsConsentGranted
    this[KEY_DISPLAY_NAME] = state.displayName
    this[KEY_CURRENCY] = state.currencyCode
    this[KEY_TIME_ZONE] = state.timeZoneId
    this[KEY_INCOME] = state.monthlyIncomeText
    this[KEY_RENT] = state.rentOrEmiText
    this[KEY_SAVINGS] = state.typicalSavingsText
    this[KEY_QUICK_SETUP_SKIPPED] = state.quickSetupSkipped
    this[KEY_ACCOUNT_NAME] = state.accountName
    this[KEY_ACCOUNT_TYPE] = state.accountType.storedValue
    this[KEY_ACCOUNT_OPENING] = state.accountOpeningBalanceText
    this[KEY_ACCOUNT_DATE] = state.accountBalanceIsoDate
}

/**
 * Rebuilds the answers after process death.
 * Why:    an unknown step name — written by an older or newer build — falls back to the first step
 *         rather than throwing, because a crash on relaunch is far worse than repeating a welcome
 *         screen. `isSaving` and `isComplete` are deliberately **not** restored: a save that was
 *         in flight when the process died did not finish, and restoring "complete" would skip a
 *         profile that was never written.
 * Result: the restored state, or a fresh one.
 * Input:  the receiver; [defaultZoneId] — the device zone, used when nothing was saved;
 *         [todayIsoDate] — the day a balance is from unless the user says otherwise.
 * Output: [OnboardingUiState].
 * Changelog: 2026-07-25 — Created for issue 2.1.
 */
internal fun SavedStateHandle.restore(
    defaultZoneId: String,
    todayIsoDate: String,
): OnboardingUiState =
    OnboardingUiState(
        step = OnboardingStep.entries.firstOrNull { it.name == get<String>(KEY_STEP) } ?: OnboardingStep.WELCOME,
        smsConsentGranted = get<Boolean>(KEY_SMS_CONSENT) ?: false,
        appLockEnabled = get<Boolean>(KEY_APP_LOCK) ?: false,
        displayName = get<String>(KEY_DISPLAY_NAME).orEmpty(),
        currencyCode = get<String>(KEY_CURRENCY) ?: DEFAULT_CURRENCY_CODE,
        timeZoneId = get<String>(KEY_TIME_ZONE) ?: defaultZoneId,
        deviceZoneId = defaultZoneId,
        monthlyIncomeText = get<String>(KEY_INCOME).orEmpty(),
        rentOrEmiText = get<String>(KEY_RENT).orEmpty(),
        typicalSavingsText = get<String>(KEY_SAVINGS).orEmpty(),
        quickSetupSkipped = get<Boolean>(KEY_QUICK_SETUP_SKIPPED) ?: false,
        accountName = get<String>(KEY_ACCOUNT_NAME).orEmpty(),
        // Falls back rather than throwing, for the same reason the step name does: a value written
        // by another build must not crash the relaunch.
        accountType = get<String>(KEY_ACCOUNT_TYPE)?.let(AccountType::fromStored) ?: AccountType.BANK,
        accountOpeningBalanceText = get<String>(KEY_ACCOUNT_OPENING).orEmpty(),
        accountBalanceIsoDate = get<String>(KEY_ACCOUNT_DATE) ?: todayIsoDate,
        todayIsoDate = todayIsoDate,
    )

private const val KEY_STEP = "onboarding.step"
private const val KEY_SMS_CONSENT = "onboarding.smsConsent"
private const val KEY_APP_LOCK = "onboarding.appLockEnabled"
private const val KEY_DISPLAY_NAME = "onboarding.displayName"
private const val KEY_CURRENCY = "onboarding.currency"
private const val KEY_TIME_ZONE = "onboarding.timeZone"
private const val KEY_INCOME = "onboarding.income"
private const val KEY_RENT = "onboarding.rent"
private const val KEY_SAVINGS = "onboarding.savings"
private const val KEY_QUICK_SETUP_SKIPPED = "onboarding.quickSetupSkipped"
private const val KEY_ACCOUNT_NAME = "onboarding.accountName"
private const val KEY_ACCOUNT_TYPE = "onboarding.accountType"
private const val KEY_ACCOUNT_OPENING = "onboarding.accountOpening"
private const val KEY_ACCOUNT_DATE = "onboarding.accountBalanceDate"
