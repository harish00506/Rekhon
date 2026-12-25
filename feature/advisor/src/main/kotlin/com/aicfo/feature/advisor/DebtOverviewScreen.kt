package com.aicfo.feature.advisor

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
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoFootnote
import com.aicfo.core.designsystem.component.CfoHeadlineAmountText
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.CfoStatRow
import com.aicfo.core.designsystem.component.CfoStatTile
import com.aicfo.core.designsystem.component.CfoStatValue
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.data.repository.DebtOverview
import com.aicfo.data.repository.SimulatableDebt

/**
 * Everything owed, on one screen (gap report 2026-11-28 §3.1; P-02, P-03, P-07).
 *
 * Why:  the simulators answer "what if I paid more?", which is the second question. The first is
 *       "how much do I owe, and what do the minimums cost me?" — and no screen answered it. This one
 *       does, with every figure traceable: two sums of numbers already on file, and AI-SIM's own
 *       minimums-only plan with its evidence line. It ends by pointing at the simulators rather than
 *       at a loan offer, because the app has nothing to sell (P-07).
 * What: the total, the monthly minimums, how long and how much the minimums take, the debts
 *       costliest first, and a way to a faster plan.
 * Result: a debt picture the user can check line by line.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 *            2026-12-03 — UI audit: the "nothing moved" footnote is muted body text.
 *
 * Input:  [onDone] — back; [onOpenSimulators] — the payoff plan; [viewModel] — injected.
 * Output: the screen.
 */
@Composable
fun DebtOverviewScreen(
    onDone: () -> Unit,
    onOpenSimulators: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DebtOverviewViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DebtOverviewContent(uiState, onDone, onOpenSimulators, modifier)
}

/**
 * The screen as a function of its state (ARC-004).
 * Result: the rendered screen. Input: [uiState]; [onDone]; [onOpenSimulators]; [modifier].
 * Output: none.
 */
@Composable
internal fun DebtOverviewContent(
    uiState: DebtOverviewUiState,
    onDone: () -> Unit,
    onOpenSimulators: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoTopBar(title = stringResource(R.string.debt_title), onBack = onDone)
        uiState.errorCode?.let {
            Text(stringResource(R.string.debt_error), color = MaterialTheme.colorScheme.error)
        }
        val overview = uiState.overview
        when {
            uiState.isLoading -> Text(stringResource(R.string.debt_loading))
            overview == null -> Unit
            overview.isDebtFree -> DebtFree()
            else -> Owing(overview, onOpenSimulators)
        }
        // A footnote, so body text in the muted colour. labelSmall is the tracked, semibold overline
        // style, which made a full sentence look like a heading (UI audit 2026-12-03).
        // Only with something to calculate: with no debt it reassured about nothing.
        if (overview?.isDebtFree == false) CfoFootnote(stringResource(R.string.sim_nothing_moved))
    }
}

/** Nothing owed: said plainly, with no button to press, and no card (UI audit 2026-12-03). */
@Composable
private fun DebtFree() {
    // A plain sentence, not a card: one line of text is not an item (UI audit 2026-12-03).
    Text(stringResource(R.string.debt_none), style = MaterialTheme.typography.bodyLarge)
}

/** The owing household: the total, the minimums, the list, and the way to a faster plan. */
@Composable
private fun Owing(
    overview: DebtOverview,
    onOpenSimulators: () -> Unit,
) {
    TotalHero(overview)
    MinimumsStats(overview)
    MinimumsCost(overview)
    CfoSectionHeader(title = stringResource(R.string.debt_list_label))
    CfoCard {
        overview.debts.forEach { DebtRow(it) }
    }
    Text(
        stringResource(R.string.debt_missing_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CfoButton(text = stringResource(R.string.debt_plan_action), onClick = onOpenSimulators)
}

/** The one figure the screen is about: everything owed. */
@Composable
private fun TotalHero(overview: DebtOverview) {
    CfoHeroCard(label = stringResource(R.string.debt_total_label), watermark = CfoIcons.Card, tone = CfoHeroTone.INK) {
        CfoHeadlineAmountText(
            amount = overview.totalOwed,
            style = CfoHeroAmountTextStyle,
            color = CfoTheme.extendedColors.onHeroInk,
        )
        Text(
            pluralStringResource(R.plurals.debt_count, overview.debts.size, overview.debts.size),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** What the minimums are each month, and how long they take to clear everything. */
@Composable
private fun MinimumsStats(overview: DebtOverview) {
    CfoStatRow(
        first = { m ->
            CfoStatTile(label = stringResource(R.string.debt_minimum_label), modifier = m) {
                CfoAmountText(overview.totalMinimum, showSign = false)
            }
        },
        second = { m ->
            CfoStatTile(label = stringResource(R.string.debt_free_label), modifier = m) {
                val plan = overview.minimumsOnly
                CfoStatValue(
                    if (plan == null) {
                        stringResource(R.string.debt_unknown_value)
                    } else {
                        pluralStringResource(R.plurals.sim_months, plan.months, plan.months)
                    },
                )
            }
        },
    )
}

/** What paying only the minimums costs in interest, with the engine that said so (P-02). */
@Composable
private fun MinimumsCost(overview: DebtOverview) {
    val plan = overview.minimumsOnly
    val provenance = overview.provenance
    if (plan == null || provenance == null) {
        Text(stringResource(R.string.debt_plan_unavailable), style = MaterialTheme.typography.bodyMedium)
        return
    }
    Text(
        stringResource(R.string.debt_minimums_cost, maskedAmount(plan.totalInterest)),
        style = MaterialTheme.typography.bodyLarge,
    )
    CfoWorking {
        Text(
            stringResource(
                R.string.sim_evidence,
                provenance.engineId,
                provenance.engineVersion,
                provenance.evidence.joinToString(", ") { it.ruleId },
            ),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/** One debt: its name, its rate and minimum, and what is still owed on it. */
@Composable
private fun DebtRow(debt: SimulatableDebt) {
    CfoListRow(
        title = debt.name,
        supporting =
            stringResource(
                R.string.debt_row_supporting,
                DebtRates.percentText(debt.annualRateBps),
                maskedAmount(debt.minimumPayment),
            ),
        leadingIcon = if (debt.isLoan) CfoIcons.Bank else CfoIcons.Card,
        trailing = { CfoAmountText(debt.outstanding, showSign = false) },
    )
}
