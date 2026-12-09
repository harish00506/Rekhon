package com.aicfo.feature.vehicle

/**
 * A destructive action waiting for a yes.
 * Why:    removing a vehicle or deleting a record was one tap with no way back from the screen
 *         (screen review 2026-12-08; error prevention). The card knows what is being removed; the
 *         screen owns the dialog. This carries the question between them.
 * Input:  [title] — "Remove Swift?"; [body] — what happens to the history; [confirmLabel] — the
 *         yes button, naming the action ("Remove", "Delete"); [event] — sent on yes.
 * Output: an immutable value. Changelog: 2026-12-08 — Created.
 */
internal data class RemovalQuestion(
    val title: String,
    val body: String,
    val confirmLabel: String,
    val event: VehiclesEvent,
)
