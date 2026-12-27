package com.aicfo.feature.advisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoToneBadge
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.domain.engines.purchase.GateFigure
import com.aicfo.domain.engines.purchase.GateOutcome
import com.aicfo.domain.engines.purchase.GateResult
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Verdict

/**
 * §13.2's reasoning card (issue 10.1; P-02).
 *
 * Why:  its own file because the card is the screen's whole claim — a verdict is worth nothing
 *       without the gate table, the impact strip and the alternatives under it — and because the
 *       screen file had grown past detekt's function count.
 * What: the verdict, the gates with their figures, what the purchase moves, what would change the
 *       answer, and which engine and rules decided it.
 * Result: an answer the user can argue with.
 * Changelog: 2026-09-25 — Created for issue 10.1, extracted from `AdvisorScreen`.
 *            2026-12-24 — The card and its badge follow the verdict (screen review).
 *            2026-12-27 — Scrolled to when it arrives: asking from the buy list or opening a past
 *            verdict changed a card far above the finger, and looked like nothing happened.
 */
@Composable
internal fun VerdictCard(card: PurchaseVerdictCard) {
    ScrollHereWhen(trigger = card) { VerdictHero(card) }
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            CardTitle(R.string.advisor_gates_label)
            Gates(card.gates)

            ImpactStrip(card)

            CardTitle(R.string.advisor_alternatives_label)
            Alternatives(card)

            CfoWorking {
                Text(
                    stringResource(
                        R.string.advisor_evidence,
                        card.provenance.engineId,
                        card.provenance.engineVersion,
                        card.provenance.evidence.joinToString(", ") { it.ruleId },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The verdict itself, as the screen's hero.
 * Why:    split from [VerdictCard] at the 40-line guide (§21.6).
 * Result: the verdict, what it is about and its one-line summary, in the verdict's own look.
 * Input:  [card]. Output: none.
 * Changelog: 2026-12-24 — Split out; the card and its badge follow the verdict (screen review).
 *            2026-12-24 — The line under it names the check that decided, not "something below".
 *            2026-12-27 — Announced, and read as one: a "Not now" is never heard without its reason.
 */
@Composable
private fun VerdictHero(card: PurchaseVerdictCard) {
    // Rekhon redesign (ADR-0083, rule 2): the verdict is this screen's one answer, so it leads as
    // the hero; what was checked and what it moves follow in a plain card (rules 3, 4, 7).
    // Only a comfortable verdict takes the accent (screen review 2026-12-24).
    val look = VerdictLook.of(card.verdict)
    CfoHeroCard(
        label = stringResource(R.string.advisor_title),
        watermark = CfoIcons.Calculator,
        tone = look.hero,
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            CfoToneBadge(icon = look.icon, tone = look.badge)
            Text(stringResource(AdvisorLabels.verdict(card.verdict)), style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            stringResource(
                R.string.advisor_verdict_for,
                card.request.item,
                maskedAmount(card.request.price),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(verdictReason(card), style = MaterialTheme.typography.bodyMedium)
        if (card.verdict == Verdict.NOT_NOW) {
            Text(stringResource(R.string.advisor_your_call), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * The checks that object in full, and the ones that passed behind one tap.
 * Why:    seven checks with their figures buried the one or two that decided the answer (screen
 *         review 2026-12-24). Nothing is dropped: P-02 keeps every check a tap away.
 * Result: the composition. Input: [gates] — every check, in §13.1's order. Output: none.
 * Changelog: 2026-12-24 — Created.
 */
@Composable
private fun Gates(gates: List<GateResult>) {
    val (passed, objecting) = gates.partition { it.outcome == GateOutcome.PASS }
    objecting.forEach { GateRow(it) }
    if (passed.isNotEmpty()) {
        CfoWorking(label = pluralStringResource(R.plurals.advisor_gates_passed, passed.size, passed.size)) {
            passed.forEach { GateRow(it) }
        }
    }
}

/** What the purchase does to the money at hand and the months it covers. Input: [card]. */
@Composable
private fun ImpactStrip(card: PurchaseVerdictCard) {
    CardTitle(R.string.advisor_impact_label)
    Text(
        stringResource(
            R.string.advisor_impact_money,
            maskedAmount(card.impact.liquidBefore),
            maskedAmount(card.impact.liquidAfter),
        ),
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        stringResource(
            R.string.advisor_impact_runway,
            tenths(card.impact.runwayMonthsBeforeTenths),
            tenths(card.impact.runwayMonthsAfterTenths),
        ),
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** One line of the gate table: the check, what it concluded, and the figures behind it. */
@Composable
private fun GateRow(gate: GateResult) {
    Column(modifier = Modifier.padding(vertical = CfoDimens.spaceXs)) {
        Text(
            "${stringResource(AdvisorLabels.gate(gate.gate))}: ${stringResource(AdvisorLabels.outcome(gate.outcome))}",
            style = MaterialTheme.typography.bodyLarge,
        )
        gate.figures.forEach { FigureLine(it) }
    }
}

/** One figure, labelled. Plurals are worded as sentences; everything else is "label: value". */
@Composable
private fun FigureLine(figure: GateFigure) {
    val text =
        when (figure.key) {
            AdvisorLabels.GOAL_DELAY_DAYS ->
                figure.count?.let { pluralStringResource(R.plurals.advisor_figure_goal_delay, it, it) }
            AdvisorLabels.CRUNCH_DAYS_BEFORE ->
                figure.count?.takeIf { it > 0 }
                    ?.let { pluralStringResource(R.plurals.advisor_figure_crunch_days_before, it, it) }
            else -> AdvisorLabels.figure(figure.key)?.let { label -> "${stringResource(label)}: ${value(figure)}" }
        }
    text?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

/** Result: the figure's value as the app writes it — an amount, a percentage, a count or a month. */
@Composable
private fun value(figure: GateFigure): String =
    when {
        figure.amount != null -> maskedAmount(figure.amount!!)
        figure.bps != null -> stringResource(R.string.advisor_figure_percent, figure.bps!! / BPS_PER_PERCENT)
        figure.count != null -> figure.count.toString()
        else -> figure.text.orEmpty()
    }

/** §13.2's alternatives: the price, the date, and the cooling-off note. */
@Composable
private fun Alternatives(card: PurchaseVerdictCard) {
    val alternatives = card.alternatives
    if (alternatives.comfortablePrice == null && alternatives.comfortableFrom == null) {
        Text(stringResource(R.string.advisor_alternative_none), style = MaterialTheme.typography.bodyMedium)
    }
    alternatives.comfortablePrice?.let {
        Text(
            stringResource(R.string.advisor_alternative_price, maskedAmount(it)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    alternatives.comfortableFrom?.let {
        Text(
            stringResource(R.string.advisor_alternative_date, DateFormatter.day(it.toString())),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (alternatives.coolOffSuggested) {
        Text(stringResource(R.string.advisor_alternative_cooloff), style = MaterialTheme.typography.bodyMedium)
    }
}

private const val TENTHS = 10
private const val BPS_PER_PERCENT = 100

/** Result: months held in tenths, written for a reader — 24 becomes "2.4". Input: [tenths]. */
private fun tenths(tenths: Int): String = "${tenths / TENTHS}.${tenths % TENTHS}"
