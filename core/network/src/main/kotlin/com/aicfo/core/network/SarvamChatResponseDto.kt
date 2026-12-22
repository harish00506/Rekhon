package com.aicfo.core.network

import kotlinx.serialization.Serializable

/**
 * The part of Sarvam's chat response this app reads (ADR-0088).
 *
 * Why:  only `choices[0].message.content` is used; everything else (usage, ids, the reasoning
 *       trace) is ignored, and the JSON reader is lenient about unknown keys, so a new field on
 *       Sarvam's side cannot break the call.
 * Result: a serialisable value. Changelog: 2026-12-22 — Created for ADR-0088.
 * Input:  [choices]. Output: an immutable value.
 */
@Serializable
internal data class SarvamChatResponseDto(
    val choices: List<SarvamChoiceDto> = emptyList(),
)

/**
 * One choice. Result: a serialisable value. Changelog: 2026-12-22 — Created.
 * Input: [message] — absent on a malformed reply. Output: an immutable value.
 */
@Serializable
internal data class SarvamChoiceDto(
    val message: SarvamReplyDto? = null,
)

/**
 * A reply message. Result: a serialisable value. Changelog: 2026-12-22 — Created.
 * Input: [content] — `null` when the model returned only a tool call or ran out of tokens.
 * Output: an immutable value.
 */
@Serializable
internal data class SarvamReplyDto(
    val content: String? = null,
)
