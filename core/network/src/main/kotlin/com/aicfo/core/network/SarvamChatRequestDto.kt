package com.aicfo.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The JSON body Sarvam's `/v1/chat/completions` expects (ADR-0088).
 *
 * Why:  the wire shape is Sarvam's, not this app's, so it lives at the network edge and nowhere
 *       else. [reasoningEffort] has no default on purpose: kotlinx.serialization then always writes
 *       it, and an explicit `null` is how Sarvam's docs say to switch reasoning off, so no tokens
 *       (and no credit) are spent on hidden reasoning for a one-sentence reply.
 * Result: a serialisable value. Changelog: 2026-12-22 — Created for ADR-0088.
 * Input:  [model]; [messages]; [maxTokens]; [temperature]; [reasoningEffort] — always `null`.
 * Output: an immutable value.
 */
@Serializable
internal data class SarvamChatRequestDto(
    val model: String,
    val messages: List<SarvamMessageDto>,
    @SerialName("max_tokens") val maxTokens: Int,
    val temperature: Double,
    @SerialName("reasoning_effort") val reasoningEffort: String?,
)

/**
 * One chat message: a role and its text.
 * Result: a serialisable value. Changelog: 2026-12-22 — Created for ADR-0088.
 * Input:  [role] — `user`; [content] — the text. Output: an immutable value.
 */
@Serializable
internal data class SarvamMessageDto(
    val role: String,
    val content: String,
)
