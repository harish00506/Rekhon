package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.crypto.CloudKeyStore
import com.aicfo.core.model.AuditEvent
import com.aicfo.core.model.AuditMethod
import com.aicfo.core.model.CloudKeyCheck
import com.aicfo.core.network.SarvamChatApi
import com.aicfo.core.network.SarvamPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The cloud assistant's conditions and its call log (ADR-0088; P-01, CHT-005).
 *
 * Why:  this is the last step before the user's figures reach a third-party server. The tests pin
 *       that a bad key is refused before it is stored, that no key means no call, and that every
 *       call becomes one audit row — including a failed one, and after a failed audit write. The
 *       consent half of the gate is `CloudAssistGateTest`'s.
 * Result: each rule of [CloudAssistRepository] is held by a test.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
class CloudAssistRepositoryTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val keys = FakeKeys()
    private val api = FakeApi()
    private val audit = FakeAudit()
    private var check = CloudKeyCheck.ACCEPTED
    private val checked = mutableListOf<String>()
    private val repository =
        CloudAssistFactory.create(
            keys = keys,
            client = api,
            keyCheck = { key -> check.also { checked += key } },
            audit = audit,
            dispatchers = TestDispatchers(dispatcher),
        )

    @Test
    fun `a key the provider refuses is not stored`() =
        runTest(dispatcher) {
            check = CloudKeyCheck.REJECTED

            assertEquals(CloudKeyCheck.REJECTED, (repository.saveKey("sk_wrong") as Ok).value)

            assertNull(keys.stored)
            assertFalse(repository.observeKeySaved().first())
        }

    @Test
    fun `a key that could not be checked is still stored, so saving works offline`() =
        runTest(dispatcher) {
            listOf(CloudKeyCheck.UNREACHABLE, CloudKeyCheck.NO_CREDIT).forEach { outcome ->
                keys.stored = null
                check = outcome

                assertEquals(outcome, (repository.saveKey("sk_abc") as Ok).value)
                assertEquals("sk_abc", keys.stored)
            }
        }

    @Test
    fun `a key check is counted, and a malformed key is never sent`() =
        runTest(dispatcher) {
            repository.saveKey("not a key")
            assertTrue(checked.isEmpty())

            repository.saveKey(" sk_abc ")

            assertEquals(listOf("sk_abc"), checked)
            assertEquals(listOf(AuditEvent.CLOUD_LLM_CALL), audit.events)
        }

    @Test
    fun `a key saved in an earlier session is found on first read`() =
        runTest(dispatcher) {
            keys.stored = "sk_earlier"

            assertTrue(repository.observeKeySaved().first())
        }

    @Test
    fun `a pasted key is trimmed before it is stored`() =
        runTest(dispatcher) {
            assertTrue(repository.saveKey("  sk_abc \n") is Ok)

            assertEquals("sk_abc", keys.stored)
        }

    @Test
    fun `a blank or spaced key is refused and nothing is stored`() =
        runTest(dispatcher) {
            listOf("", "   ", "sk abc", "my key is sk_abc").forEach { bad ->
                val result = repository.saveKey(bad)
                assertEquals(bad, AppError.Validation(CloudKeyRules.FIELD), (result as Err).error)
            }
            assertNull(keys.stored)
        }

    @Test
    fun `removing the key clears it`() =
        runTest(dispatcher) {
            repository.saveKey("sk_abc")

            repository.removeKey()

            assertNull(keys.stored)
            assertFalse(repository.observeKeySaved().first())
        }

    @Test
    fun `with no key nothing is sent`() {
        val result = repository.complete(prompt())

        assertEquals(AppError.FeatureDisabled, (result as Err).error)
        assertEquals(0, api.calls)
    }

    @Test
    fun `the saved key is the one sent`() {
        keys.stored = "sk_abc"

        repository.complete(prompt())

        assertEquals("sk_abc", api.lastKey)
    }

    @Test
    fun `every call becomes one audit row on flush, failed ones included`() =
        runTest(dispatcher) {
            keys.stored = "sk_abc"
            repository.complete(prompt())
            api.reply = Err(AppError.Network(retryable = true))
            repository.complete(prompt())

            repository.flush()

            assertEquals(listOf(AuditEvent.CLOUD_LLM_CALL, AuditEvent.CLOUD_LLM_CALL), audit.events)
            assertEquals(2, (repository.callCount() as Ok).value)
        }

    @Test
    fun `a flush with no calls writes nothing`() =
        runTest(dispatcher) {
            repository.flush()

            assertTrue(audit.events.isEmpty())
        }

    @Test
    fun `calls not written because the audit log failed are written next time`() =
        runTest(dispatcher) {
            keys.stored = "sk_abc"
            repository.complete(prompt())
            repository.complete(prompt())
            audit.failNext = true

            assertTrue(repository.flush() is Err)
            repository.flush()

            assertEquals(2, audit.events.size)
        }

    @Test
    fun `the key rule accepts a normal key and refuses an absurd one`() {
        assertEquals("sk_live_123", CloudKeyRules.cleaned("sk_live_123"))
        assertNull(CloudKeyRules.cleaned("x".repeat(257)))
    }

    private fun prompt() = SarvamPrompt("sarvam-105b-conversations", "PROMPT", 200, 2)

    /** An in-memory key store. */
    private class FakeKeys : CloudKeyStore {
        var stored: String? = null

        override fun read(): String? = stored

        override fun write(key: String): Result<Unit, AppError> = Ok(Unit).also { stored = key }

        override fun erase(): Result<Unit, AppError> = Ok(Unit).also { stored = null }
    }

    /** A Sarvam endpoint that records what it was sent. */
    private class FakeApi : SarvamChatApi {
        var calls = 0
        var lastKey: String? = null
        var reply: Result<String, AppError> = Ok("Fine.")

        override fun complete(
            apiKey: String,
            request: SarvamPrompt,
        ): Result<String, AppError> {
            calls++
            lastKey = apiKey
            return reply
        }
    }

    /** An audit log that records, and can fail once. */
    private class FakeAudit : AuditLogRepository {
        val events = mutableListOf<AuditEvent>()
        var failNext = false

        override suspend fun record(
            event: AuditEvent,
            method: AuditMethod?,
        ): Result<Unit, AppError> {
            if (failNext) {
                failNext = false
                return Err(AppError.Storage("x"))
            }
            events += event
            return Ok(Unit)
        }

        override fun observeRecent(limit: Int): Flow<List<AuditEntry>> = flowOf(emptyList())

        override suspend fun countSince(
            event: AuditEvent,
            sinceUtcMillis: Long,
        ): Result<Int, AppError> = Ok(events.count { it == event })
    }
}
