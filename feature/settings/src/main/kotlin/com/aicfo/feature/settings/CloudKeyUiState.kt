package com.aicfo.feature.settings

import com.aicfo.core.model.CloudKeyCheck

/**
 * The cloud assistant's key and call count, as the consents screen shows them (ADR-0088).
 *
 * Why:  the key field lives on the cloud-assistant consent card, because a consent with no key does
 *       nothing and a key with no consent sends nothing; seeing both together is what lets a user
 *       tell why the assistant is or is not asking Sarvam. The key itself is never held here once
 *       saved: only [saved] — a screen has no reason to show it back (P-01).
 * Result: an immutable value inside [ConsentsUiState]. Changelog: 2026-12-22 — Created.
 *
 * Input:  [saved] — whether a key is stored; [draft] — what is typed in the field, cleared on save;
 *         [invalid] — the last save was refused as not a key; [calls] — prompts ever sent (CHT-005);
 *         [checking] — a save is waiting for Sarvam; [check] — what Sarvam said about the last
 *         key saved on this visit, `null` before one is (ADR-0089).
 * Output: an immutable value.
 */
data class CloudKeyUiState(
    val saved: Boolean = false,
    val draft: String = "",
    val invalid: Boolean = false,
    val calls: Int = 0,
    val checking: Boolean = false,
    val check: CloudKeyCheck? = null,
)
