package com.aicfo.app.di

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.crypto.BackupCipherFactory
import com.aicfo.core.crypto.ReceiptImageStore
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.datastore.ConsentStore
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.data.repository.ArchiveRepository
import com.aicfo.data.repository.AuditLogRepository
import com.aicfo.data.repository.BackupRepository
import com.aicfo.data.repository.DeletedItemRepository
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.MerchantEditRepository
import com.aicfo.data.repository.ReceiptRepository
import com.aicfo.data.repository.RecentDeletes
import com.aicfo.data.repository.RecentSaves
import com.aicfo.data.repository.RecurringRepository
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SmsRepository
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.data.sms.SmsInboxReader
import com.aicfo.domain.engines.receipt.ReceiptEngine
import com.aicfo.domain.engines.recurring.RecurringEngine
import com.aicfo.domain.engines.sms.SmsEngine
import com.aicfo.domain.engines.tax.TaxEngine
import com.aicfo.domain.engines.tax.TaxEngineFactory
import com.aicfo.ml.ocr.ReceiptTextRecognizer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Capture and portability bindings: recurring rules, receipts, bank SMS, the plain-data archive, the
 * encrypted backup, and the "Saved · Undo" hand-off (ADR-0085).
 *
 * Why:  split out of [RepositoryModule] by data domain on 2026-12-03 (the 500-line rule); see that
 *       module for the argument. Everything here gets data into the app, or out of it.
 * What: one `@Provides` per repository, each through `RepositoryFactory` (ARC-003).
 * Result: the capture and export screens inject interfaces only.
 * Changelog: 2026-12-03 — Created by splitting RepositoryModule (ADR-0085).
 */
@Module
@InstallIn(SingletonComponent::class)
object CaptureRepositoryModule {
    /**
     * The export/import archive store (issue 5.4; §5.10, §34, P-01).
     * Why:    takes the gated [CfoDatabase] like every binding here — an archive is *all* of the
     *         user's financial data at once, so it is the last thing that should be readable before
     *         an unlock. Follows the demo (ADR-0006), so exporting inside the demo writes the sample
     *         data and importing there cannot reach the real profile.
     * Result: an [ArchiveRepository]. Input: [database], [clock], [dispatchers], [demoMode],
     *         [consents] — the ledger the export records (issue 11.5). Output: the repository.
     * Changelog: 2026-08-16 — Created for issue 5.4.
     *            2026-10-01 — Issue 11.5: the consent ledger, so an export is a complete account of
     *            what the app was allowed to do and not only of what it holds (DPDP, ADR-0061).
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideArchiveRepository(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
        consents: ConsentStore,
        settings: SettingsStore,
    ): ArchiveRepository =
        RepositoryFactory.archive(database, clock, dispatchers, demoMode.activeProfileId, consents, settings)

    /**
     * The "Saved · Undo" hand-off (ADR-0085).
     * Result: one [RecentSaves] for the app — the add flow writes it, the snackbar reads it.
     * Input: none. Output: the channel.
     * Changelog: 2026-12-03 — Created (ADR-0085).
     */
    @Provides
    @Singleton
    fun provideRecentSaves(): RecentSaves = RepositoryFactory.recentSaves()

    /**
     * The "Deleted · Undo" hand-off (ADR-0091).
     * Result: one [RecentDeletes] for the app — the screens write it, the snackbar reads it.
     * Input: none. Output: the channel.
     * Changelog: 2026-12-24 — Created (ADR-0091).
     */
    @Provides
    @Singleton
    fun provideRecentDeletes(): RecentDeletes = RepositoryFactory.recentDeletes()

    /** Result: the store that puts a deleted item back (ADR-0091). Input: its collaborators. */
    @Provides
    @Singleton
    fun provideDeletedItemRepository(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): DeletedItemRepository = RepositoryFactory.deletedItems(database, clock, dispatchers, demoMode.activeProfileId)

    /** Result: §38's tax estimator (ADR-0084). Input: none. */
    @Provides
    @Singleton
    fun provideTaxEngine(): TaxEngine = TaxEngineFactory.create()

    /**
     * The end-to-end-encrypted backup store (issue 8.1; SEC-005, §23.3, P-01).
     * Why:    built over the [ArchiveRepository] binding rather than the database, so a backup
     *         inherits everything the archive already guarantees — the unlock gate, and following
     *         the demo (ADR-0006) — and can never carry different rows from an export. The cipher
     *         needs no Android context, because its key is derived from the passphrase, never stored.
     * Result: a [BackupRepository].
     * Input:  [archive]; [consents] — the P-01 gate; [audit] — the security log; [dispatchers].
     * Output: the repository.
     * Changelog: 2026-09-18 — Created for issue 8.1.
     */
    @Provides
    @Singleton
    fun provideBackupRepository(
        archive: ArchiveRepository,
        consents: ConsentStore,
        audit: AuditLogRepository,
        dispatchers: DispatcherProvider,
    ): BackupRepository =
        RepositoryFactory.backup(
            archive = archive,
            cipher = BackupCipherFactory.create(),
            consents = consents,
            audit = audit,
            dispatchers = dispatchers,
        )

    /**
     * The recurring-series store (issue 3.7; FR-TXN-006).
     * Why:    takes the engine rather than building one, for the same reason the net-worth binding
     *         does (ARC-003, P-03). Follows the demo like every binding above it, so the sample data
     *         proposes its own series and they leave with it (ADR-0006).
     * Result: a [RecurringRepository]. Input: [database], [engine], [clock], [dispatchers],
     *         [demoMode]. Output: the repository.
     * Changelog: 2026-08-05 — Created for issue 3.7.
     */
    @Provides
    @Singleton
    fun provideRecurringRepository(
        database: CfoDatabase,
        engine: RecurringEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): RecurringRepository = RepositoryFactory.recurring(database, engine, clock, dispatchers, demoMode.activeProfileId)

    /**
     * The payee editor (FR-TXN-005).
     * Why:    renames a payee across the ledger and its recurring rules. The edited row names its
     *         own profile, so this binding needs no demo flow; demo rows can only be edited in the
     *         demo, and leave with it.
     * Result: a [MerchantEditRepository]. Input: [database], [clock], [dispatchers].
     * Output: the repository.
     * Changelog: 2026-12-20 — Created.
     */
    @Provides
    @Singleton
    fun provideMerchantEditRepository(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
    ): MerchantEditRepository = RepositoryFactory.merchantEdit(database, clock, dispatchers)

    /**
     * The receipt pipeline (issue 3.8; FR-OCR-001..006).
     * Why:    takes [transactions] rather than writing the ledger row itself, so the stamping and
     *         validation rules FR-TXN-010 needs have one home. Follows the demo like every binding
     *         above it, so a scan taken in the demo leaves with it — including its encrypted image
     *         (ADR-0006).
     * Result: a [ReceiptRepository]. Input: [database], [transactions], [recognizer], [engine],
     *         [images], [clock], [ids], [dispatchers], [demoMode]. Output: the repository.
     * Changelog: 2026-08-06 — Created for issue 3.8.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideReceiptRepository(
        database: CfoDatabase,
        transactions: TransactionRepository,
        recognizer: ReceiptTextRecognizer,
        engine: ReceiptEngine,
        images: ReceiptImageStore,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): ReceiptRepository =
        RepositoryFactory.receipts(
            database = database,
            transactions = transactions,
            recognizer = recognizer,
            engine = engine,
            images = images,
            clock = clock,
            ids = ids,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
        )

    /**
     * The SMS pipeline (issue 3.9; §18, §23, P-01).
     * Why:    takes [transactions] rather than writing the ledger row itself, for the reason the
     *         receipt binding above gives. Follows the demo like every binding above it, so drafts
     *         parsed under the demo profile leave with it (ADR-0006) — which also means the demo
     *         cannot show a draft drawn from the real user's inbox.
     * Result: an [SmsRepository]. Input: [database], [transactions], [reader], [engine], [consents],
     *         [settings], [clock], [ids], [dispatchers], [demoMode]. Output: the repository.
     * Changelog: 2026-08-07 — Created for issue 3.9.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // Hilt reads the signature; each argument is one binding.
    fun provideSmsRepository(
        database: CfoDatabase,
        transactions: TransactionRepository,
        reader: SmsInboxReader,
        engine: SmsEngine,
        consents: ConsentStore,
        settings: SettingsStore,
        clock: Clock,
        ids: IdGenerator,
        dispatchers: DispatcherProvider,
        demoMode: DemoModeRepository,
    ): SmsRepository =
        RepositoryFactory.sms(
            database = database,
            transactions = transactions,
            reader = reader,
            engine = engine,
            consents = consents,
            settings = settings,
            clock = clock,
            ids = ids,
            dispatchers = dispatchers,
            activeProfileId = demoMode.activeProfileId,
        )
}
