package com.aicfo.core.network

/**
 * One request to Sarvam's chat API, in this app's terms (ADR-0088; CHT-005, P-01).
 *
 * Why:  the call takes four values; a type keeps the argument list short and makes the whole
 *       outgoing payload one thing a test can inspect. [prompt] is the only field that carries
 *       anything about the user, and it is built from the verbalisation draft alone: the intent and
 *       already-rendered figures, never transactions, accounts or names (§19.4).
 * What: the model, the prompt, and the generation limits.
 * Result: an immutable value. Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Input:  [model] — a Sarvam model id; [prompt] — the user message; [maxTokens] — a hard cap so a
 *         reply cannot run on (Sarvam bills per token); [temperatureTenths] — temperature × 10,
 *         an integer like every engine parameter here.
 * Output: an immutable value.
 */
data class SarvamPrompt(
    val model: String,
    val prompt: String,
    val maxTokens: Int,
    val temperatureTenths: Int,
) {
    /** Holds the one prompt this module writes itself. */
    companion object {
        private const val KEY_CHECK_TEXT = "Reply with OK."
        private const val KEY_CHECK_TOKENS = 5

        /**
         * The message that tests a key: fixed text, nothing about the user (P-01, ADR-0089).
         * Result: a prompt. Input: [model]. Output: [SarvamPrompt]. Changelog: 2026-12-22 — Created.
         */
        fun keyCheck(model: String): SarvamPrompt = SarvamPrompt(model, KEY_CHECK_TEXT, KEY_CHECK_TOKENS, 0)
    }
}
