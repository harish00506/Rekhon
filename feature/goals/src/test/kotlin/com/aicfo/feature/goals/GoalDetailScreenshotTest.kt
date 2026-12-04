package com.aicfo.feature.goals

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.common.Ok
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.GoalContribution
import com.aicfo.domain.engines.goals.GoalEngineFactory
import com.aicfo.domain.engines.goals.GoalPlanInput
import com.aicfo.domain.engines.goals.GoalProjection
import com.aicfo.domain.engines.goals.GoalSpec
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Screenshot tests for one goal's detail — light, dark and 200% font (ADR-0082; §15, §21.5).
 *
 * Why:  issue 7.4's whole subject is on this screen: progress the user *typed* versus progress the
 *       ledger can *evidence*, and the warning when the two disagree. That distinction is carried
 *       by a split bar and a sentence beneath it — if the two halves are not visually distinct, the
 *       screen says nothing it was built to say, and no assertion about either figure would notice.
 * What: a goal whose saved amount is only a third evidenced, with its linked movements listed.
 * Result: a visual diff fails the build when the split bar, the ghost warning or the contribution
 *         rows move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The projection comes from the real engine, as `GoalDetailFlowTest`'s does.
 */
class GoalDetailScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a part-evidenced goal with two linked movements. Output: records/verifies the baseline. */
    @Test
    fun partlyEvidenced_light() {
        paparazzi.snapshot { Screen(partlyEvidenced(), darkTheme = false) }
    }

    /**
     * Input:  the same goal in dark mode.
     * Output: the render that matters here — the evidenced and unevidenced halves of the bar are
     *         two colours, and two colours that collapse into one on a dark surface erase the only
     *         thing this screen adds over the list.
     */
    @Test
    fun partlyEvidenced_dark() {
        paparazzi.snapshot { Screen(partlyEvidenced(), darkTheme = true) }
    }

    /** Input: the same goal at a 2x font scale. Output: the accessibility case §21.5 asks for. */
    @Test
    fun partlyEvidenced_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(partlyEvidenced(), darkTheme = false) }
    }

    /**
     * Input:  a goal with nothing linked at all — every profile on the day 7.4 shipped.
     * Output: the warning in its strongest form, where all of the progress is the user's word and
     *         none of it is the ledger's.
     */
    @Test
    fun ghostOnly_light() {
        paparazzi.snapshot {
            Screen(
                GoalDetailUiState(
                    goal = project(saved = Money(1_50_000_00), evidenced = Money.ZERO),
                    isLoading = false,
                ),
                darkTheme = false,
            )
        }
    }

    /**
     * ₹1,50,000 of progress, a third of it linked to real movements.
     * Result: the state. Input: none. Output: [GoalDetailUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun partlyEvidenced(): GoalDetailUiState =
        GoalDetailUiState(
            goal = project(saved = Money(1_50_000_00), evidenced = Money(50_000_00)),
            contributions =
                listOf(
                    contribution("txn:1", Money(25_000_00)),
                    contribution("txn:2", Money(25_000_00)),
                ),
            isLoading = false,
        )

    /** Result: a projection from the real engine. Input: [saved]; [evidenced]. Output: the projection. */
    private fun project(
        saved: Money,
        evidenced: Money,
    ): GoalProjection =
        (
            GoalEngineFactory.create().plan(
                GoalPlanInput(
                    goals =
                        listOf(
                            GoalSpec(
                                id = "g1",
                                name = "Kerala trip",
                                target = Money(5_00_000_00),
                                targetDate = LocalDate.parse("2028-04-30"),
                                saved = saved,
                                plannedMonthly = Money(15_000_00),
                                savedEvidenced = evidenced,
                            ),
                        ),
                    today = TODAY,
                ),
            ) as Ok
        ).value.goals.single()

    /** Result: one linked movement. Input: [id]; [amount]. Output: [GoalContribution]. */
    private fun contribution(
        id: String,
        amount: Money,
    ) = GoalContribution(transaction = transaction(id), amount = amount, linkedAtUtcMillis = 0L)

    /** Result: one movement, stored negative as an outflow is (MNY-001). Input: [id]. */
    private fun transaction(id: String) =
        Transaction(
            id = id,
            accountId = "acct:1",
            amount = Money(-25_000_00),
            occurredAtUtcMillis = 0L,
            bookedOn = "2026-08-01",
            categoryId = null,
            merchant = "Goal transfer",
            note = null,
            source = TransactionSource.MANUAL,
            type = TransactionType.EXPENSE,
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `GoalDetailContent` scrolls and pads itself.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: GoalDetailUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                GoalDetailContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** A fixed day, so the ETA in the baselines is reproducible (TIM-001). */
        val TODAY: LocalDate = LocalDate.parse("2026-08-30")
    }
}
