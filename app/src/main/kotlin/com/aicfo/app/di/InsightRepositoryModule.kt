package com.aicfo.app.di

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.BudgetRepository
import com.aicfo.data.repository.CreditCardRepository
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.EmergencyFundRepository
import com.aicfo.data.repository.ForecastRepository
import com.aicfo.data.repository.GoalRepository
import com.aicfo.data.repository.HealthScoreRepository
import com.aicfo.data.repository.InsightRepository
import com.aicfo.data.repository.LoanRepository
import com.aicfo.data.repository.MarketSignalRepository
import com.aicfo.data.repository.NotificationRepository
import com.aicfo.data.repository.OwnershipRepository
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SafeToSpendRepository
import com.aicfo.data.repository.StreamRepository
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.data.repository.VehicleRepository
import com.aicfo.domain.engines.forecast.ForecastEngine
import com.aicfo.domain.engines.forecast.ForecastEngineFactory
import com.aicfo.domain.engines.guardrail.GuardrailEngine
import com.aicfo.domain.engines.guardrail.GuardrailEngineFactory
import com.aicfo.domain.engines.healthscore.HealthScoreEngine
import com.aicfo.domain.engines.healthscore.HealthScoreEngineFactory
import com.aicfo.domain.engines.insight.InsightEngine
import com.aicfo.domain.engines.insight.InsightEngineFactory
import com.aicfo.domain.engines.marketsignal.MarketSignalEngine
import com.aicfo.domain.engines.marketsignal.MarketSignalEngineFactory
import com.aicfo.domain.engines.notification.NotificationPolicyEngine
import com.aicfo.domain.engines.notification.NotificationPolicyEngineFactory
import com.aicfo.domain.engines.seasonality.SeasonalityEngine
import com.aicfo.domain.engines.seasonality.SeasonalityEngineFactory
import com.aicfo.domain.engines.stream.StreamEngine
import com.aicfo.domain.engines.stream.StreamEngineFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Insight bindings: recurring streams, the forecast and seasonality, the health score, the insight
 * feed and its notification policy, market signals, and the numeric guardrail (ADR-0085).
 *
 * Why:  split out of [RepositoryModule] by data domain on 2026-12-03 (the 500-line rule); see that
 *       module for the argument. Everything here reads the ledger and says what it means.
 * What: the engines and repositories behind the Reports tab and the home screen's "Needs you".
 * Result: those screens inject interfaces only (ARC-003).
 * Changelog: 2026-12-03 — Created by splitting RepositoryModule (ADR-0085).
 */
@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions") // One binding per repository in this domain (ARC-003).
object InsightRepositoryModule {
    /**
     * AI-CLS Stage 2 (issue 9.1; §8.2).
     * Why:    stateless and pure — it reads no clock and holds no threshold beyond its typed
     *         knowledge-base mirror — so one instance serves every caller (ARC-003).
     * Result: a [StreamEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-19 — Created for issue 9.1.
     */
    @Provides
    @Singleton
    fun provideStreamEngine(): StreamEngine = StreamEngineFactory.create()

    /**
     * The profile's expense streams, classified (issue 9.1; §8.2).
     * Why:    reads the gated [CfoDatabase] like every binding here, and follows the demo
     *         (ADR-0006), so the sample household's rent is never classified as the user's.
     * Result: a [StreamRepository]. Input: [database]; [engine]; [clock]; [dispatchers]; [demoMode].
     * Output: the repository.
     * Changelog: 2026-09-19 — Created for issue 9.1.
     */
    @Provides
    @Singleton
    fun provideStreamRepository(
        database: CfoDatabase,
        engine: StreamEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): StreamRepository = RepositoryFactory.streams(database, engine, clock, dispatchers, demoMode.activeProfileId)

    /**
     * AI-FCT (issue 9.2; §9).
     * Why:    stateless and pure, so one instance serves every caller (ARC-003).
     * Result: a [ForecastEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-19 — Created for issue 9.2.
     */
    @Provides
    @Singleton
    fun provideForecastEngine(): ForecastEngine = ForecastEngineFactory.create()

    /**
     * AI-SEAS, §9.3's seasonal index (issue 9.3).
     * Why:    pure and stateless, so one instance serves every forecast; built by its factory
     *         because the implementation is `internal` to its module (ARC-003).
     * Result: a [SeasonalityEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-19 — Created for issue 9.3.
     */
    @Provides
    @Singleton
    fun provideSeasonalityEngine(): SeasonalityEngine = SeasonalityEngineFactory.create()

    /**
     * AI-FHS, §14's Financial Health Score (issue 9.4).
     * Why:    pure and stateless, so one instance serves every read; built by its factory because the
     *         implementation is `internal` to its module (ARC-003).
     * Result: a [HealthScoreEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-19 — Created for issue 9.4.
     */
    @Provides
    @Singleton
    fun provideHealthScoreEngine(): HealthScoreEngine = HealthScoreEngineFactory.create()

    /**
     * AI-ORCH, §7.2's Insight Orchestrator (issue 9.5).
     * Why:    pure and stateless, so one instance serves every refresh; built by its factory because
     *         the implementation is `internal` to its module (ARC-003).
     * Result: an [InsightEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-20 — Created for issue 9.5.
     */
    @Provides
    @Singleton
    fun provideInsightEngine(): InsightEngine = InsightEngineFactory.create()

    /**
     * The persisted insight feed (issue 9.5; §7.2, AI-ARC-005).
     * Why:    built over the repositories that publish the results it ranks, so the feed cannot
     *         disagree with the cards beside it; the only table it writes is its own.
     * Result: an [InsightRepository].
     * Input:  [database]; the five sources; [engine]; [clock]; [dispatchers]; [demoMode];
     *         [idGenerator]. Output: the repository.
     * Changelog: 2026-09-20 — Created for issue 9.5.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the store, five sources, the engine and three seams
    fun provideInsightRepository(
        database: CfoDatabase,
        forecasts: ForecastRepository,
        health: HealthScoreRepository,
        emergencyFund: EmergencyFundRepository,
        budgets: BudgetRepository,
        goals: GoalRepository,
        owned: OwnershipRepository,
        engine: InsightEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): InsightRepository =
        RepositoryFactory.insights(
            database = database,
            forecasts = forecasts,
            health = health,
            emergencyFund = emergencyFund,
            budgets = budgets,
            goals = goals,
            owned = owned,
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            idGenerator = idGenerator,
        )

    /**
     * AI-GRD, the numeric guardrail every user-facing figure passes (issue 9.7; AI-ARC-004).
     * Why:    one gate, injected rather than reached for statically, so a caller cannot quietly skip
     *         it and a test can see that it was asked (ARC-003).
     * Result: a [GuardrailEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-23 — Created for issue 9.7.
     */
    @Provides
    @Singleton
    fun provideGuardrailEngine(): GuardrailEngine = GuardrailEngineFactory.create()

    /**
     * AI-NTF, the notification policy (issue 9.6; §17.2).
     * Result: a [NotificationPolicyEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-20 — Created for issue 9.6.
     */
    @Provides
    @Singleton
    fun provideNotificationPolicyEngine(): NotificationPolicyEngine = NotificationPolicyEngineFactory.create()

    /**
     * The one gate every notifying worker asks (issue 9.6; §17.2 NTF-001/002, ADR-0047).
     * Why:    a singleton over one log, so the budget worker and the card worker spend one ration
     *         between them — two gates would be two rations, and four notifications a day.
     * Result: a [NotificationRepository].
     * Input:  [database]; [engine]; [clock]; [dispatchers]; [demoMode]; [idGenerator].
     * Output: the repository.
     * Changelog: 2026-09-20 — Created for issue 9.6.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the store, the engine and four seams
    fun provideNotificationRepository(
        database: CfoDatabase,
        engine: NotificationPolicyEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): NotificationRepository =
        RepositoryFactory.notifications(database, engine, clock, dispatchers, demoMode.activeProfileId, idGenerator)

    /**
     * The Financial Health Score (issue 9.4; §14).
     * Why:    built over the repositories that own its signals — each already follows the demo
     *         (ADR-0006) — so the score cannot disagree with the emergency fund, card, budget or goal
     *         screens it summarises (ADR-0045).
     * Result: a [HealthScoreRepository].
     * Input:  the seven owning repositories; [engine]; [clock]; [dispatchers]. Output: the repository.
     * Changelog: 2026-09-19 — Created for issue 9.4.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // ten: seven sources, the engine, the clock, the dispatchers
    fun provideHealthScoreRepository(
        emergencyFund: EmergencyFundRepository,
        transactions: TransactionRepository,
        streams: StreamRepository,
        loans: LoanRepository,
        cards: CreditCardRepository,
        budgets: BudgetRepository,
        goals: GoalRepository,
        engine: HealthScoreEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
    ): HealthScoreRepository =
        RepositoryFactory.healthScore(
            emergencyFund,
            transactions,
            streams,
            loans,
            cards,
            budgets,
            goals,
            engine,
            clock,
            dispatchers,
        )

    /**
     * The 90-day cash-flow forecast (issue 9.2; §9).
     * Why:    built over the account and stream repositories, so the forecast's opening balance is
     *         the accounts screen's and its FIXED streams are the dashboard's (ADR-0007, ADR-0043);
     *         follows the demo (ADR-0006).
     * Result: a [ForecastRepository].
     * Input:  [database]; [accounts]; [streams]; [engine]; [seasonality]; [clock]; [dispatchers];
     *         [demoMode].
     * Output: the repository.
     * Changelog: 2026-09-19 — Created for issue 9.2.
     *            2026-09-19 — [seasonality] added for issue 9.3.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // nine, each one source the forecast reads
    fun provideForecastRepository(
        database: CfoDatabase,
        accounts: AccountRepository,
        streams: StreamRepository,
        engine: ForecastEngine,
        seasonality: SeasonalityEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        vehicles: VehicleRepository,
        owned: OwnershipRepository,
    ): ForecastRepository =
        RepositoryFactory.forecast(
            database = database,
            accounts = accounts,
            streams = streams,
            engine = engine,
            seasonality = seasonality,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            activeCurrency = demoMode.activeCurrency,
            vehicles = vehicles,
            owned = owned,
        )

    /**
     * AI-MKT, §30's signal engine (issue 10.7).
     * Result: the engine. Input: none. Output: [MarketSignalEngine].
     * Changelog: 2026-09-27 — Created for issue 10.7.
     */
    @Provides
    @Singleton
    fun provideMarketSignalEngine(): MarketSignalEngine = MarketSignalEngineFactory.create()

    /**
     * The opportunity screen's data side (issue 10.7; §30).
     * Result: a [MarketSignalRepository]. Input: [database]; [engine]; the three capacity sources;
     *         [clock]; [dispatchers]; [demoMode]; [idGenerator]. Output: the repository.
     * Changelog: 2026-09-27 — Created for issue 10.7.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the database, the engine, three capacity sources and four seams
    fun provideMarketSignalRepository(
        database: CfoDatabase,
        engine: MarketSignalEngine,
        safeToSpend: SafeToSpendRepository,
        emergencyFund: EmergencyFundRepository,
        forecast: ForecastRepository,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): MarketSignalRepository =
        RepositoryFactory.marketSignals(
            database = database,
            engine = engine,
            safeToSpend = safeToSpend,
            emergencyFund = emergencyFund,
            forecast = forecast,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            idGenerator = idGenerator,
        )
}
