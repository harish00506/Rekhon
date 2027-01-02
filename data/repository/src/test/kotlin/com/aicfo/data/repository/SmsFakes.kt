package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentState
import com.aicfo.core.datastore.ConsentStore
import com.aicfo.core.model.SmsMessage
import com.aicfo.data.sms.SmsInboxReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * An inbox that records what it was asked and refuses to be read without permission (issue 3.9).
 *
 * Why:    the consent test is the reason this class exists in this shape. It **throws** when
 *         [readSince] is called while [canRead] is false, so a repository that queried first and
 *         checked afterwards fails loudly rather than passing on an empty result. A fake that
 *         quietly returned nothing would let exactly the bug this feature must not have — touching
 *         the user's messages before checking whether it may — go undetected.
 * Result: a reader a test can drive and assert against.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *            2027-01-02 — Moved out of SmsRepositoryTest, for a second suite.
 */
internal class FakeSmsInboxReader : SmsInboxReader {
    var messages: List<SmsMessage> = emptyList()
    var canRead: Boolean = true
    var failWith: AppError? = null
    var callCount: Int = 0
        private set
    var lastAfterId: Long? = null
        private set

    override fun canRead(): Boolean = canRead

    override suspend fun readSince(
        afterId: Long,
        limit: Int,
    ): Result<List<SmsMessage>, AppError> {
        check(canRead) { "readSince was called without the READ_SMS permission — the gate leaked" }
        callCount++
        lastAfterId = afterId
        failWith?.let { return Err(it) }
        return Ok(messages.filter { it.id > afterId }.sortedBy { it.id }.take(limit))
    }

    override suspend fun lastIdBefore(utcMillis: Long): Result<Long, AppError> =
        Ok(messages.filter { it.receivedAtUtcMillis < utcMillis }.maxOfOrNull { it.id } ?: 0L)
}

/**
 * A consent ledger a test can flip (issue 3.9).
 * Why:    the real [ConsentStore] is DataStore-backed and the suites here already avoid standing one
 *         up; what these tests need is the ability to revoke mid-flow and see the repository react.
 * Result: a [ConsentStore] over a `MutableStateFlow`.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *            2027-01-02 — Moved out of SmsRepositoryTest, for a second suite.
 */
internal class FakeConsentStore : ConsentStore {
    private val state = MutableStateFlow<Map<ConsentFeature, ConsentState>>(emptyMap())

    /** Result: sets one feature's state. Input: [feature], [granted]. Output: none. */
    fun set(
        feature: ConsentFeature,
        granted: Boolean,
    ) {
        state.value = state.value + (feature to ConsentState(granted = granted))
    }

    override fun observe(feature: ConsentFeature): Flow<Result<ConsentState, AppError>> =
        state.map { Ok(it[feature] ?: ConsentState.NOT_GRANTED) }

    override fun observeAll(): Flow<Result<Map<ConsentFeature, ConsentState>, AppError>> =
        state.map { current -> Ok(ConsentFeature.entries.associateWith { current[it] ?: ConsentState.NOT_GRANTED }) }

    override suspend fun grant(feature: ConsentFeature): Result<Unit, AppError> = Ok(Unit).also { set(feature, true) }

    override suspend fun revoke(feature: ConsentFeature): Result<Unit, AppError> = Ok(Unit).also { set(feature, false) }
}
