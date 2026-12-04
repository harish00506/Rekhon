package com.aicfo.feature.transactions

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the receipt review — light, dark and 200% font (ADR-0082; §21.5, FR-OCR).
 *
 * Why:  FR-OCR-003 reads a total, a date and a merchant off a photograph, and the whole safety of
 *       that feature is that the user **reviews** what was read before it is saved. A field the
 *       scanner was unsure about is marked so the eye goes to it first, and FR-OCR-006's duplicate
 *       warning has to be impossible to miss. Both are visual, and neither has any other guard.
 * What: a scanned receipt on the review step, and the same receipt when it looks like one already
 *       in the ledger.
 * Result: a visual diff fails the build when the flagged fields or the duplicate warning move
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 */
class ReceiptReviewScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a scanned receipt awaiting review. Output: records/verifies the baseline. */
    @Test
    fun review_light() {
        paparazzi.snapshot { Screen(review(), darkTheme = false) }
    }

    /** Input: the same review in dark mode. Output: proves the flagged-field treatment survives it. */
    @Test
    fun review_dark() {
        paparazzi.snapshot { Screen(review(), darkTheme = true) }
    }

    /** Input: the same review at a 2x font scale. Output: the accessibility case §21.5 asks for. */
    @Test
    fun review_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(review(), darkTheme = false) }
    }

    /**
     * Input:  a receipt that matches a transaction already in the ledger (FR-OCR-006).
     * Output: the duplicate warning with the matching row beneath it, which is the only thing
     *         standing between a scanned receipt and a double entry.
     */
    @Test
    fun duplicate_light() {
        paparazzi.snapshot { Screen(review().copy(duplicates = listOf(existing())), darkTheme = false) }
    }

    /**
     * A scanned receipt whose total the scanner was sure of and whose date it was not.
     * Result: the state. Input: none. Output: [ReceiptReviewUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun review(): ReceiptReviewUiState =
        ReceiptReviewUiState(
            stage = ReceiptStage.REVIEW,
            accounts = listOf(account()),
            selectedAccountId = "account:1",
            amountText = "365.80",
            dateText = "2026-08-04",
            dateFlagged = true,
            merchantText = "Big Bazaar",
            // The GST line the scan read (FR-OCR-003). Both halves, because ADR-0077's fix was that
            // the screen had shown this figure as text since 3.8 while the parsed `Money` stopped
            // there — rendering one without the other would be a picture of the bug.
            taxText = "₹16.50",
            tax = Money(16_50L),
        )

    /** Result: the row FR-OCR-006 would offer as a merge. Output: [Transaction]. */
    private fun existing(): Transaction =
        Transaction(
            id = "txn:existing",
            accountId = "account:1",
            amount = Money(-365_80L),
            occurredAtUtcMillis = 0L,
            bookedOn = "2026-08-04",
            categoryId = null,
            merchant = "Big Bazaar",
            note = null,
            source = TransactionSource.MANUAL,
            type = TransactionType.EXPENSE,
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `ReceiptReviewContent` applies its own (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: ReceiptReviewUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                ReceiptReviewContent(
                    uiState = uiState,
                    onEvent = {},
                    onTakePhoto = {},
                    onChoosePhoto = {},
                    onCancel = {},
                )
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
