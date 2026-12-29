package com.aicfo.data.repository

import com.aicfo.core.database.entity.AccountEntity
import com.aicfo.core.database.entity.ApplianceConsumableEntity
import com.aicfo.core.database.entity.ApplianceEntity
import com.aicfo.core.database.entity.ApplianceServiceEntity
import com.aicfo.core.database.entity.AttachmentEntity
import com.aicfo.core.database.entity.BudgetAlertEntity
import com.aicfo.core.database.entity.BudgetEntity
import com.aicfo.core.database.entity.BudgetReviewEntity
import com.aicfo.core.database.entity.CardAlertEntity
import com.aicfo.core.database.entity.CategoryEntity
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
import kotlinx.serialization.Serializable

/**
 * The on-disk shape of §5.10's export archive (issue 5.4; §34, P-01).
 *
 * Why:  a file the user owns and can read. The design spec calls the local JSON archive "the
 *       user-owned backup; there is no cloud copy by default", and the point of writing it in plain
 *       JSON rather than something compact is that a person can open it, see their own data, and
 *       move it somewhere else. A privacy-first app that will not hand back what it holds is asking
 *       for more trust than it earns.
 *
 *       **This is not Epic 8's backup.** Issue 8.1 builds the encrypted archive (Argon2id →
 *       AES-256-GCM) for disaster recovery; this one is plaintext and portable, for the user's own
 *       use. Different artefacts, different threat models — see ADR-0023 for why they stay separate.
 * What: an envelope naming the format and the schema it came from, plus one list per table.
 * Result: what `ArchiveRepository.export` writes and `import` reads.
 * Changelog: 2026-08-16 — Created for issue 5.4.
 *   2026-09-06 — Issue 7.4 added [goals], [goalContributions] and [goalFundingAccounts].
 *   2026-09-20 — Issue 9.5 added [insights]. Issue 9.6 added [notificationLog].
 *   2026-09-25 — Issue 10.1 added [purchaseTraces] and [purchaseTraceGates].
 *   2026-09-26 — Issue 10.2 added [wishlistItems] and [interviewAnswers].
 *   2026-09-27 — Issue 10.7 added [marketCloses].
 *   2026-10-03 — Issue 13.1 added [households], the row above the profile (ADR-0069).
 *   2026-10-03 — Issue 13.2 added [appliances], [applianceServices] and
 *   [applianceConsumables] (ADR-0070).
 *   2026-09-26 — Issue 10.4 added [vehicles], [vehicleOdometer], [vehicleServices] and
 *   [vehicleRenewals]: a restored phone keeps the readings, because they *are* the prediction.
 *   2026-12-29 — ADR-0094 added [emergencyCover].
 *
 * **`goal` was missing from here for two issues, and the warning below is what it disproved.**
 * The argument for holding entities directly is that "a new column is in the archive the moment it
 * is in the table" — true of a *column*, and false of a *table*. Issue 7.1 added `goal`, nothing
 * added a field here, and every export taken between 7.1 and 7.4 silently dropped the user's goals.
 * The failure mode this class was designed to avoid arrived one level up from where it was watched.
 *
 * **[archiveVersion] stays 1.** The envelope's structure did not change in a way any reader has to
 * know about: the three new lists default to empty, so an archive written before them still decodes,
 * and `Json` is configured with `ignoreUnknownKeys` so a newer archive does not break an older
 * build's parser either. The gate that actually refuses an archive this build cannot restore is
 * [schemaVersion], which moves 21 → 22 on its own.
 *
 * **It holds the Room entities directly, and that is the safer choice.** The alternative — fourteen
 * hand-written DTOs and twenty-eight mappers — has exactly one failure mode, and it is silent:
 * somebody adds a column, forgets the DTO, and every export from then on quietly drops that data
 * with no test able to see it. Here a new column is in the archive the moment it is in the table.
 * The cost is that a Kotlin property rename changes the file format, which `ArchiveFormatTest` pins
 * deliberately: this is a contract with files already sitting on users' phones.
 *
 * **No `audit_log`, and no image bytes.** The audit table has no `profile_id` to scope by, and
 * receipts stay encrypted on the device rather than being decrypted into a file the user may email
 * to themselves. Both are argued in ADR-0023.
 *
 * Input:  [archiveVersion] — this file format's own version, bumped when the envelope changes;
 *         [schemaVersion] — `CfoDatabase.VERSION` at export time, so an import can refuse an archive
 *         it cannot faithfully restore; [exportedAtUtcMillis] — from the injected `Clock`
 *         (TIM-001), for the user's benefit rather than the importer's; the rest — one list per
 *         profile-scoped table, in the order a restore must insert them.
 * Output: an immutable value, serialisable to JSON.
 */
@Serializable
data class CfoArchive(
    val archiveVersion: Int,
    val schemaVersion: Int,
    val exportedAtUtcMillis: Long,
    /**
     * The household the profile belongs to (issue 13.1, schema 30).
     *
     * First in the list because it is the parent row, and present at all because of the warning
     * above: a new *table* is the one thing holding entities directly does not cover, and `goal`
     * already proved it. A backup without this would restore a profile whose `household_id` points
     * at a household that no longer exists, losing whatever the user called it.
     */
    val households: List<HouseholdEntity> = emptyList(),
    /** Appliances and their maintenance history (issue 13.2, schema 31). */
    val appliances: List<ApplianceEntity> = emptyList(),
    val applianceServices: List<ApplianceServiceEntity> = emptyList(),
    val applianceConsumables: List<ApplianceConsumableEntity> = emptyList(),
    /** Website domains and other yearly payments (ADR-0090, schema 36). */
    val yearlyRenewals: List<YearlyRenewalEntity> = emptyList(),
    val profiles: List<ProfileEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val transactionSplits: List<TransactionSplitEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val transactionTags: List<TransactionTagEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetAlerts: List<BudgetAlertEntity> = emptyList(),
    val budgetReviews: List<BudgetReviewEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val netWorthSnapshots: List<NetWorthSnapshotEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    val smsDrafts: List<SmsDraftEntity> = emptyList(),
    val creditCards: List<CreditCardEntity> = emptyList(),
    val cardAlerts: List<CardAlertEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val investmentHoldings: List<InvestmentHoldingEntity> = emptyList(),
    val investmentLots: List<InvestmentLotEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val goalContributions: List<GoalContributionEntity> = emptyList(),
    val goalFundingAccounts: List<GoalFundingAccountEntity> = emptyList(),
    /** Issue 9.5: the insight feed, with each card's status — what the user said, not just what was said to them. */
    val insights: List<InsightEntity> = emptyList(),
    /** Issue 9.6: what was sent — so a restored phone keeps its caps and never re-sends an alert. */
    val notificationLog: List<NotificationLogEntity> = emptyList(),
    val purchaseTraces: List<PurchaseTraceEntity> = emptyList(),
    val purchaseTraceGates: List<PurchaseTraceGateEntity> = emptyList(),
    val wishlistItems: List<WishlistItemEntity> = emptyList(),
    val interviewAnswers: List<InterviewAnswerEntity> = emptyList(),
    /** Issue 10.4: the vehicles, and the history every prediction about them is made from. */
    val vehicles: List<VehicleEntity> = emptyList(),
    val vehicleOdometer: List<VehicleOdometerEntity> = emptyList(),
    val vehicleServices: List<VehicleServiceEntity> = emptyList(),
    val vehicleRenewals: List<VehicleRenewalEntity> = emptyList(),
    /** Issue 10.7: the cached closes — AI-MKT's whole input, and months to rebuild if lost. */
    val marketCloses: List<MarketCloseEntity> = emptyList(),
    /**
     * Schema 33: where imported rows came from (ADR-0078).
     *
     * Here because `transactions.import_batch_id` is restored with the rows. An archive that
     * carried the transactions without their batches would restore a ledger in which every
     * imported row points at provenance that no longer exists — the dangling state
     * `TransactionRepository` refuses to create on the way in, recreated by the restore.
     */
    val importBatches: List<ImportBatchEntity> = emptyList(),
    /**
     * Issue 11.5: what the app was allowed to do, and since when (DPDP's right of access).
     *
     * **The one list here that is not a Room table, and the one that is never imported.** It comes
     * from the Proto DataStore consent ledger rather than the database, because that is where
     * issue 1.9 put it; and a restore ignores it, because a file is not a person — importing it
     * would re-grant a consent the user has since withdrawn, and a hand-edited archive would become
     * a way to grant consents nobody ever gave. See [ConsentRecord] and ADR-0061.
     */
    val consents: List<ConsentRecord> = emptyList(),
    /**
     * What the emergency fund covers (ADR-0094). From the settings store too, and restored, unlike the
     * consents: it permits nothing, it only says how a figure is worked out. **`null` means "not said"**:
     * an archive from before 2026-12-29, or the demo's. A restore then leaves the phone's choice alone.
     */
    val emergencyCover: EmergencyCoverRecord? = null,
) {
    companion object {
        /**
         * The archive format's version — **not** the schema's.
         *
         * Why: two numbers because they change for different reasons. The schema moves whenever a
         *      column is added; the envelope moves only when the file's own structure does. An
         *      importer that conflated them would refuse archives it could read perfectly well.
         */
        const val VERSION = 1
    }
}

/**
 * What an import did, for the screen to report (issue 5.4; P-02).
 *
 * Why:  "Imported" on its own is a claim the user has to take on trust after an operation that
 *       replaced everything they had. A row count is something they can check against the archive
 *       they picked, and against the dashboard a second later.
 * Result: what `ArchiveRepository.import` returns.
 * Changelog: 2026-08-16 — Created for issue 5.4.
 *
 * Input:  [rowsImported] — every row written, across every table; [exportedAtUtcMillis] — when the
 *         archive was taken, so the screen can say *which* backup was restored.
 * Output: an immutable value.
 */
data class ImportSummary(
    val rowsImported: Int,
    val exportedAtUtcMillis: Long,
)

/**
 * One consent, as the export records it (issue 11.5; §23, §32, DPDP).
 *
 * Why:  DPDP's right of access is not satisfied by handing a user their *data* while keeping the
 *       record of what they agreed to. "What has this app been allowed to do, and since when?" is a
 *       question the data principal is entitled to an answer to **in a form they can keep** — and
 *       the ledger has held that answer since issue 1.9 without it ever reaching a file. Issue 11.3
 *       put it on a screen and left the portable form here.
 * What: the feature's stable id, whether the permission is in force, and both timestamps.
 * Result: an export that is a complete account of the app's permissions, not just its contents.
 * Changelog: 2026-10-01 — Created for issue 11.5.
 *
 * **Three states, not two**, for the reason ADR-0059 gives: "never given" (both dates null) and
 * "withdrawn on the 4th" are different facts about a person, and the one document meant to be
 * authoritative must not collapse them.
 *
 * **[featureId], not the enum.** The archive is a contract with files already on users' phones, so
 * it stores the stable string `ConsentFeature.id` — a Kotlin enum rename would otherwise change the
 * file format, and a consent *removed* from the enum must still decode in an archive that has it.
 *
 * Input:  [featureId] — `ConsentFeature.id`; [granted] — in force at export time;
 *         [grantedAtUtcMillis] / [revokedAtUtcMillis] — UTC epoch millis (TIM-001), `null` when it
 *         never happened. UTC rather than the profile's day because this is a machine-readable
 *         record; the screen is where a date is rendered in the user's own zone.
 * Output: an immutable value, serialisable to JSON.
 */
@Serializable
data class ConsentRecord(
    val featureId: String,
    val granted: Boolean,
    val grantedAtUtcMillis: Long? = null,
    val revokedAtUtcMillis: Long? = null,
)

/**
 * Which optional parts of a month the emergency fund covers, as the archive writes it (ADR-0094).
 *
 * Why:  the choice moves the fund, the goals and the health score, so a restore without it would show
 *       other figures than the ones that were backed up. Its own type, because these names are on
 *       users' phones and renaming the model's must not change the file.
 * Input:  [subscriptions]; [wants]; [investments] — whether each is counted. Each defaults to the
 *         rule's default. Output: immutable, serialisable. Changelog: 2026-12-29 — Created.
 */
@Serializable
data class EmergencyCoverRecord(
    val subscriptions: Boolean = true,
    val wants: Boolean = false,
    val investments: Boolean = false,
)
