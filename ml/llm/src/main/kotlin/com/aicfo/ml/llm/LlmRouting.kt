package com.aicfo.ml.llm

import com.aicfo.domain.engines.chat.VerbalisationDraft
import java.util.Locale

/**
 * The routing rule between the template and a language model (ADR-0088; RULE-CHT-ROUTE v1.1).
 *
 * Why:  the user asked for the deterministic engine to answer simple questions and a model to
 *       answer complex ones. "Complex" is a threshold, and CLAUDE.md §6 keeps thresholds in `ai/`
 *       as data, so this class mirrors `ai/chat/llm-routing.json` and `LlmRoutingDriftTest` holds
 *       the two together. Routing reads only the draft's shape (how many figures) and the app's
 *       language, never a figure's value, so it cannot leak or change a number (P-03).
 * What: the threshold, the languages that always go to a model, and the cloud model's settings.
 * Result: [route] decides [LlmRoute.TEMPLATE] or [LlmRoute.MODEL] for one turn.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Input:  [ruleId], [version] — cited in the ADR and the session record; [minFiguresForModel] — the
 *         figure count from which a turn counts as complex; [modelLanguages] — ISO 639-1 codes that
 *         always go to a model; [templateOnlyIntents] — `ChatIntent` names no model may word;
 *         [cloudModel] — the Sarvam model id; [cloudMaxTokens];
 *         [cloudTemperatureTenths] — temperature × 10, kept integral like every other engine
 *         parameter (MNY-002's spirit); [cloudLanguageInstruction] — a `%s` format for the language.
 * Output: an immutable value.
 */
data class LlmRouting(
    val ruleId: String,
    val version: String,
    val minFiguresForModel: Int,
    val modelLanguages: Set<String>,
    val templateOnlyIntents: Set<String>,
    val cloudModel: String,
    val cloudMaxTokens: Int,
    val cloudTemperatureTenths: Int,
    val cloudLanguageInstruction: String,
) {
    /**
     * Decides who words this turn.
     * Why:    one pure function, so the rule is testable without a model, a network or a device.
     *         An intent in [templateOnlyIntents] never reaches a model: measured live, one called
     *         money left over "short by" with every figure correct, which no figure check can see
     *         (ADR-0089, P-03).
     * Result: [LlmRoute.MODEL] when the draft carries at least [minFiguresForModel] figures or the
     *         language is one of [modelLanguages]; otherwise [LlmRoute.TEMPLATE].
     * Changelog: 2026-12-22 — Created.
     * Input:  [draft] — the turn's intent and tool results; [language] — a language tag such as
     *         `hi` or `en-IN`. Output: [LlmRoute].
     */
    fun route(
        draft: VerbalisationDraft,
        language: String,
    ): LlmRoute {
        if (draft.intent?.name in templateOnlyIntents) return LlmRoute.TEMPLATE
        val figures = draft.results.sumOf { it.figures.size }
        val complex = figures >= minFiguresForModel || primary(language) in modelLanguages
        return if (complex) LlmRoute.MODEL else LlmRoute.TEMPLATE
    }

    /**
     * The line that tells a cloud model which language to answer in.
     * Why:    the on-device model is English-only, but Sarvam speaks the app's Indian languages, so
     *         the cloud prompt names the language in English words the model reads reliably.
     * Result: e.g. "Write the sentence in Hindi. Copy every figure …".
     * Changelog: 2026-12-22 — Created.
     * Input:  [language] — a language tag. Output: [String].
     */
    fun languageLine(language: String): String {
        val name = Locale.forLanguageTag(primary(language)).getDisplayLanguage(Locale.ENGLISH)
        return cloudLanguageInstruction.format(name.ifBlank { ENGLISH })
    }

    /** The primary subtag, lower-cased: `en-IN` → `en`. Input: a tag. Output: the subtag. */
    private fun primary(language: String): String = language.substringBefore('-').substringBefore('_').lowercase()

    companion object {
        private const val ENGLISH = "English"

        /** The shipped rule, mirrored from `ai/chat/llm-routing.json` (held by a drift test). */
        val BUNDLED: LlmRouting =
            LlmRouting(
                ruleId = "RULE-CHT-ROUTE",
                version = "1.3",
                minFiguresForModel = 2,
                modelLanguages = setOf("hi", "kn", "ta"),
                templateOnlyIntents = setOf("AFFORD", "EMERGENCY_FUND", "SUBSCRIPTIONS", "CALCULATE"),
                cloudModel = "sarvam-105b-conversations",
                cloudMaxTokens = 200,
                cloudTemperatureTenths = 2,
                cloudLanguageInstruction =
                    "Write the sentence in %s. Copy every figure exactly as it is written above, " +
                        "with its rupee sign, commas and digits.",
            )
    }
}
