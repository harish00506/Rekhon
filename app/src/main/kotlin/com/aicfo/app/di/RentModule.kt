package com.aicfo.app.di

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.database.CfoDatabase
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.RentRepository
import com.aicfo.data.repository.RentRepositoryFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds the rent question on Home (ADR-0097; ARC-003).
 * Why:    its own module, because the planning module is at the size detekt allows.
 * Result: a [RentRepository] in the graph. Changelog: 2026-12-30 — Created.
 */
@Module
@InstallIn(SingletonComponent::class)
object RentModule {
    /**
     * The rent or EMI typed at setup, until it is counted (ADR-0097).
     * Result: a [RentRepository]. Input: [database]; [clock]; [dispatchers]; [demoMode] — for the active
     *         profile. Output: it. Changelog: 2026-12-30 — Created.
     */
    @Provides
    @Singleton
    fun provideRentRepository(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): RentRepository = RentRepositoryFactory.create(database, clock, dispatchers, demoMode.activeProfileId)
}
