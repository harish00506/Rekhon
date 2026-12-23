package com.aicfo.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aicfo.core.database.entity.ApplianceEntity
import com.aicfo.core.database.entity.ApplianceServiceEntity
import com.aicfo.core.database.entity.YearlyRenewalEntity
import kotlinx.coroutines.flow.Flow

/**
 * What the "things you own" screen reads and writes beyond [ApplianceDao] (ADR-0090).
 *
 * Why:  [ApplianceDao] was built for one appliance at a time; a list that updates itself needs every
 *       service row as a flow, single rows to edit, soft deletes, and the yearly renewals.
 * Result: every query filters on `profile_id` (`ProfileScopingTest`), and a delete is a tombstone
 *       (DB-002).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Dao
interface OwnershipDao {
    /** Result: every live service and repair, newest first. Input: [profileId]. Output: a flow. */
    @Query(
        "SELECT * FROM appliance_service WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY serviced_iso_date DESC, id",
    )
    fun observeCare(profileId: String): Flow<List<ApplianceServiceEntity>>

    /** Result: every live renewal, soonest first. Input: [profileId]. Output: a flow. */
    @Query(
        "SELECT * FROM yearly_renewal WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY due_iso_date, id",
    )
    fun observeRenewals(profileId: String): Flow<List<YearlyRenewalEntity>>

    /** Result: one live item, or `null`. Input: [profileId]; [id]. */
    @Query(
        "SELECT * FROM appliance WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun findItem(
        profileId: String,
        id: String,
    ): ApplianceEntity?

    /** Result: one live renewal, or `null`. Input: [profileId]; [id]. */
    @Query(
        "SELECT * FROM yearly_renewal WHERE profile_id = :profileId AND id = :id " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun findRenewal(
        profileId: String,
        id: String,
    ): YearlyRenewalEntity?

    /** Result: the renewal is stored, replacing one with the same id. Input: [renewal]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRenewal(renewal: YearlyRenewalEntity)

    /** Result: the item leaves the list. Input: [profileId]; [id]; [atUtcMillis]. */
    @Query(
        "UPDATE appliance SET deleted_at_utc_millis = :atUtcMillis, updated_at_utc_millis = :atUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id",
    )
    suspend fun softDeleteItem(
        profileId: String,
        id: String,
        atUtcMillis: Long,
    )

    /** Result: the service or repair stops counting. Input: [profileId]; [id]; [atUtcMillis]. */
    @Query(
        "UPDATE appliance_service SET deleted_at_utc_millis = :atUtcMillis, " +
            "updated_at_utc_millis = :atUtcMillis WHERE profile_id = :profileId AND id = :id",
    )
    suspend fun softDeleteCare(
        profileId: String,
        id: String,
        atUtcMillis: Long,
    )

    /** Result: the renewal leaves the list. Input: [profileId]; [id]; [atUtcMillis]. */
    @Query(
        "UPDATE yearly_renewal SET deleted_at_utc_millis = :atUtcMillis, " +
            "updated_at_utc_millis = :atUtcMillis WHERE profile_id = :profileId AND id = :id",
    )
    suspend fun softDeleteRenewal(
        profileId: String,
        id: String,
        atUtcMillis: Long,
    )
}
