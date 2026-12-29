package com.aicfo.data.repository

import com.aicfo.core.model.Money

/**
 * A bill the user said they no longer pay (ADR-0094).
 * Why:    the undo has to outlast the screen the bill was stopped on, so stopped bills are listed.
 * Input:  [id] — what [BillRepository.resume] takes; [name] — the user's own word for it; [amount] — one
 *         charge, positive; [stoppedOnIsoDate] — the profile's day it was stopped (TIM-002).
 * Output: an immutable value. Changelog: 2026-12-29 — Created.
 */
data class StoppedBill(
    val id: String,
    val name: String,
    val amount: Money,
    val stoppedOnIsoDate: String,
)
