package com.aicfo.app.lock

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentState
import com.aicfo.core.datastore.ConsentStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * An in-memory [ConsentStore] for the lock screen's tests.
 * Why:    the lock reads consents only to decide whether "Everything stays on this phone" is true.
 * Result: nothing granted until [grant]; every read fails after [fail].
 * Changelog: 2026-12-24 — Created.
 */
internal class FakeLockConsents : ConsentStore {
    private val granted = MutableStateFlow<Set<ConsentFeature>?>(emptySet())

    /** Makes the store unreadable. Input/Output: none. */
    fun fail() {
        granted.value = null
    }

    override fun observe(feature: ConsentFeature): Flow<Result<ConsentState, AppError>> =
        granted.map { set -> set?.let { Ok(ConsentState(granted = feature in it)) } ?: Err(AppError.Storage("test")) }

    override fun observeAll(): Flow<Result<Map<ConsentFeature, ConsentState>, AppError>> =
        granted.map { set ->
            set?.let { on -> Ok(ConsentFeature.entries.associateWith { ConsentState(granted = it in on) }) }
                ?: Err(AppError.Storage("test"))
        }

    override suspend fun grant(feature: ConsentFeature): Result<Unit, AppError> {
        granted.value = granted.value.orEmpty() + feature
        return Ok(Unit)
    }

    override suspend fun revoke(feature: ConsentFeature): Result<Unit, AppError> {
        granted.value = granted.value.orEmpty() - feature
        return Ok(Unit)
    }
}
