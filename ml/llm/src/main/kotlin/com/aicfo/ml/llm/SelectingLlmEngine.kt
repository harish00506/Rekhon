package com.aicfo.ml.llm

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.domain.engines.chat.LlmEngine
import com.aicfo.domain.engines.chat.VerbalisationDraft

/**
 * Which model answers this turn (ADR-0079, ADR-0088; §19, AI-ARC-007, P-02, P-04).
 *
 * Why:  the app has a deterministic verbaliser and up to two language models, and must never be
 *       worse off for having the models. ADR-0088 adds the user's rule: simple turns are worded by
 *       the template (instant, free, offline), complex ones by a model. Whatever fails, the user
 *       still gets the template's sentence, and [id] reports the one that actually wrote it (P-02).
 * What: [LlmRouting.route] picks the route; on the model route the cloud model is tried first
 *       when it is ready, then the on-device model on an English device, then the template.
 * Result: an [LlmEngine] that behaves exactly like the template verbaliser on a phone with no
 *         model file and no cloud consent, which is the default (P-01, P-04).
 * Changelog: 2026-10-10 — Created for ADR-0079.
 *            2026-12-22 — ADR-0088: complexity routing and the cloud (Sarvam) slot. A one-figure
 *            English turn now goes to the template even when the on-device model is installed.
 *
 * Input:  [template] — the shipped deterministic verbaliser; [neural] — builds the on-device
 *         engine, or returns `null` when no verified model is installed; [language] — the app's
 *         current language tag; [cloud] — the cloud engine when the user consented and saved a key,
 *         else `null`, asked on every turn because consent can change at any time; [routing] — the
 *         RULE-CHT-ROUTE data.
 * Output: an [LlmEngine].
 */
class SelectingLlmEngine internal constructor(
    private val template: LlmEngine,
    neural: () -> LlmEngine?,
    private val language: () -> String,
    cloud: () -> LlmEngine? = { null },
    private val routing: LlmRouting = LlmRouting.BUNDLED,
) : LlmEngine {
    // The cloud never gives up for the session: offline it fails in milliseconds, and a phone that
    // was in airplane mode for three questions should reach Sarvam again once it is back online.
    private val cloudSlot = ModelSlot(cloud, cacheBuild = false, maxFailures = Int.MAX_VALUE)
    private val neuralSlot = ModelSlot(neural, cacheBuild = true)

    @Volatile
    private var answered: String = template.id

    /** Which model wrote the last reply — the template's id until a model has answered. */
    override val id: String get() = answered

    /**
     * Words one turn.
     * Why:    the route is decided before any model is built, so a simple turn never pays for one.
     * Result: the first model's accepted sentence on the model route, else the template's.
     * Changelog: 2026-12-22 — ADR-0088: routed, and the cloud slot added.
     * Input:  [draft]. Output: `Result<String, AppError>`.
     */
    override fun verbalise(draft: VerbalisationDraft): Result<String, AppError> {
        if (routing.route(draft, language()) == LlmRoute.MODEL) {
            candidates().forEach { slot ->
                val spoken = slot.answer(draft)
                if (spoken != null) {
                    answered = spoken.first
                    return Ok(spoken.second)
                }
            }
        }
        answered = template.id
        return template.verbalise(draft)
    }

    /**
     * Result: the slots worth trying for a model-routed turn, best first.
     * Why:    the cloud model speaks Hindi, Kannada and Tamil; the on-device model is English-tuned,
     *         so on any other language the translated template is the better answer than it.
     * Input:  none. Output: the slots, possibly empty.
     */
    private fun candidates(): List<ModelSlot> =
        listOfNotNull(cloudSlot, neuralSlot.takeIf { language().startsWith(ENGLISH) })

    private companion object {
        const val ENGLISH = "en"
    }
}

/**
 * One model the selector may ask, with its failure count (ADR-0079, ADR-0088).
 *
 * Why:  the cloud and on-device models need the same bookkeeping — build lazily, swallow a
 *       failure, stop after a run of them — so it is written once. A wedged native library would
 *       otherwise cost every question its full timeout, so after [maxFailures] in a row the slot is
 *       skipped for the rest of the process; one good answer resets the count.
 * Result: [answer] returns the model id and its sentence, or `null` to fall through.
 * Changelog: 2026-12-22 — Extracted from SelectingLlmEngine for ADR-0088.
 * Input:  [build] — makes the engine or returns `null`; [cacheBuild] — keep the first build (the
 *         on-device model hashes half a gigabyte to build) or ask every time (the cloud, whose
 *         consent can be withdrawn between two questions); [maxFailures] — failures in a row before
 *         the slot is skipped for the rest of the process. Output: a slot.
 */
internal class ModelSlot(
    private val build: () -> LlmEngine?,
    private val cacheBuild: Boolean,
    private val maxFailures: Int = DEFAULT_MAX_FAILURES,
) {
    @Volatile
    private var failures: Int = 0

    private var built: LlmEngine? = null
    private var attempted: Boolean = false

    /**
     * Asks this slot's model.
     * Result: `(modelId, sentence)` on success; `null` when there is no model, it failed, or the
     *         slot has given up. Failures are not logged: the only details worth logging would name
     *         the user's figures (the PII-logging ban, §21.6).
     * Input:  [draft]. Output: a pair or `null`. Changelog: 2026-12-22 — Created.
     */
    fun answer(draft: VerbalisationDraft): Pair<String, String>? {
        if (failures >= maxFailures) return null
        val model = engine() ?: return null
        return when (val spoken = model.verbalise(draft)) {
            is Ok -> {
                failures = 0
                model.id to spoken.value
            }
            else -> {
                failures++
                null
            }
        }
    }

    /** Result: the engine, built once or every time per [cacheBuild]; `null` when it cannot be. */
    private fun engine(): LlmEngine? {
        if (!cacheBuild) return runCatching(build).getOrNull()
        return synchronized(this) {
            if (!attempted) {
                attempted = true
                built = runCatching(build).getOrNull()
            }
            built
        }
    }

    private companion object {
        const val DEFAULT_MAX_FAILURES = 3
    }
}
