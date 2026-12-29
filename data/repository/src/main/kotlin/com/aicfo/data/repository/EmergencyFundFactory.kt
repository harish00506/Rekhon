package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngine
import com.aicfo.domain.engines.emergencyfund.EmergencyFundRules
import com.aicfo.domain.engines.nature.NatureEngine
import kotlinx.coroutines.flow.Flow

/**
 * Builds the emergency-fund repository (issue 7.2; §10.1, ARC-003).
 *
 * Why:  `RepositoryFactory` is at detekt's size limit, so this one has a file of its own. The classified
 *       ledger, the balances and the setup envelopes already have owners and are read through them; only
 *       the bills need the database, because no other repository answers "this month without its bills".
 * Changelog: 2026-12-28 — Moved out of `RepositoryFactory` for ADR-0094.
 */
object EmergencyFundFactory {
    /**
     * Result: the repository. Input: [reads] — the repositories and settings it reads; [database];
     *         [engine]; [natureEngine] — says what a row became; [clock]; [dispatchers]; [activeProfileId].
     * Output: [EmergencyFundRepository].
     */
    @Suppress("LongParameterList") // each argument is one binding
    fun create(
        reads: EmergencyFundReads,
        database: CfoDatabase,
        engine: EmergencyFundEngine,
        natureEngine: NatureEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        activeProfileId: Flow<String>,
    ): EmergencyFundRepository {
        val rules = EmergencyFundRules()
        val natures = LedgerNature(database, natureEngine, clock)
        return RoomEmergencyFundRepository(
            sources =
                EmergencyFundSources(
                    ledger = reads.transactions.observeMonthlyLedger(rules.essentialsLookbackMonths),
                    cover = CoverLedgerSource(database, natures, clock, dispatchers, activeProfileId, rules).observe(),
                    accounts = reads.accounts.observeAccounts(),
                    envelopes = reads.quickSetup.observeLatestEnvelopes(),
                    settings = reads.settings,
                ),
            engine = engine,
            clock = clock,
            dispatchers = dispatchers,
            rules = rules,
        )
    }
}

/**
 * What the emergency fund reads through.
 * Input: [transactions]; [accounts]; [quickSetup]; [settings] — holds the user's choice of parts.
 * Output: immutable. Changelog: 2026-12-28 — Created for ADR-0094. 2026-12-29 — [settings] joined.
 */
data class EmergencyFundReads(
    val transactions: TransactionRepository,
    val accounts: AccountRepository,
    val quickSetup: QuickSetupRepository,
    val settings: SettingsStore,
)
