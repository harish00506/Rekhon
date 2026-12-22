package com.aicfo.feature.settings

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.CloudKeyCheck
import com.aicfo.core.network.SarvamPrompt
import com.aicfo.data.repository.CloudAssistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A cloud-assist repository a test can preload, break and inspect (ADR-0088).
 * Why:    the screen only saves, removes and counts; the real gate is tested in
 *         `CloudAssistRepositoryTest`, so this fake mirrors only the key rule the screen reacts to.
 * Result: a [CloudAssistRepository] in memory. Changelog: 2026-12-22 — Created for ADR-0088.
 */
internal class FakeCloudAssist : CloudAssistRepository {
    private val saved = MutableStateFlow(false)
    var key: String? = null
        set(value) {
            field = value
            saved.value = value != null
        }
    var calls = 0
    var check = CloudKeyCheck.ACCEPTED
    var failWrites: AppError? = null

    override fun observeKeySaved(): Flow<Boolean> = saved

    override suspend fun saveKey(key: String): Result<CloudKeyCheck, AppError> {
        val failure = failWrites
        return when {
            failure != null -> Err(failure)
            key.isBlank() || key.any(Char::isWhitespace) -> Err(AppError.Validation("cloud.key"))
            check == CloudKeyCheck.REJECTED -> Ok(check)
            else -> Ok(check).also { this.key = key }
        }
    }

    override suspend fun removeKey(): Result<Unit, AppError> = Ok(Unit).also { key = null }

    override suspend fun callCount(): Result<Int, AppError> = Ok(calls)

    override fun complete(request: SarvamPrompt): Result<String, AppError> = Err(AppError.FeatureDisabled)

    override suspend fun flush(): Result<Unit, AppError> = Ok(Unit)
}
