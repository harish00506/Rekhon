package com.aicfo.core.datastore

/**
 * Every feature that needs the user's explicit permission before data leaves the device (P-01).
 *
 * Why:  P-01 makes consent **per feature**, not one blanket "share my data" switch — agreeing to
 *       read SMS for transaction detection says nothing about sending anything to a cloud model.
 *       Enumerating them here rather than passing strings around means a typo cannot create a
 *       phantom consent: a misspelled key would silently read as "not granted", the feature would
 *       appear broken, and nobody would suspect the consent layer.
 * What: the closed set of consent-gated features, each with the stable id stored on disk.
 * Result: adding a feature is one entry here plus its own gate; it is never a schema migration,
 *       because the store keys a map by these ids.
 * Changelog: 2026-07-25 — Created for issue 1.9.
 *
 * **[id] is persisted — never change one.** Renaming an id orphans every existing user's decision,
 * which silently reads as "not granted" and re-prompts them. Deprecate an entry instead, the same
 * rule the `ai/` rulebook uses for its rule ids.
 *
 * Input:  [id] — the stable on-disk key. Output: an enum constant.
 */
enum class ConsentFeature(
    val id: String,
) {
    /** Reading transaction SMS on-device to detect spending (issue 3.9). Nothing is uploaded. */
    SMS_PARSING("sms_parsing"),

    /** Fetching gold/crypto/fund prices from a network API (issue 6.5). */
    MARKET_DATA("market_data"),

    /** Sending the structured context pack — never raw transactions — to a cloud LLM (§19.4). */
    CLOUD_LLM("cloud_llm"),

    /**
     * Pulling bank statements through India's Account Aggregator framework (issue 13.6; §16, §22).
     *
     * Separate from every other consent here, and deliberately so. The others govern data leaving
     * the device; this one governs **a regulated third party handing the app a copy of the user's
     * bank history**, which is the largest single disclosure the product can ask for. AA has its
     * own consent artefact at the framework level, with its own purpose, scope and expiry — this
     * flag is the app's gate in front of that, so revoking here stops the app asking even if an
     * AA consent is still live (P-01, ADR-0074).
     */
    ACCOUNT_AGGREGATOR("account_aggregator"),

    /**
     * Saving the end-to-end-encrypted backup off this device (issue 8.1, ADR-0039). Gates the whole
     * backup: the system file picker can hand back a cloud drive as easily as a memory card, and the
     * app cannot tell them apart. The id keeps its original name because it is persisted.
     */
    CLOUD_BACKUP("cloud_backup"),
    ;

    /**
     * Whether turning this on lets the app talk to something outside this phone.
     * Why:    the lock screen says "Everything stays on this phone", which is only true while none
     *         of these is granted. SMS reading is the one feature that never leaves (P-01).
     * Result: `false` for on-device features. Input: none. Output: [Boolean].
     * Changelog: 2026-12-24 — Created.
     */
    val reachesOutside: Boolean get() = this != SMS_PARSING

    /**
     * Whether this build can actually use the permission.
     * Why:    Account Aggregator has no working connection yet (ADR-0074), and asking someone to
     *         allow a feature that does nothing spends trust for nothing (screen review 2026-12-24).
     *         Screens offer only what works; one already granted is still shown, so that it can be
     *         withdrawn (P-01).
     * Result: `false` only for a feature not finished. Input: none. Output: [Boolean].
     * Changelog: 2026-12-24 — Created.
     */
    val isOffered: Boolean get() = this != ACCOUNT_AGGREGATOR

    companion object {
        /**
         * Resolves a stored id back to a feature.
         * Why:    the store may hold an id from a newer or older build; an unknown one must not
         *         crash and must not be guessed at.
         * Result: the matching feature, or `null` for an id this build does not know.
         * Input:  [id] — the persisted key. Output: `ConsentFeature?`.
         */
        fun fromId(id: String): ConsentFeature? = entries.firstOrNull { it.id == id }
    }
}
