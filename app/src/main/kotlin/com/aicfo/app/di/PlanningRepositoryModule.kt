package com.aicfo.app.di

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.BillRepository
import com.aicfo.data.repository.BillRepositoryFactory
import com.aicfo.data.repository.CreditCardRepository
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.EmergencyFundFactory
import com.aicfo.data.repository.EmergencyFundReads
import com.aicfo.data.repository.EmergencyFundRepository
import com.aicfo.data.repository.GoalContributionRepository
import com.aicfo.data.repository.GoalRepository
import com.aicfo.data.repository.GoalWaterfallRepository
import com.aicfo.data.repository.LoanRepository
import com.aicfo.data.repository.OrderOfOperationsRepository
import com.aicfo.data.repository.PaydayRepository
import com.aicfo.data.repository.PaydayRepositoryFactory
import com.aicfo.data.repository.QuickSetupRepository
import com.aicfo.data.repository.RecurringRepository
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SimulatorRepository
import com.aicfo.data.repository.SurplusRepository
import com.aicfo.data.repository.TaxRepository
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngine
import com.aicfo.domain.engines.goals.GoalEngine
import com.aicfo.domain.engines.goals.GoalWaterfallEngine
import com.aicfo.domain.engines.nature.NatureEngine
import com.aicfo.domain.engines.orderofoperations.OrderOfOperationsEngine
import com.aicfo.domain.engines.simulator.DebtPayoffSimulator
import com.aicfo.domain.engines.simulator.PrepayVsInvestSimulator
import com.aicfo.domain.engines.tax.TaxEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Planning bindings: goals and their contributions, the emergency fund, the goal waterfall, the
 * surplus, the order of operations, the what-if simulators and the tax comparison (ADR-0085).
 *
 * Why:  split out of [RepositoryModule] by data domain on 2026-12-03 (the 500-line rule); see that
 *       module for the argument. Everything here answers "what should I do next with my money?".
 * What: the engines and repositories those screens read, each through its factory (ARC-003).
 * Result: the Plan tab's screens inject interfaces only.
 * Changelog: 2026-12-03 — Created by splitting RepositoryModule (ADR-0085).
 */
@Module
@InstallIn(SingletonComponent::class)
object PlanningRepositoryModule {
    /**
     * The goals store (issue 7.1; §15, AI-GOAL).
     * Why:    takes the gated [CfoDatabase] like every binding here, so a locked app cannot read a
     *         goal (SEC-002). It runs the engine on the way out rather than storing a required
     *         monthly, so the figure can never outlive the goal that produced it.
     * Result: a [GoalRepository].
     * Input:  [database]; [engine]; [clock]; [ids]; [dispatchers]; [demoMode].
     * Output: [GoalRepository].
     * Changelog: 2026-08-30 — Created for issue 7.1.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideGoalRepository(
        database: CfoDatabase,
        engine: GoalEngine,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): GoalRepository = RepositoryFactory.goals(database, engine, clock, ids, dispatchers, demoMode.activeProfileId)

    /**
     * The links that make goal progress evidence rather than a claim (issue 7.4; FR-GOAL-004).
     * Why:    a binding of its own because it owns different tables from [provideGoalRepository] —
     *         `goal_contribution` and `goal_funding_account` — and takes the transaction and account
     *         repositories rather than their DAOs, so the ledger keeps one owner (ARC-005).
     * Result: a [GoalContributionRepository].
     * Input:  [database]; [transactions]; [accounts]; [clock]; [ids]; [dispatchers]; [demoMode].
     * Output: [GoalContributionRepository].
     * Changelog: 2026-09-06 — Created for issue 7.4.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideGoalContributionRepository(
        database: CfoDatabase,
        transactions: TransactionRepository,
        accounts: AccountRepository,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): GoalContributionRepository =
        RepositoryFactory.goalContributions(
            database = database,
            transactions = transactions,
            accounts = accounts,
            clock = clock,
            ids = ids,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
        )

    /**
     * When the salary arrives (ADR-0094).
     * Result: a [PaydayRepository]. Input: [database]; [clock]; [dispatchers]; [demoMode] — for the
     *         active profile. Output: it. Changelog: 2026-12-28 — Created.
     */
    @Provides
    @Singleton
    fun providePaydayRepository(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): PaydayRepository = PaydayRepositoryFactory.create(database, clock, dispatchers, demoMode.activeProfileId)

    /**
     * The recurring bills: how many wait for an answer, and ending one (ADR-0094).
     * Result: a [BillRepository]. Input: [database]; [recurring] — the proposals; [natureEngine] — what
     *         is an investment; [clock]; [dispatchers]; [demoMode] — for the active profile.
     * Output: it. Changelog: 2026-12-29 — Created.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideBillRepository(
        database: CfoDatabase,
        recurring: RecurringRepository,
        natureEngine: NatureEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): BillRepository =
        BillRepositoryFactory.create(database, recurring, natureEngine, clock, dispatchers, demoMode.activeProfileId)

    /**
     * The emergency-fund assessment (issue 7.2; §10.1, AI-EMF).
     * Why:    the classified ledger, the balances and the onboarding envelopes each already have an
     *         owner and are read through it; the database is needed only for the recurring bills.
     * Result: an [EmergencyFundRepository].
     * Input:  [database]; [transactions]; [accounts]; [quickSetup]; [settings] — the choice of parts;
     *         [engine]; [natureEngine]; [clock]; [dispatchers]; [demoMode] — for the active profile.
     * Output: [EmergencyFundRepository].
     * Changelog: 2026-09-02 — Created for issue 7.2.
     *            2026-12-28 — The database, the settings and the nature engine (ADR-0094).
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideEmergencyFundRepository(
        database: CfoDatabase,
        transactions: TransactionRepository,
        accounts: AccountRepository,
        quickSetup: QuickSetupRepository,
        settings: SettingsStore,
        engine: EmergencyFundEngine,
        natureEngine: NatureEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): EmergencyFundRepository =
        EmergencyFundFactory.create(
            reads = EmergencyFundReads(transactions, accounts, quickSetup, settings),
            database = database,
            engine = engine,
            natureEngine = natureEngine,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
        )

    /**
     * The goal-feasibility and contribution plan (issue 7.3; §15.1, FR-GOAL-003/005).
     * Why:    **built from three repositories rather than from the database**, like
     *         [provideEmergencyFundRepository] and for the same reasons plus one: the goals are
     *         already projected and the runway is already resolved, so recomputing either here
     *         would give the app two answers to one question. It inherits the SEC-002 gate through
     *         its sources rather than opening a second door to the database.
     * Result: a [GoalWaterfallRepository].
     * Input:  [goals]; [transactions]; [emergencyFund]; [quickSetup]; [engine]; [clock];
     *         [dispatchers].
     * Output: [GoalWaterfallRepository].
     * Changelog: 2026-09-03 — Created for issue 7.3.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideGoalWaterfallRepository(
        goals: GoalRepository,
        ranking: OrderOfOperationsRepository,
        emergencyFund: EmergencyFundRepository,
        engine: GoalWaterfallEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
    ): GoalWaterfallRepository =
        RepositoryFactory.goalWaterfall(
            goals = goals,
            ranking = ranking,
            emergencyFund = emergencyFund,
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
        )

    /**
     * The month's surplus, shared by §36's ranking and §15.1's goal split (extracted 2026-09-18).
     * Why:    whichever of the two derived it would be depended on by the other; extracting it lets
     *         AI-FOO be the base and the goal waterfall consume its remainder (ADR-0038).
     * Result: a [SurplusRepository]. Input: the graph's shared dependencies. Output: the repository.
     * Changelog: 2026-09-18 — Created.
     */
    @Provides
    @Singleton
    fun provideSurplusRepository(
        transactions: TransactionRepository,
        quickSetup: QuickSetupRepository,
        dispatchers: DispatcherProvider,
    ): SurplusRepository = RepositoryFactory.surplus(transactions, quickSetup, dispatchers)

    /**
     * The Financial Order of Operations (issue 7.5; §36, AI-FOO).
     * Why:    built on [provideSurplusRepository], [provideGoalRepository] and
     *         [provideEmergencyFundRepository] — resolving any of those again would give the dashboard
     *         and the goals screen two answers to one question. **This binding is the base of the
     *         pair**: [provideGoalWaterfallRepository] consumes what this ranking leaves (ADR-0038).
     *         Takes the gated [CfoDatabase] only for what nobody resolved before, each debt's rate,
     *         so a card's APR is no more readable before
     *         an unlock than its balance is (SEC-002). Follows the demo (ADR-0006) like every
     *         profile-scoped binding here.
     * Result: an [OrderOfOperationsRepository].
     * Input:  [database]; [waterfall]; [emergencyFund]; [engine]; [clock]; [dispatchers]; [demoMode].
     * Output: [OrderOfOperationsRepository].
     * Changelog: 2026-09-17 — Created for issue 7.5.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideOrderOfOperationsRepository(
        database: CfoDatabase,
        goals: GoalRepository,
        surplus: SurplusRepository,
        emergencyFund: EmergencyFundRepository,
        engine: OrderOfOperationsEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): OrderOfOperationsRepository =
        RepositoryFactory.orderOfOperations(
            database = database,
            goals = goals,
            surplus = surplus,
            emergencyFund = emergencyFund,
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            activeCurrency = demoMode.activeCurrency,
        )

    /**
     * The what-if simulators over the household's own debts (issue 10.3; §36, §40.2).
     * Result: a [SimulatorRepository]. Input: the three sources, both simulators, [clock] and
     *         [dispatchers]. Output: the repository.
     * Changelog: 2026-09-26 — Created for issue 10.3.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // three sources, two engines and two seams
    fun provideSimulatorRepository(
        accounts: AccountRepository,
        loans: LoanRepository,
        cards: CreditCardRepository,
        prepay: PrepayVsInvestSimulator,
        payoff: DebtPayoffSimulator,
        clock: Clock,
        dispatchers: DispatcherProvider,
    ): SimulatorRepository = RepositoryFactory.simulators(accounts, loans, cards, prepay, payoff, clock, dispatchers)

    /**
     * The regime comparison over AI-TAX and the profile clock (ADR-0084; §38).
     * Result: a [TaxRepository]. Input: [engine]; [clock]; [dispatchers]. Output: the repository.
     * Changelog: 2026-11-29 — Created for the tax screen (ADR-0084).
     */
    @Provides
    @Singleton
    fun provideTaxRepository(
        engine: TaxEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
    ): TaxRepository = RepositoryFactory.tax(engine, clock, dispatchers)
}
