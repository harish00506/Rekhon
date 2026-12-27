package com.aicfo.feature.tax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.CfoStatRow
import com.aicfo.core.designsystem.component.CfoStatTile
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.isLargeFont
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.tax.Regime
import com.aicfo.domain.engines.tax.RegimeComputation
import com.aicfo.domain.engines.tax.SlabBand
import com.aicfo.domain.engines.tax.TaxEstimate

// What AI-TAX came to, read back to the user (ADR-0084; P-02, ADR-0072 §2 and §5).
//
// Why:  ADR-0072 kept the tax figure off every screen until one rendered the limitations as
//       prominently as the figure. Here they sit directly under the verdict and above the
//       breakdown, in a card of their own, so nobody reaches the slab maths without passing them.
//       Lives apart from TaxScreen.kt because the form and the answer change for different reasons.
// What: the verdict, what it leaves out, both totals, the break-even, both regimes' working, and
//       the evidence line.
// Result: figures with their limits and provenance attached; nothing here computes a number.
// Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
//            2026-12-27 — The verdict is scrolled to and announced; at a large font a working line
//            puts its amount under its label, which had been squeezed to a few letters a line.

/**
 * The whole answer, in reading order.
 * Result: the rendered comparison. Input: [estimate] — AI-TAX's result. Output: none.
 */
@Composable
internal fun TaxResult(estimate: TaxEstimate) {
    // The button that asked for this is a screen above it at a large font or with the keyboard up.
    ScrollHereWhen(trigger = estimate) { Verdict(estimate) }
    Limitations(estimate)
    Totals(estimate)
    BreakEven(estimate)
    RegimeWorking(estimate.old)
    RegimeWorking(estimate.new)
    CfoWorking {
        Text(
            stringResource(
                R.string.tax_evidence,
                estimate.provenance.engineId,
                estimate.provenance.engineVersion,
                estimate.fyRulesVersion,
            ),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/** Which regime comes out lower, and by how much — or that they tie. */
@Composable
private fun Verdict(estimate: TaxEstimate) {
    CfoHeroCard(
        label = stringResource(R.string.tax_verdict_label),
        watermark = CfoIcons.Calculator,
        tone = CfoHeroTone.INK,
    ) {
        val tie = estimate.margin == Money.ZERO
        Text(
            text =
                if (tie) {
                    stringResource(R.string.tax_verdict_tie)
                } else {
                    stringResource(R.string.tax_verdict_winner, stringResource(TaxLabels.regime(estimate.winner)))
                },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (!tie) {
            Text(
                stringResource(R.string.tax_verdict_margin, maskedAmount(estimate.margin)),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/**
 * What the estimate leaves out: the fixed scope of this screen, then whatever AI-TAX flagged.
 * Why:  ADR-0072 §2 — an omission travels with the figure. The fixed lines are true of every
 *       estimate this screen makes (salary only; not filing advice), the engine's lines of this one.
 */
@Composable
private fun Limitations(estimate: TaxEstimate) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
            Text(
                stringResource(R.string.tax_limits_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { heading() },
            )
            Bullet(stringResource(R.string.tax_limit_salary_only))
            estimate.limitations.forEach { Bullet(stringResource(TaxLabels.limitation(it.kind))) }
            Bullet(stringResource(R.string.tax_limit_not_advice))
        }
    }
}

/** Both totals side by side — the comparison itself. */
@Composable
private fun Totals(estimate: TaxEstimate) {
    CfoStatRow(
        first = { m ->
            CfoStatTile(label = stringResource(R.string.tax_old_total), modifier = m) {
                CfoAmountText(estimate.old.totalTax, showSign = false)
            }
        },
        second = { m ->
            CfoStatTile(label = stringResource(R.string.tax_new_total), modifier = m) {
                CfoAmountText(estimate.new.totalTax, showSign = false)
            }
        },
    )
}

/** How far the deductions entered are from flipping the answer (§38.1's break-even). */
@Composable
private fun BreakEven(estimate: TaxEstimate) {
    val more = estimate.breakEvenDeductions
    val text =
        when {
            estimate.winner == Regime.OLD -> stringResource(R.string.tax_breakeven_old_ahead)
            more == null -> stringResource(R.string.tax_breakeven_none)
            else -> stringResource(R.string.tax_breakeven_more, maskedAmount(more))
        }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

/** One regime's working: income to taxable income, each slab, rebate, cess, total (P-02). */
@Composable
internal fun RegimeWorking(computation: RegimeComputation) {
    CfoSectionHeader(title = stringResource(TaxLabels.regime(computation.regime)))
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
            Line(stringResource(R.string.tax_line_gross), computation.grossIncome)
            Line(stringResource(R.string.tax_line_deductions), computation.deductionsAllowed)
            Line(stringResource(R.string.tax_line_taxable), computation.taxableIncome)
            computation.bands.filter { it.taxedHere > Money.ZERO }.forEach { Line(bandLabel(it), it.taxHere) }
            Line(stringResource(R.string.tax_line_before_rebate), computation.taxBeforeRebate)
            Line(stringResource(R.string.tax_line_rebate), computation.rebate)
            Line(stringResource(R.string.tax_line_cess), computation.cess)
            Line(stringResource(R.string.tax_line_total), computation.totalTax)
        }
    }
}

/** Result: "₹4,00,000 – ₹8,00,000 at 5%" or "Above ₹24,00,000 at 30%". */
@Composable
private fun bandLabel(band: SlabBand): String {
    val rate = TaxLabels.percentText(band.rateBps)
    val upper = band.toExclusive
    return if (upper == null) {
        stringResource(R.string.tax_band_top, maskedAmount(band.fromInclusive), rate)
    } else {
        stringResource(R.string.tax_band, maskedAmount(band.fromInclusive), maskedAmount(upper), rate)
    }
}

/**
 * A label and its amount, read as one item; the amount yields to nothing.
 * Result: one line, or the amount under its label at a large font. Input: [label]; [amount].
 * Output: none. Changelog: 2026-12-27 — Merged for TalkBack; stacks at a large font.
 */
@Composable
private fun Line(
    label: String,
    amount: Money,
) {
    val whole = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    if (isLargeFont()) {
        // Closer to its own label than to the next line's.
        Column(modifier = whole.padding(bottom = CfoDimens.spaceXs)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            CfoAmountText(amount, showSign = false)
        }
        return
    }
    Row(modifier = whole, horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        CfoAmountText(amount, showSign = false, textAlign = TextAlign.End)
    }
}

/** One limitation, as a bulleted line. */
@Composable
private fun Bullet(text: String) {
    Text(stringResource(R.string.tax_bullet, text), style = MaterialTheme.typography.bodyMedium)
}
