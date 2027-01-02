package com.aicfo.data.repository

import com.aicfo.core.database.entity.SmsDraftEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.sms.SmsDirection
import com.aicfo.domain.engines.sms.SmsRules
import java.time.LocalDate

/**
 * One parsed alert awaiting a decision, as anything above the data layer sees it (issue 3.9).
 *
 * Why:    a domain-side value rather than `SmsDraftEntity`, because ARC-005 says a ViewModel never
 *         sees a Room type. [isLowConfidence] is resolved here rather than exposing the raw
 *         threshold, so the screen never has to know what the rulebook's floor is — moving that
 *         floor changes what is flagged without touching a line of UI.
 * Result: the element of [SmsRepository.observePending].
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *
 * Input:  [id] — the draft row; [sender] — the DLT header, shown so the user can recognise it;
 *         [amount] — a positive magnitude in paise (MNY-001); [direction]; [bookedOn];
 *         [counterparty] and [accountTail] — best-effort, `null` when the alert named none;
 *         [confidenceBps] (MNY-002); [isLowConfidence] — whether the screen must flag it.
 * Output: an immutable value.
 */
data class SmsDraft(
    val id: String,
    val sender: String,
    val amount: Money,
    val direction: SmsDirection,
    val bookedOn: LocalDate,
    val counterparty: String?,
    val accountTail: String?,
    val confidenceBps: Int,
    val isLowConfidence: Boolean,
)

/**
 * Maps a row to the value callers see (ARC-005).
 * Result: the [SmsDraft]. Input: the receiver. Output: [SmsDraft].
 * Changelog: 2026-08-07 — Created for issue 3.9.
 */
internal fun SmsDraftEntity.toDraft(): SmsDraft =
    SmsDraft(
        id = id,
        sender = sender,
        amount = Money(amountMinor),
        direction = if (direction == DIRECTION_CREDIT) SmsDirection.CREDIT else SmsDirection.DEBIT,
        bookedOn = LocalDate.parse(bookedOn),
        counterparty = counterparty,
        accountTail = accountTail,
        confidenceBps = confidenceBps,
        // Resolved here so the screen never has to know the rulebook's floor — moving it
        // changes what is flagged without touching a line of UI.
        isLowConfidence = confidenceBps < SmsRules().lowConfidenceBps,
    )

/** How a credit is stored in the draft table. */
private const val DIRECTION_CREDIT = "credit"
