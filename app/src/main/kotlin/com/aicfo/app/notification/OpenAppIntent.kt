package com.aicfo.app.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.aicfo.app.MainActivity
import com.aicfo.app.navigation.OpenTarget

/**
 * The tap target of every notification this app posts (P-02, NTF-003).
 *
 * Why:  a notification that states a figure has to lead to the screen where the user can see how it
 *       was reached. One definition, because three notifiers each held a copy. `CLEAR_TOP` with
 *       `SINGLE_TOP` lands in the app the user already has rather than in a second copy of it.
 * Result: the pending intent; each target has its own, because its action differs.
 * Changelog: 2026-12-25 — Created from the notifiers' three copies; it now names a screen.
 * Input:  the receiver — the screen to open; [context]. Output: [PendingIntent].
 */
internal fun OpenTarget.pendingIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .setAction(action)
            .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
