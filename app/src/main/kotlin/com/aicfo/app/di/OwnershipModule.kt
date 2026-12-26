package com.aicfo.app.di

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.OwnershipFactory
import com.aicfo.data.repository.OwnershipRepository
import com.aicfo.domain.engines.appliance.ApplianceEngine
import com.aicfo.domain.engines.appliance.ApplianceEngineFactory
import com.aicfo.domain.engines.ownership.OwnershipEngine
import com.aicfo.domain.engines.ownership.OwnershipEngineFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Wires the things a household owns (ADR-0090; ARC-003).
 * Why:    its own module, because `AdviceRepositoryModule` already binds eight features.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Module
@InstallIn(SingletonComponent::class)
object OwnershipModule {
    /** Result: AI-OWN. Input: none. */
    @Provides
    @Singleton
    fun provideOwnershipEngine(): OwnershipEngine = OwnershipEngineFactory.create()

    /** Result: AI-APP, §12's appliance predictor, on at last (ADR-0070 §5). Input: none. */
    @Provides
    @Singleton
    fun provideApplianceEngine(): ApplianceEngine = ApplianceEngineFactory.create()

    /**
     * Result: the register's repository, following the demo profile (ADR-0006).
     * Input:  [database]; [ownership]; [appliances]; [clock]; [dispatchers]; [demoMode]; [idGenerator].
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the database, two engines and four seams
    fun provideOwnershipRepository(
        database: CfoDatabase,
        ownership: OwnershipEngine,
        appliances: ApplianceEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): OwnershipRepository =
        OwnershipFactory.create(
            database = database,
            ownership = ownership,
            appliances = appliances,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            activeCurrency = demoMode.activeCurrency,
            idGenerator = idGenerator,
        )
}
