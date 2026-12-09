package com.aicfo.data.repository

import com.aicfo.domain.engines.vehicle.OdometerReading
import com.aicfo.domain.engines.vehicle.ServiceRecord
import com.aicfo.domain.engines.vehicle.Vehicle
import com.aicfo.domain.engines.vehicle.VehiclePrediction

/**
 * One vehicle and what the engine says about it.
 * Why:    the screen needs the prediction and the working behind it (P-02), and — since 2026-12-08
 *         — the rows themselves, so a wrong one can be corrected rather than lived with.
 * Input:  [vehicle] — as recorded; [prediction] — as of today; [readings] and [services] — the
 *         history the engine was given; [records] — the same history with row ids, newest first,
 *         for the screen's edit and delete.
 * Output: an immutable value.
 * Changelog: 2026-09-26 — Created for issue 10.4.
 *            2026-12-08 — Moved to its own file; [records] added.
 */
data class VehicleEntry(
    val vehicle: Vehicle,
    val prediction: VehiclePrediction,
    val readings: List<OdometerReading>,
    val services: List<ServiceRecord>,
    val records: List<VehicleRecord> = emptyList(),
)
