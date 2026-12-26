package com.aicfo.domain.engines.vehicle

import com.aicfo.core.model.AppCurrency

/** The alerts whose amount is the knowledge base's own price. */
private val SERVICE_ALERTS = setOf(VehicleAlertKind.SERVICE_DUE, VehicleAlertKind.SERVICE_OVERDUE)

/**
 * A prediction with only the prices that are true in [currency] (ADR-0093).
 *
 * Why:  the knowledge base prices a service in rupees. Once the household has recorded its own bills
 *       the range is scaled to them, so it is already in their money; before that it is the book's
 *       rupee range, and showing ₹4,000 as $4,000 would be an invented figure (P-03).
 * What: keeps the dates, and drops the service cost from the range, the alerts and the forecast.
 * Result: unchanged for rupees, or when the range came from the household's own bills.
 * Input:  the receiver — AI-VEH's answer; [currency] — the profile's. Output: [VehiclePrediction].
 * Changelog: 2026-12-26 — Created.
 */
fun VehiclePrediction.inCurrency(currency: AppCurrency): VehiclePrediction =
    if (currency == AppCurrency.INR || personalIndexBps != null) {
        this
    } else {
        copy(
            predictedCost = null,
            alerts = alerts.map { if (it.kind in SERVICE_ALERTS) it.copy(amount = null) else it },
            scheduled = scheduled.filterNot { it.label == PredictedOutflowLabel.SERVICE },
        )
    }
