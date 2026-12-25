package com.aicfo.feature.transactions

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import org.junit.Rule
import org.junit.Test

/**
 * Baselines for the edit sheet in light, dark and 200% font (FR-TXN-005; screen-design skill).
 * Why:  the sheet holds a text field, a meaning line, tabs and a tile grid; the large-font case is
 *       where a fixed height would clip the meaning line, which is the line the sheet exists for.
 * Result: a change to the sheet's layout shows up as a baseline diff in `verifyPaparazziDebug`.
 * Changelog: 2026-12-20 — Created. Demo data only.
 *            2026-12-20 — With a recharge plan typed in.
 * Input: none. Output: PNG baselines.
 */
class EditTransactionScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** The sheet mid-edit: renamed, a changed type, three other rows reached. */
    @Test
    fun editing_light() {
        paparazzi.snapshot { Sheet(darkTheme = false) }
    }

    /** The same in dark mode. */
    @Test
    fun editing_dark() {
        paparazzi.snapshot { Sheet(darkTheme = true) }
    }

    /** The same at 200% font. */
    @Test
    fun editing_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Sheet(darkTheme = false) }
    }

    /** Result: the sheet's content in the chosen theme. Input: [darkTheme]. Output: none. */
    @Composable
    private fun Sheet(darkTheme: Boolean) {
        CfoTheme(darkTheme = darkTheme) {
            Surface { EditTransactionContent(uiState = STATE, onEvent = {}) }
        }
    }

    private companion object {
        const val LARGE_FONT_SCALE = 2.0f

        val STATE =
            EditTransactionUiState(
                transaction =
                    Transaction(
                        id = "txn:demo",
                        accountId = "account:demo",
                        amount = Money(-199_00L),
                        occurredAtUtcMillis = 1_786_082_400_000L,
                        bookedOn = "2026-11-25",
                        categoryId = null,
                        merchant = "playstore@ybl",
                        note = null,
                        source = TransactionSource.SMS,
                        type = TransactionType.EXPENSE,
                    ),
                name = "Claude",
                categoryId = "category:subs",
                type = TransactionType.EXPENSE,
                categories =
                    listOf(
                        Category("category:subs", "Subscriptions", CategoryNature.WANT),
                        Category("category:mobile", "Mobile recharge", CategoryNature.NEED),
                        Category("category:dining", "Dining out", CategoryNature.WANT),
                    ),
                sameNameCount = 4,
                plan = "Unlimited 28d",
                amountText = "199",
                bookedOn = "2026-11-25",
            )
    }
}
