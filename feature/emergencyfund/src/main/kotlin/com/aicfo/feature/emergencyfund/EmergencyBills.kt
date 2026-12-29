package com.aicfo.feature.emergencyfund

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountLine
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.StoppedBill
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import com.aicfo.domain.engines.emergencyfund.MonthlyBill

/**
 * The bills behind the subscriptions line, each per month and per year, with a way to end it.
 * Why:    an 84-day recharge shows here as a monthly figure the user has never been charged, so the
 *         line says how it was spread; and a bill nobody pays any more would be counted for ever.
 * Result: folded away; nothing without bills. Input: [bills]; [onStop]. Output: none.
 * Changelog: 2026-12-28 — Created. 2026-12-29 — Each bill can be stopped; moved out of the cover card.
 */
@Composable
internal fun BillsWorking(
    bills: List<MonthlyBill>,
    onStop: (MonthlyBill) -> Unit,
) {
    if (bills.isEmpty()) return
    CfoWorking(label = stringResource(R.string.emf_cover_bills)) {
        bills.forEach { bill -> BillRow(bill, onStop) }
        Text(text = stringResource(R.string.emf_cover_spread), style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * One bill and its "No longer paying this".
 * Why:    the button says its bill's name and price to a screen reader, because every row's button reads
 *         the same and two plans can share a name. Result: the composition. Input: [bill]; [onStop].
 * Output: none. Changelog: 2026-12-29 — Created.
 */
@Composable
private fun BillRow(
    bill: MonthlyBill,
    onStop: (MonthlyBill) -> Unit,
) {
    val monthly = maskedAmount(bill.monthly)
    val spoken = stringResource(R.string.emf_bill_stop_description, bill.name, monthly)
    CfoAmountLine(
        label = bill.name,
        value = stringResource(R.string.emf_cover_bill_cost, monthly, maskedAmount(bill.yearly)),
    )
    TextButton(onClick = { onStop(bill) }, modifier = Modifier.semantics { contentDescription = spoken }) {
        Text(stringResource(R.string.emf_bill_stop))
    }
}

/**
 * The bills the user stopped, each with the tap that counts it again (ADR-0091, ADR-0094).
 * Why:    a wrong tap is often noticed days later, and a second stop must not take away the way back from
 *         the first, so the list comes from the store and not from this visit to the screen.
 * Result: folded away, and opened by a stop so its way back is at hand; nothing when none is stopped. A
 *         change that failed is said either way.
 * Input:  [uiState]; [onResume] — gets the bill's id. Output: none.
 * Changelog: 2026-12-29 — Created; replaces an undo for the last bill only.
 */
@Composable
internal fun StoppedBills(
    uiState: EmergencyFundUiState,
    onResume: (String) -> Unit,
) {
    if (uiState.hasBillFailed) {
        Text(
            text = stringResource(R.string.emf_bill_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = CfoTheme.extendedColors.negative,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    if (uiState.stoppedBills.isEmpty()) return
    // A new key per stop, so a list the user had folded opens again for the bill just added.
    key(uiState.stopsMade) {
        CfoWorking(label = stringResource(R.string.emf_stopped_bills), startsOpen = uiState.stopsMade > 0) {
            uiState.stoppedBills.forEach { bill -> key(bill.id) { StoppedBillRow(bill, onResume) } }
        }
    }
}

/**
 * One stopped bill: its name, price and date, and "Count it again".
 * Why:    two plans can share a name, so the price and the date are in the line, and the button says both
 *         name and price to a screen reader. Input: [bill]; [onResume]. Output: none.
 * Changelog: 2026-12-29 — Created.
 */
@Composable
private fun StoppedBillRow(
    bill: StoppedBill,
    onResume: (String) -> Unit,
) {
    val price = maskedAmount(bill.amount)
    val spoken = stringResource(R.string.emf_bill_resume_description, bill.name, price)
    Text(
        text = stringResource(R.string.emf_bill_stopped, bill.name, price, DateFormatter.day(bill.stoppedOnIsoDate)),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    TextButton(onClick = { onResume(bill.id) }, modifier = Modifier.semantics { contentDescription = spoken }) {
        Text(stringResource(R.string.emf_bill_resume))
    }
}

/**
 * The payments that look recurring and are not counted, with the way to confirm them.
 * Why:    a fund that leaves out a bill it has already noticed must say so, whether or not other bills
 *         are confirmed (P-02). While needs are not observed yet, confirming adds nothing to the fund, so
 *         the sentence says when it will.
 * Result: the count and a button; the older hint only when nothing waits and nothing is confirmed.
 * Input:  [plan]; [waiting]; [onOpenTransactions]. Output: none.
 * Changelog: 2026-12-29 — Created for ADR-0094.
 */
@Composable
internal fun BillsWaiting(
    plan: EmergencyFundPlan,
    waiting: Int,
    onOpenTransactions: () -> Unit,
) {
    if (waiting == 0) {
        if (plan.bills.isEmpty()) Quiet(stringResource(R.string.emf_cover_no_bills))
        return
    }
    val isObserved = plan.essentialsBasis == EssentialsBasis.OBSERVED_MEDIAN
    val sentence = if (isObserved) R.plurals.emf_bills_waiting else R.plurals.emf_bills_waiting_later
    Quiet(pluralStringResource(sentence, waiting, waiting))
    CfoSecondaryButton(text = stringResource(R.string.emf_open_transactions), onClick = onOpenTransactions)
}
