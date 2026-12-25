package com.aicfo.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aicfo.core.database.dao.AccountDao
import com.aicfo.core.database.dao.ApplianceDao
import com.aicfo.core.database.dao.ArchiveDao
import com.aicfo.core.database.dao.AttachmentDao
import com.aicfo.core.database.dao.AuditLogDao
import com.aicfo.core.database.dao.BudgetAlertDao
import com.aicfo.core.database.dao.BudgetDao
import com.aicfo.core.database.dao.BudgetReviewDao
import com.aicfo.core.database.dao.BuyListDao
import com.aicfo.core.database.dao.CardAlertDao
import com.aicfo.core.database.dao.CategoryDao
import com.aicfo.core.database.dao.ChatDao
import com.aicfo.core.database.dao.CreditCardDao
import com.aicfo.core.database.dao.DemoDao
import com.aicfo.core.database.dao.GoalContributionDao
import com.aicfo.core.database.dao.GoalDao
import com.aicfo.core.database.dao.GoalFundingAccountDao
import com.aicfo.core.database.dao.HouseholdDao
import com.aicfo.core.database.dao.ImportBatchDao
import com.aicfo.core.database.dao.InsightDao
import com.aicfo.core.database.dao.InvestmentHoldingDao
import com.aicfo.core.database.dao.InvestmentLotDao
import com.aicfo.core.database.dao.LoanDao
import com.aicfo.core.database.dao.MarketCloseDao
import com.aicfo.core.database.dao.MerchantEditDao
import com.aicfo.core.database.dao.NetWorthSnapshotDao
import com.aicfo.core.database.dao.NotificationLogDao
import com.aicfo.core.database.dao.OwnershipDao
import com.aicfo.core.database.dao.ProfileDao
import com.aicfo.core.database.dao.PurchaseTraceDao
import com.aicfo.core.database.dao.RecurringRuleDao
import com.aicfo.core.database.dao.SmsDraftDao
import com.aicfo.core.database.dao.TagDao
import com.aicfo.core.database.dao.TombstoneDao
import com.aicfo.core.database.dao.TransactionDao
import com.aicfo.core.database.dao.TransactionSplitDao
import com.aicfo.core.database.dao.VehicleDao
import com.aicfo.core.database.entity.AccountEntity
import com.aicfo.core.database.entity.ApplianceConsumableEntity
import com.aicfo.core.database.entity.ApplianceEntity
import com.aicfo.core.database.entity.ApplianceServiceEntity
import com.aicfo.core.database.entity.AttachmentEntity
import com.aicfo.core.database.entity.AuditLogEntity
import com.aicfo.core.database.entity.BudgetAlertEntity
import com.aicfo.core.database.entity.BudgetEntity
import com.aicfo.core.database.entity.BudgetReviewEntity
import com.aicfo.core.database.entity.CardAlertEntity
import com.aicfo.core.database.entity.CategoryEntity
import com.aicfo.core.database.entity.ChatMessageEntity
import com.aicfo.core.database.entity.CreditCardEntity
import com.aicfo.core.database.entity.GoalContributionEntity
import com.aicfo.core.database.entity.GoalEntity
import com.aicfo.core.database.entity.GoalFundingAccountEntity
import com.aicfo.core.database.entity.HouseholdEntity
import com.aicfo.core.database.entity.ImportBatchEntity
import com.aicfo.core.database.entity.InsightEntity
import com.aicfo.core.database.entity.InterviewAnswerEntity
import com.aicfo.core.database.entity.InvestmentHoldingEntity
import com.aicfo.core.database.entity.InvestmentLotEntity
import com.aicfo.core.database.entity.LoanEntity
import com.aicfo.core.database.entity.MarketCloseEntity
import com.aicfo.core.database.entity.NetWorthSnapshotEntity
import com.aicfo.core.database.entity.NotificationLogEntity
import com.aicfo.core.database.entity.ProfileEntity
import com.aicfo.core.database.entity.PurchaseTraceEntity
import com.aicfo.core.database.entity.PurchaseTraceGateEntity
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.database.entity.SmsDraftEntity
import com.aicfo.core.database.entity.TagEntity
import com.aicfo.core.database.entity.TransactionEntity
import com.aicfo.core.database.entity.TransactionSplitEntity
import com.aicfo.core.database.entity.TransactionTagEntity
import com.aicfo.core.database.entity.VehicleEntity
import com.aicfo.core.database.entity.VehicleOdometerEntity
import com.aicfo.core.database.entity.VehicleRenewalEntity
import com.aicfo.core.database.entity.VehicleServiceEntity
import com.aicfo.core.database.entity.WishlistItemEntity
import com.aicfo.core.database.entity.YearlyRenewalEntity

/**
 * The encrypted on-device database — every rupee the user owns lives here (SRS §20, DB-003).
 *
 * Why:  P-01 and P-04 together decide the shape of this app's storage: everything works offline
 *       and nothing leaves the device, so the local database is not a cache, it is the system of
 *       record. That makes two things non-negotiable — it is encrypted at rest (SEC-003, see
 *       [com.aicfo.core.database.crypto.SqlCipherPassphraseManager]), and it is never migrated
 *       destructively (DB-003), because there is no server copy to restore from. A
 *       `fallbackToDestructiveMigration` here would mean a user's entire financial history is one
 *       schema mistake away from deletion.
 * What: the Room definition and its DAOs, with `exportSchema = true` so every version has a JSON
 *       fixture in `schemas/` for issue 1.7's migration tests to diff against.
 * Result: the durable, encrypted store the repositories (ARC-005) build on.
 * Changelog: 2026-07-25 — Created at version 1 for issue 1.6 (profile, account, transaction, category).
 *
 * **Adding a table or column means a new version and a hand-written `Migration`** — plus a test
 * proving the old data survives. Never a destructive fallback; never editing an exported schema
 * file by hand.
 */
@Database(
    entities = [
        ProfileEntity::class,
        AccountEntity::class,
        TransactionEntity::class,
        TransactionSplitEntity::class,
        CategoryEntity::class,
        AuditLogEntity::class,
        BudgetEntity::class,
        BudgetAlertEntity::class,
        BudgetReviewEntity::class,
        RecurringRuleEntity::class,
        NetWorthSnapshotEntity::class,
        TagEntity::class,
        TransactionTagEntity::class,
        AttachmentEntity::class,
        SmsDraftEntity::class,
        CreditCardEntity::class,
        CardAlertEntity::class,
        LoanEntity::class,
        InvestmentHoldingEntity::class,
        InvestmentLotEntity::class,
        GoalEntity::class,
        GoalContributionEntity::class,
        GoalFundingAccountEntity::class,
        InsightEntity::class,
        NotificationLogEntity::class,
        PurchaseTraceEntity::class,
        PurchaseTraceGateEntity::class,
        WishlistItemEntity::class,
        InterviewAnswerEntity::class,
        VehicleEntity::class,
        VehicleOdometerEntity::class,
        VehicleServiceEntity::class,
        VehicleRenewalEntity::class,
        ChatMessageEntity::class,
        MarketCloseEntity::class,
        HouseholdEntity::class,
        ApplianceEntity::class,
        ApplianceServiceEntity::class,
        ApplianceConsumableEntity::class,
        // ADR-0090: website domains and other yearly payments.
        YearlyRenewalEntity::class,
        ImportBatchEntity::class,
    ],
    version = CfoDatabase.VERSION,
    exportSchema = true,
)
@Suppress("TooManyFunctions") // One accessor per table: the count is the schema's, not a design choice.
abstract class CfoDatabase : RoomDatabase() {
    /** Input: none. Output: the profile DAO. */
    abstract fun profileDao(): ProfileDao

    /** Input: none. Output: the account DAO. */
    abstract fun accountDao(): AccountDao

    /** Input: none. Output: the transaction DAO. */
    abstract fun transactionDao(): TransactionDao

    /** Input: none. Output: the split-line DAO (issue 3.3). */
    abstract fun transactionSplitDao(): TransactionSplitDao

    /** Input: none. Output: the category DAO. */
    abstract fun categoryDao(): CategoryDao

    /** Input: none. Output: the audit-log DAO (issue 2.2, §21.6). */
    abstract fun auditLogDao(): AuditLogDao

    /** Input: none. Output: the budget DAO (issue 2.3, FR-BUD-001). */
    abstract fun budgetDao(): BudgetDao

    /** Input: none. Output: the budget-alert DAO (issue 4.5, FR-BUD-004). */
    abstract fun budgetAlertDao(): BudgetAlertDao

    /** Input: none. Output: the budget-review DAO (issue 4.6, §5.5). */
    abstract fun budgetReviewDao(): BudgetReviewDao

    /** Input: none. Output: the recurring-rule DAO (issue 2.3, FR-TXN-006). */
    abstract fun recurringRuleDao(): RecurringRuleDao

    /** Input: none. Output: the net-worth snapshot DAO (issue 2.6, FR-ACC-005). */
    abstract fun netWorthSnapshotDao(): NetWorthSnapshotDao

    /** Input: none. Output: the tag DAO (issue 3.6, FR-TXN-007/FR-TXN-008). */
    abstract fun tagDao(): TagDao

    /** Input: none. Output: the attachment DAO (issue 3.8, FR-OCR-005). */
    abstract fun attachmentDao(): AttachmentDao

    /** Input: none. Output: the SMS-draft DAO (issue 3.9, §18/§23). */
    abstract fun smsDraftDao(): SmsDraftDao

    /** Input: none. Output: the credit-card DAO (issue 6.1, FR-ACC-002). */
    abstract fun creditCardDao(): CreditCardDao

    /** Input: none. Output: the card-alert claim DAO (issue 6.1, §17.1). */
    abstract fun cardAlertDao(): CardAlertDao

    /** Input: none. Output: the loan DAO (issue 6.2, FR-ACC-003). */
    abstract fun loanDao(): LoanDao

    /** Input: none. Output: the holdings DAO (issue 6.3, §11). */
    abstract fun investmentHoldingDao(): InvestmentHoldingDao

    /** Input: none. Output: the holding-lot DAO (issue 6.3, §11). */
    abstract fun investmentLotDao(): InvestmentLotDao

    /** Input: none. Output: the goal DAO (issue 7.1). */
    abstract fun goalDao(): GoalDao

    /** Input: none. Output: the goal-contribution DAO (issue 7.4, FR-GOAL-004). */
    abstract fun goalContributionDao(): GoalContributionDao

    /** Input: none. Output: the funding-account DAO (issue 7.4, FR-GOAL-002). */
    abstract fun goalFundingAccountDao(): GoalFundingAccountDao

    /** Input: none. Output: the insight-feed DAO (issue 9.5, §7.2). */
    abstract fun insightDao(): InsightDao

    /** Input: none. Output: the notification policy's log (issue 9.6, §17.2). */
    abstract fun notificationLogDao(): NotificationLogDao

    /** Result: the Purchase Advisor's kept verdicts (issue 10.1; §13.2). */
    abstract fun purchaseTraceDao(): PurchaseTraceDao

    /** Result: the buy list and its stored answers (issue 10.2; §13.3). */
    abstract fun buyListDao(): BuyListDao

    /** Result: the vehicles, their odometer readings, services and renewals (issue 10.4; §12). */
    abstract fun vehicleDao(): VehicleDao

    /** Result: the assistant's conversation (issue 10.5; §19, CHT-004). */
    abstract fun chatDao(): ChatDao

    /** Result: the cached daily closes AI-MKT scores (issue 10.7; §30). */
    abstract fun marketCloseDao(): MarketCloseDao

    /** Households — the row above the profile (issue 13.1; ADR-0069). */
    abstract fun householdDao(): HouseholdDao

    /** Appliances and their maintenance history (issue 13.2; ADR-0070). */
    abstract fun applianceDao(): ApplianceDao

    /** Owned items' care history and the yearly renewals (ADR-0090). */
    abstract fun ownershipDao(): OwnershipDao

    /** Where imported rows came from — §33's statement-grade provenance (ADR-0078). */
    abstract fun importBatchDao(): ImportBatchDao

    /**
     * Input:  none. Output: the demo wipe DAO (issue 2.4, FR-ONB-004).
     *
     * Adding it needed **no schema change** — a DAO is a set of queries over tables that already
     * exist, and Room's exported schema describes tables, not queries. It did not move [VERSION].
     */
    abstract fun demoDao(): DemoDao

    /**
     * Input: none. Output: the archive DAO.
     * Reads and restores every row of a profile, for §5.10's export archive (issue 5.4).
     */
    abstract fun archiveDao(): ArchiveDao

    /**
     * Input: none. Output: the merchant-edit DAO (FR-TXN-005).
     * Renames a payee across every row, and reads back what the user called a payee so a new
     * import can arrive under that name. The `merchant_raw` column it reads is schema 34.
     */
    abstract fun merchantEditDao(): MerchantEditDao

    /** Result: the DAO that undoes a soft delete (ADR-0091). Input: none. */
    abstract fun tombstoneDao(): TombstoneDao

    companion object {
        /**
         * Bump only alongside a hand-written migration and a test that proves data survives.
         *
         * History: 1 — issue 1.6 (profile, account, transactions, category) · 2 — issue 2.2
         * (`audit_log`) · 3 — issue 2.3 (`budget`, `recurring_rule`) · 4 — issue 2.5
         * (`account.institution`, `account.archived_at_utc_millis`; FR-ACC-007) · 5 — issue 2.6
         * (`net_worth_snapshot`, `account.include_in_networth`; FR-ACC-005) · 6 — issue 3.2
         * (`transactions.type`, `transactions.transfer_id`; FR-TXN-003) · 7 — issue 3.3
         * (`transaction_splits`; FR-TXN-004) · 8 — issue 3.4
         * (`transactions.posted_at_utc_millis`; FR-TXN-010) · 9 — issue 3.6 (`tags`,
         * `transaction_tags`; FR-TXN-007, FR-TXN-008) · 10 — issue 3.7
         * (`recurring_rule.dismissed_at_utc_millis`; FR-TXN-006) · 11 — issue 3.8 (`attachments`;
         * FR-OCR-005) · 12 — issue 3.9 (`sms_draft`; §18, §23) · 13 — issue 4.3
         * (`transactions.nature`, the user's nature override; §8.3) · 14 — issue 4.5
         * (`budget_alert`, the record of what the user has already been told; FR-BUD-004) · 15 —
         * issue 4.6 (`budget_review`, the record that a closed month's review has been shown; §5.5)
         * · 16 — issue 6.1 (`credit_card`, a card's limit and billing days; `card_alert`, the
         * record of what the user has already been told about one; FR-ACC-002, §17.1) · 17 — issue
         * 6.2 (`loan`, a loan's principal, rate, tenure and first-EMI date; the amortisation
         * schedule is derived from those and deliberately **not** stored — ADR-0026; FR-ACC-003)
         * · 18 — issue 6.3 (`investment_holding`, an instrument's asset class and last observed
         * unit price; `investment_lot`, its dated cash movements — the value, the cost and the
         * XIRR are all derived from those two, ADR-0027; §11) · 19 — issue 6.5
         * (`investment_holding.price_key`, the instrument identifier a market-data proxy resolves,
         * and `price_fetched_at_utc_millis`, when this device last heard a price — distinct from
         * `priced_on_iso_date`, which is when the *market* priced it; §16 EXT-002, FR-ACC-004).
         * · 20 — issue 7.1 (`goal`, a target amount, a date, what is saved and what the user
         * intends to contribute; the required monthly, the ETA and the horizon are all derived from
         * those and deliberately **not** stored, ADR-0033; §15) · 21 — issue 7.3
         * (`goal.sort_order`, the order the contribution waterfall pours a limited surplus in —
         * a user preference nothing in the data implies, which is why it is the one part of the
         * waterfall that is stored rather than computed; §15, FR-GOAL-005) · 22 — issue 7.4
         * (`goal_contribution`, one movement the user says funded a goal; `goal_funding_account`,
         * a whole account dedicated to one from a stated day. Neither holds an amount — the
         * contribution *is* the linked transaction's, summed at query time, so nothing can drift
         * away from the ledger it came from; §15, FR-GOAL-002, FR-GOAL-004) · 27 — issue 10.4
         * (`vehicle`, `vehicle_odometer`, `vehicle_service`, `vehicle_renewal`. One row per
         * odometer reading rather than a "current odometer" column, because the readings **are**
         * the prediction: their median slope is what a mistyped one cannot move. A renewal keeps
         * what it last cost, which the knowledge base cannot know and will not guess; §12) ·
         * 28 — issue 10.5 (`chat_message`. The one profile-scoped table the archive deliberately
         * skips: §19's CHT-004 keeps conversations on the device and out of backups, and its
         * delete is hard rather than a tombstone, because a conversation the user asked to forget
         * must actually be gone; §19) · 29 — issue 10.7 (`market_close`. One row per instrument
         * per day, unique per day so a second refresh corrects rather than double-counts. The app
         * has a quote feed and AI-MKT needs a history, so the history accumulates here — which is
         * also what lets the engine work offline and means nothing extra leaves the device; §30).
         * · **33 — `import_batches`** (ADR-0078). §20.1 listed it and §33 promised it
         * from v1; neither was true until now. One row per ingest run, carrying the window
         * it covered, whether that window was whole, and how many of its lines were kept —
         * which is what makes the provenance "statement-grade" rather than just "imported".
         * `transactions.import_batch_id` points at it, nullable, because almost nothing is
         * imported.
         * · **34 — `transactions.merchant_raw`** (FR-TXN-005). The payee name a row arrived
         * with, kept once the user renames it, so the next SMS from the same payee arrives under
         * the user's name. Nullable: no row was edited before this version.
         * · **35 — `transactions.recurring_plan`** (FR-TXN-006). The recharge plan a row was
         * tagged with, so one payee's plans are tracked as separate recurring series.
         * · **36 — `yearly_renewal`; `appliance.purchase_price_minor`, `.life_months`,
         * `.warranty_months`; `appliance_service.care_type`** (ADR-0090). The things a household
         * owns and what it pays for once a year. The new columns are nullable, or `SERVICE`, which
         * is what every earlier row was.
         * · **37 — `account.balance_stated_on_iso_date`** (ADR-0092). The day the user entered an
         * account's balance, so an older transaction added later cannot be counted twice. Nullable:
         * no account created before this version recorded it, and those balances do not move.
         */
        const val VERSION = 37

        /** The on-disk file name, inside app-private storage. */
        const val FILE_NAME = "cfo.db"
    }
}
