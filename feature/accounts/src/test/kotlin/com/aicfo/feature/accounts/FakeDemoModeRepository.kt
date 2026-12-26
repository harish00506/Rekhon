package com.aicfo.feature.accounts

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.AppCurrency
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.QuickSetupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * A profile in a chosen currency, never in the demo (ADR-0093).
 * Input: [currency]. Output: the double. Changelog: 2026-12-26 — Created.
 */
internal class FakeDemoModeRepository(
    currency: AppCurrency = AppCurrency.INR,
) : DemoModeRepository {
    override val isActive: Flow<Boolean> = flowOf(false)

    override val activeProfileId: Flow<String> = flowOf(QuickSetupRepository.DEFAULT_PROFILE_ID)

    override val activeCurrency: Flow<AppCurrency> = flowOf(currency)

    override suspend fun enter(): Result<Unit, AppError> = Ok(Unit)

    override suspend fun exit(): Result<Unit, AppError> = Ok(Unit)
}
