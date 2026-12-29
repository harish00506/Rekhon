package com.aicfo.feature.emergencyfund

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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus

/**
 * The emergency-fund screen (issue 7.2; §10.1, AI-EMF, ARC-004).
 *
 * Why:  the screen that makes `EmergencyFundEngine` reachable. An engine whose runway nobody can see
 *       is an engine nobody can use — the exact shape of the bug issue 6.7 found in 6.5, where a
 *       whole market-data stack shipped with no field to fill in, and the reason issue 7.1 shipped a
 *       screen its acceptance criteria never asked for.
 *
 *       It is also where §10.1's two softer requirements live: the **coach behaviour**, which is
 *       wording about a band the engine already decided, and **"every number links to its
 *       evidence"**, which is the drawer below.
 * What: the runway headline, the coach line, the money, and the working behind all of it.
 * Result: the composition.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *            2026-12-29 — [onOpenTransactions], where a waiting bill is confirmed (ADR-0094).
 * Input:  [onDone]; [onOpenTransactions]; [viewModel] — supplied by Hilt. Output: none.
 */
@Composable
fun EmergencyFundScreen(
    onDone: () -> Unit,
    onOpenTransactions: () -> Unit,
    viewModel: EmergencyFundViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    EmergencyFundContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onDone = onDone,
        onOpenTransactions = onOpenTransactions,
    )
}

/**
 * The screen's body, with no ViewModel in sight.
 * Why:    separated so a test can drive every state directly — the reason every screen here splits
 *         this way (ARC-004).
 * Result: the composition. Input: [uiState]; [onEvent]; [onDone]; [onOpenTransactions]. Output: none.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *            2026-12-27 — The disclaimer is the shared muted footnote.
 */
@Composable
internal fun EmergencyFundContent(
    uiState: EmergencyFundUiState,
    onEvent: (EmergencyFundEvent) -> Unit,
    onDone: () -> Unit,
    onOpenTransactions: () -> Unit,
) {
    // A plain scrolling Column rather than a LazyColumn, the reason `GoalsScreen` gives: the
    // disclaimer sits below everything and must be reachable, so the whole screen scrolls as one.
    // There is exactly one card here; there is nothing to virtualise.
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // Rekhon redesign (ADR-0083): the design's top bar replaces the Back button at the foot.
        CfoTopBar(title = stringResource(R.string.emf_title), onBack = onDone)

        uiState.errorCode?.let {
            Text(text = stringResource(R.string.emf_error), color = CfoTheme.extendedColors.negative)
            CfoSecondaryButton(
                text = stringResource(R.string.emf_dismiss_error),
                onClick = { onEvent(EmergencyFundEvent.DismissError) },
            )
        }

        uiState.plan?.let { plan ->
            FundHero(plan = plan)
            FundStats(plan = plan)
            FundCard(plan = plan)
            CoverCard(plan = plan, uiState = uiState, onEvent = onEvent, onOpenTransactions = onOpenTransactions)
            KeptIn(plan = plan)
            EvidenceSection(plan = plan, isOpen = uiState.isEvidenceOpen, onEvent = onEvent)
        }

        CfoFootnote(stringResource(R.string.emf_disclaimer))
    }
}

/**
 * The headline: where the user stands, and what closes the gap.
 * Why:    split out to keep [EmergencyFundContent] within the 40-line limit (§21.6).
 * Result: the composition. Input: [plan]. Output: none.
 * Changelog: 2026-11-25 — Rekhon redesign: the runway figure moved to the ink hero and the stat
 *            tiles above; this card keeps the status, the coaching and the target lines.
 *            2026-12-03 — UI audit: status and target lines dropped (the hero shows both); amounts
 *            masked under "Hide amounts"; the rules line moved into the working.
 */
@Composable
private fun FundCard(plan: EmergencyFundPlan) {
    // Rekhon redesign (ADR-0083): the runway is this screen's one big answer, so it leads as the
    // hero. Every line inside takes the hero's on-accent colour, which is proved readable.
    CfoCard {
        // The status and the target are the hero's label and target line; repeating them here put
        // each on screen twice (UI audit 2026-12-03). Amounts go through maskedAmount so "Hide
        // amounts" hides them here too, as it does in the hero.
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(EmergencyFundLabels.coach(plan.status)),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (plan.status != EmergencyStatus.UNKNOWN) {
                Text(
                    text =
                        stringResource(
                            R.string.emf_saved_of_target,
                            maskedAmount(plan.liquidFunds),
                            maskedAmount(plan.target),
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TopUpLine(plan = plan)
            }
        }
    }
}

/**
 * What it takes to close the gap, or that there is none.
 *
 * Why:    **a separate composable because the two readings are not the same sentence.** Issue 7.1
 *         shipped a goal card that read "At ₹0.00 a month you get there 2026-08-30" for an already
 *         funded goal — arithmetically true, and absurd. A funded emergency fund must not say
 *         "₹0.00 a month closes it over 6 months"; it says there is nothing left to put aside.
 * Result: the composition. Input: [plan]. Output: none.
 * Changelog: 2026-12-03 — UI audit: amounts masked under "Hide amounts".
 */
@Composable
private fun TopUpLine(plan: EmergencyFundPlan) {
    val text =
        if (plan.isFunded) {
            stringResource(R.string.emf_fully_funded)
        } else {
            pluralStringResource(
                R.plurals.emf_top_up,
                plan.multiplierMonths,
                maskedAmount(plan.topUpMonthly),
                plan.multiplierMonths,
            )
        }
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
    if (!plan.isFunded) {
        Text(
            text = stringResource(R.string.emf_shortfall, maskedAmount(plan.shortfall)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * The runway as words.
 *
 * Why:    `runwayMonthsBps` is basis points of a month (MNY-002 admits no floating point), and
 *         "45000" is not a sentence. The whole and tenth parts are taken with integer division, so
 *         **no `Double` is constructed here either** — the rule holds all the way to the screen.
 * Result: "4.5 months of cover", or the unknown line. Input: the receiver. Output: [String].
 */
@Composable
internal fun EmergencyFundPlan.runwayText(): String {
    val bps = runwayMonthsBps ?: return stringResource(R.string.emf_runway_unknown)
    val whole = bps / BPS_PER_MONTH
    val tenths = (bps % BPS_PER_MONTH) / TENTH_OF_A_MONTH_BPS
    return stringResource(R.string.emf_runway, "$whole.$tenths")
}

/** 10 000 bps is one month, the scale `EmergencyFundPlan.runwayMonthsBps` uses (MNY-002). */
private const val BPS_PER_MONTH = 10_000

/** A tenth of a month, so the runway renders to one decimal place without floating point. */
private const val TENTH_OF_A_MONTH_BPS = 1_000
