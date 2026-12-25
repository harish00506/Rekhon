package com.aicfo.feature.goals

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.common.Ok
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.goals.GoalEngineFactory
import com.aicfo.domain.engines.goals.GoalPlanInput
import com.aicfo.domain.engines.goals.GoalProjection
import com.aicfo.domain.engines.goals.GoalSpec
import com.aicfo.domain.engines.goals.GoalWaterfall
import com.aicfo.domain.engines.goals.GoalWaterfallEngineFactory
import com.aicfo.domain.engines.goals.GoalWaterfallInput
import com.aicfo.domain.engines.goals.SurplusBasis
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Screenshot tests for the goals list — light, dark and 200% font (ADR-0082; §15, §21.5).
 *
 * Why:  §15's answer to "will I get there?" is a required-monthly figure, an ETA and the working
 *       behind both, and issue 7.3 added the waterfall that divides one month's surplus between
 *       competing goals. That makes this the screen where **two engines' answers share a card**,
 *       and whether they read as one coherent plan or as two stacked tables is a judgement only a
 *       picture settles.
 * What: two goals with the surplus split between them, and the empty state.
 * Result: a visual diff fails the build when the goal card, the waterfall rows or the disclaimer
 *         move unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The projections and the split come from the real engines, as `GoalsFlowTest`'s do: a screenshot
 * of figures no engine produced is a screenshot of nothing (P-03).
 */
class GoalsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: two goals sharing one month's surplus. Output: records/verifies the baseline. */
    @Test
    fun planned_light() {
        paparazzi.snapshot { Screen(planned(), darkTheme = false) }
    }

    /** Input: the same plan in dark mode. Output: proves the progress bars are genuinely themed. */
    @Test
    fun planned_dark() {
        paparazzi.snapshot { Screen(planned(), darkTheme = true) }
    }

    /**
     * Input:  the same plan at a 2x font scale.
     * Output: the accessibility case §21.5 asks for. A goal card is a name, a target, an ETA, a
     *         required monthly and a citation — five lines that have to stay five lines.
     */
    @Test
    fun planned_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(planned(), darkTheme = false) }
    }

    /**
     * Input:  a user with no goals yet.
     * Output: the invitation to name one. A goals screen with nothing on it is the screen most
     *         likely to be mistaken for a failed read, so it has to say what it is.
     */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(GoalsUiState(isLoading = false), darkTheme = false) }
    }

    /**
     * Two goals with §36's surplus divided between them.
     * Result: the state. Input: none. Output: [GoalsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun planned(): GoalsUiState {
        val goals = listOf(trip(), laptop())
        return GoalsUiState(goals = goals, waterfall = waterfall(goals), isLoading = false)
    }

    /** ₹4,00,000 still to find by April 2028, against a ₹15,000 plan. */
    private fun trip(): GoalProjection =
        project(
            GoalSpec(
                id = "g1",
                name = "Kerala trip",
                target = Money(5_00_000_00),
                targetDate = LocalDate.parse("2028-04-30"),
                saved = Money(1_00_000_00),
                plannedMonthly = Money(15_000_00),
            ),
        )

    /** A second, smaller goal, so the surplus has two claims to divide between (issue 7.3). */
    private fun laptop(): GoalProjection =
        project(
            GoalSpec(
                id = "g2",
                name = "New laptop",
                target = Money(2_00_000_00),
                targetDate = LocalDate.parse("2027-06-30"),
                saved = Money(25_000_00),
                plannedMonthly = Money(8_000_00),
            ),
        )

    /** Result: a projection from the real engine. Input: [spec]. Output: [GoalProjection]. */
    private fun project(spec: GoalSpec): GoalProjection =
        ((GoalEngineFactory.create().plan(GoalPlanInput(goals = listOf(spec), today = TODAY))) as Ok)
            .value.goals.single()

    /**
     * Result: the real waterfall over [goals], never a hand-written split — a fixture that invented
     *         one would let the screen render a plan the engine would never produce.
     * Input:  [goals]. Output: [GoalWaterfall].
     */
    private fun waterfall(goals: List<GoalProjection>): GoalWaterfall =
        (
            GoalWaterfallEngineFactory.create().allocate(
                GoalWaterfallInput(
                    goals = goals,
                    monthlySurplus = Money(30_000_00),
                    surplusBasis = SurplusBasis.OBSERVED_MEDIAN,
                    emergencyTopUpMonthly = Money.ZERO,
                    claimedBeforeGoals = Money.ZERO,
                    grossSurplus = null,
                    emergencyRunwayMonthsBps = 90_000,
                    today = TODAY,
                ),
            ) as Ok
        ).value

    /** A goal being typed (screen scan 2026-12-25: no editor had a picture). */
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

    /** Result: the editor open on a goal. Input: none. Output: [GoalsUiState]. */
    private fun editing(): GoalsUiState =
        GoalsUiState(
            isLoading = false,
            editor =
                GoalEditorState(
                    name = "Kerala trip",
                    target = "500000",
                    targetDate = "2028-04-30",
                    saved = "100000",
                    plannedMonthly = "15000",
                ),
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `GoalsContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: GoalsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                GoalsContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** A fixed day, so every ETA in the baselines is reproducible (TIM-001). */
        val TODAY: LocalDate = LocalDate.parse("2026-08-30")
    }
}
