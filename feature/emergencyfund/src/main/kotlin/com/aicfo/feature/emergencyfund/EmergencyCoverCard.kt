package com.aicfo.feature.emergencyfund

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountLine
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoToggleRow
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.CoverLine
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.CoverState
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.countsBillsApart

/**
 * What one month of cover is made of, with a switch for each part the user may leave out (ADR-0094).
 *
 * Why:  needs alone understate a month for someone whose phone recharge and subscriptions keep running,
 *       and whether wants and investments continue in an emergency is the user's call, not the app's
 *       (P-07). Seeing each part's amount beside its switch is what makes the call possible (P-02).
 * Result: the lines and their total, or nothing when only needs were measured.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — A bill can be stopped, and payments not confirmed yet are mentioned.
 *
 * Input:  [plan]; [uiState] — the bills waiting and the ones stopped; [onEvent] — a switch is saved
 *         at once; [onOpenTransactions]. Output: none.
 */
@Composable
internal fun CoverCard(
    plan: EmergencyFundPlan,
    uiState: EmergencyFundUiState,
    onEvent: (EmergencyFundEvent) -> Unit,
    onOpenTransactions: () -> Unit,
) {
    if (plan.lines.size < 2) return
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(text = stringResource(R.string.emf_cover_title), style = MaterialTheme.typography.titleMedium)
            plan.lines.forEach { line -> CoverLineRow(line, plan) { onEvent(EmergencyFundEvent.ChooseCover(it)) } }
            CfoAmountLine(
                label = stringResource(R.string.emf_monthly_need),
                value = amountOrUnknown(plan.monthlyEssentials),
                isTotal = true,
            )
            BillsWorking(plan.bills, onStop = { onEvent(EmergencyFundEvent.StopBill(it)) })
            StoppedBills(uiState, onResume = { onEvent(EmergencyFundEvent.ResumeBill(it)) })
            BillsWaiting(plan, uiState.billsWaiting, onOpenTransactions)
        }
    }
}

/**
 * One part of the month.
 * Why:    needs have no switch, because a fund without them is not one; bills beside an estimate from
 *         income and parts not measured yet have none either, because switching them could change nothing.
 * Result: the composition; nothing for bills beside an estimate when there are none.
 * Input:  [line]; [plan]; [onChoose]. Output: none.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — No longer says the user entered needs that hold the bills: nobody did.
 */
@Composable
private fun CoverLineRow(
    line: CoverLine,
    plan: EmergencyFundPlan,
    onChoose: (EmergencyCoverChoice) -> Unit,
) {
    val label = stringResource(EmergencyFundLabels.coverPart(line.part, plan.lines.countsBillsApart()))
    val amount = amountOrUnknown(line.monthly)
    when {
        line.part == CoverPart.NEEDS -> CfoAmountLine(label = label, value = amount)
        line.state == CoverState.INSIDE_NEEDS ->
            if (plan.bills.isNotEmpty()) Quiet(stringResource(R.string.emf_cover_inside_needs, amount))
        line.state == CoverState.NOT_MEASURED -> Quiet(stringResource(R.string.emf_cover_not_measured, label))
        else ->
            CfoToggleRow(
                label = stringResource(R.string.emf_cover_switch, label, amount),
                checked = line.state == CoverState.COUNTED,
                onCheckedChange = { onChoose(plan.choice.with(line.part, it)) },
            )
    }
}

/** Result: a small, muted note. Input: [text]. Output: none. */
@Composable
internal fun Quiet(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Result: the masked amount, or "not known yet". Input: [amount]. Output: [String]. */
@Composable
private fun amountOrUnknown(amount: Money?): String =
    amount?.let { maskedAmount(it) } ?: stringResource(R.string.emf_unknown_value)

/** Result: the choice with one part switched. Input: the receiver; [part]; [counted]. Output: the choice. */
private fun EmergencyCoverChoice.with(
    part: CoverPart,
    counted: Boolean,
): EmergencyCoverChoice =
    when (part) {
        CoverPart.NEEDS -> this
        CoverPart.SUBSCRIPTIONS -> copy(subscriptions = counted)
        CoverPart.WANTS -> copy(wants = counted)
        CoverPart.INVESTMENTS -> copy(investments = counted)
    }
