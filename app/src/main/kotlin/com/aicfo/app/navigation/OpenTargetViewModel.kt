package com.aicfo.app.navigation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the screen a notification or widget tap asked for until the graph can show it.
 *
 * Why:  the tap arrives at the activity, but the graph exists only after the PIN (SEC-002). The
 *       request has to wait there, and to survive the activity being recreated on the lock screen.
 *       It is separate from `MainViewModel`, which opens the encrypted database.
 * What: one pending [OpenTarget], set by the activity and cleared by [OpenRequestedScreen].
 * Result: a tap while locked still opens its screen after the unlock.
 * Changelog: 2026-12-25 — Created.
 */
class OpenTargetViewModel : ViewModel() {
    private val _target = MutableStateFlow<OpenTarget?>(null)

    /** The waiting request, or `null`. Input: none. Output: `StateFlow<OpenTarget?>`. */
    val target: StateFlow<OpenTarget?> = _target.asStateFlow()

    /**
     * Records what an intent asks for.
     * Result: the target waits; an intent that names none leaves an earlier request alone.
     * Input:  [action] — the intent's action. Output: none. Changelog: 2026-12-25 — Created.
     */
    fun request(action: String?) {
        OpenTarget.fromAction(action)?.let { _target.value = it }
    }

    /**
     * Marks a request as done.
     * Result: cleared, unless a newer request has replaced it.
     * Input:  [target] — the one that was opened. Output: none. Changelog: 2026-12-25 — Created.
     */
    fun opened(target: OpenTarget) {
        _target.compareAndSet(target, null)
    }
}
