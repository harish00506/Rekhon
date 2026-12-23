package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.ownership.RepairVerdict
import kotlinx.coroutines.flow.Flow

/**
 * The things the household owns and what it renews every year (ADR-0090; §12, ARC-005).
 *
 * Why:  the screen, the forecast and the insight feed all ask about the same register, and one
 *       owner is what keeps their dates the same (ADR-0007).
 * What: the register as a flow, the writes that feed it, and the dated costs for the forecast.
 * Result: refusals come back as `Err(Validation("ownership.<field>"))`. Everything stays on the
 *       device (P-01), and nothing is ever bought or renewed from here (P-07).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
interface OwnershipRepository {
    /** Result: the active profile's register, again on every change. Input: none. */
    fun observeRegister(): Flow<Result<OwnedRegister, AppError>>

    /** Result: the dated costs still to come. Input: none. Output: a flow, empty when there are none. */
    fun observePredictedOutflows(): Flow<List<OwnedOutflow>>

    /** Result: the item is added, or changed when the draft has an id. Input: [draft]. Output: its id. */
    suspend fun saveItem(draft: ItemDraft): Result<String, AppError>

    /** Result: the item leaves the list; its history is kept (DB-002). Input: [itemId]. */
    suspend fun removeItem(itemId: String): Result<Unit, AppError>

    /** Result: a service or repair is on file. Input: [draft]. */
    suspend fun logCare(draft: CareDraft): Result<Unit, AppError>

    /** Result: a mistaken service or repair stops counting. Input: [careId]. */
    suspend fun removeCare(careId: String): Result<Unit, AppError>

    /**
     * Asks AI-OWN whether a repair is worth its price. Nothing is stored.
     * Result: the advice with the figures compared. Input: [itemId]; [quote]. Output: [RepairVerdict].
     */
    suspend fun checkRepair(
        itemId: String,
        quote: Money,
    ): Result<RepairVerdict, AppError>

    /** Result: the renewal is added, or changed when the draft has an id. Input: [draft]. */
    suspend fun saveRenewal(draft: RenewalDraft): Result<String, AppError>

    /** Result: the renewal's date moves to its next year. Input: [renewalId]. */
    suspend fun markRenewed(renewalId: String): Result<Unit, AppError>

    /** Result: the renewal leaves the list. Input: [renewalId]. */
    suspend fun removeRenewal(renewalId: String): Result<Unit, AppError>
}
