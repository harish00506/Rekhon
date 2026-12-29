package com.aicfo.domain.engines.emergencyfund

import com.aicfo.core.model.Money

/**
 * How often a bill is charged.
 * Why:    a calendar bill divides by months and a prepaid plan by days; treating 28 days as a month
 *         loses one recharge a year. Changelog: 2026-12-28 — Created for ADR-0094.
 */
sealed interface BillCycle {
    /** Charged once every [count] calendar months, at least 1. */
    data class Months(val count: Int) : BillCycle {
        init {
            require(count > 0) { "A bill repeats after at least one month, was $count" }
        }
    }

    /** Charged once every [count] days, at least 1. */
    data class Days(val count: Int) : BillCycle {
        init {
            require(count > 0) { "A bill repeats after at least one day, was $count" }
        }
    }
}

/**
 * One confirmed recurring bill.
 * Input:  [name] — the user's own word for it; [amount] — one charge, a positive magnitude (MNY-001);
 *         [cycle] — how often. Output: immutable. Changelog: 2026-12-28 — Created for ADR-0094.
 */
data class CoverBill(
    val name: String,
    val amount: Money,
    val cycle: BillCycle,
    val id: String = name,
) {
    init {
        require(amount >= Money.ZERO) { "A bill's amount is a magnitude and must not be negative, was $amount" }
    }
}

/**
 * A bill with what it costs per month and per year.
 * Input:  [name]; [monthly]; [yearly] — both exact paise, each rounded once from the charge.
 * Output: immutable. Changelog: 2026-12-28 — Created for ADR-0094.
 */
data class MonthlyBill(
    val name: String,
    val monthly: Money,
    val yearly: Money,
    val id: String = name,
)

/**
 * What was measured beyond the needs figure (ADR-0094).
 *
 * Why:  bills are counted at their spread-out monthly cost, so the rows that paid them must come
 *       out of the medians or they would be counted twice. Both medians travel, because when the user
 *       leaves bills out, needs must go back to being everything that was spent on needs, rent
 *       included.
 * Input:  [needsBesidesBills] — the needs median without the bills' own payments; **`null` when the
 *         needs figure was declared rather than observed**, so bills are inside it; [bills];
 *         [wants] and [wantsBesidesBills]; [investments] — each `null` until enough full months are
 *         recorded. Output: immutable.
 * Changelog: 2026-12-28 — Created.
 */
data class EmergencyCover(
    val needsBesidesBills: Money? = null,
    val bills: List<CoverBill> = emptyList(),
    val wants: Money? = null,
    val wantsBesidesBills: Money? = null,
    val investments: Money? = null,
)

/**
 * One line of the month of cover, for the working (P-02).
 * Input:  [part]; [monthly] — what it costs, `null` when it is not known; [state].
 * Output: immutable. Changelog: 2026-12-28 — Created for ADR-0094.
 */
data class CoverLine(
    val part: CoverPart,
    val monthly: Money?,
    val state: CoverState,
)

/**
 * Whether the needs line leaves the bills out because they have a line of their own.
 * Why:    "Needs" would then name a smaller figure than the needs the user knows. A screen asks this so
 *         it can say "besides bills". Input: the receiver. Output: [Boolean].
 * Changelog: 2026-12-28 — Created for ADR-0094.
 */
fun List<CoverLine>.countsBillsApart(): Boolean =
    any { it.part == CoverPart.SUBSCRIPTIONS && it.state == CoverState.COUNTED && it.monthly != Money.ZERO }
