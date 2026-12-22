package com.aicfo.ml.llm

import com.aicfo.domain.engines.chat.ChatIntent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * `ai/chat/llm-routing.json` and [LlmRouting.BUNDLED] say the same thing (ADR-0088; CLAUDE.md §6).
 *
 * Why:  the routing threshold is data in `ai/`, and the app ships a Kotlin mirror of it. Two copies
 *       of one rule drift unless something compares them; this does, field by field.
 * Result: editing either copy without the other fails the build.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
class LlmRoutingDriftTest {
    private val file: JsonObject by lazy { Json.parseToJsonElement(routingFile().readText()).jsonObject }
    private val cloud: JsonObject by lazy { file.getValue("cloud").jsonObject }
    private val bundled = LlmRouting.BUNDLED

    @Test
    fun `the rule id and version match`() {
        assertEquals(text(file, "rule_id"), bundled.ruleId)
        assertEquals(text(file, "version"), bundled.version)
    }

    @Test
    fun `the figure threshold matches`() {
        assertEquals(file.getValue("min_figures_for_model").jsonPrimitive.int, bundled.minFiguresForModel)
    }

    @Test
    fun `the model languages match`() {
        val languages = file.getValue("model_languages").jsonArray.map { it.jsonPrimitive.content }.toSet()

        assertEquals(languages, bundled.modelLanguages)
    }

    @Test
    fun `the intents no model may word match, and name real intents`() {
        val intents = file.getValue("template_only_intents").jsonArray.map { it.jsonPrimitive.content }.toSet()

        assertEquals(intents, bundled.templateOnlyIntents)
        assertEquals(
            "a misspelt intent would silently reach a model",
            emptySet<String>(),
            intents -
                ChatIntent.entries.map {
                    it.name
                }.toSet(),
        )
    }

    @Test
    fun `the cloud model and its limits match`() {
        assertEquals(text(cloud, "model"), bundled.cloudModel)
        assertEquals(cloud.getValue("max_tokens").jsonPrimitive.int, bundled.cloudMaxTokens)
        assertEquals(cloud.getValue("temperature_tenths").jsonPrimitive.int, bundled.cloudTemperatureTenths)
        assertEquals(text(cloud, "language_instruction"), bundled.cloudLanguageInstruction)
    }

    private fun text(
        node: JsonObject,
        key: String,
    ): String = node.getValue(key).jsonPrimitive.content

    /** Result: the routing file, found by walking up to the repository root. */
    private fun routingFile(): File {
        var directory: File? = File("").absoluteFile
        while (directory != null) {
            val candidate = File(directory, PATH)
            if (candidate.isFile) return candidate
            directory = directory.parentFile
        }
        error("Could not find $PATH walking up from ${File("").absolutePath}")
    }

    private companion object {
        const val PATH = "ai/chat/llm-routing.json"
    }
}
