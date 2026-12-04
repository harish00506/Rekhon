package com.aicfo.feature.market

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.RuleCitation
import com.aicfo.data.repository.OpportunityView
import com.aicfo.domain.engines.marketsignal.AssessmentOutcome
import com.aicfo.domain.engines.marketsignal.CapacityGate
import com.aicfo.domain.engines.marketsignal.HitRate
import com.aicfo.domain.engines.marketsignal.Instrument
import com.aicfo.domain.engines.marketsignal.MarketKnowledge
import com.aicfo.domain.engines.marketsignal.OpportunityAssessment
import com.aicfo.domain.engines.marketsignal.OpportunityBand
import com.aicfo.domain.engines.marketsignal.SignalContribution
import com.aicfo.domain.engines.marketsignal.Staleness
import com.aicfo.domain.engines.marketsignal.TranchePlan
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for §30's opportunity screen — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this is the screen most at risk of being read as a tip, and everything that stops it being
 *       one is visual: the score is shown out of what was *possible*, each signal says whether it
 *       could be evaluated at all, the capacity gates show which ones failed, and the standing line
 *       says nothing was bought (P-07). A layout that pushes the gates or the disclaimer below the
 *       fold turns an explained assessment into a verdict, which no state test can detect.
 * What: a scored instrument with a failed gate, and the screen with no signals to show.
 * Result: a visual diff fails the build when the score card, the signal list, the gates or the
 *         framing move unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * The fixture is `OpportunityScreenTest`'s, so both tests look at the same screen.
 */
class OpportunityScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: a scored instrument. Output: records/verifies the baseline. */
    @Test
    fun scored_light() {
        paparazzi.snapshot { Screen(OpportunityUiState(views = listOf(view()), isLoaded = true), darkTheme = false) }
    }

    /**
     * Input:  the same assessment in dark mode.
     * Output: proves the band's colour survives a dark surface — a "strong buy day" that reads as
     *         ordinary text is the one thing this screen must never become.
     */
    @Test
    fun scored_dark() {
        paparazzi.snapshot { Screen(OpportunityUiState(views = listOf(view()), isLoaded = true), darkTheme = true) }
    }

    /**
     * Input:  the same assessment at a 2x font scale.
     * Output: the accessibility case. Each signal is a label, a contribution and a measurement on
     *         one row, which is the shape ADR-0066 watched break a word in half on the advisor.
     */
    @Test
    fun scored_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(OpportunityUiState(views = listOf(view()), isLoaded = true), darkTheme = false) }
    }

    /**
     * Input:  no instruments to assess.
     * Output: the honest empty state — this feature depends on optional market data (P-01), so a
     *         user who never consented sees this screen and must be told why it is empty rather
     *         than shown a score of zero (P-03).
     */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(OpportunityUiState(views = emptyList(), isLoaded = true), darkTheme = false) }
    }

    /**
     * One assessed instrument, with one gate failing.
     * Why:    a failed capacity gate is the case worth freezing: §30's answer is "the signals are
     *         good **and** you cannot afford it yet", and the two halves have to be visible
     *         together or the screen says the opposite of what it means.
     * Result: the view. Input: [outcome]; [band]; [hitRate]. Output: [OpportunityView].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun view(
        outcome: AssessmentOutcome = AssessmentOutcome.SCORED,
        band: OpportunityBand? = OpportunityBand.STRONG_BUY_DAY,
        hitRate: HitRate? = HitRate(samples = 44, hits = 28, ratePct = 64, horizonDays = 90),
    ) = OpportunityView(
        assessment =
            OpportunityAssessment(
                instrument = Instrument("NSE:NIFTYBEES", "Nifty BeES"),
                outcome = outcome,
                score = 72,
                possibleScore = 85,
                band = band,
                signals =
                    listOf(
                        SignalContribution(MarketKnowledge.VALUATION, 0, 25, evaluated = false),
                        SignalContribution(MarketKnowledge.DRAWDOWN, 15, 20, true, measuredBps = -1_300),
                    ),
                hitRate = hitRate,
                tranches =
                    TranchePlan(
                        suggested = 0,
                        gates =
                            listOf(
                                CapacityGate("RULE-IDLE-CASH", passed = true),
                                CapacityGate("RULE-RUNWAY-M", passed = false),
                                CapacityGate("AI-FCT", passed = true),
                            ),
                    ),
                staleness = Staleness("2026-09-27", 0, isStale = false),
                provenance =
                    EngineProvenance(
                        engineId = "AI-MKT",
                        engineVersion = "1.0",
                        computedAtUtcMillis = NOW,
                        evidence = listOf(RuleCitation("MKT-SIGNALS", "1.1")),
                    ),
            ),
        holdingLabel = "Nifty BeES",
    )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `OpportunityContent` scrolls and pads itself.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: OpportunityUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                OpportunityContent(uiState = uiState, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** A fixed instant, so the staleness label is reproducible (TIM-001). */
        const val NOW = 1_790_000_000_000L
    }
}
