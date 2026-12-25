package com.aicfo.core.database.dao

import androidx.room.Dao
import androidx.room.Query

/**
 * Clears the tombstone on a row the user has just deleted (ADR-0091; DB-002, DB-003).
 *
 * Why:  every delete in this app is a tombstone, but only transactions could be brought back. Undo
 *       needs the mirror of each `softDelete`, and one small DAO keeps those mirrors together
 *       instead of adding one to each of four DAOs in a file that is already too long.
 * What: one restore per kind of thing the app deletes on a single tap.
 * Result: `DeletedItemRepository` can undo a delete with no schema change.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 *
 * Every query filters on `profile_id`, so an undo can never reach another profile's row (P-01).
 */
@Dao
interface TombstoneDao {
    /**
     * Brings one soft-deleted account back.
     * Result: it returns to every read. `0` when the id names nothing deleted in this profile.
     * Input:  [profileId]; [id]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     */
    @Query(
        "UPDATE account SET deleted_at_utc_millis = NULL, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restoreAccount(
        profileId: String,
        id: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Brings one soft-deleted goal back.
     * Result: it returns to every read. `0` when the id names nothing deleted in this profile.
     * Input:  [profileId]; [id]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     */
    @Query(
        "UPDATE goal SET deleted_at_utc_millis = NULL, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restoreGoal(
        profileId: String,
        id: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Brings one soft-deleted budget back.
     * Result: it returns to every read. `0` when the id names nothing deleted in this profile.
     * Input:  [profileId]; [id]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     */
    @Query(
        "UPDATE budget SET deleted_at_utc_millis = NULL, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restoreBudget(
        profileId: String,
        id: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Brings one soft-deleted holding back.
     * Result: it returns to every read. `0` when the id names nothing deleted in this profile.
     * Input:  [profileId]; [id]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     */
    @Query(
        "UPDATE investment_holding SET deleted_at_utc_millis = NULL, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restoreHolding(
        profileId: String,
        id: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Brings back the lots that were deleted together with a holding.
     * Why:    a lot the user had removed on its own, earlier, must stay removed, or the holding would
     *         come back with a purchase the user had corrected away and its return would be wrong.
     *         `deleteHolding` stamps the holding and its lots with one timestamp, and that shared
     *         stamp is what identifies them. **Must run before [restoreHolding]**, which clears it.
     * Result: the lots return to every read. `0` for a holding that had none, which is not a failure.
     * Input:  [profileId]; [holdingId]; [updatedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE investment_lot SET deleted_at_utc_millis = NULL, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND holding_id = :holdingId AND deleted_at_utc_millis = (" +
            "SELECT deleted_at_utc_millis FROM investment_holding " +
            "WHERE profile_id = :profileId AND id = :holdingId)",
    )
    suspend fun restoreLotsDeletedWith(
        profileId: String,
        holdingId: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Makes a dismissed bank-alert draft wait for a decision again.
     * Why:    a dismissal is a status, not a tombstone, so its reverse is the status before it. Only a
     *         dismissed row matches: an accepted draft already became a transaction, and reopening it
     *         would offer the same payment twice.
     * Result: the draft is back in the list. `0` when the id names nothing dismissed in this profile.
     * Input:  [profileId]; [id]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     */
    @Query(
        "UPDATE sms_draft SET status = 'pending', updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id AND status = 'dismissed'",
    )
    suspend fun reopenSmsDraft(
        profileId: String,
        id: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Forgets that the user rejected one proposed repeat, so it is proposed again.
     * Why:    **a real delete, the one exception to DB-002 here.** The row is not something the user
     *         owns; it records only the answer "no". Every surviving row counts as an answer
     *         (`observeDecidedRules` filters nothing, tombstones included), so taking the answer back
     *         means having no row, which is exactly the state before the tap.
     * Result: the proposal returns. `0` when the id names no rejected rule in this profile; a rule the
     *         user confirmed never matches.
     * Input:  [profileId]; [id]. Output: rows affected.
     */
    @Query(
        "DELETE FROM recurring_rule " +
            "WHERE profile_id = :profileId AND id = :id AND dismissed_at_utc_millis IS NOT NULL",
    )
    suspend fun forgetDismissedRule(
        profileId: String,
        id: String,
    ): Int
}
