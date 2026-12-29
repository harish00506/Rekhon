package com.aicfo.data.repository

import com.aicfo.domain.engines.emergencyfund.BillCycle
import com.aicfo.domain.engines.recurring.Cadence
import com.aicfo.domain.engines.recurring.CadenceCode
import java.time.YearMonth

/*
 * How often a bill is charged, and how many charges a month can hold (ADR-0094).
 * Why:  matching a bill takes no more payments out of a month than the bill's cycle allows.
 * Changelog: 2026-12-29 — Split out of `BillPayments.kt`.
 */

/** Input: [code] — `recurring_rule.cadence`; [monthsPerYear]. Output: the cycle, `null` for an unknown code. */
internal fun billCycleOf(
    code: String,
    monthsPerYear: Int,
): BillCycle? {
    val (cadence, everyDays) = CadenceCode.decode(code) ?: return null
    return when (cadence) {
        Cadence.WEEKLY -> BillCycle.Days(cadence.periodDays)
        Cadence.MONTHLY, Cadence.MONTHLY_LAST_WORKING_DAY -> BillCycle.Months(1)
        Cadence.YEARLY -> BillCycle.Months(monthsPerYear)
        Cadence.EVERY_N_DAYS -> everyDays?.let(BillCycle::Days)
    }
}

/** The most times a cycle can be charged in [month]. Output: at least 1. */
internal fun BillCycle.mostChargesIn(month: YearMonth): Int =
    when (this) {
        is BillCycle.Months -> 1
        is BillCycle.Days -> (month.lengthOfMonth() + count - 1) / count
    }

/** The times a cycle is certain to be charged in [month]. Output: 0 for one longer than the month. */
internal fun BillCycle.sureChargesIn(month: YearMonth): Int =
    when (this) {
        is BillCycle.Months -> if (count == 1) 1 else 0
        is BillCycle.Days -> month.lengthOfMonth() / count
    }
