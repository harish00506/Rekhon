package com.aicfo.feature.transactions

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.TransactionFilter
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test

/**
 * The ledger's crowded pieces on the hardest screen: 320dp wide at a 200% font (§21.5, §21.6).
 *
 * Why:  each of these puts words of any length beside an amount or a button, which is what breaks
 *       first, and none was in a render: the selection bar, a proposed repeat and the detail sheet.
 * Result: a visual diff fails the build when a name pushes an amount or an action off the screen.
 * Changelog: 2026-12-27 — Created.
 */
class TransactionsLargeFontScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5.copy(screenWidth = NARROW_WIDTH, fontScale = LARGE_FONT_SCALE),
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: one of two rows selected, a filter on. Output: the count, all actions, the tick, the dot. */
    @Test
    fun selecting_narrow() {
        val rows =
            listOf("txn:1", "txn:2").map { id ->
                TransactionListItem.Row(
                    row = TransactionRow.Single(transaction { copy(id = id, merchant = LONG_PAYEE) }),
                    isSelected = id == "txn:1",
                )
            }
        val state =
            TransactionsUiState(
                isLoading = false,
                selection = setOf("txn:1"),
                filter = TransactionFilter(type = TransactionType.EXPENSE),
            )
        paparazzi.snapshot {
            Themed {
                TransactionsContent(
                    uiState = state,
                    items = flowOf(PagingData.from<TransactionListItem>(rows, LOADED)).collectAsLazyPagingItems(),
                )
            }
        }
    }

    /** Input: a repeat from a long payee. Output: its amount whole, both answers readable. */
    @Test
    fun repeat_narrow() {
        paparazzi.snapshot {
            Themed { SuggestionCard(series = series(merchant = LONG_PAYEE), onConfirm = {}, onDismiss = {}) }
        }
    }

    /** Input: a long payee and a large amount. Output: every label apart from its value. */
    @Test
    fun detail_narrow() {
        paparazzi.snapshot {
            Themed {
                TransactionDetailContent(
                    transaction = transaction { copy(merchant = LONG_PAYEE, amount = Money(-12_34_567_89L)) },
                    accountNames = emptyMap(),
                    onClose = {},
                )
            }
        }
    }

    /** Result: [content] on the light theme's surface. Input: [content]. Output: none. */
    @Composable
    private fun Themed(content: @Composable () -> Unit) {
        CfoTheme { Surface { content() } }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** 320dp at this device's 440dpi. */
        const val NARROW_WIDTH = 880

        const val LONG_PAYEE = "Bangalore Electricity Supply Company"
    }
}
