package com.aicfo.domain.engines.emergencyfund

import com.aicfo.core.model.Money

/**
 * What a set of recurring bills costs together (ADR-0094).
 * Why:    "what would stopping these save?" is a sum, and a sum of money is made here, not by the chat
 *         card that asks it (P-03).
 * Input:  [monthly]; [yearly] — each the sum of figures already rounded once. Output: immutable.
 * Changelog: 2026-12-28 — Created.
 */
data class BillTotals(
    val monthly: Money,
    val yearly: Money,
)

/** Result: the receiver's bills added up; zero for none. Output: [BillTotals]. Changelog: 2026-12-28 — ADR-0094. */
fun List<MonthlyBill>.totals(): BillTotals =
    fold(BillTotals(Money.ZERO, Money.ZERO)) { sum, bill ->
        BillTotals(sum.monthly + bill.monthly, sum.yearly + bill.yearly)
    }
