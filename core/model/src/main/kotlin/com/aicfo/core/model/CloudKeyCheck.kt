package com.aicfo.core.model

/**
 * What the cloud provider said about a key the user pasted (ADR-0089).
 *
 * Why:  a mistyped key used to be stored with "Your key is saved", and every answer then fell back
 *       to the template without a word. Checking at save time is the one moment the user can fix it.
 * Result: the settings screen says which of the four happened; only [REJECTED] stops the save.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
enum class CloudKeyCheck {
    /** The provider answered. */
    ACCEPTED,

    /** The provider refused the key, so it was not stored. */
    REJECTED,

    /** The key is real, but its account has no credit left. */
    NO_CREDIT,

    /** No answer either way (offline, busy). The key is stored unchecked (P-04). */
    UNREACHABLE,
}
