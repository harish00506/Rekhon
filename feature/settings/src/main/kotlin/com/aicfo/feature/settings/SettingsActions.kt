package com.aicfo.feature.settings

/**
 * Where the settings screen can send the user (issue 11.4; ARC-001).
 *
 * Why:  by issue 11.4 the screen took seven parameters and three of them were "somewhere else to
 *       go" — the consents dashboard, the erase page, and the file picker. Naming that group makes
 *       the signature about settings again, and follows the same argument `AccountsActions` records:
 *       a feature receives its navigation as lambdas so it never holds a `NavController` or knows a
 *       sibling destination exists.
 * What: the departures, with defaults so a preview or a test can leave them out.
 * Result: one parameter instead of three, and a compile error if a new destination is added without
 *       being wired.
 * Changelog: 2026-10-01 — Created for issue 11.4.
 *            2026-11-29 — onNavigateToDataExport (ADR-0085).
 *            2026-12-25 — onNavigateToCategories; onOpenPage replaced the file picker.
 *            2026-12-31 — onTakeTour.
 *
 * Input:  [onOpenPage] — one setting's own page; [onNavigateToConsents] — the
 *         consents dashboard (issue 11.3); [onNavigateToErase] — erase everything (issue 11.4);
 *         [onNavigateToDataExport] — the plain-data export, moved from the dashboard (ADR-0085);
 *         [onNavigateToCategories] — the category editor; [onTakeTour] — shows the Home tour again.
 * Output: an immutable value.
 */
data class SettingsActions(
    val onOpenPage: (SettingsPage) -> Unit = {},
    val onNavigateToConsents: () -> Unit = {},
    val onNavigateToErase: () -> Unit = {},
    val onNavigateToDataExport: () -> Unit = {},
    val onNavigateToCategories: () -> Unit = {},
    val onTakeTour: () -> Unit = {},
)
