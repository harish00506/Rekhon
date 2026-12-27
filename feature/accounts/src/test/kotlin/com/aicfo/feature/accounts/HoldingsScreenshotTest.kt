package com.aicfo.feature.accounts

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.common.Ok
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.AssetClass
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.Quantity
import com.aicfo.data.repository.PricedHolding
import com.aicfo.domain.engines.investment.HoldingPerformance
import com.aicfo.domain.engines.investment.InvestmentEngineFactory
import com.aicfo.domain.engines.investment.PriceFreshnessInput
import com.aicfo.domain.engines.investment.XirrUnavailable
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Screenshot tests for one account's holdings — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this is the densest numeric screen in the app after the advisor: every row carries a value,
 *       a gain, a money-weighted return and a price age, and §11.1's disclaimer has to stay visible
 *       beneath them all (P-07). Two of those are claims only a picture settles — that an unpriced
 *       holding reads as "not valued yet" rather than as a total loss (P-03), and that the
 *       disclaimer is still on screen after the rows above it grew.
 * What: a priced holding and an unpriced one together, in the three configurations §21.5 asks for.
 * Result: a visual diff fails the build when the row's layout, the rate's rendering or the footer
 *         move unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *            2026-12-27 — A refused holding.
 *
 * The fixtures are `HoldingsScreenTest`'s, deliberately: the two tests should be looking at the
 * same screen, and a screenshot of a state no other test exercises is a screenshot of nothing.
 */
class HoldingsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a priced and an unpriced holding. Output: records/verifies the baseline. */
    @Test
    fun loaded_light() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /**
     * Input:  the same holdings in dark mode.
     * Output: the render that matters most here — a gain is drawn in a colour, and a positive
     *         return that keeps its colour in light mode while losing it in dark is a figure the
     *         user reads backwards.
     */
    @Test
    fun loaded_dark() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = true) }
    }

    /**
     * Input:  the same holdings at a 2x font scale.
     * Output: the accessibility case. The row puts a name, a value, a gain and a return on a few
     *         lines, so if anything in this module clips at 200% it clips here.
     */
    @Test
    fun loaded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /**
     * Input:  an account holding nothing yet.
     * Output: the invitation, which must not read as a failed read — the state class draws that
     *         three-way distinction, and this is the picture of the branch a new user sees.
     */
    @Test
    fun empty_light() {
        paparazzi.snapshot {
            Screen(
                HoldingsUiState(accountId = "account:zerodha", isLoading = false),
                darkTheme = false,
            )
        }
    }

    /**
     * A loaded list with both kinds of row.
     * Result: the state. Input: none. Output: [HoldingsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun loaded(): HoldingsUiState =
        HoldingsUiState(
            accountId = "account:zerodha",
            holdings =
                listOf(
                    priced(),
                    priced(
                        agedDays = null,
                        performance =
                            performance(
                                name = "Sovereign Gold Bond 2031",
                                currentValue = null,
                                gain = null,
                                xirrBps = null,
                                unavailable = XirrUnavailable.SAME_SIGN,
                            ),
                    ),
                ),
            isLoading = false,
        )

    /**
     * Result: a [PricedHolding] whose price is [agedDays] old, so the age label under the value is
     *         the engine's own answer rather than a string the test made up.
     * Input:  [agedDays] — `null` for a holding with no price at all; [performance].
     * Output: [PricedHolding].
     */
    private fun priced(
        agedDays: Int? = 0,
        performance: HoldingPerformance = performance(),
    ): PricedHolding {
        val pricedOn = agedDays?.let { LocalDate.parse(TODAY).minusDays(it.toLong()).toString() }
        val freshness =
            (
                InvestmentEngineFactory.create().priceFreshness(
                    PriceFreshnessInput(
                        assetClass = AssetClass.EQUITY,
                        pricedOnIsoDate = pricedOn,
                        fetchedAtUtcMillis = null,
                        todayIsoDate = TODAY,
                        nowUtcMillis = 1L,
                    ),
                ) as Ok
            ).value
        return PricedHolding(performance, freshness)
    }

    /**
     * One holding's figures.
     * Result: the performance. Input: the fields that vary. Output: [HoldingPerformance].
     */
    private fun performance(
        name: String = "Parag Parikh Flexi Cap",
        currentValue: Money? = Money(9_41_160L),
        gain: Money? = Money(53_160L),
        xirrBps: Int? = 1_567,
        unavailable: XirrUnavailable? = null,
    ) = HoldingPerformance(
        holdingId = "holding:$name",
        name = name,
        accountId = "account:zerodha",
        assetClass = AssetClass.EQUITY,
        netQuantity = Quantity(120 * Quantity.SCALE),
        currentValue = currentValue,
        invested = Money(11_50_000L),
        realised = Money(2_62_000L),
        gain = gain,
        xirrBps = xirrBps,
        xirrUnavailable = unavailable,
        provenance =
            EngineProvenance(
                engineId = "investment-xirr",
                engineVersion = "1.0",
                computedAtUtcMillis = 1L,
            ),
    )

    /** A holding being typed (screen scan 2026-12-25: no editor had a picture). */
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

    /** Input: a refused holding, priced with no day. Output: the problem on the day, not on the name. */
    @Test
    fun refused_light() {
        val open = editing()
        val refused = open.editor?.copy(pricedOn = "", fieldError = HoldingsViewModel.FIELD_HOLDING)
        paparazzi.snapshot { Screen(open.copy(editor = refused), darkTheme = false) }
    }

    /** Result: the editor open on a holding with one purchase. Input: none. Output: [HoldingsUiState]. */
    private fun editing(): HoldingsUiState =
        HoldingsUiState(
            accountId = "account:zerodha",
            isLoading = false,
            editor =
                HoldingEditorState(
                    name = "Parag Parikh Flexi Cap",
                    unitPrice = "78.43",
                    pricedOn = TODAY,
                    lots = listOf(LotEditorState(day = "2025-08-24", units = "120", amount = "115000")),
                ),
        )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `HoldingsContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: HoldingsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                HoldingsContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** A fixed day, so the price-age label is reproducible (TIM-001). */
        const val TODAY = "2026-08-24"
    }
}
