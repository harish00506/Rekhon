package com.aicfo.feature.budgets

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.budget.BudgetAlertBand
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the budgets screen — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  every row here is a bar with four figures behind it (budgeted, spent, safe pace, projected
 *       end of month), and the bar is the part a user actually reads. Whether an exceeded envelope
 *       *looks* exceeded is a colour-and-contrast question, which no state test can answer and
 *       which dark mode can quietly break. This screen also stacks the alert banner, the review
 *       card and the suggestion card above the list, so it is the module's worst case for height —
 *       the FlowRow lesson ADR-0066 records came from exactly this shape on a sibling screen.
 * What: a planned month with a warning and an exceeded envelope, a month with suggestions and no
 *       budgets yet, and the empty state.
 * Result: a visual diff fails the build when the bars, the bands or the cards move unintentionally,
 *         and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The fixtures are the module's own `budgetRow`/`alertRow`/`suggestionRow` builders, so this test
 * and the flow test render the same screen.
 */
class BudgetsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a planned month mid-flight. Output: records/verifies the baseline. */
    @Test
    fun planned_light() {
        paparazzi.snapshot { Screen(planned(), darkTheme = false) }
    }

    /**
     * Input:  the same month in dark mode.
     * Output: the render this screen needs most — an exceeded band is a colour, and a band that
     *         reads as a warning in light mode and as ordinary text in dark is a budget the user
     *         does not know they have blown.
     */
    @Test
    fun planned_dark() {
        paparazzi.snapshot { Screen(planned(), darkTheme = true) }
    }

    /**
     * Input:  the same month at a 2x font scale.
     * Output: the accessibility case §21.5 asks for. Each row carries a category, two amounts and a
     *         pace line; the banner above them carries a sentence.
     */
    @Test
    fun planned_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(planned(), darkTheme = false) }
    }

    /**
     * Input:  a month with proposals and nothing planned yet (FR-BUD-002).
     * Output: the suggestion card, which is where a budget actually starts: the engine proposes a
     *         figure from the user's own median spend and says so, and the user decides (P-07).
     */
    @Test
    fun suggested_light() {
        paparazzi.snapshot { Screen(suggested(), darkTheme = false) }
    }

    /** The same at 200% font: the picture beside the name must not squeeze it (2026-12-27). */
    @Test
    fun suggested_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(suggested(), darkTheme = false) }
    }

    /** Result: two proposals and nothing planned. Input: none. Output: [BudgetsUiState]. */
    private fun suggested(): BudgetsUiState =
        BudgetsUiState(
            isLoading = false,
            suggestions =
                listOf(
                    suggestionRow(),
                    suggestionRow(name = "Dining out", amount = Money(3_50_000L)),
                ),
        )

    /** Input: a user who has neither budgets nor history. Output: the empty invitation. */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(BudgetsUiState(isLoading = false), darkTheme = false) }
    }

    /**
     * A planned month with one envelope warned and one exceeded.
     *
     * Why:    the two bands are the screen's whole point, and rendering only one of them would
     *         leave the more alarming picture unchecked. The amounts are the fixture's defaults so
     *         the baseline does not move when an unrelated test changes its own figures.
     * Result: the state. Input: none. Output: [BudgetsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun planned(): BudgetsUiState =
        BudgetsUiState(
            isLoading = false,
            budgets =
                listOf(
                    budgetRow(),
                    budgetRow(
                        id = "budget:2",
                        name = "Dining out",
                        budgeted = Money(4_00_000L),
                        spent = Money(4_60_000L),
                        safePace = Money(2_00_000L),
                        projected = Money(6_20_000L),
                    ),
                    budgetRow(
                        id = "budget:3",
                        name = "Fuel",
                        budgeted = Money(6_00_000L),
                        spent = Money(1_80_000L),
                        safePace = Money(3_00_000L),
                        projected = Money(3_60_000L),
                    ),
                ),
            alerts =
                listOf(
                    alertRow(),
                    alertRow(
                        name = "Dining out",
                        band = BudgetAlertBand.EXCEEDED,
                        usedBps = 11_500,
                        budgeted = Money(4_00_000L),
                        spent = Money(4_60_000L),
                    ),
                ),
        )

    /** A limit being typed (screen scan 2026-12-25: no editor had a picture). */
    @Test
    fun editing_light() {
        paparazzi.snapshot { Screen(editing(), darkTheme = false) }
    }

    /** The same at 200% font. */
    @Test
    fun editing_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(editing(), darkTheme = false) }
    }

    /** Result: the editor open on Groceries. Input: none. Output: [BudgetsUiState]. */
    private fun editing(): BudgetsUiState =
        BudgetsUiState(isLoading = false, editing = BudgetEditorState("c:1", "Groceries", amountText = "150000"))

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `BudgetsContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: BudgetsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                BudgetsContent(uiState = uiState, onEvent = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
