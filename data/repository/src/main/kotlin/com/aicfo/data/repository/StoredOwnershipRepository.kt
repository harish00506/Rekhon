package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.map
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.ApplianceEntity
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.ownership.RepairVerdict
import com.aicfo.domain.engines.ownership.types.RenewalStage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * The Room-backed [OwnershipRepository] (ADR-0090).
 *
 * Why:  owned items live in the `appliance` tables issue 13.2 built, so an AC and a headset are one
 *       list; `yearly_renewal` holds the domains.
 * Result: a write is checked by AI-OWN before it is stored, so a row that would break the register
 *         never gets in. Reads follow the active profile (ADR-0006).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 * Input:  [database]; [reader]; [clock]; [dispatchers]; [activeProfileId]; [rows];
 *         [activeCurrency].
 */
@Suppress("TooManyFunctions", "LongParameterList") // ten are the interface, three they share; one per seam
internal class StoredOwnershipRepository(
    private val database: CfoDatabase,
    private val reader: OwnershipReader,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
    private val rows: OwnershipRows,
    private val activeCurrency: Flow<AppCurrency> = flowOf(AppCurrency.DEFAULT),
) : OwnershipRepository {
    private val dao get() = database.ownershipDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRegister(): Flow<Result<OwnedRegister, AppError>> =
        activeProfileId.flatMapLatest { profileId ->
            combine(
                database.applianceDao().observeAll(profileId),
                dao.observeCare(profileId),
                dao.observeRenewals(profileId),
            ) { items, care, renewals -> reader.register(items, care, renewals, activeCurrency.first()) }
        }.flowOn(dispatchers.io)

    override fun observePredictedOutflows(): Flow<List<OwnedOutflow>> =
        observeRegister().map { result -> (result as? Ok)?.value?.let(OwnershipSignals::outflows).orEmpty() }

    override suspend fun saveItem(draft: ItemDraft): Result<String, AppError> =
        write { profileId ->
            val existing = draft.id?.let { dao.findItem(profileId, it) }
            when {
                draft.label.isBlank() -> Err(AppError.Validation(FIELD_LABEL))
                draft.id != null && existing == null -> Err(AppError.NotFound)
                else -> store(rows.item(draft, existing, profileId))
            }
        }

    /**
     * Stores an item once AI-OWN and its own history accept it.
     * Result: the item's id, or the refusal. Input: [row]. Output: `Result<String, AppError>`.
     */
    private suspend fun store(row: ApplianceEntity): Result<String, AppError> {
        val care = database.applianceDao().servicesFor(row.profileId, row.id)
        val latest = (care.map { it.servicedIsoDate } + clock.today().toString()).min()
        return reader.assess(items = listOf(reader.itemOf(row, care))).flatMap {
            if (row.purchasedOnIsoDate > latest) {
                Err(AppError.Validation(FIELD_PURCHASED))
            } else {
                save(row.id) { database.applianceDao().upsert(row) }
            }
        }
    }

    override suspend fun removeItem(itemId: String): Result<Unit, AppError> =
        write { profileId -> save(Unit) { dao.softDeleteItem(profileId, itemId, clock.nowUtcMillis()) } }

    override suspend fun logCare(draft: CareDraft): Result<Unit, AppError> =
        write { profileId ->
            val item = dao.findItem(profileId, draft.itemId)
            val row = rows.care(draft, profileId)
            when {
                item == null -> Err(AppError.NotFound)
                draft.onIsoDate !in item.purchasedOnIsoDate..clock.today().toString() ->
                    Err(AppError.Validation(FIELD_CARE))
                else ->
                    reader.assess(items = listOf(reader.itemOf(item, listOf(row)))).flatMap {
                        save(Unit) { database.applianceDao().upsertService(row) }
                    }
            }
        }

    override suspend fun removeCare(careId: String): Result<Unit, AppError> =
        write { profileId -> save(Unit) { dao.softDeleteCare(profileId, careId, clock.nowUtcMillis()) } }

    override suspend fun checkRepair(
        itemId: String,
        quote: Money,
    ): Result<RepairVerdict, AppError> =
        write { profileId ->
            when (val row = dao.findItem(profileId, itemId)) {
                null -> Err(AppError.NotFound)
                else -> {
                    val care = database.applianceDao().servicesFor(profileId, itemId)
                    val item = reader.itemOf(row, care).copy(repairQuote = quote)
                    reader.assess(items = listOf(item)).map { checkNotNull(it.items.single().repair) }
                }
            }
        }

    override suspend fun saveRenewal(draft: RenewalDraft): Result<String, AppError> =
        write { profileId ->
            val existing = draft.id?.let { dao.findRenewal(profileId, it) }
            when {
                draft.label.isBlank() -> Err(AppError.Validation(FIELD_LABEL))
                draft.id != null && existing == null -> Err(AppError.NotFound)
                else -> {
                    val row = rows.renewal(draft, existing, profileId)
                    reader.assess(renewals = listOf(reader.renewalOf(row))).flatMap {
                        save(row.id) { dao.upsertRenewal(row) }
                    }
                }
            }
        }

    override suspend fun markRenewed(renewalId: String): Result<Unit, AppError> =
        write { profileId ->
            when (val row = dao.findRenewal(profileId, renewalId)) {
                null -> Err(AppError.NotFound)
                else ->
                    reader.assess(renewals = listOf(reader.renewalOf(row))).flatMap { overview ->
                        val answer = overview.renewals.single()
                        val renewed =
                            row.copy(dueIsoDate = answer.nextDueIsoDate, updatedAtUtcMillis = clock.nowUtcMillis())
                        // Not due means a second tap: moving it again would lose a year (2027-01-02).
                        if (answer.stage == RenewalStage.LATER) Ok(Unit) else save(Unit) { dao.upsertRenewal(renewed) }
                    }
            }
        }

    override suspend fun removeRenewal(renewalId: String): Result<Unit, AppError> =
        write { profileId -> save(Unit) { dao.softDeleteRenewal(profileId, renewalId, clock.nowUtcMillis()) } }

    /** Runs [block] for the active profile; Room moves its own work off the main thread. Result: its answer. */
    private suspend fun <T> write(block: suspend (profileId: String) -> Result<T, AppError>): Result<T, AppError> =
        block(activeProfileId.first())

    /** Result: [value] once [block] has stored, or the database's failure. */
    private suspend fun <T> save(
        value: T,
        block: suspend () -> Unit,
    ): Result<T, AppError> =
        runCatchingToResult {
            block()
            value
        }

    private companion object {
        const val FIELD_LABEL = "ownership.label"
        const val FIELD_PURCHASED = "ownership.purchasedOn"
        const val FIELD_CARE = "ownership.care"
    }
}
