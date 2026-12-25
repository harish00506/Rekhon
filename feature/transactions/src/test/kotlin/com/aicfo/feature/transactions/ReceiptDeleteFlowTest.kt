package com.aicfo.feature.transactions

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

/**
 * A receipt photo is erased only after a second, informed tap (FR-OCR-005; ADR-0091).
 *
 * Why:  the encrypted file is destroyed at once, so no Undo is possible and one stray tap lost it.
 * What: the question, Cancel, and Delete.
 * Result: the erase event cannot fire on the first tap.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class ReceiptDeleteFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<TransactionsEvent>()

    /** Input: a tap on Delete, then Cancel. Output: asserts nothing was erased and the question goes. */
    @Test
    fun `cancelling keeps the photo`() {
        askToDelete()
        assertTrue("the first tap only asks", events.isEmpty())

        compose.onNodeWithText(text(R.string.receipt_cancel)).performClick()

        assertTrue(events.isEmpty())
        compose.onNodeWithText(text(R.string.transactions_receipt_delete_body)).assertDoesNotExist()
    }

    /** Input: a tap on Delete, then the confirmation. Output: asserts the erase event for this photo. */
    @Test
    fun `confirming erases the photo`() {
        askToDelete()

        compose.onNodeWithText(text(R.string.transactions_receipt_delete_confirm)).performClick()

        assertEquals(listOf<TransactionsEvent>(TransactionsEvent.ReceiptDeleted("att:1")), events)
    }

    /** Opens a detail with a photo and taps its delete button. Input/Output: none. */
    private fun askToDelete() {
        compose.setContent {
            CfoTheme {
                TransactionDetailContent(
                    transaction = transaction(),
                    accountNames = emptyMap(),
                    receipt = ReceiptImage("att:1", onePixelJpeg()),
                    onEvent = { events += it },
                    onClose = {},
                )
            }
        }
        compose.onNodeWithText(text(R.string.transactions_detail_receipt_delete)).performClick()
    }

    /** Result: a decodable image, small enough to build in the test. Input: none. Output: its bytes. */
    private fun onePixelJpeg(): ByteArray =
        ByteArrayOutputStream().use { out ->
            Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }

    /** Result: a string from this module's resources. Input: [id]. Output: the resolved text. */
    private fun text(id: Int): String = compose.activity.getString(id)
}
