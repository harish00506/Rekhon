package com.aicfo.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the emergency fund covers before the user chooses (ADR-0094).
 * Why:  the user picked these defaults; one that flipped would move every target without a word.
 * Changelog: 2026-12-29 — Created.
 */
class EmergencyCoverChoiceTest {
    /** Output: bills keep charging without an income, so they count; wants and investments pause. */
    @Test
    fun `bills are covered unless the user says otherwise, wants and investments are not`() {
        val choice = EmergencyCoverChoice()

        assertTrue(choice.subscriptions)
        assertFalse(choice.wants)
        assertFalse(choice.investments)
    }
}
