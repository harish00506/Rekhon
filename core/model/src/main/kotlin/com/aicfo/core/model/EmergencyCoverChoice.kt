package com.aicfo.core.model

/**
 * Which optional parts of a month the emergency fund should also cover (ADR-0094).
 *
 * Why:  needs are always covered; the rest is the user's call (P-07). Bills and subscriptions keep
 *       charging whether or not income arrives, so they start on. One-off wants and new investments
 *       would normally pause in an emergency, so they start off. The defaults are `RULE-EMF-COVER`'s.
 * Result: stored in settings, applied by `EmergencyFundEngine`.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *
 * Input:  [subscriptions]; [wants]; [investments] — whether each is counted. Output: immutable.
 */
data class EmergencyCoverChoice(
    val subscriptions: Boolean = true,
    val wants: Boolean = false,
    val investments: Boolean = false,
)
