package com.aicfo.feature.transactions

/**
 * The two ways out of a missing SMS grant (issue 3.9; ADR-0013, ADR-0085).
 *
 * Why:  one value rather than two lambdas, because the second took `SmsDraftsContent` past detekt's
 *       six-parameter ceiling (§21.6) — and the grouping is real: both answer "this screen cannot
 *       read SMS yet". The order they apply in is the privacy order `SmsDraftsUiState.stage` encodes:
 *       the in-app consent first ([onOpenConsents]), the Android permission only after it
 *       ([onRequestPermission]), so the system dialog is unreachable without the consent (P-01).
 * Input:  [onRequestPermission] — launches Android's dialog, a lambda so a test can count the asks;
 *         [onOpenConsents] — the consents screen, defaulted for previews and tests.
 * Output: an immutable value.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
data class SmsAccessActions(
    val onRequestPermission: () -> Unit,
    val onOpenConsents: () -> Unit = {},
)
