package com.aicfo.app.di

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.BudgetRepository
import com.aicfo.data.repository.CategoryRepository
import com.aicfo.data.repository.CreditCardRepository
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.GoalRepository
import com.aicfo.data.repository.InvestmentRepository
import com.aicfo.data.repository.LoanRepository
import com.aicfo.data.repository.NetWorthRepository
import com.aicfo.data.repository.QuickSetupRepository
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SafeToSpendRepository
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.domain.engines.budget.BudgetEngine
import com.aicfo.domain.engines.card.CardEngine
import com.aicfo.domain.engines.classification.ClassificationEngine
import com.aicfo.domain.engines.investment.InvestmentEngine
import com.aicfo.domain.engines.loan.LoanEngine
import com.aicfo.domain.engines.nature.NatureEngine
import com.aicfo.domain.engines.networth.NetWorthEngine
import com.aicfo.domain.engines.safetospend.SafeToSpendEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * The ledger's `:data:repository` bindings: accounts, transactions, categories, budgets, cards,
 * loans, investments, net worth, quick setup, demo mode and safe-to-spend (ARC-003, ARC-005, SEC-002).
 *
 * Why:  the bindings for the user's money as it stands — what they hold, owe, spent and planned. Split
 *       by data domain on 2026-12-03 when this object reached 1,241 lines, past the 500-line rule. The
 *       earlier note here argued against splitting *by epoch*, because a reader would not know which
 *       era a binding was added in; splitting *by domain* answers "where is X bound?" by what X is
 *       about, which is the question a reader actually arrives with. The other domains:
 *       [PlanningRepositoryModule], [InsightRepositoryModule], [AdviceRepositoryModule],
 *       [CaptureRepositoryModule].
 * What: one `@Provides` per repository, each built through `RepositoryFactory` because the
 *       implementations are `internal` to their module (ARC-003).
 * Result: features inject an interface and never name an implementation.
 * Changelog: 2026-07-28 — Created for issue 2.4.
 *            2026-12-03 — Split by domain into five modules (ADR-0085); this one keeps the ledger.
 *
 * **Every binding in all five takes the gated [CfoDatabase], never `@AuditDatabase`.** These hold the
 * user's financial data, which is exactly what the app lock exists to gate; the audit log's
 * exemption is for security events written *while* locked, and nothing here has that excuse.
 */
@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions") // One binding per repository in this domain (ARC-003).
object RepositoryModule {
    /**
     * The quick-setup store (issue 2.3; FR-ONB-002).
     * Why:    takes its active profile from [DemoModeRepository], which is what makes every
     *         no-argument read follow the demo without the reading screen knowing demo mode exists
     *         (issue 2.4). The dependency runs demo → quick setup and never back.
     * Result: a [QuickSetupRepository]. Input: [database], [clock], [dispatchers], [demoMode].
     * Output: the repository.
     * Changelog: 2026-07-27 — Created for issue 2.3, in CoreModule.
     *            2026-07-28 — Issue 2.4: moved here, and given the active profile.
     */
    @Provides
    @Singleton
    fun provideQuickSetupRepository(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): QuickSetupRepository = RepositoryFactory.quickSetup(database, clock, dispatchers, demoMode.activeProfileId)

    /**
     * Demo mode (issue 2.4; FR-ONB-004).
     * Why:    it both seeds and erases rows in the shared tables, so it goes through the same lock
     *         gate as everything else — a wipe path reachable before the first unlock would be a
     *         delete outside the security perimeter.
     * Result: a [DemoModeRepository]. Input: [database], [settingsStore] — holds the flag; [clock];
     *         [dispatchers]. Output: the repository.
     * Changelog: 2026-07-28 — Created for issue 2.4.
     */
    @Provides
    @Singleton
    fun provideDemoModeRepository(
        database: CfoDatabase,
        settingsStore: SettingsStore,
        clock: Clock,
        dispatchers: DispatcherProvider,
    ): DemoModeRepository = RepositoryFactory.demoMode(database, settingsStore, clock, dispatchers)

    /**
     * The accounts store (issue 2.5; FR-ACC-001, FR-ACC-007).
     * Why:    takes its active profile from [DemoModeRepository] for the same reason quick setup
     *         does — the accounts list must show the demo's four sample accounts while a demo is
     *         loaded, and the user's own the moment it is left, without the screen knowing either.
     * Result: an [AccountRepository]. Input: [database], [clock], [ids] — the injected id source
     *         (P-08), [dispatchers], [demoMode]. Output: the repository.
     * Changelog: 2026-07-28 — Created for issue 2.5.
     */
    @Provides
    @Singleton
    fun provideAccountRepository(
        database: CfoDatabase,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): AccountRepository = RepositoryFactory.accounts(database, clock, ids, dispatchers, demoMode.activeProfileId)

    /**
     * The net-worth store (issue 2.6; FR-ACC-005).
     * Why:    takes the engine rather than building one, so the figure and the code that produced it
     *         are assembled in the graph rather than by the repository (ARC-003, P-03). Follows the
     *         demo like everything else here: exploring the sample data shows the sample net worth.
     * Result: a [NetWorthRepository]. Input: [database], [engine], [clock], [dispatchers], [demoMode].
     * Output: the repository.
     * Changelog: 2026-08-01 — Created for issue 2.6.
     */
    @Provides
    @Singleton
    fun provideNetWorthRepository(
        database: CfoDatabase,
        engine: NetWorthEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): NetWorthRepository = RepositoryFactory.netWorth(database, engine, clock, dispatchers, demoMode.activeProfileId)

    /**
     * The transactions store (issue 3.1; FR-TXN-002, FR-TXN-009).
     * Why:    follows the demo like every binding above it, so a transaction added while exploring
     *         the sample data lands under the demo profile and leaves with it (ADR-0006).
     * Result: a [TransactionRepository]. Input: [database], [clock], [ids] — the injected id source
     *         (P-08), [dispatchers], [demoMode], [classifier] — issue 4.2's Stage-1 categoriser,
     *         bound beside the store that feeds it its history.
     * Output: the repository.
     * Changelog: 2026-08-02 — Created for issue 3.1.
     *            2026-08-10 — Issue 4.2: gained the classifier, so `suggestCategory` has an engine.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList")
    fun provideTransactionRepository(
        database: CfoDatabase,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        classifier: ClassificationEngine,
        natureEngine: NatureEngine,
    ): TransactionRepository =
        RepositoryFactory.transactions(
            database,
            clock,
            ids,
            dispatchers,
            demoMode.activeProfileId,
            classifier,
            natureEngine,
        )

    /**
     * The category taxonomy store (issue 4.1; FR-SET-001, AI-CLSN-001).
     * Why:    follows the demo like every binding above it, so the sample profile keeps the twelve
     *         categories `DemoDataset` writes and never gets the fifteen seeded defaults on top
     *         (ADR-0006).
     * Result: a [CategoryRepository]. Input: [database], [clock], [ids] — the injected id source
     *         (P-08), [dispatchers], [demoMode]. Output: the repository.
     * Changelog: 2026-08-08 — Created for issue 4.1.
     */
    @Provides
    @Singleton
    fun provideCategoryRepository(
        database: CfoDatabase,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): CategoryRepository = RepositoryFactory.categories(database, clock, ids, dispatchers, demoMode.activeProfileId)

    /**
     * The per-category budget store (issue 4.4; FR-BUD-001/002/003).
     * Why:    takes the engine rather than building one, for the same reason the net-worth and
     *         recurring bindings do (ARC-003, P-03). Follows the demo like every binding above it,
     *         so the sample profile's budgets and suggestions leave with it (ADR-0006).
     *
     *         **No `IdGenerator`**, unlike the category binding above: a budget's id is derived from
     *         the profile, category and period, so re-saving updates one row instead of minting a
     *         second (P-08).
     * Result: a [BudgetRepository]. Input: [database], [engine], [clock], [dispatchers], [demoMode].
     *         Output: the repository.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Provides
    @Singleton
    fun provideBudgetRepository(
        database: CfoDatabase,
        engine: BudgetEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): BudgetRepository =
        RepositoryFactory.budgets(
            database,
            engine,
            clock,
            dispatchers,
            demoMode.activeProfileId,
            demoMode.activeCurrency,
        )

    /**
     * The credit-card store (issue 6.1; §5.7, FR-ACC-002).
     * Why:    takes the gated [CfoDatabase] like every binding here, so a card's limit is no more
     *         readable before an unlock than a transaction is. Follows the demo (ADR-0006), so the
     *         sample dataset can carry its own cards without touching the real profile's.
     * Result: a [CreditCardRepository]. Input: the graph's shared dependencies.
     * Output: the repository.
     * Changelog: 2026-08-17 — Created for issue 6.1.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideCreditCardRepository(
        database: CfoDatabase,
        engine: CardEngine,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): CreditCardRepository =
        RepositoryFactory.creditCards(database, engine, clock, ids, dispatchers, demoMode.activeProfileId)

    /**
     * The loan store (issue 6.2; §5.8, FR-ACC-003).
     * Why:    takes the gated [CfoDatabase] like every binding here, so a loan's principal is no more
     *         readable before an unlock than a transaction is. Follows the demo (ADR-0006), so the
     *         sample dataset can carry its own loans without touching the real profile's. **No
     *         `IdGenerator`**, unlike [provideCreditCardRepository]: a loan is keyed by its account
     *         and mints no rows of its own.
     * Result: a [LoanRepository]. Input: the graph's shared dependencies. Output: the repository.
     * Changelog: 2026-08-19 — Created for issue 6.2.
     */
    @Provides
    @Singleton
    fun provideLoanRepository(
        database: CfoDatabase,
        engine: LoanEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): LoanRepository = RepositoryFactory.loans(database, engine, clock, dispatchers, demoMode.activeProfileId)

    /**
     * The holdings store (issue 6.3; §11, AI-INV).
     * Why:    takes the gated [CfoDatabase] like every binding here, so what a person owns is no
     *         more readable before an unlock than a transaction is. Follows the demo (ADR-0006), so
     *         the sample dataset can carry its own holdings without touching the real profile's.
     *         Takes an [IdGenerator], unlike [provideLoanRepository]: holdings and lots are 1:N and
     *         mint their own keys.
     * Result: an [InvestmentRepository]. Input: the graph's shared dependencies. Output: the
     *         repository.
     * Changelog: 2026-08-24 — Created for issue 6.3.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideInvestmentRepository(
        database: CfoDatabase,
        engine: InvestmentEngine,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): InvestmentRepository =
        RepositoryFactory.investments(database, engine, clock, ids, dispatchers, demoMode.activeProfileId)

    /**
     * The Safe-to-Spend store (issue 5.2; §5.2, §14, AI-STS).
     * Why:    takes the engine rather than building one, for the same reason every binding above it
     *         does (ARC-003, P-03). It also takes two **repositories** — the seam the receipt and
     *         SMS bindings already use — because three of `RULE-STS`'s five terms are reads those
     *         repositories already own, and a second definition of "what this month's money became"
     *         is the one thing that would make the headline figure disagree with the section under
     *         it. Follows the demo like every binding above it (ADR-0006).
     * Result: a [SafeToSpendRepository]. Input: [database], [transactions], [quickSetup], [engine],
     *         [clock], [dispatchers], [demoMode]. Output: the repository.
     * Changelog: 2026-08-16 — Created for issue 5.2.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // One argument per collaborator; see RepositoryFactory.safeToSpend.
    fun provideSafeToSpendRepository(
        database: CfoDatabase,
        transactions: TransactionRepository,
        quickSetup: QuickSetupRepository,
        // Issue 7.1: the real goal-contributions term, replacing ADR-0021's INVEST-envelope stand-in.
        goals: GoalRepository,
        loans: LoanRepository,
        natureEngine: NatureEngine,
        engine: SafeToSpendEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): SafeToSpendRepository =
        RepositoryFactory.safeToSpend(
            database = database,
            transactions = transactions,
            quickSetup = quickSetup,
            goals = goals,
            loans = loans,
            natureEngine = natureEngine,
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
        )
}
