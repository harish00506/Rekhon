package com.aicfo.feature.transactions

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.recurring.RecurringSeries
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the transaction ledger — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this is the screen a user opens most, and the one where FR-TXN-007's day grouping has to
 *       read at a glance: a day header carrying the day's **net** total, rows beneath it, and a
 *       collapsed transfer that must not look like a double entry. Those are visual relationships —
 *       indentation, weight, sign colour — and nothing but a render checks them.
 * What: a populated two-day ledger including a transfer, and the empty state.
 * Result: a visual diff fails the build when the row, the day header or the empty state move
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The rows arrive as `PagingData`, exactly as the screen collects them in the app — seeding them
 * onto the state would exercise a screen this app does not have (issue 3.6).
 */
class TransactionsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a two-day ledger with a transfer in it. Output: records/verifies the baseline. */
    @Test
    fun loaded_light() {
        paparazzi.snapshot { Screen(ledger(), darkTheme = false) }
    }

    /**
     * Input:  the same ledger in dark mode.
     * Output: the render that matters here — money in and money out are told apart by sign *and*
     *         colour, and a colour that collapses on a dark surface leaves only the sign.
     */
    @Test
    fun loaded_dark() {
        paparazzi.snapshot { Screen(ledger(), darkTheme = true) }
    }

    /**
     * Input:  the same ledger at a 2x font scale.
     * Output: the accessibility case §21.5 asks for. A row is a merchant, a category and an amount
     *         on one line, which is the shape that truncates first.
     */
    @Test
    fun loaded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(ledger(), darkTheme = false) }
    }

    /**
     * Input:  the ledger with three proposed repeats. Output: they take one line, and the user's own
     * transactions still start on the first screen. Changelog: 2026-12-24 — Created.
     */
    @Test
    fun repeats_light() {
        val proposals = listOf("Netflix", "Jio", "Electricity board").map { series(merchant = it) }
        paparazzi.snapshot { Screen(ledger(), darkTheme = false, suggestions = proposals) }
    }

    /**
     * Input:  a ledger with nothing in it.
     * Output: the state a user meets immediately after onboarding, before their first entry. It
     *         must invite the first transaction rather than look like a list that failed to load.
     */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(emptyList(), darkTheme = false) }
    }

    /**
     * Two days of ordinary movement, one of them holding a collapsed transfer.
     *
     * Why:    the transfer is the row worth freezing. Its legs are −X and +X, so the day's header
     *         total must not move — a render that showed the transfer adding to the day would be
     *         contradicting the header directly above it.
     * Result: the paged rows. Input: none. Output: the list.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun ledger(): List<TransactionListItem> {
        val groceries =
            transaction {
                copy(
                    id = "txn:1",
                    amount = Money(-2_450_00L),
                    merchant = "Big Bazaar",
                    bookedOn = "2026-08-02",
                    categoryId = "local:category:groceries",
                )
            }
        val salary =
            transaction {
                copy(
                    id = "txn:2",
                    amount = Money(95_000_00L),
                    merchant = "Acme Payroll",
                    bookedOn = "2026-08-02",
                    type = TransactionType.INCOME,
                )
            }
        val coffee =
            transaction {
                copy(
                    id = "txn:3",
                    amount = Money(-320_00L),
                    merchant = "Third Wave Coffee",
                    bookedOn = "2026-08-01",
                    categoryId = "local:category:dining",
                )
            }
        return listOf(
            TransactionListItem.DayHeader(isoDate = "2026-08-02", total = groceries.amount + salary.amount),
            TransactionListItem.Row(TransactionRow.Single(groceries)),
            TransactionListItem.Row(TransactionRow.Single(salary)),
            TransactionListItem.DayHeader(isoDate = "2026-08-01", total = coffee.amount),
            TransactionListItem.Row(TransactionRow.Single(coffee)),
        )
    }

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `TransactionsContent` applies its own (ADR-0066 §3). The
     *         rows are collected from a single-page `PagingData`, Paging's synchronous constructor.
     * Result: the composition. Input: [items]; [darkTheme]; [suggestions]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        items: List<TransactionListItem>,
        darkTheme: Boolean,
        suggestions: List<RecurringSeries> = emptyList(),
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                TransactionsContent(
                    uiState =
                        TransactionsUiState(isLoading = false, suggestions = suggestions, categories = CATEGORIES),
                    items = flowOf(PagingData.from(items, LOADED)).collectAsLazyPagingItems(),
                    onEvent = {},
                )
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** The categories the ledger's rows belong to. */
        val CATEGORIES =
            listOf(
                Category("local:category:groceries", "Groceries", CategoryNature.NEED),
                Category("local:category:dining", "Eating out", CategoryNature.WANT),
            )
    }
}
