package com.aicfo.feature.dashboard

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for §36's order of operations — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this screen is the app's answer to "what should the next rupee do?", and the answer is only
 *       trustworthy because the **whole waterfall** is on screen: eight stages, each with its
 *       status, the reason it is where it is, and the rule that put it there (P-02). A layout that
 *       lets the stages below the fold look like a different list, or that drops a status colour in
 *       dark mode, turns a shown-working answer back into a verdict.
 * What: a household whose buffer comes first with a card behind it, and one past every gate with a
 *       grey-zone choice at the top — the two shapes the engine produces.
 * Result: a visual diff fails the build when the stage rows, their statuses or the disclaimer move
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * Every ranking comes from the real engine through the module's own `rank(...)` fixture — a
 * screenshot of a waterfall the engine would never produce is a screenshot of nothing (P-03).
 */
class OrderOfOperationsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a household with a thin buffer and a 36% card. Output: records/verifies the baseline. */
    @Test
    fun cardDebt_light() {
        paparazzi.snapshot { Screen(state(rank(cardDebtInput())), darkTheme = false) }
    }

    /**
     * Input:  the same ranking in dark mode.
     * Output: proves each stage's status is genuinely themed — "done", "next" and "blocked" are
     *         told apart by colour as much as by words.
     */
    @Test
    fun cardDebt_dark() {
        paparazzi.snapshot { Screen(state(rank(cardDebtInput())), darkTheme = true) }
    }

    /**
     * Input:  the same ranking at a 2x font scale.
     * Output: the accessibility case §21.5 asks for. Each stage is a title, a status chip, a reason
     *         sentence and a rule id — the densest repeated block in the app.
     */
    @Test
    fun cardDebt_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(state(rank(cardDebtInput())), darkTheme = false) }
    }

    /**
     * Input:  a household past every gate, with a grey-zone car loan.
     * Output: the other shape §36 produces — the top action is a *choice* rather than an
     *         instruction, and a loan defers to the simulator instead of being ranked. P-07 lives
     *         or dies on that reading.
     */
    @Test
    fun idleHousehold_light() {
        paparazzi.snapshot { Screen(state(rank(idleHouseholdInput())), darkTheme = false) }
    }

    /** Result: a loaded state around [ranking]. Output: [OrderOfOperationsUiState]. */
    private fun state(ranking: com.aicfo.domain.engines.orderofoperations.OrderOfOperations) =
        OrderOfOperationsUiState(ranking = ranking, isLoading = false)

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `OrderOfOperationsContent` scrolls and pads itself.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: OrderOfOperationsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                OrderOfOperationsContent(
                    uiState = uiState,
                    onEvent = {},
                    actions =
                        OrderOfOperationsActions(
                            onDone = {},
                            onOpenGoals = {},
                            onOpenEmergencyFund = {},
                            onOpenAccounts = {},
                        ),
                )
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
