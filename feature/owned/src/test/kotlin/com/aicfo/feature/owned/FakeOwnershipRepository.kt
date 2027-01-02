package com.aicfo.feature.owned

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.data.repository.CareDraft
import com.aicfo.data.repository.ItemDraft
import com.aicfo.data.repository.OwnedOutflow
import com.aicfo.data.repository.OwnedRegister
import com.aicfo.data.repository.OwnershipRepository
import com.aicfo.data.repository.RenewalDraft
import com.aicfo.domain.engines.ownership.RepairVerdict
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * A recording [OwnershipRepository] (ADR-0090).
 * Why:    the view model's job is to forward what was typed; this says exactly what was forwarded.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal class FakeOwnershipRepository : OwnershipRepository {
    val register = MutableStateFlow<Result<OwnedRegister, AppError>>(Ok(OwnedFixtures.register()))

    /** Every write, in order: a draft as it came, or `"method:id"`. */
    val writes = mutableListOf<Any>()

    /** When set, every write and question is refused with it. */
    var refusal: AppError? = null

    override fun observeRegister(): Flow<Result<OwnedRegister, AppError>> = register

    override fun observePredictedOutflows(): Flow<List<OwnedOutflow>> = flowOf(emptyList())

    override suspend fun saveItem(draft: ItemDraft) = record(draft, "item")

    override suspend fun removeItem(itemId: String) = record("removeItem:$itemId", Unit)

    override suspend fun logCare(draft: CareDraft) = record(draft, Unit)

    override suspend fun removeCare(careId: String) = record("removeCare:$careId", Unit)

    override suspend fun checkRepair(
        itemId: String,
        quote: Money,
    ): Result<RepairVerdict, AppError> = refusal?.let { Err(it) } ?: Ok(OwnedFixtures.verdict(quote))

    override suspend fun saveRenewal(draft: RenewalDraft) = record(draft, "renewal")

    override suspend fun markRenewed(renewalId: String) = record("markRenewed:$renewalId", Unit)

    override suspend fun removeRenewal(renewalId: String) = record("removeRenewal:$renewalId", Unit)

    /** How long a write takes, so a test can tap twice while one is running. */
    var writeMillis = 0L

    /** Result: [value], after noting [write]; or the refusal, noting nothing. */
    private suspend fun <T> record(
        write: Any,
        value: T,
    ): Result<T, AppError> {
        delay(writeMillis)
        refusal?.let { return Err(it) }
        writes += write
        return Ok(value)
    }
}
