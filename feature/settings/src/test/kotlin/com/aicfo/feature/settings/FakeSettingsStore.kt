package com.aicfo.feature.settings

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.datastore.LanguageSetting
import com.aicfo.core.datastore.OnboardingProfile
import com.aicfo.core.datastore.QuickSetupSeeds
import com.aicfo.core.datastore.SettingsSnapshot
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.datastore.ThemeSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * A settings store with nothing stored: the screen must cope with a profile that skipped setup.
 * Changelog: 2027-01-02 — Moved out of SettingsViewModelTest, for a second suite.
 */
internal class FakeSettingsStore : SettingsStore {
    private val snapshot = MutableStateFlow(SettingsSnapshot())

    override fun observe(): Flow<Result<SettingsSnapshot, AppError>> = snapshot.map { Ok(it) }

    override suspend fun setProfileTimeZone(zoneId: String): Result<Unit, AppError> = Ok(Unit)

    override suspend fun setCurrencyCode(currencyCode: String): Result<Unit, AppError> = Ok(Unit)

    override suspend fun setPrivacyBlurEnabled(enabled: Boolean): Result<Unit, AppError> {
        snapshot.value = snapshot.value.copy(privacyBlurEnabled = enabled)
        return Ok(Unit)
    }

    override suspend fun setTheme(theme: ThemeSetting): Result<Unit, AppError> {
        snapshot.value = snapshot.value.copy(theme = theme)
        return Ok(Unit)
    }

    override suspend fun setLanguage(language: LanguageSetting): Result<Unit, AppError> {
        snapshot.value = snapshot.value.copy(language = language)
        return Ok(Unit)
    }

    override suspend fun setAccentHex(hex: String?): Result<Unit, AppError> {
        snapshot.value = snapshot.value.copy(accentHex = hex)
        return Ok(Unit)
    }

    override suspend fun setQuickSetupSeeds(seeds: QuickSetupSeeds): Result<Unit, AppError> {
        snapshot.value = snapshot.value.copy(quickSetup = seeds)
        return Ok(Unit)
    }

    override suspend fun completeOnboarding(profile: OnboardingProfile): Result<Unit, AppError> = Ok(Unit)

    override suspend fun setDemoModeActive(active: Boolean): Result<Unit, AppError> = Ok(Unit)

    override suspend fun setSmsScanCursor(smsId: Long): Result<Unit, AppError> = Ok(Unit)
}
