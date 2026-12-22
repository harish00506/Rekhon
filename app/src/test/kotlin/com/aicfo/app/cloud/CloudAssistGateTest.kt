package com.aicfo.app.cloud

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentState
import com.aicfo.core.datastore.ConsentStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The cloud assistant's consent gate (ADR-0088; P-01).
 *
 * Why:  this boolean is what lets a prompt leave the phone at all, so its default and every
 *       transition are pinned: closed before anything is known, open only on an explicit grant,
 *       closed again on withdrawal, and closed — not left open — when the ledger cannot be read.
 * Result: each state of [CloudAssistGate] is held by a test.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CloudAssistGateTest {
    private val consents = FakeConsents()

    @Test
    fun `closed before it has started`() =
        runTest {
            consents.set(granted = true)

            assertFalse(gate().consented)
        }

    @Test
    fun `closed when the consent was never given`() =
        runTest {
            assertFalse(gate().also { it.start() }.consented)
        }

    @Test
    fun `open once the consent is granted`() =
        runTest {
            val gate = gate().also { it.start() }

            consents.set(granted = true)

            assertTrue(gate.consented)
        }

    @Test
    fun `closed again the moment the consent is withdrawn`() =
        runTest {
            consents.set(granted = true)
            val gate = gate().also { it.start() }

            consents.set(granted = false)

            assertFalse(gate.consented)
        }

    @Test
    fun `an unreadable ledger closes the gate`() =
        runTest {
            consents.set(granted = true)
            val gate = gate().also { it.start() }

            consents.fail()

            assertFalse("absence is never consent", gate.consented)
        }

    /** Result: a gate on this test's scheduler. Input: none. Output: [CloudAssistGate]. */
    private fun TestScope.gate() = CloudAssistGate(consents, TestScope(UnconfinedTestDispatcher(testScheduler)))

    /** A ledger a test can flip and break. */
    private class FakeConsents : ConsentStore {
        private val state = MutableStateFlow<Result<ConsentState, AppError>>(Ok(ConsentState.NOT_GRANTED))

        fun set(granted: Boolean) {
            state.value = Ok(ConsentState(granted = granted))
        }

        fun fail() {
            state.value = Err(AppError.Storage("FakeConsents"))
        }

        override fun observe(feature: ConsentFeature): Flow<Result<ConsentState, AppError>> = state

        override fun observeAll(): Flow<Result<Map<ConsentFeature, ConsentState>, AppError>> = flowOf(Ok(emptyMap()))

        override suspend fun grant(feature: ConsentFeature): Result<Unit, AppError> = Ok(Unit).also { set(true) }

        override suspend fun revoke(feature: ConsentFeature): Result<Unit, AppError> = Ok(Unit).also { set(false) }
    }
}
