package com.aicfo.core.network

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result

/**
 * The cloud assistant's chat endpoint, as the repository layer sees it (ADR-0088).
 *
 * Why:  the same seam [MarketDataApi] gives the price feed: the repository depends on this
 *       interface, so its consent, key and call-log rules are tested with a fake while the pinned
 *       HTTP client ([SarvamChatClient]) stays the only implementation that can open a socket.
 * Result: one blocking call. Changelog: 2026-12-22 — Created for ADR-0088.
 */
fun interface SarvamChatApi {
    /**
     * Sends one prompt. Blocking — call on the IO dispatcher.
     * Result: the reply text, or an [AppError]. Input: [apiKey]; [request].
     * Output: `Result<String, AppError>`. Changelog: 2026-12-22 — Created.
     */
    fun complete(
        apiKey: String,
        request: SarvamPrompt,
    ): Result<String, AppError>
}
