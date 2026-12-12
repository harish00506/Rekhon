package com.aicfo.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The app runs in portrait only (2026-12-12, user decision).
 *
 * Why:  every screen is designed and screenshot-tested at phone portrait, and the lock is one
 *       attribute in a manifest — the kind of line a merge or a manifest tidy-up drops without any
 *       test noticing, after which the app silently starts rotating.
 * What: reads `MainActivity`'s declared orientation from the merged manifest, as the system will.
 * Result: removing or changing `android:screenOrientation` fails here.
 * Changelog: 2026-12-12 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class PortraitOnlyTest {
    @Test
    fun `the one activity that hosts every screen is locked to portrait`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info =
            context.packageManager.getActivityInfo(
                ComponentName(context, MainActivity::class.java),
                PackageManager.GET_META_DATA,
            )

        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, info.screenOrientation)
    }
}
