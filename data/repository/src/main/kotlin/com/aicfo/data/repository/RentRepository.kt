package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The rent or EMI typed at setup, until the user says it should be counted (ADR-0097; FR-TXN-006, P-07).
 *
 * Why:  setup asks for it and saved it unconfirmed, and nothing could confirm it. Counting it without
 *       asking would be a guess about the day and about what it is, so the app asks once.
 * Result: the amount still waiting, and the answer. Changelog: 2026-12-30 — Created for ADR-0097.
 */
interface RentRepository {
    /**
     * Result: the amount not counted yet, or `null` when there is none, it is counted, or a confirmed
     * bill already stands for it. Input: none. Output: `Flow<Money?>`, positive.
     */
    fun observeUncounted(): Flow<Money?>

    /**
     * Counts it every month.
     * Result: `Ok`, or `Err(NotFound)` when nothing was typed. Input: [kind]; [day] — of the month, 1 to
     * 31; a shorter month uses its last day. Output: `Result<Unit, AppError>`.
     */
    suspend fun count(
        kind: RentKind,
        day: Int,
    ): Result<Unit, AppError>
}

/** The Room-backed [RentRepository]. Input: as [RentRepositoryFactory.create]. Changelog: 2026-12-30 — Created. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomRentRepository(
    private val database: CfoDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
) : RentRepository {
    override fun observeUncounted(): Flow<Money?> =
        activeProfileId
            .flatMapLatest { database.recurringRuleDao().observeForProfile(it) }
            .map { rules -> rules.uncountedRent()?.let { Money(-it.amountMinor) } }
            .flowOn(dispatchers.io)

    override suspend fun count(
        kind: RentKind,
        day: Int,
    ): Result<Unit, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult {
                val profileId = activeProfileId.first()
                val rent = database.recurringRuleDao().observeForProfile(profileId).first().uncountedRent()
                rent?.let { save(it, profileId, kind, day) } != null
            }.flatMap { found -> if (found) Ok(Unit) else Err(AppError.NotFound) }
        }

    /** Result: the rent stored as a confirmed monthly bill. Input: [rent]; [profileId]; [kind]; [day]. */
    private suspend fun save(
        rent: RecurringRuleEntity,
        profileId: String,
        kind: RentKind,
        day: Int,
    ) {
        val category = seededId(profileId, kind.categoryKey)
        val known = database.categoryDao().observeForProfile(profileId).first().any { it.id == category }
        val counted =
            rent.movedTo(Payday.DayOfMonth(day), clock.today(), clock.nowUtcMillis())
                .copy(isConfirmed = true, categoryId = category.takeIf { known })
        database.recurringRuleDao().upsertAll(listOf(counted))
    }

    /** Result: the typed rent still waiting, or `null`. The demo's is left out: nobody typed it. */
    private fun List<RecurringRuleEntity>.uncountedRent(): RecurringRuleEntity? =
        withOneRent().firstOrNull { it.isDeclaredRent() && !it.isConfirmed && it.source != SOURCE_DEMO }
}

/** Builds [RentRepository] for the DI graph (ARC-003). Changelog: 2026-12-30 — Created. */
object RentRepositoryFactory {
    /** Result: the repository. Input: [database]; [clock]; [dispatchers]; [activeProfileId]. Output: it. */
    fun create(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        activeProfileId: Flow<String>,
    ): RentRepository = RoomRentRepository(database, clock, dispatchers, activeProfileId)
}
