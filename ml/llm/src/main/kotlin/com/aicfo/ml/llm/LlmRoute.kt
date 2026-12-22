package com.aicfo.ml.llm

/**
 * Who words a chat turn (ADR-0088; RULE-CHT-ROUTE).
 *
 * Why:  the routing decision and the act of answering are separate steps, so the decision needs a
 *       name of its own that a test can assert on without running a model.
 * What: the two outcomes of [LlmRouting.route].
 * Result: [TEMPLATE] — the deterministic sentence; [MODEL] — a language model, falling back to the
 *         template when none is ready.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
enum class LlmRoute {
    /** A simple turn: one figure, in a language the template already speaks well. */
    TEMPLATE,

    /** A complex turn: several figures, or an Indian language a sentence template reads stiffly in. */
    MODEL,
}
