package com.aicfo.feature.advisor

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for §40.2's simulators — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  every answer here is a **comparison**, so the screen has to show both sides and the gap
 *       between them; a verdict on its own would be the black box P-02 forbids. And the screen
 *       looks like a payment screen while being arithmetic, which is why P-07's "nothing has been
 *       paid or moved" line sits at the bottom. Both are claims about what reaches the eye.
 * What: the prepay-versus-invest answer, the payoff-order answer, and the empty state a user with
 *       no debts meets.
 * Result: a visual diff fails the build when either comparison's layout, the evidence line or the
 *         framing move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *            2026-12-27 — Several loans on a narrow phone at 200% font.
 *
 * The fixtures are `FakeSimulatorRepository`'s, the ones `SimulatorsScreenTest` asserts against.
 */
class SimulatorsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: the prepay-versus-invest comparison. Output: records/verifies the baseline. */
    @Test
    fun prepay_light() {
        paparazzi.snapshot { Screen(prepay(), darkTheme = false) }
    }

    /**
     * Input:  the same comparison in dark mode.
     * Output: proves the two sides stay distinguishable — the whole screen is a pair of figures
     *         with a gap between them, and a pair that reads as one block says nothing.
     */
    @Test
    fun prepay_dark() {
        paparazzi.snapshot { Screen(prepay(), darkTheme = true) }
    }

    /**
     * Input:  the same comparison at a 2x font scale.
     * Output: the accessibility case. Each side is a sentence carrying two amounts and a duration,
     *         which is where the advisor's chip once broke a word in half (ADR-0066).
     */
    @Test
    fun prepay_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(prepay(), darkTheme = false) }
    }

    /**
     * Input:  the debt-payoff order comparison.
     * Output: the second simulator — dearest-first against smallest-first, with what the cheaper
     *         order is actually worth. A user choosing the slower order deliberately is P-07
     *         working as intended, which is only possible if both orders are on screen.
     */
    @Test
    fun payoff_light() {
        paparazzi.snapshot {
            Screen(
                SimulatorsUiState(debts = FakeSimulatorRepository.DEBTS, payoff = FakeSimulatorRepository.PAYOFF),
                darkTheme = false,
            )
        }
    }

    /**
     * Input:  a user with no debts at all.
     * Output: the honest empty state — both buttons dead, and a sentence saying why, rather than a
     *         simulator offering to compare nothing (P-03).
     */
    @Test
    fun noDebts_light() {
        paparazzi.snapshot { Screen(SimulatorsUiState(debts = emptyList()), darkTheme = false) }
    }

    /**
     * Input:  three loans on a 320dp phone at a 2x font scale.
     * Output: every loan can be chosen. On one line the later chips are squeezed or fall off the edge.
     */
    @Test
    fun loans_narrowLargeFont() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(screenWidth = NARROW_WIDTH_PX, fontScale = LARGE_FONT_SCALE),
        )
        val loan = FakeSimulatorRepository.DEBTS.first { it.isLoan }
        val loans =
            listOf(
                loan,
                loan.copy(accountId = "account:car", name = "Car loan"),
                loan.copy(accountId = "account:study", name = "Education loan"),
            )
        paparazzi.snapshot { Screen(SimulatorsUiState(debts = loans, selectedAccountId = "account:car"), false) }
    }

    /** Result: the prepay comparison as the repository returns it. Output: [SimulatorsUiState]. */
    private fun prepay(): SimulatorsUiState =
        SimulatorsUiState(debts = FakeSimulatorRepository.DEBTS, prepay = FakeSimulatorRepository.PREPAY)

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `SimulatorsContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: SimulatorsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                SimulatorsContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** 320dp at the Pixel 5's 440dpi: the narrowest phone the layout has to hold on. */
        const val NARROW_WIDTH_PX = 880
    }
}
