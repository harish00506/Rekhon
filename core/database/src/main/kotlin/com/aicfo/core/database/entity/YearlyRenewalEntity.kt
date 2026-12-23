package com.aicfo.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Something the household pays for once a year, such as a website domain (schema 36; ADR-0090).
 *
 * Why:  a domain is not a thing that ages, so it does not belong in `appliance`: it has a date it
 *       lapses on and a price, and marking it renewed moves the date on a year.
 * Result: AI-OWN's `YearlyRenewal`.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 *
 * Input:  [id]; [profileId]; [label]; [kind] — a `RenewalKind` name; [dueIsoDate] — the next renewal,
 *         ISO (TIM-002); [costMinor] — paise (MNY-001), or `null` when unknown; the tombstone
 *         (DB-002) and timestamps.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "yearly_renewal",
    indices = [Index(value = ["profile_id", "deleted_at_utc_millis"])],
)
data class YearlyRenewalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "label")
    val label: String,
    @ColumnInfo(name = "kind")
    val kind: String,
    @ColumnInfo(name = "due_iso_date")
    val dueIsoDate: String,
    @ColumnInfo(name = "cost_minor")
    val costMinor: Long? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)
