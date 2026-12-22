package com.aicfo.core.network

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * Sarvam AI's chat-completions endpoint (ADR-0088; CHT-005, P-01, §22.1).
 *
 * Why:  the assistant's cloud model. It lives here because `:core:network` is the only module that
 *       may open a socket; a repository decides whether it is called at all (consent, key). Written
 *       on the OkHttp client this module already ships rather than a vendor SDK: Sarvam publishes
 *       none for Android, and one POST does not justify a new dependency (rule 14 — the library is
 *       already here).
 * What: one blocking POST, with certificate pins, a hard timeout, and errors mapped to [AppError]
 *       without the response body (it can echo the prompt, which carries the user's figures).
 * Result: the model's reply text, or an error the caller falls back from.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Input:  [http] — a pinned client in the app, a plain one in tests; [endpoint] — the full URL.
 * Output: a client.
 */
class SarvamChatClient internal constructor(
    private val http: OkHttpClient,
    private val endpoint: String,
) : SarvamChatApi {
    /**
     * Sends one prompt.
     * Why:    blocking because the chat verbaliser is; the chat repository calls it on the IO
     *         dispatcher. Must not be called on the main thread.
     * Result: the reply text with any `<think>` block removed, or an error: [AppError.Network] with
     *         `retryable = false` for a bad key, no credit or a refused request, `true` for a busy
     *         server or no connection; [AppError.Validation] for an empty reply.
     * Changelog: 2026-12-22 — Created.
     * Input:  [apiKey] — the user's `api-subscription-key`; [request]. Output: `Result<String, AppError>`.
     */
    override fun complete(
        apiKey: String,
        request: SarvamPrompt,
    ): Result<String, AppError> {
        val call =
            Request.Builder()
                .url(endpoint)
                .header(KEY_HEADER, apiKey)
                .post(JSON.encodeToString(SarvamChatRequestDto.serializer(), body(request)).toRequestBody(MEDIA_TYPE))
                .build()
        return try {
            http.newCall(call).execute().use { response ->
                if (!response.isSuccessful) return Err(errorFor(response.code))
                replyOf(response.body?.string().orEmpty())
            }
        } catch (_: SSLPeerUnverifiedException) {
            // A pin mismatch: not something a retry fixes. Nothing about it is logged (§21.6).
            Err(AppError.Network(retryable = false))
        } catch (_: IOException) {
            Err(AppError.Network(retryable = true))
        }
    }

    companion object {
        /** Sarvam's chat endpoint. `/v1` is the version whose request shape is fully documented. */
        const val ENDPOINT: String = "https://api.sarvam.ai/v1/chat/completions"

        /**
         * Certificate pins for `api.sarvam.ai` (§22.1), taken from the served chain on 2026-12-22:
         * Amazon Root CA 1 (valid to 2037) and the Amazon RSA 2048 M01 intermediate (to 2030).
         * Pinning the root's key survives the leaf rotating; if Sarvam leaves Amazon's CA, calls
         * fail closed and the template answers — the app never sends to an unpinned host.
         */
        val PINS: List<String> =
            listOf(
                "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=",
                "sha256/DxH4tt40L+eduF6szpY6TONlxhZhBd+pJ9wbHlQ2fuw=",
            )

        /** A language model is slower than a price feed; this caps how long a question waits. */
        const val TIMEOUT_SECONDS: Long = 20

        private const val KEY_HEADER = "api-subscription-key"
        private const val TEMPERATURE_SCALE = 10.0
        private val MEDIA_TYPE = "application/json".toMediaType()
        private val THINK_BLOCK = Regex("(?s)<think>.*?</think>")
        private val JSON = Json { ignoreUnknownKeys = true }

        /**
         * Result: the wire body for [request]: one user message, reasoning off.
         * Input: [request]. Output: the DTO. Changelog: 2026-12-22 — Created.
         */
        internal fun body(request: SarvamPrompt): SarvamChatRequestDto =
            SarvamChatRequestDto(
                model = request.model,
                messages = listOf(SarvamMessageDto(role = "user", content = request.prompt)),
                maxTokens = request.maxTokens,
                temperature = request.temperatureTenths / TEMPERATURE_SCALE,
                reasoningEffort = null,
            )

        /**
         * Maps an HTTP status to the error the caller sees.
         * Why:    Sarvam's docs: 403 bad key and 402 no credit must not be retried; 429 and 5xx may.
         * Result: [AppError.Network]. Input: [status]. Output: [AppError].
         * Changelog: 2026-12-22 — Created.
         */
        internal fun errorFor(status: Int): AppError =
            AppError.Network(retryable = status == TOO_MANY_REQUESTS || status >= SERVER_ERROR)

        /**
         * Reads the reply text out of a response body.
         * Result: the trimmed text without a `<think>` block; an error when empty or unreadable.
         * Input: [body] — the raw JSON. Output: `Result<String, AppError>`.
         * Changelog: 2026-12-22 — Created.
         */
        internal fun replyOf(body: String): Result<String, AppError> {
            val parsed =
                runCatching { JSON.decodeFromString(SarvamChatResponseDto.serializer(), body) }.getOrNull()
                    ?: return Err(AppError.Unexpected("SarvamResponseUnreadable"))
            val text = parsed.choices.firstOrNull()?.message?.content.orEmpty().replace(THINK_BLOCK, "").trim()
            return if (text.isEmpty()) Err(AppError.Validation(FIELD_EMPTY)) else Ok(text)
        }

        private const val TOO_MANY_REQUESTS = 429
        private const val SERVER_ERROR = 500
        private const val FIELD_EMPTY = "chat.cloud.empty"
    }
}

/**
 * Builds the pinned Sarvam client (ADR-0088; §22.1).
 * Why:    the constructor is internal so nothing outside this module can build an unpinned one.
 * Result: a client that only talks to `api.sarvam.ai` over a pinned TLS connection.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
object SarvamChatFactory {
    /** Result: the production client. Input: none. Output: [SarvamChatApi]. */
    fun create(): SarvamChatApi {
        val config =
            NetworkConfig(
                baseUrl = SarvamChatClient.ENDPOINT,
                pins = SarvamChatClient.PINS,
                timeoutSeconds = SarvamChatClient.TIMEOUT_SECONDS,
            )
        return SarvamChatClient(MarketDataFactory.client(config), SarvamChatClient.ENDPOINT)
    }
}
