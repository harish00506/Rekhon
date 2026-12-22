package com.aicfo.ml.llm

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result

/**
 * The cloud model, as this module sees it (ADR-0088; CHT-005, P-01).
 *
 * Why:  `:ml:llm` must not open a socket. `:core:network` is the only module that can, and a
 *       repository is the only class that may call it (ARC-005). So this module names what it needs
 *       from a cloud model, and the app wires a repository behind it, keeping the consent check,
 *       the key and the call log out of a module that only words sentences.
 * What: whether the cloud may be asked right now, and one blocking call that sends a prompt.
 * Result: a seam a test can fake and the app can switch off.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
interface CloudCompletion {
    /** The model that answers, reported as the reply's author (P-02). */
    val modelId: String

    /**
     * Whether the cloud may be asked right now.
     * Result: `true` when the user's consent is granted. Cheap; no I/O. A missing key is found by
     *         [complete], which then fails before anything is sent.
     * Input: none. Output: [Boolean]. Changelog: 2026-12-22 — Created.
     */
    fun isReady(): Boolean

    /**
     * Sends one prompt and returns the model's raw text.
     * Why:    blocking because [com.aicfo.domain.engines.chat.LlmEngine.verbalise] is; the chat
     *         repository already calls it on the IO dispatcher.
     * Result: the raw reply, or an error when offline, refused or out of credit.
     * Input:  [prompt] — the verbalisation prompt: an instruction, the intent and the rendered
     *         figures, and nothing else (§19.4). Output: `Result<String, AppError>`.
     * Changelog: 2026-12-22 — Created.
     */
    fun complete(prompt: String): Result<String, AppError>
}
