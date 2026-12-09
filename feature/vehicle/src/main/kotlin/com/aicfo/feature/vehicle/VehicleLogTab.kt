package com.aicfo.feature.vehicle

/**
 * Which of the three things a person can record is showing in an opened vehicle's log.
 * Why:    the log stacked a reading form, a service form and three renewal buttons — eight
 *         controls at once for what is always one task (screen review 2026-12-08; Hick's law).
 *         One tab at a time leaves a single form, and its own save button, on screen.
 * What:   the closed set of log forms; the screen draws one tab per entry, in this order.
 * Result: the state names one form, not three booleans that could all be true.
 * Changelog: 2026-12-08 — Created.
 */
enum class VehicleLogTab {
    /** An odometer reading — the most frequent entry, so it is first and the default. */
    READING,

    /** A service that was paid for. */
    SERVICE,

    /** Insurance or a PUC certificate renewed. */
    RENEWAL,
}
