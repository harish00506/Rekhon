package com.aicfo.core.network

import com.aicfo.core.model.CloudKeyCheck

/**
 * Asks Sarvam whether a key works (ADR-0089).
 *
 * Why:  separate from [SarvamChatApi] because the chat path treats every failure alike and falls
 *       back, while saving a key needs to tell a wrong key from no signal.
 * Result: one blocking call. Changelog: 2026-12-22 — Created for ADR-0089.
 */
fun interface SarvamKeyApi {
    /**
     * Sends [request] with [apiKey] and reads only the status. Blocking — call on the IO dispatcher.
     * Result: a [CloudKeyCheck]; never throws. Changelog: 2026-12-22 — Created.
     * Input:  [apiKey] — as pasted, trimmed; [request] — a fixed text with no user data (P-01).
     * Output: [CloudKeyCheck].
     */
    fun check(
        apiKey: String,
        request: SarvamPrompt,
    ): CloudKeyCheck
}
