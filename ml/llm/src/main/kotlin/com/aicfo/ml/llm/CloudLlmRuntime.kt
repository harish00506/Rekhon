package com.aicfo.ml.llm

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result

/**
 * A cloud model behind the same runtime seam as the on-device one (ADR-0088).
 *
 * Why:  the prompt building and the two figure checks in [OnDeviceLlmEngine] are exactly what a
 *       cloud reply needs too. Adapting the cloud to [LlmRuntime] reuses them unchanged, so Sarvam is
 *       held to the same standard as the phone's model and there is one copy of that code (DRY).
 * Result: an [LlmRuntime] whose `generate` is a cloud call.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 * Input:  [cloud] — the wired cloud model. Output: an [LlmRuntime].
 */
internal class CloudLlmRuntime(
    private val cloud: CloudCompletion,
) : LlmRuntime {
    /** Result: the model's raw text. Input: [prompt]. Output: `Result<String, AppError>`. */
    override fun generate(prompt: String): Result<String, AppError> = cloud.complete(prompt)

    /** Nothing to release: the HTTP client belongs to the app, not to this runtime. */
    override fun close() = Unit
}
