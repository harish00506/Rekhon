package com.aicfo.app.di

import android.content.Context
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.data.repository.BillRepository
import com.aicfo.data.repository.BudgetRepository
import com.aicfo.data.repository.BuyListRepository
import com.aicfo.data.repository.ChatCardFactory
import com.aicfo.data.repository.ChatCardRepository
import com.aicfo.data.repository.ChatRepository
import com.aicfo.data.repository.ChatToolExecutor
import com.aicfo.data.repository.ChatToolsFactory
import com.aicfo.data.repository.CloudAssistRepository
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.EmergencyFundRepository
import com.aicfo.data.repository.ForecastRepository
import com.aicfo.data.repository.GoalRepository
import com.aicfo.data.repository.HealthScoreRepository
import com.aicfo.data.repository.LoanRepository
import com.aicfo.data.repository.PaydayRepository
import com.aicfo.data.repository.PurchaseAdvisorRepository
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SafeToSpendRepository
import com.aicfo.data.repository.SimulatorRepository
import com.aicfo.data.repository.StreamRepository
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.data.repository.VehicleRepository
import com.aicfo.domain.engines.calculator.CalculatorEngine
import com.aicfo.domain.engines.calculator.CalculatorEngineFactory
import com.aicfo.domain.engines.chat.ChatEngine
import com.aicfo.domain.engines.chat.ChatEngineFactory
import com.aicfo.domain.engines.chat.LlmEngine
import com.aicfo.domain.engines.purchase.PurchaseAdvisorEngine
import com.aicfo.domain.engines.purchase.PurchaseAdvisorEngineFactory
import com.aicfo.domain.engines.purchase.PurchaseInterviewEngine
import com.aicfo.domain.engines.purchase.PurchaseInterviewEngineFactory
import com.aicfo.domain.engines.simulator.DebtPayoffSimulator
import com.aicfo.domain.engines.simulator.PrepayVsInvestSimulator
import com.aicfo.domain.engines.simulator.SimulatorFactory
import com.aicfo.domain.engines.vehicle.VehicleEngine
import com.aicfo.domain.engines.vehicle.VehicleEngineFactory
import com.aicfo.ml.llm.CloudCompletion
import com.aicfo.ml.llm.LlmEngineFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Advice bindings: the purchase advisor and its interview, the buy list, the assistant (chat, the
 * on-device LLM and its tools) and the vehicles (ADR-0085).
 *
 * Why:  split out of [RepositoryModule] by data domain on 2026-12-03 (the 500-line rule); see that
 *       module for the argument. Everything here answers a question the user asks.
 * What: the engines and repositories those screens read, each through its factory (ARC-003).
 * Result: the advisor, assistant and vehicle screens inject interfaces only.
 * Changelog: 2026-12-03 — Created by splitting RepositoryModule (ADR-0085).
 */
@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions") // One binding per repository in this domain (ARC-003).
object AdviceRepositoryModule {
    /**
     * AI-PA, the Purchase Advisor's decision engine (issue 10.1; §13).
     * Result: a [PurchaseAdvisorEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-25 — Created for issue 10.1.
     */
    @Provides
    @Singleton
    fun providePurchaseAdvisorEngine(): PurchaseAdvisorEngine = PurchaseAdvisorEngineFactory.create()

    /**
     * The Purchase Advisor, over the repositories whose figures its gates judge (issue 10.1; §13).
     * Why:    built on the same repositories the screens show, so a verdict can never disagree with
     *         the emergency fund, forecast, goals or budget the user can go and check (AI-ARC-001).
     * Result: a [PurchaseAdvisorRepository].
     * Input:  [database]; the seven sources; [engine]; [clock]; [dispatchers]; [demoMode];
     *         [idGenerator]. Output: the repository.
     * Changelog: 2026-09-25 — Created for issue 10.1.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the store, seven sources, the engine and four seams
    fun providePurchaseAdvisorRepository(
        database: CfoDatabase,
        emergencyFund: EmergencyFundRepository,
        safeToSpend: SafeToSpendRepository,
        forecasts: ForecastRepository,
        transactions: TransactionRepository,
        streams: StreamRepository,
        loans: LoanRepository,
        goals: GoalRepository,
        budgets: BudgetRepository,
        engine: PurchaseAdvisorEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): PurchaseAdvisorRepository =
        RepositoryFactory.purchaseAdvisor(
            database = database,
            emergencyFund = emergencyFund,
            safeToSpend = safeToSpend,
            forecasts = forecasts,
            transactions = transactions,
            streams = streams,
            loans = loans,
            goals = goals,
            budgets = budgets,
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            idGenerator = idGenerator,
        )

    /**
     * AI-PA-INT, the adaptive interview (issue 10.2; §13.3).
     * Result: a [PurchaseInterviewEngine]. Input: none. Output: the engine.
     * Changelog: 2026-09-26 — Created for issue 10.2.
     */
    @Provides
    @Singleton
    fun providePurchaseInterviewEngine(): PurchaseInterviewEngine = PurchaseInterviewEngineFactory.create()

    /**
     * The buy list and its interview (issue 10.2; §13.3).
     * Why:    over the advisor from 10.1, so "what does it say today?" is the same answer the
     *         advisor screen would give, and over the same income the health score reads.
     * Result: a [BuyListRepository].
     * Input:  [database]; [engine]; [advisor]; [transactions]; [clock]; [dispatchers];
     *         [demoMode]; [idGenerator]. Output: the repository.
     * Changelog: 2026-09-26 — Created for issue 10.2.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the store, the engine, the advisor, the ledger and four seams
    fun provideBuyListRepository(
        database: CfoDatabase,
        engine: PurchaseInterviewEngine,
        advisor: PurchaseAdvisorRepository,
        transactions: TransactionRepository,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): BuyListRepository =
        RepositoryFactory.buyList(
            database = database,
            engine = engine,
            advisor = advisor,
            transactions = transactions,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            idGenerator = idGenerator,
        )

    /** Result: §36's prepay-vs-invest simulator (issue 10.3). Input: none. */
    @Provides
    @Singleton
    fun providePrepaySimulator(): PrepayVsInvestSimulator = SimulatorFactory.prepayVsInvest()

    /** Result: §40.2's debt-payoff simulator (issue 10.3). Input: none. */
    @Provides
    @Singleton
    fun provideDebtPayoffSimulator(): DebtPayoffSimulator = SimulatorFactory.debtPayoff()

    /**
     * AI-CHAT, §19's assistant (issue 10.5).
     * Result: the engine. Input: none. Output: [ChatEngine].
     * Changelog: 2026-09-26 — Created for issue 10.5.
     */
    @Provides
    @Singleton
    fun provideChatEngine(): ChatEngine = ChatEngineFactory.create()

    /**
     * The model behind [LlmEngine] (issue 10.5; §19, AI-ARC-007).
     * Why:    the app has two models and the choice between them is not a DI concern: it depends on
     *         whether this device has the weights installed, which only the factory can answer
     *         (ADR-0079). This binding therefore names one factory and knows nothing about either
     *         model — the seam ADR-0053 promised a neural model would arrive through.
     * Result: the template verbaliser on a phone with no weights, the on-device model on a phone
     *         with them. Either way the guardrail runs (AI-ARC-004). Input: [context].
     *         Output: [LlmEngine].
     * Changelog: 2026-09-26 — Created for issue 10.5.
     *            2026-10-10 — ADR-0079: LlmEngineFactory replaces the direct TemplateLlmEngine
     *            construction, so the neural path exists without this file changing again.
     *            2026-12-22 — ADR-0088: hands the factory the consented cloud model (Sarvam).
     */
    @Provides
    @Singleton
    fun provideLlmEngine(
        @ApplicationContext context: Context,
        cloud: CloudCompletion,
    ): LlmEngine = LlmEngineFactory.create(context, cloud)

    /**
     * The complete list of what chat may read (issue 10.5; §19.2).
     * Result: the executor. Input: the repositories it reads. Output: [ChatToolExecutor].
     * Changelog: 2026-09-26 — Created for issue 10.5.
     *            2026-12-22 — ADR-0089: the advisor, the budgets and the debt simulators.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // one per tool served; the length is the registry's
    fun provideChatToolExecutor(
        safeToSpend: SafeToSpendRepository,
        forecast: ForecastRepository,
        goals: GoalRepository,
        health: HealthScoreRepository,
        buyList: BuyListRepository,
        vehicles: VehicleRepository,
        advisor: PurchaseAdvisorRepository,
        budgets: BudgetRepository,
        simulators: SimulatorRepository,
        emergencyFund: EmergencyFundRepository,
        payday: PaydayRepository,
        bills: BillRepository,
        calculators: CalculatorEngine,
        clock: Clock,
    ): ChatToolExecutor =
        ChatToolsFactory.create(
            safeToSpend = safeToSpend,
            forecast = forecast,
            goals = goals,
            health = health,
            buyList = buyList,
            vehicles = vehicles,
            advisor = advisor,
            budgets = budgets,
            simulators = simulators,
            emergencyFund = emergencyFund,
            payday = payday,
            bills = bills,
            calculators = calculators,
            clock = clock,
        )

    /**
     * The interactive cards under a chat answer (ADR-0094).
     * Result: a [ChatCardRepository]. Input: the six repositories the cards read. Output: it.
     * Changelog: 2026-12-28 — Created.
     *            2026-12-29 — The bills' own repository.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // one per screen a card stands for
    fun provideChatCardRepository(
        emergencyFund: EmergencyFundRepository,
        safeToSpend: SafeToSpendRepository,
        budgets: BudgetRepository,
        advisor: PurchaseAdvisorRepository,
        payday: PaydayRepository,
        bills: BillRepository,
        calculators: CalculatorEngine,
        clock: Clock,
    ): ChatCardRepository =
        ChatCardFactory.create(emergencyFund, safeToSpend, budgets, advisor, payday, bills, calculators, clock)

    /**
     * AI-CALC, the calculators chat can open (ADR-0099).
     * Result: the engine. Input: none. Output: [CalculatorEngine]. Changelog: 2027-01-02 — Created.
     */
    @Provides
    @Singleton
    fun provideCalculatorEngine(): CalculatorEngine = CalculatorEngineFactory.create()

    /**
     * The chat pipeline (issue 10.5; §19).
     * Result: a [ChatRepository]. Input: [database]; [engine]; [llm]; [tools]; [clock];
     *         [dispatchers]; [demoMode] — for the active profile; [idGenerator]. Output: it.
     * Changelog: 2026-09-26 — Created for issue 10.5.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the database, two engines, the executor and four seams
    fun provideChatRepository(
        database: CfoDatabase,
        engine: ChatEngine,
        llm: LlmEngine,
        tools: ChatToolExecutor,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
        cloudAssist: CloudAssistRepository,
    ): ChatRepository =
        RepositoryFactory.chat(
            database = database,
            engine = engine,
            llm = llm,
            tools = tools,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            activeCurrency = demoMode.activeCurrency,
            idGenerator = idGenerator,
            cloudCalls = cloudAssist,
        )

    /**
     * AI-VEH, §12's maintenance predictor (issue 10.4).
     * Result: the engine. Input: none. Output: [VehicleEngine].
     * Changelog: 2026-09-26 — Created for issue 10.4.
     */
    @Provides
    @Singleton
    fun provideVehicleEngine(): VehicleEngine = VehicleEngineFactory.create()

    /**
     * The household's vehicles and what AI-VEH says about each (issue 10.4; §12).
     * Result: a [VehicleRepository]. Input: [database]; [engine]; [clock]; [dispatchers];
     *         [demoMode] — for the active profile; [idGenerator]. Output: the repository.
     * Changelog: 2026-09-26 — Created for issue 10.4.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // the database, the engine and four seams
    fun provideVehicleRepository(
        database: CfoDatabase,
        engine: VehicleEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        idGenerator: IdGenerator,
    ): VehicleRepository =
        RepositoryFactory.vehicles(
            database = database,
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
            activeCurrency = demoMode.activeCurrency,
            idGenerator = idGenerator,
        )
}
