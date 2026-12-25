package com.aicfo.feature.settings

import androidx.annotation.StringRes

/**
 * The settings that open on a page of their own (FR-SET-001).
 *
 * Why:  one scrolling page held every form at once and was four screens long, so finding a setting
 *       meant scrolling past all the others. The list now shows each one's current value and opens it.
 * What: the closed set of pages, each with its title.
 * Result: `:app` maps every page to a route, and a page added here cannot be left unwired.
 * Changelog: 2026-12-25 — Created.
 *
 * Input: [titleRes] — the page's title. Output: an enum.
 */
enum class SettingsPage(
    @StringRes val titleRes: Int,
) {
    /** The PIN and the fingerprint. */
    APP_LOCK(R.string.settings_lock_title),

    /** Income, rent and savings. */
    MONTHLY_MONEY(R.string.settings_money_title),

    /** Light or dark, and the accent colour. */
    APPEARANCE(R.string.settings_appearance_title),

    /** The app's language. */
    LANGUAGE(R.string.settings_language_title),

    /** The encrypted backup, and restoring one. */
    BACKUP(R.string.settings_backup_page_title),
}
