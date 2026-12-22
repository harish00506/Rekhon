package com.aicfo.app.cloud

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentState
import com.aicfo.core.datastore.ConsentStore
import com.aicfo.core.model.CloudKeyCheck
import com.aicfo.core.network.SarvamPrompt
import com.aicfo.data.repository.CloudAssistRepository
import com.aicfo.ml.llm.LlmRouting
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import javax.inject.Provider

/**
 * Sarvam as the verbaliser's cloud model (ADR-0088).
 *
 * Why:  the adapter decides what model and limits each prompt is sent with, and it must not build
 *       the repository (which opens the Keystore) until a prompt is really sent.
 * Result: the outgoing request and the laziness are both pinned.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SarvamCloudCompletionTest {
    private val repository = RecordingCloud()
    private var built = 0
    private val provider = Provider<CloudAssistRepository> { repository.also { built++ } }

    @Test
    fun `a prompt is sent with the routing rule's model and limits`() =
        runTest {
            completion().complete("PROMPT")

            val routing = LlmRouting.BUNDLED
            assertEquals(
                SarvamPrompt(routing.cloudModel, "PROMPT", routing.cloudMaxTokens, routing.cloudTemperatureTenths),
                repository.sent.single(),
            )
        }

    @Test
    fun `the model id it reports is the one it sends to`() =
        runTest {
            assertEquals(LlmRouting.BUNDLED.cloudModel, completion().modelId)
        }

    @Test
    fun `asking whether it is ready builds nothing`() =
        runTest {
            completion().isReady()

            assertEquals("the Keystore-backed repository must stay unbuilt", 0, built)
        }

    @Test
    fun `not ready without consent`() =
        runTest {
            assertFalse(completion().isReady())
        }

    private fun TestScope.completion(): SarvamCloudCompletion {
        val gate = CloudAssistGate(NeverGranted, TestScope(UnconfinedTestDispatcher(testScheduler))).also { it.start() }
        return SarvamCloudCompletion(gate, provider)
    }

    /** A ledger with nothing granted. */
    private object NeverGranted : ConsentStore {
        override fun observe(feature: ConsentFeature): Flow<Result<ConsentState, AppError>> =
            flowOf(Ok(ConsentState.NOT_GRANTED))

        override fun observeAll(): Flow<Result<Map<ConsentFeature, ConsentState>, AppError>> = flowOf(Ok(emptyMap()))

        override suspend fun grant(feature: ConsentFeature): Result<Unit, AppError> = Ok(Unit)

        override suspend fun revoke(feature: ConsentFeature): Result<Unit, AppError> = Ok(Unit)
    }

    /** A repository that records what it was asked to send. */
    private class RecordingCloud : CloudAssistRepository {
        val sent = mutableListOf<SarvamPrompt>()

        override fun observeKeySaved(): Flow<Boolean> = flowOf(true)

        override suspend fun saveKey(key: String): Result<CloudKeyCheck, AppError> = Ok(CloudKeyCheck.ACCEPTED)

        override suspend fun removeKey(): Result<Unit, AppError> = Ok(Unit)

        override suspend fun callCount(): Result<Int, AppError> = Ok(sent.size)

        override fun complete(request: SarvamPrompt): Result<String, AppError> = Ok("Fine.").also { sent += request }

        override suspend fun flush(): Result<Unit, AppError> = Ok(Unit)
    }
}
