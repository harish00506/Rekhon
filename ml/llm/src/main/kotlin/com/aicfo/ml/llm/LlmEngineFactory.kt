package com.aicfo.ml.llm

import android.content.Context
import com.aicfo.domain.engines.chat.LlmEngine
import java.util.Locale

/**
 * Builds the app's model for the DI graph (ADR-0079; ARC-003, §19, AI-ARC-007).
 *
 * Why:  `:app`'s Hilt module must not name an `internal` class, which is the seam every engine in
 *       this codebase already uses ([com.aicfo.domain.engines.chat.ChatEngineFactory],
 *       `ReceiptTextRecognizerFactory`). It also means the decision about *which* model the app
 *       uses is made in exactly one place rather than in a DI module.
 * What: the template verbaliser, plus the on-device model when this device has verified weights.
 * Result: an [LlmEngine] that is the deterministic verbaliser on a phone with no model file, and
 *         the neural one on a phone with it — with the same guarantees either way, because the
 *         guardrail does not care which model wrote the words (AI-ARC-004).
 * Changelog: 2026-10-10 — Created for ADR-0079; replaces `:app` constructing TemplateLlmEngine.
 *            2026-12-22 — ADR-0088: the cloud (Sarvam) model and complexity routing.
 */
object LlmEngineFactory {
    /**
     * Result: the model the app should use on this device.
     * Changelog: 2026-12-22 — ADR-0088: takes the optional cloud model and routes by complexity.
     * Input:  [context] — the application context: string resources for the template, assets for
     *         the instruction, `filesDir` for the weights; [cloud] — the consented cloud model, or
     *         `null` in a build or test that has none. Output: [LlmEngine].
     */
    fun create(
        context: Context,
        cloud: CloudCompletion? = null,
    ): LlmEngine {
        val instruction = VerbaliserInstruction(context)
        val store = LlmModelStore(context)
        val language = { Locale.getDefault().language }
        return SelectingLlmEngine(
            template = TemplateLlmEngine(context),
            neural = { neural(context, store, instruction) },
            language = language,
            cloud = { cloud?.let { cloudEngine(it, instruction, language()) } },
            routing = LlmRouting.BUNDLED,
        )
    }

    /**
     * The cloud model as an engine, or `null` while the user has not consented or saved a key.
     * Why:    the same prompt builder and the same two figure checks as the on-device model, with
     *         one more line naming the language to answer in (ADR-0088).
     * Result: an engine or `null`. Changelog: 2026-12-22 — Created for ADR-0088.
     * Input:  [cloud]; [instruction]; [language] — the app's language tag. Output: [LlmEngine]?
     */
    private fun cloudEngine(
        cloud: CloudCompletion,
        instruction: VerbaliserInstruction,
        language: String,
    ): LlmEngine? {
        if (!cloud.isReady()) return null
        val routing = LlmRouting.BUNDLED
        return OnDeviceLlmEngine(
            runtime = CloudLlmRuntime(cloud),
            instruction = { instruction.text() + "\n" + routing.languageLine(language) },
            id = cloud.modelId,
        )
    }

    private fun neural(
        context: Context,
        store: LlmModelStore,
        instruction: VerbaliserInstruction,
    ): LlmEngine? {
        val ready = store.status() as? ModelStatus.Ready ?: return null
        return OnDeviceLlmEngine(
            runtime = MediaPipeLlmRuntime(context, ready.path),
            instruction = instruction::text,
            id = ready.modelId,
        )
    }
}
