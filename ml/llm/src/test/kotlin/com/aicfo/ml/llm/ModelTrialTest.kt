package com.aicfo.ml.llm

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.VerbalisationDraft
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Trial harness: how would a *different model* do on the verbaliser's job? (ADR-0079, ADR-0080.)
 *
 * Why:  `VerbaliserEvalTest` replays 46 **frozen replies** through the sanitiser, so it measures the
 *       sanitiser and says nothing about any model. Judging a candidate model needs its own replies,
 *       to the prompts the app would really send, scored by the app's own [DraftSanitiser]. This is
 *       that scorer, kept next to the gate it extends so the two cannot drift apart.
 * What: two halves, each running only when its environment variable is set, so the normal suite is
 *       unaffected:
 *       - `CFO_TRIAL_PROMPTS_OUT=<file>` writes one record per distinct prompt in the eval set;
 *       - `CFO_TRIAL_REPLIES_IN=<file>` (+ `CFO_TRIAL_REPORT_OUT=<file>`) reads replies per model
 *         and writes what the sanitiser did with each.
 *       `scripts/model_trial.py` produces the replies between the two.
 * Result: per model, how many replies the app would show, and why the rest were refused.
 * Changelog: 2026-11-22 — Created, to try Qwen2.5-1.5B against the 0.5B shipped in ADR-0079.
 *
 * It uses the **real** instruction text the app sends (`assets/chat/verbaliser-prompt.txt`), not the
 * one-line stand-in `VerbaliserEvalTest` uses, because the model sees the real one.
 */
class ModelTrialTest {
    private val eval: JsonObject by lazy { Json.parseToJsonElement(findUp(EVAL_PATH).readText()).jsonObject }
    private val instruction: String by lazy { File("src/main/assets/chat/verbaliser-prompt.txt").readText().trim() }

    /** Writes every distinct prompt in the eval set, with the case ids that share it. */
    @Test
    fun writePrompts() {
        val out = System.getenv("CFO_TRIAL_PROMPTS_OUT")
        assumeTrue("set CFO_TRIAL_PROMPTS_OUT to run", out != null)
        val byPrompt = linkedMapOf<String, MutableList<String>>()
        eval.getValue("cases").jsonArray.map { it.jsonObject }.forEach { row ->
            verbalisationOf(row)?.let { byPrompt.getOrPut(it.prompt) { mutableListOf() }.add(idOf(row)) }
        }
        val json =
            buildJsonArray {
                byPrompt.entries.forEachIndexed { index, (prompt, ids) ->
                    add(
                        buildJsonObject {
                            put("key", JsonPrimitive("P%02d".format(index + 1)))
                            put("prompt", JsonPrimitive(prompt))
                            put("cases", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
                        },
                    )
                }
            }
        File(out!!).writeText(
            Json {
                prettyPrint = true
            }.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), json),
        )
        println("wrote ${byPrompt.size} distinct prompts from ${eval.getValue("cases").jsonArray.size} cases")
    }

    /** Scores each model's replies with the real sanitiser and writes a report. */
    @Test
    fun scoreReplies() {
        val input = System.getenv("CFO_TRIAL_REPLIES_IN")
        val output = System.getenv("CFO_TRIAL_REPORT_OUT")
        assumeTrue("set CFO_TRIAL_REPLIES_IN and CFO_TRIAL_REPORT_OUT to run", input != null && output != null)
        val prompts =
            Json.parseToJsonElement(
                File(System.getenv("CFO_TRIAL_PROMPTS_OUT") ?: input!!.replace("replies", "prompts")).readText(),
            ).jsonArray
        val verbalisations = verbalisationsByKey()
        val replies = Json.parseToJsonElement(File(input!!).readText()).jsonObject
        val report =
            buildJsonObject {
                replies.forEach { (model, perKey) ->
                    put(model, scoreModel(perKey.jsonObject, verbalisations, prompts.size))
                }
            }
        File(output!!).writeText(Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), report))
        println("scored ${replies.size} model(s)")
    }

    private fun scoreModel(
        perKey: JsonObject,
        verbalisations: Map<String, Verbalisation>,
        total: Int,
    ): JsonObject {
        val rows =
            perKey.map { (key, reply) ->
                val text = reply.jsonPrimitive.content
                val verbalisation = verbalisations.getValue(key)
                when (val result = DraftSanitiser.sanitise(text, verbalisation)) {
                    is Ok -> Triple(key, "ACCEPTED", result.value)
                    is Err -> Triple(key, (result.error as? AppError.Validation)?.field ?: result.error.code, text)
                }
            }
        val accepted = rows.count { it.second == "ACCEPTED" }
        return buildJsonObject {
            put("prompts", JsonPrimitive(total))
            put("accepted", JsonPrimitive(accepted))
            put("accepted_pct", JsonPrimitive(if (rows.isEmpty()) 0 else accepted * 100 / rows.size))
            put(
                "by_outcome",
                buildJsonObject {
                    rows.groupingBy { it.second }.eachCount().forEach {
                            (k, v) ->
                        put(k, JsonPrimitive(v))
                    }
                },
            )
            put("rows", rowsArray(rows))
        }
    }

    /**
     * Result: each scored reply as a `{key, outcome, text}` object, in the order scored.
     * Why:    split out of [scoreModel] for detekt's forty-line ceiling (§21.6); the report's shape
     *         is unchanged. Input: [rows] — (prompt key, outcome, text). Output: a JSON array.
     * Changelog: 2026-12-03 — Extracted from scoreModel.
     */
    private fun rowsArray(rows: List<Triple<String, String, String>>) =
        buildJsonArray {
            rows.forEach { (key, outcome, text) ->
                add(
                    buildJsonObject {
                        put("key", JsonPrimitive(key))
                        put("outcome", JsonPrimitive(outcome))
                        put("text", JsonPrimitive(text))
                    },
                )
            }
        }

    /** Rebuilds the prompt-key to [Verbalisation] map in the same order [writePrompts] numbered them. */
    private fun verbalisationsByKey(): Map<String, Verbalisation> {
        val seen = linkedMapOf<String, Verbalisation>()
        eval.getValue("cases").jsonArray.map { it.jsonObject }.forEach { row ->
            verbalisationOf(row)?.let { seen.putIfAbsent(it.prompt, it) }
        }
        return seen.values.mapIndexed { index, v -> "P%02d".format(index + 1) to v }.toMap()
    }

    private fun verbalisationOf(row: JsonObject): Verbalisation? {
        val intent = row["intent"]?.jsonPrimitive?.content?.let { ChatIntent.valueOf(it) }
        val figures = row.getValue("figures").jsonArray.map { figureOf(it.jsonObject) }
        return VerbalisationPrompt.of(
            instruction,
            VerbalisationDraft(intent, listOf(ToolResult(ToolName.QUERY_SPEND, figures))),
        )
    }

    private fun idOf(row: JsonObject): String = row.getValue("id").jsonPrimitive.content

    private fun figureOf(row: JsonObject): ToolFigure =
        ToolFigure(
            key = row.getValue("key").jsonPrimitive.content,
            kind = FigureKind.valueOf(row.getValue("kind").jsonPrimitive.content),
            amount = row["amount_minor"]?.jsonPrimitive?.long?.let(::Money),
            number = row["number"]?.jsonPrimitive?.int,
            isoDate = row["iso_date"]?.jsonPrimitive?.content,
        )

    private fun findUp(relative: String): File {
        var directory: File? = File("").absoluteFile
        while (directory != null) {
            File(directory, relative).takeIf { it.isFile }?.let { return it }
            directory = directory.parentFile
        }
        error("Could not find $relative walking up from ${File("").absolutePath}")
    }

    private companion object {
        const val EVAL_PATH = "ai/eval/verbaliser-eval.json"
    }
}
