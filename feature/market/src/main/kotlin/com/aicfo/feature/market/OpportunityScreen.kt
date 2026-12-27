package com.aicfo.feature.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.data.repository.OpportunityView
import com.aicfo.domain.engines.marketsignal.AssessmentOutcome
import com.aicfo.domain.engines.marketsignal.MarketKnowledge
import com.aicfo.domain.engines.marketsignal.OpportunityAssessment
import com.aicfo.domain.engines.marketsignal.OpportunityBand

/**
 * §30's Opportunity screen (issue 10.7; P-02, P-03, P-07).
 *
 * Why:  this is the screen most likely to be read as an instruction, so every part of it is built
 *       to be checked rather than obeyed: the verdict sits above the score it came from, each
 *       signal shows the number it measured and the ones that could not be measured say so, the
 *       hit rate is quoted or its absence is, a blocked suggestion names the gate that blocked it,
 *       and the last line says the screen never buys anything.
 * What: one card per held instrument.
 * Result: evidence, in the order it was produced.
 * Changelog: 2026-09-27 — Created for issue 10.7.
 *            2026-12-27 — Each holding is a heading; a failure is announced; the score is read once.
 *
 * Input:  [onDone]; [modifier]; [viewModel] — injected. Output: the screen.
 */
@Composable
fun OpportunityScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OpportunityViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OpportunityContent(uiState, onDone, modifier)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onDone]; [modifier]. Output: none.
 */
@Composable
internal fun OpportunityContent(
    uiState: OpportunityUiState,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // Rekhon redesign (ADR-0083): the design's top bar replaces the button at the foot.
        CfoTopBar(title = stringResource(R.string.market_title), onBack = onDone)
        // Said, not left blank: an empty page read as "nothing to see here" (2026-12-25).
        if (uiState.errorCode != null) {
            Text(
                stringResource(R.string.market_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (uiState.isLoaded && uiState.views.isEmpty()) {
            Text(stringResource(R.string.market_empty), style = MaterialTheme.typography.bodyMedium)
        }
        uiState.views.forEach { view -> OpportunityCard(view) }
        CfoFootnote(stringResource(R.string.market_nothing_bought))
    }
}

/**
 * One instrument: the answer, the score as a bar, the record behind it and the suggestion.
 * Why:    ten lines of one size hid the answer (screen review 2026-12-24). The hit rate stays in
 *         view because §30 never allows a verdict without it; the signals fold behind a tap.
 * Result: the card. Input: [view]. Output: none.
 * Changelog: 2026-12-24 — A closed gate leads the card, above the price verdict (screen review).
 *            2026-12-24 — One headline, a score bar, and the signals in [OpportunityWorking].
 */
@Composable
private fun OpportunityCard(view: OpportunityView) {
    val assessment = view.assessment
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                view.holdingLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            HoldLine(view)
            Text(
                stringResource(verdictLabel(assessment.outcome, assessment.band)),
                style =
                    if (view.closedGates().isEmpty()) {
                        MaterialTheme.typography.headlineSmall
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
            )
            if (assessment.outcome == AssessmentOutcome.SCORED) {
                ScoreBar(assessment, isHeld = view.closedGates().isNotEmpty())
                HitRateLine(view)
                TrancheLine(view)
            }
            Text(
                stalenessSentence(view),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OpportunityWorking(assessment)
        }
    }
}

/**
 * The score as a length and in words; the sentence is what TalkBack reads.
 * Why:    under "Investing is not suggested for you" a nearly full bar in the accent read as a yes,
 *         so a held card draws it in ink: the length still says how the price scored.
 * Result: the bar and its sentence. Input: [assessment]; [isHeld] — a gate is closed. Output: none.
 * Changelog: 2026-12-27 — [isHeld]; the bar is silent, because it repeated the sentence below it.
 */
@Composable
private fun ScoreBar(
    assessment: OpportunityAssessment,
    isHeld: Boolean,
) {
    val words =
        pluralStringResource(R.plurals.market_score, assessment.score, assessment.score, assessment.possibleScore)
    CfoProgressBar(
        fraction = assessment.score.toFloat() / assessment.possibleScore.coerceAtLeast(1),
        contentDescription = words,
        modifier = Modifier.clearAndSetSemantics { },
        tone = if (isHeld) CfoTone.NEUTRAL else CfoTone.ACCENT,
    )
    Text(words, style = MaterialTheme.typography.bodyMedium)
}

/** §30.3's line: the verdict's measured record, or the honest absence of one. */
@Composable
private fun HitRateLine(view: OpportunityView) {
    val rate = view.assessment.hitRate
    Text(
        if (rate == null) {
            stringResource(R.string.market_hit_rate_unknown)
        } else {
            stringResource(R.string.market_hit_rate, rate.ratePct)
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Result: how old the price is, in words (P-04). Input: [view]. Output: [String]. */
@Composable
private fun stalenessSentence(view: OpportunityView): String {
    val days = view.assessment.staleness.daysOld
    return if (days <= 0) {
        stringResource(R.string.market_as_of_today)
    } else {
        pluralStringResource(R.plurals.market_as_of, days, days)
    }
}

/**
 * Result: the verdict sentence's resource. Input: [outcome]; [band]. Output: a resource id.
 * Why:    a `when`, so a new band or outcome cannot ship without words that do not read as an
 *         instruction.
 */
internal fun verdictLabel(
    outcome: AssessmentOutcome,
    band: OpportunityBand?,
): Int =
    when (outcome) {
        AssessmentOutcome.NOT_ENOUGH_HISTORY -> R.string.market_verdict_young
        AssessmentOutcome.TOO_STALE -> R.string.market_verdict_stale
        AssessmentOutcome.SCORED ->
            when (band) {
                OpportunityBand.STRONG_BUY_DAY -> R.string.market_verdict_strong
                OpportunityBand.GOOD_DAY -> R.string.market_verdict_good
                OpportunityBand.NEUTRAL -> R.string.market_verdict_neutral
                else -> R.string.market_verdict_no_edge
            }
    }

/** Result: a signal's words. Input: [id] — the library's own id. Output: a resource id. */
internal fun signalLabel(id: String): Int =
    when (id) {
        MarketKnowledge.VALUATION -> R.string.market_signal_valuation
        MarketKnowledge.DRAWDOWN -> R.string.market_signal_drawdown
        MarketKnowledge.VIX -> R.string.market_signal_vix
        MarketKnowledge.MA200 -> R.string.market_signal_ma200
        MarketKnowledge.RSI -> R.string.market_signal_rsi
        MarketKnowledge.RARITY -> R.string.market_signal_rarity
        else -> R.string.market_signal_streak
    }

/** Result: a closed gate's words. Input: [ruleId]. Output: a resource id. */
internal fun gateLabel(ruleId: String): Int =
    when (ruleId) {
        "RULE-IDLE-CASH" -> R.string.market_gate_idle_cash
        "RULE-RUNWAY-M" -> R.string.market_gate_runway
        else -> R.string.market_gate_forecast
    }
