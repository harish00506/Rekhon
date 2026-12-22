package com.aicfo.domain.engines.chat

/**
 * What the Purchase Advisor decided, as chat carries it (§13.1, §19.2; ADR-0089).
 *
 * Why:  the guardrail checks figures, and a verdict is not a figure: a model handed only amounts
 *       could write "you can afford it" over a purchase AI-PA refused, and every number in that
 *       sentence would still verify. So the verdict travels beside the figures as a closed set,
 *       and RULE-CHT-ROUTE keeps every answer that carries one on the template (P-03).
 * What: AI-PA's three verdicts. Mirrored rather than imported, because one engine depending on
 *       another's types is what ARC-001 avoids; a test in `:data:repository` holds the two equal.
 * Result: a verdict chat can state and no model can change.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
enum class ToolVerdict {
    /** Every gate passed. */
    COMFORTABLE,

    /** Possible, with something to accept. */
    STRETCH,

    /** Something is broken by it. */
    NOT_NOW,
}
