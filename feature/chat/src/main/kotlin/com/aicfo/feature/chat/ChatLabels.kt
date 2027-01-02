package com.aicfo.feature.chat

import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.RefusalReason
import com.aicfo.domain.engines.chat.ReplyAuthor

/**
 * Result: the string resource for a refusal — §21.6 keeps the words here, not in an engine.
 * Why:    a `when`, so a new refusal reason fails to compile until it has words a user can read.
 * Input:  [reason]. Output: a resource id.
 */
internal fun refusalLabel(reason: RefusalReason): Int =
    when (reason) {
        RefusalReason.OUT_OF_SCOPE -> R.string.chat_refusal_out_of_scope
        RefusalReason.NOT_UNDERSTOOD -> R.string.chat_refusal_not_understood
        RefusalReason.NEEDS_PRICE -> R.string.chat_refusal_needs_price
        RefusalReason.NO_DATA -> R.string.chat_refusal_no_data
        RefusalReason.NO_MODEL -> R.string.chat_refusal_no_model
        RefusalReason.GUARDRAIL_BLOCKED -> R.string.chat_refusal_guardrail
    }

/**
 * Result: the line naming who worded an answer (P-02, CHT-005). Input: [author]. Output: a resource id.
 * Why:    a cloud failure falls back silently, so without this line nobody can tell Sarvam from the
 *         template. Changelog: 2026-12-22 — Created for ADR-0089.
 */
internal fun authorLabel(author: ReplyAuthor): Int =
    when (author) {
        ReplyAuthor.TEMPLATE -> R.string.chat_worded_on_phone
        ReplyAuthor.ON_DEVICE_MODEL -> R.string.chat_worded_by_phone_model
        ReplyAuthor.CLOUD_MODEL -> R.string.chat_worded_by_sarvam
    }

/**
 * Result: the words on a chip. Input: [intent]. Output: a resource id.
 * Why:    a `when` again — an intent added to the registry cannot ship without a question a person
 *         would actually type.
 */
@Suppress("CyclomaticComplexMethod") // a flat table: one line per intent
internal fun chipLabel(intent: ChatIntent): Int =
    when (intent) {
        ChatIntent.SPEND -> R.string.chat_chip_spend
        ChatIntent.BALANCE -> R.string.chat_chip_balance
        ChatIntent.FORECAST -> R.string.chat_chip_forecast
        ChatIntent.BUDGET -> R.string.chat_chip_budget
        ChatIntent.GOALS -> R.string.chat_chip_goals
        ChatIntent.AFFORD -> R.string.chat_chip_afford
        ChatIntent.HEALTH -> R.string.chat_chip_health
        ChatIntent.DEBT -> R.string.chat_chip_debt
        ChatIntent.BUYLIST -> R.string.chat_chip_buylist
        ChatIntent.VEHICLE -> R.string.chat_chip_vehicle
        ChatIntent.EMERGENCY_FUND -> R.string.chat_chip_emergency_fund
        ChatIntent.SUBSCRIPTIONS -> R.string.chat_chip_subscriptions
        ChatIntent.PAYDAY -> R.string.chat_chip_payday
        ChatIntent.CALCULATE -> R.string.chat_chip_calculate
    }
