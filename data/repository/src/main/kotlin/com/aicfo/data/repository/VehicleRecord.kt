package com.aicfo.data.repository

import com.aicfo.core.model.Money
import com.aicfo.domain.engines.vehicle.RenewalItem

/**
 * One line of a vehicle's history, with the id that lets a person correct or take it back.
 *
 * Why:  the screen listed only counts ("1 reading, 1 service recorded"), so a mistyped odometer
 *       figure steered every prediction afterwards and there was no way to reach it (screen review
 *       2026-12-08). The engine's own values carry no id — it has no business with one — so the
 *       repository hands the screen this alongside them.
 * What: sealed, because a reading has no cost and a service always has one: a nullable cost
 *       would let a screen show "₹—" for a row that cannot have a price (§21.6, null-hostile models).
 * Result: the screen can say which row to change, and the repository knows which table holds it.
 * Changelog: 2026-12-08 — Created.
 *            2027-01-02 — [Renewal]: a saved one was shown nowhere, so it looked lost.
 */
sealed interface VehicleRecord {
    /** The row's id in its own table. */
    val id: String

    /** The day it happened, ISO `yyyy-MM-dd` (TIM-002). */
    val isoDate: String

    /**
     * An odometer reading.
     * Input: [id]; [isoDate]; [km] — the odometer that day. Output: an immutable value.
     */
    data class Reading(
        override val id: String,
        override val isoDate: String,
        val km: Long,
    ) : VehicleRecord

    /**
     * A service that was paid for.
     * Input: [id]; [isoDate]; [odometerKm] — the odometer at the service; [cost] — what was paid
     *        (MNY-001). Output: an immutable value.
     */
    data class Service(
        override val id: String,
        override val isoDate: String,
        val odometerKm: Long,
        val cost: Money,
    ) : VehicleRecord

    /**
     * The last time a policy or certificate was renewed; there is one per [item].
     * Input: [id]; [isoDate]; [item]; [cost] — `null` when the person did not say. Output: an immutable value.
     */
    data class Renewal(
        override val id: String,
        override val isoDate: String,
        val item: RenewalItem,
        val cost: Money?,
    ) : VehicleRecord
}
