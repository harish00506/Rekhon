package com.aicfo.app

import com.aicfo.core.model.DateFormatter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

/**
 * Tests for [mirrorDefaultLocale] (screen review 2026-12-04).
 * Why:    the in-app language changed the words but not `Locale.getDefault()`, so dates stayed in
 *         the phone's language inside a Hindi sentence below Android 13.
 * What:   a chosen language, the return to the phone's, and a date formatted after each.
 * Result: the default locale and `DateFormatter.day` follow the choice.
 * Changelog: 2026-12-04 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class DefaultLocaleMirrorTest {
    private val original: Locale = Locale.getDefault()

    /** Output: the JVM default is restored, whatever a test set. */
    @After
    fun tearDown() {
        Locale.setDefault(original)
    }

    @Test
    fun `a chosen language becomes the default locale`() {
        mirrorDefaultLocale("hi")

        assertEquals("hi", Locale.getDefault().language)
    }

    @Test
    fun `a date then follows the chosen language`() {
        mirrorDefaultLocale("en")
        val english = DateFormatter.day("2026-10-11")
        mirrorDefaultLocale("hi")
        val hindi = DateFormatter.day("2026-10-11")

        assertEquals("11 Oct 2026", english)
        assertNotEquals(english, hindi)
    }

    @Test
    fun `following the phone again restores the phone's language`() {
        mirrorDefaultLocale("ta")

        val restored = mirrorDefaultLocale(null)

        assertEquals(restored, Locale.getDefault())
        assertNotEquals("ta", restored.language)
    }
}
