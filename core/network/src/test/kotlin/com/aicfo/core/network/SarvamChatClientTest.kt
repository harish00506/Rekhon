package com.aicfo.core.network

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.CloudKeyCheck
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * The Sarvam chat client against a local server (ADR-0088; CHT-005, §22.1).
 *
 * Why:  this is the one call that can carry the user's figures off the phone, so what it sends is
 *       pinned exactly — the header, one user message, reasoning switched off — and every way it
 *       can fail is mapped to an error the verbaliser falls back from, never a crash.
 * Result: request shape, reply parsing and error mapping are each held by a test.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
class SarvamChatClientTest {
    private lateinit var server: MockWebServer

    /** Input: none. Output: a started local server. */
    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    /** Input: none. Output: the server stopped. */
    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `the key goes in Sarvam's header and the prompt in one user message`() {
        server.enqueue(reply("You spent ₹61,427.00 across 23 transactions."))

        client().complete("sk_test", prompt())

        val sent = server.takeRequest()
        assertThat(sent.method).isEqualTo("POST")
        assertThat(sent.getHeader("api-subscription-key")).isEqualTo("sk_test")
        val body = Json.parseToJsonElement(sent.body.readUtf8()).jsonObject
        assertThat(body.getValue("model").jsonPrimitive.content).isEqualTo("sarvam-105b-conversations")
        val messages = body.getValue("messages").jsonArray
        assertThat(messages).hasSize(1)
        assertThat(messages[0].jsonObject.getValue("role").jsonPrimitive.content).isEqualTo("user")
        assertThat(messages[0].jsonObject.getValue("content").jsonPrimitive.content).isEqualTo("PROMPT")
        assertThat(body.getValue("max_tokens").jsonPrimitive.content).isEqualTo("200")
        assertThat(body.getValue("temperature").jsonPrimitive.content).isEqualTo("0.2")
    }

    @Test
    fun `reasoning is switched off with an explicit null, as Sarvam's docs require`() {
        server.enqueue(reply("ok."))

        client().complete("sk_test", prompt())

        val body = Json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertThat(body.containsKey("reasoning_effort")).isTrue()
        assertThat(body.getValue("reasoning_effort")).isEqualTo(JsonNull)
    }

    @Test
    fun `the reply text is returned trimmed`() {
        server.enqueue(reply("  You spent ₹61,427.00.  "))

        assertThat(client().complete("sk_test", prompt()).ok()).isEqualTo("You spent ₹61,427.00.")
    }

    @Test
    fun `a think block in the reply is removed`() {
        server.enqueue(reply("<think>add them up</think>You spent ₹61,427.00."))

        assertThat(client().complete("sk_test", prompt()).ok()).isEqualTo("You spent ₹61,427.00.")
    }

    @Test
    fun `a bad key is not retryable`() {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"invalid_api_key_error"}}"""))

        assertThat(client().complete("sk_bad", prompt()).err()).isEqualTo(AppError.Network(retryable = false))
    }

    @Test
    fun `no credit left is not retryable`() {
        server.enqueue(MockResponse().setResponseCode(402))

        assertThat(client().complete("sk_test", prompt()).err()).isEqualTo(AppError.Network(retryable = false))
    }

    @Test
    fun `a rate limit and a server error are retryable, a bad request is not`() {
        listOf(429, 500, 503).forEach { status ->
            assertThat(SarvamChatClient.errorFor(status)).isEqualTo(AppError.Network(retryable = true))
        }
        assertThat(SarvamChatClient.errorFor(400)).isEqualTo(AppError.Network(retryable = false))
    }

    @Test
    fun `an empty reply is an error, not an empty sentence`() {
        server.enqueue(MockResponse().setBody("""{"choices":[{"message":{"content":null}}]}"""))

        assertThat(client().complete("sk_test", prompt()).err()).isInstanceOf(AppError.Validation::class.java)
    }

    @Test
    fun `a reply with no choices is an error`() {
        assertThat(SarvamChatClient.replyOf("""{"choices":[]}""").err()).isInstanceOf(AppError.Validation::class.java)
    }

    @Test
    fun `an unreadable body is an error`() {
        assertThat(SarvamChatClient.replyOf("<html>busy</html>").err()).isInstanceOf(AppError.Unexpected::class.java)
    }

    @Test
    fun `unknown fields in the reply are ignored`() {
        val body =
            """{"id":"x","usage":{"total_tokens":9},""" +
                """"choices":[{"message":{"content":"Hi.","reasoning_content":"r"}}]}"""

        assertThat(SarvamChatClient.replyOf(body).ok()).isEqualTo("Hi.")
    }

    @Test
    fun `no connection is a retryable network error, not a crash`() {
        val url = server.url("/v1/chat/completions").toString()
        server.shutdown()

        assertThat(SarvamChatClient(http(), url).complete("sk_test", prompt()).err())
            .isEqualTo(AppError.Network(retryable = true))
    }

    @Test
    fun `the production client is pinned to two keys on Sarvam's https host`() {
        assertThat(SarvamChatClient.PINS).hasSize(2)
        assertThat(SarvamChatClient.PINS.all { it.startsWith("sha256/") }).isTrue()
        assertThat(SarvamChatClient.ENDPOINT).startsWith("https://api.sarvam.ai/")
    }

    private fun client() = SarvamChatClient(http(), server.url("/v1/chat/completions").toString())

    private fun http() = OkHttpClient.Builder().callTimeout(2, TimeUnit.SECONDS).build()

    private fun prompt() = SarvamPrompt("sarvam-105b-conversations", "PROMPT", maxTokens = 200, temperatureTenths = 2)

    private fun reply(text: String) =
        MockResponse().setBody(
            """{"choices":[{"message":{"content":${Json.encodeToString(String.serializer(), text)}}}]}""",
        )

    private fun Result<String, AppError>.ok(): String = (this as Ok).value

    private fun Result<String, AppError>.err(): AppError = (this as Err).error

    @Test
    fun `a key check tells a wrong key from no credit and from no answer`() {
        mapOf(
            200 to CloudKeyCheck.ACCEPTED,
            401 to CloudKeyCheck.REJECTED,
            403 to CloudKeyCheck.REJECTED,
            402 to CloudKeyCheck.NO_CREDIT,
            429 to CloudKeyCheck.UNREACHABLE,
            500 to CloudKeyCheck.UNREACHABLE,
        ).forEach { (status, expected) ->
            server.enqueue(MockResponse().setResponseCode(status))

            assertThat(client().check("sk_test", SarvamPrompt.keyCheck("m"))).isEqualTo(expected)
        }
    }

    @Test
    fun `a key check sends the key and a fixed text, nothing else`() {
        server.enqueue(reply("OK"))

        client().check("sk_test", SarvamPrompt.keyCheck("sarvam-105b-conversations"))

        val sent = server.takeRequest()
        assertThat(sent.getHeader("api-subscription-key")).isEqualTo("sk_test")
        assertThat(sent.body.readUtf8()).contains("\"content\":\"Reply with OK.\"")
    }

    @Test
    fun `a key check with no connection is unreachable, not rejected`() {
        val url = server.url("/v1/chat/completions").toString()
        server.shutdown()

        assertThat(SarvamChatClient(http(), url).check("sk_test", SarvamPrompt.keyCheck("m")))
            .isEqualTo(CloudKeyCheck.UNREACHABLE)
    }
}
