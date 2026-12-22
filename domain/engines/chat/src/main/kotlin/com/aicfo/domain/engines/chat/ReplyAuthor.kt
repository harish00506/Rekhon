package com.aicfo.domain.engines.chat

/**
 * Who put an answer into words (P-02, CHT-005; ADR-0089).
 *
 * Why:  the cloud model falls back to the template silently, so a user with a dead key or no
 *       connection saw ordinary answers and could not tell whether Sarvam was ever used.
 * What: the three writers an [LlmEngine.id] can name.
 * Result: the screen labels every answer. Changelog: 2026-12-22 — Created for ADR-0089.
 */
enum class ReplyAuthor {
    /** The deterministic template, on the phone. */
    TEMPLATE,

    /** The language model installed on the phone. */
    ON_DEVICE_MODEL,

    /** The consented cloud model. */
    CLOUD_MODEL,
    ;

    companion object {
        private const val TEMPLATE_ID = "template"
        private const val ON_DEVICE_PREFIX = "on-device"

        /**
         * Reads the author out of a stored model id.
         * Why:    an id this app does not recognise is reported as the cloud: claiming "on this
         *         phone" for something that may have left it is the worse mistake (P-01).
         * Result: the author. Changelog: 2026-12-22 — Created.
         * Input:  [modelId] — an [LlmEngine.id]. Output: [ReplyAuthor].
         */
        fun of(modelId: String): ReplyAuthor =
            when {
                modelId == TEMPLATE_ID -> TEMPLATE
                modelId.startsWith(ON_DEVICE_PREFIX) -> ON_DEVICE_MODEL
                else -> CLOUD_MODEL
            }
    }
}
