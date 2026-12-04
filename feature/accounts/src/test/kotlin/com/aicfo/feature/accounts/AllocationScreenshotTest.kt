package com.aicfo.feature.accounts

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.AssetClass
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.investment.AllocationSlice
import com.aicfo.domain.engines.investment.AllocationUnavailable
import com.aicfo.domain.engines.investment.ConcentrationFlag
import com.aicfo.domain.engines.investment.ConcentrationKind
import com.aicfo.domain.engines.investment.PortfolioAllocation
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the portfolio allocation screen — light, dark and 200% font (ADR-0082).
 *
 * Why:  this screen is a chart plus a cited rule, and both are visual claims. The donut's slices
 *       must be legible in dark mode (a chart drawn in theme colours is the first thing to vanish
 *       on a dark surface), and the concentration flag must show the measured share, the threshold
 *       **and the rule id** — §29's governance clause is that a figure can be traced to the row
 *       that produced it, and a citation nobody can see is not a citation (P-02).
 * What: a flagged 75/25 split, and the two empty states that ask for different things.
 * Result: a visual diff fails the build when the chart, the legend or the citation move
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The fixtures are `AllocationScreenTest`'s, so both tests look at the same screen.
 */
class AllocationScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a 75/25 split over its gold cap. Output: records/verifies the baseline. */
    @Test
    fun flagged_light() {
        paparazzi.snapshot { Screen(flagged(), darkTheme = false) }
    }

    /** Input: the same split in dark mode. Output: proves the chart's slices survive a dark surface. */
    @Test
    fun flagged_dark() {
        paparazzi.snapshot { Screen(flagged(), darkTheme = true) }
    }

    /**
     * Input:  the same split at a 2x font scale.
     * Output: the accessibility case. The legend pairs a class with a share and an amount, and the
     *         flag's sentence is long — together they are the shape that clips.
     */
    @Test
    fun flagged_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(flagged(), darkTheme = false) }
    }

    /**
     * Input:  a portfolio with nothing in it.
     * Output: the invitation to invest, which must read differently from the unpriced case below —
     *         one asks for an account, the other for a price.
     */
    @Test
    fun noPositions_light() {
        paparazzi.snapshot { Screen(unavailable(AllocationUnavailable.NO_POSITIONS), darkTheme = false) }
    }

    /**
     * Input:  holdings with no prices.
     * Output: the screen that cannot split a portfolio it has no values for — and says so, rather
     *         than drawing an empty chart (P-03).
     */
    @Test
    fun nothingPriced_light() {
        paparazzi.snapshot { Screen(unavailable(AllocationUnavailable.NOTHING_PRICED), darkTheme = false) }
    }

    /**
     * A 75/25 equity-and-gold split whose gold is over its cap.
     * Result: the state. Input: none. Output: [AllocationUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun flagged(): AllocationUiState {
        val slices =
            listOf(
                slice(AssetClass.EQUITY, 7_50_000L, 7_500),
                slice(AssetClass.GOLD, 2_50_000L, 2_500),
            )
        return AllocationUiState(
            allocation =
                PortfolioAllocation(
                    total = slices.fold(Money.ZERO) { running, each -> running + each.value },
                    slices = slices,
                    flags =
                        listOf(
                            ConcentrationFlag(
                                kind = ConcentrationKind.ASSET_CLASS_CAP,
                                assetClass = AssetClass.GOLD,
                                holdingId = null,
                                name = "",
                                measuredBps = 2_500,
                                thresholdBps = 1_000,
                                value = Money(2_50_000L),
                                citation = RuleCitation("RULE-GOLD-CAP", "1.0"),
                            ),
                        ),
                    valuedCount = 3,
                    unvaluedCount = 2,
                    unavailable = null,
                    provenance = provenance(),
                ),
            isLoading = false,
        )
    }

    /** Result: a loaded state with nothing to split. Input: [reason]. Output: the state. */
    private fun unavailable(reason: AllocationUnavailable) =
        AllocationUiState(
            allocation =
                PortfolioAllocation(
                    total = Money.ZERO,
                    slices = emptyList(),
                    flags = emptyList(),
                    valuedCount = 0,
                    unvaluedCount = 0,
                    unavailable = reason,
                    provenance = provenance(),
                ),
            isLoading = false,
        )

    /** Result: one slice. Input: [assetClass]; [minor] paise; [shareBps]. Output: the slice. */
    private fun slice(
        assetClass: AssetClass,
        minor: Long,
        shareBps: Int,
    ) = AllocationSlice(assetClass, Money(minor), shareBps)

    /** Result: provenance citing the rule the flag fired from, as the engine always does. */
    private fun provenance() =
        EngineProvenance(
            engineId = "investment-xirr",
            engineVersion = "1.1",
            computedAtUtcMillis = 1L,
            evidence = listOf(RuleCitation("RULE-GOLD-CAP", "1.0")),
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `AllocationContent` scrolls and pads itself.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: AllocationUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                AllocationContent(uiState = uiState, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
