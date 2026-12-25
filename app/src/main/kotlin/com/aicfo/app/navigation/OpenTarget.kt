package com.aicfo.app.navigation

import com.aicfo.widget.CfoWidget

/**
 * The screens a notification or the home-screen widget may open (NTF-003, P-02).
 *
 * Why:  a notification that names a budget used to open whatever screen was last showing, and left
 *       the user to find the budget. `MainActivity` is exported, so any app can send it an intent:
 *       this closed list is what keeps that from reaching an arbitrary route.
 * What: one member per destination, each with the intent action that asks for it. An action rather
 *       than an extra, because Android treats two pending intents that differ only in their extras
 *       as the same one, and every notification would then open the last target written.
 * Result: a tap lands on the screen the message is about, after the lock.
 * Changelog: 2026-12-25 — Created.
 * Input:  [route] — the destination; [action] — the intent action. Output: the enum.
 */
enum class OpenTarget(
    val route: CfoRoute,
    val action: String,
) {
    /** The dashboard: the widget's safe-to-spend figure and the feed's crunch-day card. */
    HOME(CfoRoute.Dashboard, CfoWidget.ACTION_OPEN_HOME),

    /** The budgets, for a budget alert. */
    BUDGETS(CfoRoute.Budgets, "com.aicfo.app.action.OPEN_BUDGETS"),

    /** The accounts, for a card due date or a card near its limit. */
    ACCOUNTS(CfoRoute.Accounts, "com.aicfo.app.action.OPEN_ACCOUNTS"),

    /** The goals, for a goal falling behind. */
    GOALS(CfoRoute.Goals, "com.aicfo.app.action.OPEN_GOALS"),

    /** The things owned, for a renewal, a service or an item past its life. */
    OWNED(CfoRoute.Owned, "com.aicfo.app.action.OPEN_OWNED"),

    ;

    companion object {
        /**
         * The target an intent asks for.
         * Result: the match, or `null` for a launcher start and for any action not listed here.
         * Input:  [action] — the intent's action, or `null`. Output: [OpenTarget] or `null`.
         * Changelog: 2026-12-25 — Created.
         */
        fun fromAction(action: String?): OpenTarget? = entries.firstOrNull { it.action == action }
    }
}
