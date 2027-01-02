package com.aicfo.data.repository

import com.aicfo.core.database.entity.VehicleOdometerEntity
import com.aicfo.core.database.entity.VehicleRenewalEntity
import com.aicfo.core.database.entity.VehicleServiceEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.vehicle.RenewalItem
import com.aicfo.domain.engines.vehicle.RenewalRecord

/**
 * Pure conversions from the vehicle tables' rows to the values above them (issue 10.4).
 * Why:    split out of `StoredVehicleRepository` once edit and delete pushed it past the
 *         function limit (detekt TooManyFunctions); these touch no database, so they test alone.
 * What:   the id'd history the screen edits, and a renewal row as the engine's value.
 * Result: values; nothing here reads the clock or the database.
 * Changelog: 2026-12-08 — Created; renewalOf moved here, records added.
 */
internal object VehicleRows {
    /**
     * Result: the history as id'd rows, newest first — the order a person scans for the one they
     *         just mistyped; ties broken by id so the order is stable (P-08).
     * Input:  [readings]; [services]; [renewals]. Output: `List<VehicleRecord>`.
     * Changelog: 2027-01-02 — [renewals].
     */
    fun records(
        readings: List<VehicleOdometerEntity>,
        services: List<VehicleServiceEntity>,
        renewals: List<VehicleRenewalEntity>,
    ): List<VehicleRecord> =
        (
            readings.map { VehicleRecord.Reading(it.id, it.readIsoDate, it.km) } +
                services.map { VehicleRecord.Service(it.id, it.servicedIsoDate, it.odometerKm, Money(it.costMinor)) } +
                renewals.mapNotNull { row ->
                    renewal(row)?.let { VehicleRecord.Renewal(row.id, it.lastDoneIsoDate, it.item, it.lastCost) }
                }
        ).sortedWith(compareByDescending<VehicleRecord> { it.isoDate }.thenBy { it.id })

    /**
     * Result: a renewal row as the engine's value, or `null` for an item the engine does not know.
     * Input:  [row]. Output: `RenewalRecord?`.
     */
    fun renewal(row: VehicleRenewalEntity): RenewalRecord? =
        RenewalItem.entries.firstOrNull { it.name == row.item }?.let { item ->
            RenewalRecord(item, row.lastDoneIsoDate, row.lastCostMinor?.let(::Money))
        }
}
