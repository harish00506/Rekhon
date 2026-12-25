package com.aicfo.widget

import android.content.ComponentName
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What a widget tap asks the app for.
 * Why:    a plain launcher intent only brings a running app forward on its last screen.
 * What:   the action, the component and flags, and the missing-launcher case.
 * Result: the tap always asks for the dashboard. Changelog: 2026-12-25 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class OpenHomeIntentTest {
    @Test
    fun `the tap asks the running app for home`() {
        val launcher = ComponentName("com.aicfo.app", "com.aicfo.app.MainActivity")

        val intent = openHomeIntent(Intent(Intent.ACTION_MAIN).setComponent(launcher))

        assertEquals(CfoWidget.ACTION_OPEN_HOME, intent.action)
        assertEquals(launcher, intent.component)
        val expected = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        assertEquals(expected, intent.flags and expected)
    }

    @Test
    fun `without a launcher the tap does nothing`() {
        assertNull(openHomeIntent(null).action)
    }
}
