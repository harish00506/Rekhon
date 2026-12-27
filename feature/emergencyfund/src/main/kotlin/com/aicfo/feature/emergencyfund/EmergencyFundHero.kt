package com.aicfo.feature.emergencyfund

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoRing
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.CfoStatRow
import com.aicfo.core.designsystem.component.CfoStatTile
import com.aicfo.core.designsystem.component.CfoStatValue
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus

/*
 * The emergency fund's ink hero, stat tiles and "where it is kept" (Rekhon design; ADR-0083).
 * Why:  split out of EmergencyFundScreen.kt for detekt's per-file limit; one responsibility — the
 *       figures at the top of the screen.
 * Changelog: 2026-11-25 — Created.
 */

/**
 * The ink hero: how full the cushion is, against what target (Rekhon design, 19 Emergency Fund).
 * Why:    the design leads with a ring and the amount set aside. Both figures are the engine's —
 *         `fundedRatioBps` and `liquidFunds` — so nothing here is computed (P-03); the ring's fill
 *         and the "% ready" figure come from the same basis points.
 * Result: the hero. Input: [plan]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-03 — UI audit: the target line is sentence case, and hidden while the fund
 *            cannot be sized.
 *            2026-12-27 — No ring either while it cannot be sized: "0% ready" was a measurement nobody
 *            had made, whatever the user has saved.
 */
@Composable
internal fun FundHero(plan: EmergencyFundPlan) {
    val onInk = CfoTheme.extendedColors.onHeroInk
    CfoHeroCard(
        label = stringResource(EmergencyFundLabels.status(plan.status)),
        watermark = CfoIcons.Savings,
        tone = CfoHeroTone.INK,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (plan.status != EmergencyStatus.UNKNOWN) FundRing(plan)
            // Not for a fund that cannot be sized: "Target ₹0.00" would tell someone with nothing
            // saved that they are done. The uppercase styling hid this line from the test that
            // forbids it (UI audit 2026-12-03).
            if (plan.status != EmergencyStatus.UNKNOWN) {
                Text(
                    // Sentence case, untracked (UI audit 2026-12-03).
                    text = stringResource(R.string.emf_target, maskedAmount(plan.target)),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = CfoDimens.spaceMd),
                )
            }
            CfoAmountText(amount = plan.liquidFunds, showSign = false, style = CfoHeroAmountTextStyle, color = onInk)
        }
    }
}

/**
 * How full the cushion is, as a ring with its percentage inside.
 * Why:    split out of [FundHero] for the 40-line limit, and so it can be left out as one thing.
 * Result: the ring. Input: [plan] — one with a target. Output: the composition.
 * Changelog: 2026-12-27 — Split out of [FundHero].
 */
@Composable
private fun FundRing(plan: EmergencyFundPlan) {
    val pct = plan.fundedRatioBps / BPS_PER_PERCENT
    CfoRing(
        fraction = plan.fundedRatioBps / BPS_FULL,
        contentDescription = stringResource(R.string.emf_ring_description, pct),
        track = CfoTheme.extendedColors.onHeroInk.copy(alpha = RING_TRACK_ALPHA),
        fill = CfoTheme.extendedColors.accentOnInk,
    ) {
        // Two lines, so the word cannot push the figure into the ring at a large font.
        Text(text = stringResource(R.string.emf_ready_pct, pct), style = MaterialTheme.typography.titleLarge)
        Text(text = stringResource(R.string.emf_ready), style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * The two stat tiles under the hero: monthly essentials and the runway (both engine figures).
 * Result: the row. Input: [plan]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
internal fun FundStats(plan: EmergencyFundPlan) {
    CfoStatRow(
        first = { m ->
            CfoStatTile(label = stringResource(R.string.emf_monthly_need), modifier = m) {
                val need = plan.monthlyEssentials
                if (need == null) {
                    CfoStatValue(
                        stringResource(R.string.emf_unknown_value),
                    )
                } else {
                    CfoAmountText(need, showSign = false)
                }
            }
        },
        second = { m ->
            CfoStatTile(label = stringResource(R.string.emf_current_runway), modifier = m) {
                // Ink, not the accent: a teal "2.5 months" read as on track while the hero said
                // Building up (screen review 2026-12-04).
                CfoStatValue(plan.runwayText())
            }
        },
    )
}

/**
 * Which accounts the engine counted as ready cash — the design's "Allocated assets".
 * Why:    names only: the engine reports which accounts it read, not a per-account split, and a
 *         split the app does not compute is one it must not draw (P-03).
 * Result: a section of rows, or nothing when no account counted. Input: [plan]. Output: it.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
internal fun KeptIn(plan: EmergencyFundPlan) {
    if (plan.liquidAccountNames.isEmpty()) return
    CfoSectionHeader(title = stringResource(R.string.emf_kept_in))
    CfoCard {
        plan.liquidAccountNames.forEach { name ->
            CfoListRow(title = name, supporting = stringResource(R.string.emf_kept_in_row), leadingIcon = CfoIcons.Bank)
        }
    }
}

/** 100 bps per percent (MNY-002). */
private const val BPS_PER_PERCENT = 100

/** 10 000 bps = the whole target, as a float for the ring's drawing proportion only. */
private const val BPS_FULL = 10_000f

/** The ring's empty track on ink: the design's `white/10`. */
private const val RING_TRACK_ALPHA = 0.15f
