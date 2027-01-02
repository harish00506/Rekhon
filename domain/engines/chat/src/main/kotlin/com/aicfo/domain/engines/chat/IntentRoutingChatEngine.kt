package com.aicfo.domain.engines.chat

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.guardrail.GuardrailEngine
import com.aicfo.domain.engines.guardrail.GuardrailEngineFactory
import com.aicfo.domain.engines.guardrail.GuardrailInput
import com.aicfo.domain.engines.guardrail.GuardrailVerdict

/**
 * AI-CHAT 1.0 — intent in, checked answer out (issue 10.5; §19).
 *
 * Why:  the model is the least trustworthy part of this app and the most persuasive, so the design
 *       gives it the smallest possible job: words, over figures it did not choose, checked by
 *       something that is not a model. Routing is keyword matching over the registry — boring,
 *       inspectable and deterministic (P-08) — because a question that reaches the wrong tool is a
 *       wrong answer however fluent it reads.
 * What: [plan] matches the registry's intents, refuses what §19 says to refuse, and caps how much
 *       of the user's data one question may read. [compose] hands the model's draft to AI-GRD and
 *       returns either the checked words or a refusal.
 * Result: a [ChatReply] whose every figure came from a tool (CHT-001).
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-22 — 1.1, ADR-0089: a purchase question carries its price; exclusive intents.
 *            2026-12-28 — 1.2, ADR-0094: a reply names the tools it called; an exclusive intent that
 *            did not win adds nothing.
 *            2026-12-29 — 1.3: an intent that was only the background of a question steps aside.
 *            2027-01-02 — 1.4, ADR-0099: a calculation carries the numbers in the question.
 *
 * `internal` per ARC-003; pure, with no clock and no I/O (P-08, ARC-002).
 */
internal class IntentRoutingChatEngine(
    private val registry: ToolRegistry,
    private val guardrail: GuardrailEngine = GuardrailEngineFactory.create(),
) : ChatEngine {
    private val calculations = CalculatorQuestion(registry.calculators)

    override fun plan(request: ChatRequest): Result<ChatPlan, AppError> {
        val question = request.text.trim().lowercase()
        return if (question.isEmpty()) Err(AppError.Validation(FIELD_TEXT)) else Ok(planFor(question, request.text))
    }

    /**
     * Result: the plan for a normalised question. Input: [question] — trimmed, lower-case;
     *         [typed] — as typed, for the purchase item's own spelling.
     * Output: [ChatPlan].
     *
     * **The refusal is checked first, deliberately.** "Can I afford to file my taxes with a lawyer"
     * contains an intent keyword *and* two out-of-scope ones; answering the half it understands
     * would be answering the dangerous half of the question (CHT-002).
     */
    private fun planFor(
        question: String,
        typed: String,
    ): ChatPlan {
        if (registry.outOfScope.keywords.any { it in question }) {
            return ChatPlan(
                intent = null,
                calls = emptyList(),
                chips = registry.outOfScope.offerChips.take(registry.routing.maxChips),
                refusal = RefusalReason.OUT_OF_SCOPE,
            )
        }
        val asked = registry.withoutKeptWords(question)
        val matches = registry.matching(asked)
        val best = matches.maxByOrNull { hits(it, asked) }
        return if (best == null) {
            ChatPlan(
                intent = null,
                calls = emptyList(),
                chips = registry.routing.openingChips.take(registry.routing.maxChips),
                refusal = RefusalReason.NOT_UNDERSTOOD,
            )
        } else {
            answerable(best, toolsFor(best, matches, asked), typed)
        }
    }

    /**
     * Result: the plan for a matched intent, or a request for the price when `purchase_check` has none.
     * Input:  [best]; [tools]; [typed]. Output: [ChatPlan]. Changelog: 2026-12-22 — ADR-0089.
     */
    private fun answerable(
        best: IntentRoute,
        tools: List<ToolName>,
        typed: String,
    ): ChatPlan {
        val price = PurchaseQuestion.price(typed)
        val chips = best.chips.take(registry.routing.maxChips)
        return if (ToolName.PURCHASE_CHECK in tools && price == null) {
            ChatPlan(best.intent, calls = emptyList(), chips = chips, refusal = RefusalReason.NEEDS_PRICE)
        } else {
            ChatPlan(best.intent, tools.map { callFor(it, typed, price) }, chips)
        }
    }

    /**
     * Result: the tools one question runs, best match first, within the registry's cap.
     * Why:    an exclusive intent runs alone, or a second intent's empty tool would fail the turn.
     * Input:  [best]; [matches]; [question]. Output: the tools. Changelog: 2026-12-22 — ADR-0089.
     */
    private fun toolsFor(
        best: IntentRoute,
        matches: List<IntentRoute>,
        question: String,
    ): List<ToolName> =
        (if (best.exclusive) listOf(best) else sharing(matches, question))
            .flatMap { it.tools }
            .distinct()
            .take(registry.routing.maxToolsPerTurn)

    /**
     * Result: the call, with the item and the price in paise when the tool is `purchase_check`, and the
     *         calculator and its numbers when it is `calculate`.
     * Input:  [tool]; [typed]; [price]. Output: [ToolCall]. Changelog: 2026-12-22 — ADR-0089.
     */
    private fun callFor(
        tool: ToolName,
        typed: String,
        price: Money?,
    ): ToolCall =
        when {
            tool == ToolName.PURCHASE_CHECK && price != null ->
                ToolCall(
                    tool,
                    mapOf(ToolCall.ITEM to PurchaseQuestion.item(typed), ToolCall.PRICE to price.minor.toString()),
                )
            tool == ToolName.CALCULATE -> ToolCall(tool, calculations.arguments(typed))
            else -> ToolCall(tool)
        }

    override fun compose(composition: ChatComposition): Result<ChatReply, AppError> {
        val refusal = refusalFor(composition)
        return Ok(
            if (refusal != null) {
                refused(composition, refusal)
            } else {
                checked(composition)
            },
        )
    }

    /**
     * Whether there is anything to say before the guardrail is even asked.
     * Why:    three of the four refusals are decided by what the caller brought: a plan that
     *         already refused, tools that could not answer, and a model that did not speak. Each is
     *         a different sentence on screen, so each is a different reason here.
     * Result: the reason, or `null` when there is a draft worth checking.
     * Input:  [composition]. Output: `RefusalReason?`.
     */
    private fun refusalFor(composition: ChatComposition): RefusalReason? =
        when {
            composition.plan.refusal != null -> composition.plan.refusal
            composition.results.any { it.failed } -> RefusalReason.NO_DATA
            composition.draft.isNullOrBlank() -> RefusalReason.NO_MODEL
            else -> null
        }

    /**
     * Puts the model's draft through AI-ARC-004 and keeps it only if every figure checks out.
     * Why:    this is the whole point of the layer. The allowlist is built from the tool results
     *         and nothing else, so a figure the model invented has nothing to match against and the
     *         reply is dropped — **with its figures**, so no screen can reassemble the sentence.
     * Result: the answered reply, or a `GUARDRAIL_BLOCKED` refusal.
     * Input:  [composition]. Output: [ChatReply].
     */
    private fun checked(composition: ChatComposition): ChatReply {
        val figures = composition.results.flatMap { it.figures }
        val verdict =
            guardrail.verify(
                GuardrailInput(
                    candidateText = composition.draft.orEmpty(),
                    // One mapping, shared with :ml:llm, so neither layer is stricter (ADR-0080).
                    evidence = ChatEvidence.of(figures, composition.currency),
                    attemptsMade = composition.attemptsMade,
                    nowUtcMillis = composition.request.nowUtcMillis,
                ),
            )
        return when (verdict) {
            is Err -> refused(composition, RefusalReason.GUARDRAIL_BLOCKED)
            is Ok ->
                when (val outcome = verdict.value) {
                    is GuardrailVerdict.Pass ->
                        ChatReply(
                            text = composition.draft.orEmpty(),
                            figures = figures,
                            chips = composition.plan.chips,
                            citations = composition.results.flatMap { it.citations }.distinct(),
                            refusal = null,
                            verified = outcome.verified,
                            provenance = provenance(composition),
                            calls = composition.plan.calls,
                        )
                    else -> refused(composition, RefusalReason.GUARDRAIL_BLOCKED)
                }
        }
    }

    /**
     * Result: a reply with no words and no figures. Input: [composition]; [reason]. Output: reply.
     *
     * The chips survive a refusal: §19's refusal is "I can't do that, but here is what I can do".
     */
    private fun refused(
        composition: ChatComposition,
        reason: RefusalReason,
    ): ChatReply =
        ChatReply(
            text = "",
            figures = emptyList(),
            chips = composition.plan.chips,
            citations = emptyList(),
            refusal = reason,
            verified = emptyList(),
            provenance = provenance(composition),
            calls = composition.plan.calls,
        )

    /**
     * Result: who answered (AI-ARC-003). Input: [composition]. Output: [EngineProvenance].
     *
     * The model's id goes in `inputWindow` because that is the field that describes *what was
     * read*, and for this engine what was read is a model's draft over N tool results.
     */
    private fun provenance(composition: ChatComposition): EngineProvenance =
        EngineProvenance(
            engineId = ENGINE_ID,
            engineVersion = ENGINE_VERSION,
            computedAtUtcMillis = composition.request.nowUtcMillis,
            evidence =
                listOf(RuleCitation(REGISTRY_CITATION, registry.version)) +
                    composition.results.flatMap { it.citations }.distinct().map { RuleCitation(it, "1.0") },
            inputWindow = "model=${composition.modelId}, tools=${composition.results.size}",
        )

    private companion object {
        const val ENGINE_ID = "AI-CHAT"
        const val ENGINE_VERSION = "1.4"
        const val FIELD_TEXT = "chat.text"
        const val REGISTRY_CITATION = "CHT-ROUTE"
    }
}

/** Result: how many of a route's keywords appear. Input: [route]; [question]. Output: [Int]. */
private fun hits(
    route: IntentRoute,
    question: String,
): Int = route.keywords.count { it in question }

/**
 * Result: the matches that may answer together, best first. An exclusive intent that did not win
 *         is left out, or its empty tool would fail the turn it did not win.
 * Input:  [matches]; [question]. Output: the routes. Changelog: 2026-12-28 — ADR-0094.
 */
private fun sharing(
    matches: List<IntentRoute>,
    question: String,
): List<IntentRoute> = matches.filterNot { it.exclusive }.sortedByDescending { hits(it, question) }

/**
 * The question as the other intents should read it: without words a matched intent keeps for itself.
 * Why:    "worth it" is a purchase question's word, but in "are my subscriptions worth it?" it asks about
 *         the subscriptions, and a purchase check would only ask for a price.
 * Result: the question, or the same text when nothing is kept. Input: the receiver; [question].
 * Output: [String]. Changelog: 2026-12-29 — Created after the ADR-0094 review.
 */
private fun ToolRegistry.withoutKeptWords(question: String): String =
    intents
        .filter { route -> hits(route, question) >= routing.minKeywordHits }
        .flatMap { it.keeps }
        .fold(question) { text, word -> text.replace(word, " ") }

/**
 * The intents the question is about.
 * Why:    "can I afford a phone without touching my emergency fund?" names the fund and asks about the
 *         phone; the fund has more keywords in it, so counting alone answered the wrong one.
 * Result: every match, less those that yield to another match. Input: the receiver; [question].
 * Output: the routes in registry order. Changelog: 2026-12-29 — Created after the ADR-0094 review.
 */
private fun ToolRegistry.matching(question: String): List<IntentRoute> {
    val matched = intents.filter { route -> hits(route, question) >= routing.minKeywordHits }
    val named = matched.map { it.intent }.toSet()
    return matched.filterNot { route -> route.yieldsTo.any { it in named } }
}
