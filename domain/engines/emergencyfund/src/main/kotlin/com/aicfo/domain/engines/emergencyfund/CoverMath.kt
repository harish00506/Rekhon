package com.aicfo.domain.engines.emergencyfund

import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money

/**
 * `RULE-EMF-COVER`: what one month of cover is made of (ADR-0094).
 *
 * Why:  shared by the assessment and the what-if, so a switch in chat and the saved fund cannot
 *       disagree about the same choice.
 * Result: the lines, their total, and each bill's monthly cost. All `Long` paise (MNY-001).
 * Input:  [rules] — how long a year is. Changelog: 2026-12-28 — Created.
 */
internal class CoverMath(private val rules: EmergencyFundRules) {
    /**
     * The parts of a month, each with whether it is counted.
     * Why:    with bills counted, needs and wants are the medians **without** the bills' payments;
     *         with bills left out, they are the whole medians. Either way each rupee appears once.
     * Result: needs first, then the optional parts; only needs when nothing else was measured.
     * Input:  [needs] — the needs figure, `null` when unknown; [cover]; [choice]. Output: the lines.
     */
    fun lines(
        needs: Money?,
        cover: EmergencyCover?,
        choice: EmergencyCoverChoice,
    ): List<CoverLine> {
        if (cover == null) return listOf(CoverLine(CoverPart.NEEDS, needs, CoverState.COUNTED))
        val billsAreInside = needs != null && cover.needsBesidesBills == null
        val countBills = choice.subscriptions && !billsAreInside
        val billsState = if (billsAreInside) CoverState.INSIDE_NEEDS else stateOf(choice.subscriptions)
        val wants = if (countBills) cover.wantsBesidesBills else cover.wants
        return listOf(
            CoverLine(CoverPart.NEEDS, if (countBills) cover.needsBesidesBills else needs, CoverState.COUNTED),
            CoverLine(CoverPart.SUBSCRIPTIONS, bills(cover.bills).total(), billsState),
            measured(CoverPart.WANTS, wants, choice.wants),
            measured(CoverPart.INVESTMENTS, cover.investments, choice.investments),
        )
    }

    /**
     * The month of cover the counted lines add up to.
     * Result: the total, or `null` when needs are unknown: a target built from subscriptions alone
     *         would look small and be wrong (P-03). Input: [lines]. Output: [Money]?.
     */
    fun total(lines: List<CoverLine>): Money? {
        val counted = lines.filter { it.state == CoverState.COUNTED }.map { it.monthly }
        return if (counted.any { it == null }) null else counted.filterNotNull().fold(Money.ZERO, Money::plus)
    }

    /**
     * Each bill's cost per month and per year.
     * Result: dearest first, then by name, so the order never shuffles (P-08). Input: [bills].
     * Output: `List<MonthlyBill>`.
     */
    fun bills(bills: List<CoverBill>): List<MonthlyBill> =
        bills
            .map { MonthlyBill(it.name, perMonth(it), perYear(it), it.id) }
            .sortedWith(compareByDescending<MonthlyBill> { it.monthly }.thenBy { it.name }.thenBy { it.id })

    /** One bill's yearly cost. Input: [bill]. Output: paise, half-even. */
    private fun perYear(bill: CoverBill): Money =
        when (val cycle = bill.cycle) {
            is BillCycle.Months -> scale(bill.amount, rules.monthsPerYear, cycle.count)
            is BillCycle.Days -> scale(bill.amount, rules.daysPerYear, cycle.count)
        }

    /** One bill's monthly cost, from the charge itself so it is rounded once. Input: [bill]. */
    private fun perMonth(bill: CoverBill): Money =
        when (val cycle = bill.cycle) {
            is BillCycle.Months -> scale(bill.amount, 1, cycle.count)
            is BillCycle.Days ->
                scale(
                    bill.amount,
                    rules.daysPerYear,
                    Math.multiplyExact(cycle.count, rules.monthsPerYear),
                )
        }

    /**
     * An amount times a fraction, rounded half to even (§21.4).
     * Why:    in `Long`, so no `Double` touches money and an overflow throws instead of wrapping.
     * Result: `amount × numerator ÷ denominator`. Input: [amount] — not negative; [numerator];
     *         [denominator] — positive. Output: [Money].
     */
    private fun scale(
        amount: Money,
        numerator: Int,
        denominator: Int,
    ): Money {
        val scaled = Math.multiplyExact(amount.minor, numerator.toLong())
        val whole = scaled / denominator
        val twiceRest = scaled % denominator * 2
        val roundUp = twiceRest > denominator || (twiceRest == denominator.toLong() && whole % 2 == 1L)
        return Money(if (roundUp) whole + 1 else whole)
    }

    /**
     * A part that needs months of history before it means anything.
     * Result: its line; not counted while [monthly] is `null`, whatever the user chose, so an unknown
     *         want never makes the whole month unknown. Input: [part]; [monthly]; [counted].
     */
    private fun measured(
        part: CoverPart,
        monthly: Money?,
        counted: Boolean,
    ): CoverLine = CoverLine(part, monthly, if (monthly == null) CoverState.NOT_MEASURED else stateOf(counted))

    /** Input: [counted]. Output: the state of an optional part. */
    private fun stateOf(counted: Boolean): CoverState = if (counted) CoverState.COUNTED else CoverState.LEFT_OUT

    /** Input: the receiver. Output: what the bills cost together each month. */
    private fun List<MonthlyBill>.total(): Money = fold(Money.ZERO) { sum, bill -> sum + bill.monthly }
}
