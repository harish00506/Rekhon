package com.aicfo.feature.vehicle

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.VehicleEntry
import com.aicfo.data.repository.VehicleRecord
import com.aicfo.domain.engines.vehicle.DueBasis
import com.aicfo.domain.engines.vehicle.VehicleAlert
import com.aicfo.domain.engines.vehicle.VehicleAlertKind
import kotlin.math.absoluteValue

// The sentences a vehicle card is made of (issue 10.4; P-02, §21.6).
//
// Why:  the engine returns figures and the screen owns the words (P-03). Kept apart from the card's
//       layout, which changes for different reasons, so each file stays one job.
// What: the due date and why, the cost range, the rate, an alert, the history count, one record.
// Result: localised strings built from `strings.xml`, never from an engine.
// Changelog: 2026-12-08 — Moved out of VehicleCard.kt; recordSentence added.

/** Result: the due-date sentence, naming which limit decided it (P-02). Input: [entry]. */
@Composable
internal fun dueSentence(entry: VehicleEntry): String {
    val next = entry.prediction.nextService
    val odometer = next.dueOdometerKm
    return when {
        next.basis == DueBasis.DISTANCE && odometer != null ->
            stringResource(R.string.vehicles_due_distance, DateFormatter.day(next.dueIsoDate), odometer.toString())
        odometer != null ->
            stringResource(
                R.string.vehicles_due_time,
                DateFormatter.day(next.dueIsoDate),
                odometer.toString(),
            )
        else -> stringResource(R.string.vehicles_due_odometer_unknown, DateFormatter.day(next.dueIsoDate))
    }
}

/** Result: the cost sentence, or `null` when no price is known in this currency (ADR-0093). Input: [entry]. */
@Composable
internal fun costSentence(entry: VehicleEntry): String? {
    val cost = entry.prediction.predictedCost ?: return null
    val low = maskedAmount(cost.low)
    val high = maskedAmount(cost.high)
    return if (entry.prediction.personalIndexBps == null) {
        stringResource(R.string.vehicles_expect, low, high)
    } else {
        stringResource(R.string.vehicles_expect_personal, low, high)
    }
}

/** Result: the rate sentence, or the honest admission that there is not one yet. Input: [entry]. */
@Composable
internal fun rateSentence(entry: VehicleEntry): String =
    if (entry.prediction.kmPerMonth > 0L) {
        stringResource(R.string.vehicles_rate, entry.prediction.kmPerMonth.toString())
    } else {
        stringResource(R.string.vehicles_rate_unknown)
    }

/** Result: one alert in words, with a pluralised day count (§21.6). Input: [alert]. */
@Composable
internal fun alertSentence(alert: VehicleAlert): String {
    val days =
        pluralStringResource(
            R.plurals.vehicles_days,
            alert.daysAway.absoluteValue.toInt(),
            alert.daysAway.absoluteValue.toInt(),
        )
    return when (alert.kind) {
        VehicleAlertKind.SERVICE_DUE -> stringResource(R.string.vehicles_alert_service_due, days)
        VehicleAlertKind.SERVICE_OVERDUE -> stringResource(R.string.vehicles_alert_service_overdue, days)
        VehicleAlertKind.RENEWAL_DUE -> stringResource(R.string.vehicles_alert_renewal_due, days)
        VehicleAlertKind.RENEWAL_EXPIRED -> stringResource(R.string.vehicles_alert_renewal_expired, days)
    }
}

/** Result: what the prediction was made from, so the user can judge it (P-02). Input: [entry]. */
@Composable
internal fun historySentence(entry: VehicleEntry): String {
    val readings = pluralStringResource(R.plurals.vehicles_readings, entry.readings.size, entry.readings.size)
    val services = pluralStringResource(R.plurals.vehicles_services, entry.services.size, entry.services.size)
    return stringResource(R.string.vehicles_history, "$readings, $services")
}

/**
 * Result: one history row in words — "Odometer 44000 km" or "Service, ₹5,000.00 at 40000 km".
 * Input: [record]. Output: the sentence. Changelog: 2026-12-08 — Created. 2027-01-02 — Renewals.
 */
@Composable
internal fun recordSentence(record: VehicleRecord): String =
    when (record) {
        is VehicleRecord.Reading -> stringResource(R.string.vehicles_record_reading, record.km.toString())
        is VehicleRecord.Service ->
            stringResource(
                R.string.vehicles_record_service,
                maskedAmount(record.cost),
                record.odometerKm.toString(),
            )
        is VehicleRecord.Renewal -> {
            val item = stringResource(renewalLabel(record.item))
            record.cost?.let { stringResource(R.string.vehicles_record_renewal, item, maskedAmount(it)) }
                ?: stringResource(R.string.vehicles_record_renewal_unpriced, item)
        }
    }
