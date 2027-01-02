package com.aicfo.feature.chat

import androidx.annotation.StringRes
import com.aicfo.domain.engines.chat.ToolName

/**
 * The full screen behind an answer (ADR-0094; ARC-001).
 * Why:    a feature may not know another feature's route, so chat names the place and `:app` goes there.
 * Input:  [label] — the words on the button. Changelog: 2026-12-28 — Created.
 */
enum class ChatLink(
    @param:StringRes val label: Int,
) {
    /** Safe to spend, the forecast and the health score live on the dashboard. */
    HOME(R.string.chat_open_home),

    /** The ledger, and the recurring payments waiting to be confirmed. */
    TRANSACTIONS(R.string.chat_open_transactions),

    /** The budgets. */
    BUDGETS(R.string.chat_open_budgets),

    /** The goals. */
    GOALS(R.string.chat_open_goals),

    /** The purchase advisor and the buy list. */
    ADVISOR(R.string.chat_open_advisor),

    /** Prepay or invest, and which debt first. */
    SIMULATORS(R.string.chat_open_simulators),

    /** The vehicles. */
    VEHICLES(R.string.chat_open_vehicles),

    /** The emergency fund. */
    EMERGENCY_FUND(R.string.chat_open_emergency_fund),

    /** Income and payday, in settings. */
    MONTHLY_MONEY(R.string.chat_open_monthly_money),
    ;

    companion object {
        /**
         * Which screen shows what a tool read. Input: [tool]. Output: the link, or `null` for a tool
         * chat never answers with and for the calculators, which have no screen of their own.
         */
        fun behind(tool: ToolName): ChatLink? =
            when (tool) {
                ToolName.GET_BALANCE, ToolName.GET_FORECAST, ToolName.GET_HEALTH_SCORE -> HOME
                ToolName.QUERY_SPEND, ToolName.GET_SUBSCRIPTIONS -> TRANSACTIONS
                ToolName.GET_BUDGET_STATUS -> BUDGETS
                ToolName.GET_GOALS -> GOALS
                ToolName.PURCHASE_CHECK, ToolName.REVIEW_BUYLIST -> ADVISOR
                ToolName.SIMULATE -> SIMULATORS
                ToolName.GET_VEHICLE_STATUS -> VEHICLES
                ToolName.GET_EMERGENCY_FUND -> EMERGENCY_FUND
                ToolName.GET_PAYDAY -> MONTHLY_MONEY
                ToolName.EXPLAIN_INSIGHT, ToolName.CREATE_TXN_DRAFT, ToolName.MARKET_STATUS,
                ToolName.OPPORTUNITY_CHECK, ToolName.ADD_TO_BUYLIST, ToolName.CONVERT_CURRENCY,
                ToolName.CALCULATE,
                -> null
            }
    }
}
