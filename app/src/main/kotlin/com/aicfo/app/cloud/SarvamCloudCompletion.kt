package com.aicfo.app.cloud

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.core.network.SarvamPrompt
import com.aicfo.data.repository.CloudAssistRepository
import com.aicfo.ml.llm.CloudCompletion
import com.aicfo.ml.llm.LlmRouting
import javax.inject.Provider

/**
 * Sarvam, as the chat verbaliser's cloud model (ADR-0088).
 *
 * Why:  `:ml:llm` names what it needs ([CloudCompletion]) and `:data:repository` owns the call;
 *       neither depends on the other, so the composition root joins them here — the same place the
 *       rest of the object graph is assembled (rule 12's composition-only root, ARC-003).
 * What: the consent gate for [isReady]; for each call, the routing data's model and limits. The
 *       repository is fetched lazily, on the first complex question, because building it opens the
 *       Android Keystore (the key) — not something to do at app start, before the lock.
 * Result: a [CloudCompletion] backed by the user's key and consent.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Input:  [gate]; [repository] — a provider, see above; [routing] — RULE-CHT-ROUTE.
 * Output: a [CloudCompletion].
 */
class SarvamCloudCompletion(
    private val gate: CloudAssistGate,
    private val repository: Provider<CloudAssistRepository>,
    private val routing: LlmRouting = LlmRouting.BUNDLED,
) : CloudCompletion {
    override val modelId: String get() = routing.cloudModel

    // Consent only: the key is checked by the repository just before sending, and a missing key
    // fails there in microseconds with nothing sent (AppError.FeatureDisabled).
    override fun isReady(): Boolean = gate.consented

    override fun complete(prompt: String): Result<String, AppError> =
        repository.get().complete(
            SarvamPrompt(
                model = routing.cloudModel,
                prompt = prompt,
                maxTokens = routing.cloudMaxTokens,
                temperatureTenths = routing.cloudTemperatureTenths,
            ),
        )
}
