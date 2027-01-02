package com.aicfo.feature.chat

import androidx.annotation.StringRes
import com.aicfo.core.model.CalculatorKind
import com.aicfo.domain.engines.calculator.CalculatorPart

/**
 * What a calculator and its figures are called (ADR-0099; §21.6).
 * Why:    `when`s, so a new kind or figure cannot ship without words. Changelog: 2027-01-02 — Created.
 */
internal object CalculatorLabels {
    /**
     * One calculator's words.
     * Input: [title]; [amount], [rate] — its two inputs; [note] — what the answer means; [method].
     * Output: resource ids.
     */
    data class Words(
        @param:StringRes val title: Int,
        @param:StringRes val amount: Int,
        @param:StringRes val rate: Int,
        @param:StringRes val note: Int,
        @param:StringRes val method: Int,
    )

    /** Input: [kind]. Output: its words. */
    @Suppress("LongMethod") // a flat table: one entry per calculator
    fun of(kind: CalculatorKind): Words =
        when (kind) {
            CalculatorKind.BOND ->
                Words(
                    R.string.chat_calc_bond_title,
                    R.string.chat_calc_bond_amount,
                    R.string.chat_calc_bond_rate,
                    R.string.chat_calc_bond_note,
                    R.string.chat_calc_bond_method,
                )
            CalculatorKind.DEPOSIT ->
                Words(
                    R.string.chat_calc_deposit_title,
                    R.string.chat_calc_deposit_amount,
                    R.string.chat_calc_interest_rate,
                    R.string.chat_calc_deposit_note,
                    R.string.chat_calc_deposit_method,
                )
            CalculatorKind.MONTHLY_INVESTMENT ->
                Words(
                    R.string.chat_calc_monthly_title,
                    R.string.chat_calc_monthly_amount,
                    R.string.chat_calc_return_rate,
                    R.string.chat_calc_monthly_note,
                    R.string.chat_calc_monthly_method,
                )
            CalculatorKind.LOAN_EMI ->
                Words(
                    R.string.chat_calc_loan_title,
                    R.string.chat_calc_loan_amount,
                    R.string.chat_calc_interest_rate,
                    R.string.chat_calc_loan_note,
                    R.string.chat_calc_loan_method,
                )
            CalculatorKind.SAVINGS_GOAL ->
                Words(
                    R.string.chat_calc_goal_title,
                    R.string.chat_calc_goal_amount,
                    R.string.chat_calc_return_rate,
                    R.string.chat_calc_goal_note,
                    R.string.chat_calc_monthly_method,
                )
            CalculatorKind.INFLATION ->
                Words(
                    R.string.chat_calc_inflation_title,
                    R.string.chat_calc_inflation_amount,
                    R.string.chat_calc_inflation_rate,
                    R.string.chat_calc_inflation_note,
                    R.string.chat_calc_inflation_method,
                )
        }

    /** Input: [part]. Output: what that figure is called. */
    @StringRes
    @Suppress("CyclomaticComplexMethod") // a flat table: one line per figure
    fun of(part: CalculatorPart): Int =
        when (part) {
            CalculatorPart.TOTAL_BACK -> R.string.chat_calc_total_back
            CalculatorPart.WORTH_AT_END -> R.string.chat_calc_worth_at_end
            CalculatorPart.MONTHLY_PAYMENT -> R.string.chat_calc_monthly_payment
            CalculatorPart.MONTHLY_SAVING -> R.string.chat_calc_monthly_saving
            CalculatorPart.PRICE_LATER -> R.string.chat_calc_price_later
            CalculatorPart.AMOUNT_RETURNED -> R.string.chat_calc_amount_returned
            CalculatorPart.AMOUNT_INVESTED, CalculatorPart.PAID_IN -> R.string.chat_calc_put_in
            CalculatorPart.LOAN_REPAID -> R.string.chat_calc_loan_repaid
            CalculatorPart.PRICE_NOW -> R.string.chat_calc_price_now
            CalculatorPart.INTEREST_PAID -> R.string.chat_calc_interest_paid
            CalculatorPart.INTEREST_EARNED -> R.string.chat_calc_interest_earned
            CalculatorPart.GROWTH -> R.string.chat_calc_growth
            CalculatorPart.INTEREST_COST -> R.string.chat_calc_interest_cost
            CalculatorPart.RISE -> R.string.chat_calc_rise
            CalculatorPart.YEARLY_INTEREST -> R.string.chat_calc_yearly_interest
            CalculatorPart.PRICE_TODAY -> R.string.chat_calc_price_today
            CalculatorPart.TOTAL_PAID -> R.string.chat_calc_total_paid
            CalculatorPart.BUYS_THEN -> R.string.chat_calc_buys_then
        }
}
