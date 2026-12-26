package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.AppCurrency
import com.aicfo.domain.engines.appliance.ApplianceEngine
import com.aicfo.domain.engines.ownership.OwnershipEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Builds the owned-things repository (ADR-0090).
 * Why:    `RepositoryFactory` is at detekt's size limit; `ChatToolsFactory` set the precedent.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
object OwnershipFactory {
    /**
     * Result: an [OwnershipRepository].
     * Input:  [database]; [ownership] — AI-OWN; [appliances] — AI-APP; [clock]; [dispatchers];
     *         [activeProfileId]; [idGenerator]. Output: the repository.
     */
    @Suppress("LongParameterList") // the database, two engines and four seams
    fun create(
        database: CfoDatabase,
        ownership: OwnershipEngine,
        appliances: ApplianceEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        activeProfileId: Flow<String>,
        idGenerator: IdGenerator,
        activeCurrency: Flow<AppCurrency> = flowOf(AppCurrency.DEFAULT),
    ): OwnershipRepository =
        StoredOwnershipRepository(
            database = database,
            reader = OwnershipReader(ownership, appliances, clock),
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = activeProfileId,
            rows = OwnershipRows(clock, idGenerator),
            activeCurrency = activeCurrency,
        )
}
