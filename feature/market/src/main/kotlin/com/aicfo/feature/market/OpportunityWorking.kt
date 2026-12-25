package com.aicfo.feature.market

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.domain.engines.marketsignal.OpportunityAssessment
import com.aicfo.domain.engines.marketsignal.SignalContribution

/**
 * How a score was reached: every signal, the sample behind the hit rate, and the rules (P-02).
 *
 * Why:  these were seven of the card's ten lines, all the size of the answer (screen review
 *       2026-12-24). They are what a user checks a verdict against, not what they came for.
 * What: the fold "How is this worked out?" over the signals, the samples and the provenance.
 * Result: the whole working, one tap away.
 * Changelog: 2026-12-24 — Split out of `OpportunityScreen`.
 * Input:  [assessment]. Output: the composition.
 */
@Composable
internal fun OpportunityWorking(assessment: OpportunityAssessment) {
    CfoWorking {
        assessment.signals.forEach { signal -> SignalLine(signal) }
        assessment.hitRate?.let { rate ->
            Text(
                pluralStringResource(R.plurals.market_hit_samples, rate.samples, rate.samples),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            stringResource(
                R.string.market_evidence,
                assessment.provenance.engineId,
                assessment.provenance.engineVersion,
                assessment.provenance.evidence.joinToString(", ") { it.ruleId },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One signal's points and the number behind them — or that it could not be measured (P-02). */
@Composable
private fun SignalLine(signal: SignalContribution) {
    val name = stringResource(signalLabel(signal.id))
    val text =
        if (!signal.evaluated) {
            stringResource(R.string.market_signal_unavailable, name)
        } else {
            val measured =
                signal.measuredBps?.let { stringResource(R.string.market_signal_pct, it / BPS_PER_PERCENT) }
                    ?: signal.measuredCount?.toString()
            stringResource(
                R.string.market_signal_points,
                "$name${measured?.let { " ($it)" } ?: ""}",
                signal.points,
                signal.maxPoints,
            )
        }
    Text(text, style = MaterialTheme.typography.bodySmall)
}

/** A basis point is a hundredth of a percent (MNY-002). */
private const val BPS_PER_PERCENT = 100
