package com.aicfo.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The receipt's date field (screen review 2026-12-04; FR-OCR-004).
 * Why:    it replaced a typed ISO field, so the two things that must survive are that a person sees
 *         the date as they write it and that the low-confidence flag is still a word.
 * What:   a parsed date, an unparseable OCR value, and the flag.
 * Result: "4 Aug 2026" rather than "2026-08-04"; a bad read shown as read; the warning text.
 * Changelog: 2026-12-04 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class ReceiptDateFieldTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the date reads as a person writes it`() {
        show(iso = "2026-08-04", flagged = false)

        compose.onNodeWithText("4 Aug 2026").assertIsDisplayed()
    }

    @Test
    fun `a value that is not a date is shown as read, so it can be corrected`() {
        show(iso = "04/0B/2026", flagged = true)

        compose.onNodeWithText("04/0B/2026").assertIsDisplayed()
    }

    @Test
    fun `a doubtful date still says so in words`() {
        show(iso = "2026-08-04", flagged = true)

        compose.onNodeWithText(compose.activity.getString(R.string.receipt_low_confidence)).assertIsDisplayed()
    }

    /** Input: [iso] — the field's value; [flagged] — FR-OCR-004's marker. Output: the field. */
    private fun show(
        iso: String,
        flagged: Boolean,
    ) {
        compose.setContent { CfoTheme { ReceiptDateField(isoDate = iso, flagged = flagged, onDateChosen = {}) } }
    }
}
