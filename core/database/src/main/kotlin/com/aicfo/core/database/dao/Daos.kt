package com.aicfo.core.database.dao

import androidx.paging.PagingSource
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Junction
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

/*
 * The data-access objects for the base schema (issue 1.6; ARC-005, DB-003).
 *
 * Why:  DAOs are the only code allowed to speak SQL, and repositories are the only code allowed
 *       to touch DAOs (ARC-005) — so a ViewModel can never accidentally hold a Room type. Kept
 *       deliberately small: each feature issue (2.5 accounts, 3.x transactions, 4.1 categories)
 *       adds the queries it actually needs. Guessing at a query surface now would mean writing
 *       SQL nobody has a use case for and nobody tests.
 * What: insert/update plus one observation query per table, all soft-delete aware.
 * Result: enough to prove the encrypted round-trip and to build the first repositories on.
 * Changelog: 2026-07-25 — Created for issue 1.6.
 *
 * Two rules every query here follows, and every query added later must:
 * - **`deleted_at_utc_millis IS NULL`** — a soft-deleted row is invisible to normal reads. Leaving
 *   it out is the bug that makes "deleted" transactions reappear in a total.
 * - **scoped by `profile_id`** — no query may span profiles.
 *
 * Everything is `suspend` or `Flow`: no DAO call may block a caller's thread (CLAUDE.md §5).
 */

/**
 * Reads and writes households — the row above the profile (issue 13.1; ADR-0069).
 *
 * Why:  §27/§33's household mode needs somewhere to put the group a set of profiles belongs to.
 *       Every query here is on `household`, which carries no `profile_id` and no money, so none of
 *       them can leak between members — the table holds a name and a date.
 * What: upsert, one read, and the membership list.
 * Result: the foundation household mode is built on, with the feature itself off
 *       (`HouseholdMode.IS_ENABLED`).
 *
 * [members] returns **profiles, never financial rows**. That is the boundary ADR-0069 §3 draws: a
 * household view gets the list of members from here and then runs each member's own scoped engine,
 * so no statement in this repository ever selects money across profiles.
 */
@Dao
interface HouseholdDao {
    /**
     * Inserts a household, replacing one with the same id.
     * Result: the row is present afterwards. Input: [household]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(household: HouseholdEntity)

    /**
     * Fetches one household.
     * Result: the row, or `null` if it does not exist. Input: [id]. Output: `HouseholdEntity?`.
     */
    @Query("SELECT * FROM household WHERE id = :id")
    suspend fun findById(id: String): HouseholdEntity?

    /**
     * Observes the profiles belonging to one household.
     * Why:    the member list a household view iterates over, to run each member's scoped engine.
     * Result: emits on every change; excludes soft-deleted profiles; oldest profile first, so the
     *         order a view renders members in is stable rather than whatever SQLite returns.
     * Input:  [householdId]. Output: `Flow<List<ProfileEntity>>` — profiles only, no money.
     */
    @Query(
        "SELECT * FROM profile WHERE household_id = :householdId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis",
    )
    fun members(householdId: String): Flow<List<ProfileEntity>>
}

/** Reads and writes profiles — the root record other tables are scoped to. */
@Dao
interface ProfileDao {
    /**
     * Inserts a profile, replacing one with the same id.
     * Result: the row is present afterwards. Input: [profile]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    /**
     * Observes the live profiles.
     * Why:    a Flow so the UI re-renders when the profile's time zone or currency changes.
     * Result: emits on every change; excludes soft-deleted rows.
     * Input:  none. Output: `Flow<List<ProfileEntity>>`.
     */
    @Query("SELECT * FROM profile WHERE deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis")
    fun observeAll(): Flow<List<ProfileEntity>>

    /**
     * Fetches one profile.
     * Result: the row, or `null` if it does not exist or was soft-deleted.
     * Input:  [id]. Output: `ProfileEntity?`.
     */
    @Query("SELECT * FROM profile WHERE id = :id AND deleted_at_utc_millis IS NULL")
    suspend fun findById(id: String): ProfileEntity?
}

/**
 * SQL for how far an account `a` has moved from its stated balance by `:asOfIsoDate`.
 *
 * Why:  ADR-0092. A row booked before the day the balance was stated is already inside that amount,
 *       so it is taken out again: it cannot move the balance from that day on, and for an earlier day
 *       it gives back what the account held then. With no stated day the comparison is `NULL`, the
 *       `CASE` yields zero, and every row counts.
 * Result: the one definition behind every balance the app reads (DB-001). Paise (MNY-001).
 * Changelog: 2026-12-24 — Extracted from four identical subqueries; the stated day added.
 */
private const val MOVEMENT_AS_OF =
    "COALESCE((SELECT SUM(" +
        "CASE WHEN t.booked_on_iso_date <= :asOfIsoDate THEN t.amount_minor ELSE 0 END - " +
        "CASE WHEN t.booked_on_iso_date < a.balance_stated_on_iso_date THEN t.amount_minor ELSE 0 END" +
        ") FROM transactions t WHERE t.account_id = a.id AND t.deleted_at_utc_millis IS NULL), 0)"

/**
 * [MOVEMENT_AS_OF] with no upper date, for the cache repair, whose table has no alias.
 * Why:  the cache is compared with the same rules the reads use, or the repair would write a balance
 *       no screen shows.
 * Result: paise (MNY-001). Changelog: 2026-12-24 — Extracted; the stated day added (ADR-0092).
 */
private const val MOVEMENT_ALL =
    "COALESCE((SELECT SUM(" +
        "CASE WHEN t.booked_on_iso_date < account.balance_stated_on_iso_date THEN 0 ELSE t.amount_minor END" +
        ") FROM transactions t WHERE t.account_id = account.id AND t.deleted_at_utc_millis IS NULL), 0)"

/**
 * An account row together with the net movement of its live transactions (issue 2.5; DB-001).
 *
 * Why:  DB-001 — "current_balance is derivable from opening balance + transactions and is verified
 *       by a nightly integrity job". This is the derivation, done in SQL rather than by loading a
 *       year of transactions into memory to add them up. Keeping the sum beside the row it belongs
 *       to means the repository does one arithmetic step, [movementMinor] plus the opening balance,
 *       and never has to match two lists up by id.
 * Result: everything one [Account] needs, in one row.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *
 * Input:  [account] — the row; [movementMinor] — MNY-001 paise, signed, `0` for an account with no
 *         transactions. Output: an immutable value.
 */
data class AccountWithBalance(
    @Embedded val account: AccountEntity,
    @ColumnInfo(name = "movement_minor") val movementMinor: Long,
)

/** Reads and writes accounts (issue 1.6; extended by issue 2.5 for FR-ACC-001 and FR-ACC-007). */
@Dao
interface AccountDao {
    /** Inserts an account, replacing one with the same id. Input: [account]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity)

    /** Updates an existing account in place. Input: [account]. Output: rows affected. */
    @Update
    suspend fun update(account: AccountEntity): Int

    /**
     * Observes a profile's live accounts.
     * Result: emits on every change; soft-deleted accounts are excluded.
     * Input:  [profileId]. Output: `Flow<List<AccountEntity>>`.
     */
    @Query(
        "SELECT * FROM account WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY name",
    )
    fun observeForProfile(profileId: String): Flow<List<AccountEntity>>

    /**
     * Observes a profile's accounts with their derived balances (issue 2.5; DB-001, FR-ACC-007).
     *
     * Why:    the query the accounts screen and the net-worth engine (issue 2.6) actually want.
     *         Three decisions are load-bearing:
     *
     *         **A correlated subquery, not a `JOIN … GROUP BY`.** A join drops any account with no
     *         transactions unless it is a `LEFT JOIN` with a `GROUP BY` on every selected column —
     *         and a brand-new account, the one the user just created, has no transactions. The
     *         subquery cannot drop a row because it is evaluated per row.
     *
     *         **The sum filters `deleted_at_utc_millis IS NULL`.** A soft-deleted transaction must
     *         not count towards a balance; leaving this out is the bug that makes a deleted expense
     *         keep suppressing the total.
     *
     *         **`archived_at_utc_millis` is filtered separately from `deleted_at_utc_millis`.**
     *         FR-ACC-007 wants a closed account excluded from *active* totals while its history
     *         survives, which is a different question from whether the row was deleted.
     *
     *         **`booked_on_iso_date <= :asOfIsoDate` (issue 3.4).** FR-TXN-010 requires a
     *         future-dated transaction to be "excluded from actuals", and a balance is the actual
     *         this matters most for. Until issue 3.4 no row could be booked past today, so the sum
     *         was already correct without the clause and [balancesForNetWorth]'s doc comment
     *         predicted exactly this: "the current-balance query sums every live transaction
     *         whenever it happened … wrong here the moment issue 3.4 lands future-dated
     *         transactions". **It was wrong the moment it landed** — a rent payment scheduled for
     *         next week was subtracted from the balance on the accounts screen while net worth,
     *         which had the clause, showed a different figure for the same money. Found by a test
     *         asserting the balance the screen renders, not by reading the query.
     * Result: emits on every change to `account` **or** `transactions`, name-ordered. Each row's
     *         balance is `opening_balance_minor + movement_minor` as at [asOfIsoDate].
     * Input:  [profileId]; [includeArchived] — `false` for active totals, `true` for the full list;
     *         [asOfIsoDate] — inclusive ISO `yyyy-MM-dd` bound (TIM-002), normally today.
     * Output: `Flow<List<AccountWithBalance>>`.
     * Changelog: 2026-07-28 — Created for issue 2.5.
     *            2026-08-03 — Issue 3.4: bounded by [asOfIsoDate] (FR-TXN-010).
     */
    @Query(
        "SELECT a.*, $MOVEMENT_AS_OF AS movement_minor " +
            "FROM account a " +
            "WHERE a.profile_id = :profileId AND a.deleted_at_utc_millis IS NULL " +
            "AND (:includeArchived OR a.archived_at_utc_millis IS NULL) " +
            "ORDER BY a.name",
    )
    fun observeWithBalances(
        profileId: String,
        includeArchived: Boolean,
        asOfIsoDate: String,
    ): Flow<List<AccountWithBalance>>

    /**
     * Fetches one account with its derived balance (issue 2.5).
     * Why:    the editor loads the account it is about to change, and it must show the same balance
     *         the list showed — so it uses the same derivation rather than reading the cached
     *         column (DB-001). Archived accounts are found too: editing is how a user un-archives.
     *         **Bounded by [asOfIsoDate] since issue 3.4**, for the reason [observeWithBalances]
     *         gives: the editor must show the figure the list shows, and reconciliation (FR-ACC-006)
     *         computes its adjustment from this — an adjustment sized against a balance that
     *         included next week's rent would post a correction for money the user still has.
     * Result: the row, or `null` if it does not exist or was soft-deleted.
     * Input:  [id]; [asOfIsoDate] — inclusive ISO `yyyy-MM-dd` bound (TIM-002), normally today.
     * Output: `AccountWithBalance?`.
     * Changelog: 2026-08-03 — Issue 3.4: bounded by [asOfIsoDate] (FR-TXN-010).
     */
    @Query(
        "SELECT a.*, $MOVEMENT_AS_OF AS movement_minor " +
            "FROM account a WHERE a.id = :id AND a.deleted_at_utc_millis IS NULL",
    )
    suspend fun findWithBalance(
        id: String,
        asOfIsoDate: String,
    ): AccountWithBalance?

    /**
     * The accounts and balances that count towards net worth on one day (issue 2.6; FR-ACC-005).
     *
     * Why:    **this is deliberately not [observeWithBalances] with a date bolted on** — it answers a
     *         different question, and three of its clauses say so:
     *
     *         **`booked_on_iso_date <= :asOfIsoDate`.** Net worth on a day is what the user held on
     *         that day. The current-balance query sums every live transaction whenever it happened,
     *         which is right for "what is in this account now" and wrong here the moment issue 3.4
     *         lands future-dated transactions — a rent payment scheduled for next week would
     *         otherwise be subtracted from today's net worth. It is also what makes the backfill
     *         possible: the same query with an older date reconstructs an older day exactly.
     *
     *         **`archived_at_utc_millis IS NULL`.** FR-ACC-007: a closed account is "excluded from
     *         active totals".
     *
     *         **`include_in_networth = 1`.** An account that is open and transacting but is not the
     *         user's to count (issue 2.6, §20.2).
     *
     *         `suspend`, not a `Flow`: the caller computes one snapshot per day and stores it. A
     *         live query would recompute history every time any row changed, which is the drift the
     *         stored snapshot exists to prevent.
     * Result: one row per counted account, with its balance as at [asOfIsoDate].
     * Input:  [profileId]; [asOfIsoDate] — inclusive ISO `yyyy-MM-dd` bound (TIM-002).
     * Output: `List<AccountWithBalance>`.
     * Changelog: 2026-08-01 — Created for issue 2.6.
     */
    @Query(
        "SELECT a.*, $MOVEMENT_AS_OF AS movement_minor " +
            "FROM account a " +
            "WHERE a.profile_id = :profileId AND a.deleted_at_utc_millis IS NULL " +
            "AND a.archived_at_utc_millis IS NULL AND a.include_in_networth = 1 " +
            "ORDER BY a.id",
    )
    suspend fun balancesForNetWorth(
        profileId: String,
        asOfIsoDate: String,
    ): List<AccountWithBalance>

    /**
     * The same query as a live one, for the screen that shows net worth **now** (issue 2.6).
     *
     * Why:    the stored daily snapshot is a *historical record* — it is what makes issue 6.6's trend
     *         exact. It is the wrong thing for a headline figure: a user who adds an account, or
     *         deletes one, would see the total sit unchanged until the next day's job ran and
     *         reasonably conclude the app was broken. **Found by driving the app, not by a test** —
     *         every unit test asserted the stored figure, which was correct and not what a user
     *         needs to see.
     *
     *         So the dashboard observes this and the snapshot table records history; both go through
     *         the identical filter above, so the number the screen shows and the number tonight's
     *         job stores can never disagree about which accounts count.
     * Result: emits on every change to `account` **or** `transactions`.
     * Input:  [profileId]; [asOfIsoDate] — normally today. Output: `Flow<List<AccountWithBalance>>`.
     * Changelog: 2026-08-01 — Created for issue 2.6.
     */
    @Query(
        "SELECT a.*, $MOVEMENT_AS_OF AS movement_minor " +
            "FROM account a " +
            "WHERE a.profile_id = :profileId AND a.deleted_at_utc_millis IS NULL " +
            "AND a.archived_at_utc_millis IS NULL AND a.include_in_networth = 1 " +
            "ORDER BY a.id",
    )
    fun observeBalancesForNetWorth(
        profileId: String,
        asOfIsoDate: String,
    ): Flow<List<AccountWithBalance>>

    /**
     * Archives or restores an account (issue 2.5; FR-ACC-007).
     * Why:    a single nullable column rather than an `is_archived` flag plus a date, so the two
     *         can never disagree about whether the account is closed.
     * Result: the account leaves the active list, keeping every transaction it ever had. `0` when
     *         the id names nothing live, which is how the caller tells "archived" from "no such
     *         account".
     * Input:  [id]; [archivedAtUtcMillis] — from the injected `Clock` (TIM-001), or `null` to
     *         restore; [updatedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE account SET archived_at_utc_millis = :archivedAtUtcMillis, " +
            "updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun setArchivedAt(
        id: String,
        archivedAtUtcMillis: Long?,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Marks an account deleted without removing the row.
     * Why:    DB-003 and recoverability — the row stays so history and any future sync can still
     *         see that it existed.
     *
     *         **`AND deleted_at_utc_millis IS NULL` matters** (added by issue 2.5): without it a
     *         second delete of the same id reports one row affected and the caller has no way to
     *         tell it apart from the first. That is the bug where a user taps Delete twice and the
     *         app confirms something that never happened.
     * Result: the account disappears from reads; `0` when it was already gone.
     * Input:  [id], [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE account SET deleted_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Repairs every cached balance that disagrees with the derivation (issue 2.7; DB-001).
     *
     * Why:    `current_balance_minor` has been a cache nothing reads and nothing maintains since
     *         issue 1.6 — seeded at create and stale from the first transaction onwards
     *         ([ADR-0007](../../../../../../../../docs/adr/0007-account-balances-derived-not-stored.md)).
     *         DB-001 says the balance is derivable and "never mutated ad hoc"; this is the nightly
     *         job that sentence implies.
     *
     *         **One `UPDATE`, not a read-then-write loop in Kotlin.** A loop would be N+1 queries
     *         and, worse, would compute each figure at a slightly different moment — the window
     *         where a transaction landing mid-pass leaves one account repaired to a balance that was
     *         already out of date. SQLite evaluates the correlated subquery per row inside a single
     *         statement, so the whole profile is repaired against one consistent view.
     *
     *         **The trailing `<>` clause is what makes the return value mean something.** Without it
     *         every row matches and "rows affected" is just the account count; with it, the figure
     *         is exactly how many caches were wrong — the observation the job exists to make — and
     *         nothing is written that was already correct.
     *
     *         **The subquery applies the rules [observeWithBalances] uses**, down to the
     *         `deleted_at_utc_millis IS NULL` filter and the stated-balance day. That is deliberate
     *         and it is the whole safety property: if this derivation and the read derivation ever disagree, the job
     *         "repairs" the cache to a figure no screen would ever show, which is strictly worse
     *         than leaving it stale. Any change to one must be made to the other.
     * Result: `current_balance_minor` equals the derived balance for every live account in the
     *         profile; returns **how many were out of step**, zero on a healthy profile.
     *         Soft-deleted accounts are skipped — a tombstone's cache is nobody's to maintain.
     * Input:  [profileId]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows repaired.
     * Changelog: 2026-08-02 — Created for issue 2.7.
     */
    @Query(
        "UPDATE account SET current_balance_minor = opening_balance_minor + $MOVEMENT_ALL, " +
            "updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND current_balance_minor <> opening_balance_minor + $MOVEMENT_ALL",
    )
    suspend fun refreshCachedBalances(
        profileId: String,
        updatedAtUtcMillis: Long,
    ): Int
}

/** Reads and writes transactions. */
@Dao
// One DAO per table is Room's model, and this is the highest-traffic table in the app: capture
// (3.1-3.4), the filtered ledger (3.6) and the bulk edits all read and write `transactions`.
// Splitting by query kind would put two DAOs on one table, which is worse than the count.
@Suppress("TooManyFunctions")
interface TransactionDao {
    /**
     * Whether anything recorded has moved an account since its balance was stated (ADR-0092).
     * Why:    "nothing recorded yet" is a question about rows. A movement of zero is not the same:
     *         an inflow and an equal outflow sum to it. A row booked on [asOfIsoDate] always counts,
     *         because restating the balance as of that day leaves such a row on top of it.
     * Result: `true` when at least one live row has. Input: [accountId]; [asOfIsoDate] — today, ISO.
     * Output: [Boolean]. Changelog: 2026-12-25 — Created.
     */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM transactions t JOIN account a ON a.id = t.account_id " +
            "WHERE a.id = :accountId AND t.deleted_at_utc_millis IS NULL " +
            "AND t.booked_on_iso_date <= :asOfIsoDate " +
            "AND (a.balance_stated_on_iso_date IS NULL " +
            "OR t.booked_on_iso_date >= a.balance_stated_on_iso_date " +
            "OR t.booked_on_iso_date = :asOfIsoDate))",
    )
    suspend fun hasMovedSinceStated(
        accountId: String,
        asOfIsoDate: String,
    ): Boolean

    /**
     * Observes the first day the profile's ledger has anything on (issue 9.2; AI-FCT).
     *
     * Why:  the forecast's spend model must tell "no spend that day" from "the app was not in use
     *       yet". Inside the ledger's life a day without a row is a zero; before its first row the day
     *       is unknown, and averaging it in as zero would understate a new user's spending by however
     *       long the lookback outruns their history.
     * Result: the earliest live `booked_on_iso_date`, or `null` for an empty ledger.
     * Input:  [profileId]. Output: `Flow<String?>` — an ISO date (TIM-002).
     * Changelog: 2026-09-19 — Created for issue 9.2. A read only; no schema change.
     */
    @Query(
        "SELECT MIN(booked_on_iso_date) FROM transactions " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL",
    )
    fun observeFirstBookedIsoDate(profileId: String): Flow<String?>

    /** Inserts a transaction, replacing one with the same id. Input: [transaction]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity)

    /**
     * Observes a profile's transactions within a date range.
     * Why:    every dashboard figure is "this month" or "last 30 days", and the range is compared
     *         on the ISO date string precisely because that is the profile-zone day (TIM-002) —
     *         comparing instants would slice the day at the wrong moment for any offset zone.
     * Result: newest first; soft-deleted rows excluded.
     * Input:  [profileId], [fromIsoDate], [toIsoDate] — inclusive ISO `yyyy-MM-dd` bounds.
     * Output: `Flow<List<TransactionEntity>>`.
     */
    @Query(
        "SELECT * FROM transactions WHERE profile_id = :profileId " +
            "AND booked_on_iso_date BETWEEN :fromIsoDate AND :toIsoDate " +
            "AND deleted_at_utc_millis IS NULL ORDER BY occurred_at_utc_millis DESC",
    )
    fun observeBookedBetween(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<List<TransactionEntity>>

    /**
     * Observes a profile's transactions in a date range **with their split lines** (issue 3.3).
     *
     * Why:    the same window and ordering as [observeBookedBetween], but each row arrives with its
     *         lines attached. `@Transaction` is what makes that consistent: Room runs the parent
     *         query and the relation query inside one database transaction, so the list can never
     *         show a parent whose lines were written a moment later.
     * Result: emits when **either** table changes; newest first; soft-deleted parents excluded.
     *         Soft-deleted *lines* are not — `@Relation` cannot carry a `WHERE`, so the repository's
     *         mapper drops them.
     * Input:  [profileId], [fromIsoDate], [toIsoDate] — inclusive ISO `yyyy-MM-dd` bounds.
     * Output: `Flow<List<TransactionWithSplits>>`.
     */
    @Transaction
    @Query(
        "SELECT * FROM transactions WHERE profile_id = :profileId " +
            "AND booked_on_iso_date BETWEEN :fromIsoDate AND :toIsoDate " +
            "AND deleted_at_utc_millis IS NULL ORDER BY occurred_at_utc_millis DESC",
    )
    fun observeBookedBetweenWithSplits(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<List<TransactionWithSplits>>

    /**
     * Fetches one transaction.
     * Result: the row, or `null`. Input: [id]. Output: `TransactionEntity?`.
     */
    @Query("SELECT * FROM transactions WHERE id = :id AND deleted_at_utc_millis IS NULL")
    suspend fun findById(id: String): TransactionEntity?

    /**
     * Marks a transaction deleted without removing the row.
     *
     * **`AND deleted_at_utc_millis IS NULL` is the guard that makes the returned count mean
     * something** (issue 3.2). Without it a second delete of the same id matches the row again and
     * returns 1, so the caller reports success for something that did not happen — the class of bug
     * where a user taps Delete twice and is lied to the second time. `AccountDao.softDelete` has had
     * this clause since issue 2.5; this one was written without it in issue 1.6 and nothing called
     * it until now.
     * Result: it disappears from reads and totals. `0` when the id names nothing live.
     * Input:  [id], [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE transactions SET deleted_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Marks every live leg of a transfer deleted (issue 3.2; FR-TXN-003, DB-004).
     *
     * Why:    FR-TXN-003 is explicit that "deleting one side deletes both". Doing it in **one
     *         statement** rather than reading the legs and deleting each is what makes that
     *         atomic — there is no window in which one leg is gone and the other is not, and a
     *         transfer that somehow had three legs would still be fully removed.
     * Result: both legs disappear from reads and balances; the rows survive as tombstones (DB-002).
     *         Returns how many legs were actually touched, so a caller can tell a real delete from
     *         a repeat.
     * Input:  [transferId], [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE transactions SET deleted_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE transfer_id = :transferId AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDeleteTransfer(
        transferId: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Stamps every scheduled row whose booked day has arrived (issue 3.4; FR-TXN-010).
     *
     * Why:    `ScheduledTransactionWorker`'s entire job, as **one statement**. Reading the due rows
     *         and updating each would open a window in which a row is due, unstamped, and being
     *         read; a single `UPDATE` has no such window and needs no transaction around it.
     *
     *         **`posted_at_utc_millis IS NULL` is what makes the job idempotent**, which the
     *         requirement asks for directly. A second run on the same day matches nothing and
     *         returns `0`, so a worker retried by WorkManager, run twice after a reboot, or racing
     *         a manual enqueue cannot stamp a row twice or move a stamp already written.
     *
     *         **`<= :todayIsoDate`, not `= :todayIsoDate`.** A device switched off for a week must
     *         catch up on every day it missed, not only the day it woke on. This is the same
     *         backfilling shape `NetWorthRepository.snapshotUpToToday` uses, and for the same
     *         reason: deferring is only safe when the deferred run does all the work.
     *
     *         **This does not move money.** Balances bound on `booked_on_iso_date`, so a row starts
     *         counting the moment its date arrives whether or not this ever runs — see
     *         `TransactionEntity.postedAtUtcMillis` and `docs/adr/0010-future-dated-posting.md`.
     * Result: the number of rows stamped — `0` when there was nothing due, which is a success and
     *         not a failure.
     * Input:  [profileId]; [todayIsoDate] — today in the profile zone (TIM-002), from the injected
     *         `Clock`; [nowUtcMillis] — the instant to stamp (TIM-001).
     * Output: rows affected.
     * Changelog: 2026-08-03 — Created for issue 3.4 (FR-TXN-010).
     */
    @Query(
        "UPDATE transactions SET posted_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND booked_on_iso_date <= :todayIsoDate " +
            "AND posted_at_utc_millis IS NULL AND deleted_at_utc_millis IS NULL",
    )
    suspend fun postDue(
        profileId: String,
        todayIsoDate: String,
        nowUtcMillis: Long,
    ): Int

    /**
     * The whole ledger, filtered and paged (issue 3.6; FR-TXN-007).
     *
     * Why:    FR-TXN-007 asks one question with seven facets — "search (payee, note, amount, tag),
     *         filters (date range, account, category, type, amount range) … and infinite scroll via
     *         paging" — and this is one statement answering all of it. **The nullable-parameter
     *         shape (`:p IS NULL OR column = :p`) is the point**: the alternative is a query per
     *         combination, which is 2^7 of them, or string-concatenated SQL, which Room cannot
     *         verify at compile time and which is where an injection bug would live.
     *
     *         **A `PagingSource`, not a windowed `Flow`.** [observeBookedBetweenWithSplits] reads a
     *         fixed 30 days because loading a user's whole history into a list was never acceptable;
     *         paging is how the list stops being a window without becoming unbounded. Room keeps
     *         this source invalidated, so a write still refreshes the screen.
     *
     *         **Transfer legs are collapsed here rather than in Kotlin, and that is the subtle
     *         part.** The list must show a transfer once (FR-TXN-003), and the old
     *         `List<Transaction>.toRows()` did it by pairing legs within a loaded day — which breaks
     *         the moment paging puts the two legs in different pages. So: with no account filter,
     *         only the outgoing leg survives (`type <> 'transfer_in'`) and [counterpartAccountId]
     *         names where the money went. **With an account filter the clause stands down**, because
     *         a user who filters to the destination account must still see the money arrive — there
     *         the account clause itself admits exactly one leg.
     * Result: a page of rows, newest instant first, each with its split lines and tags attached.
     *         Soft-deleted parents excluded.
     * Input:  [profileId]; [queryPattern] — a pre-escaped `%term%`, or `null`; [queryAmountMinor] —
     *         the search text parsed as an amount, or `null` when it is not one; [accountId];
     *         [categoryId]; [type] and [source] — stored values, not enum names; [tagId];
     *         [minAmountMinor]/[maxAmountMinor] — bounds on the **absolute** amount (MNY-001), so
     *         "between ₹100 and ₹500" matches an expense; [fromIsoDate]/[toIsoDate] — inclusive
     *         ISO `yyyy-MM-dd` bounds (TIM-002). Every one is `null` for "do not filter on this".
     * Output: `PagingSource<Int, TransactionListRow>`.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007).
     */
    @Transaction
    @Query(
        "SELECT *, (SELECT s.account_id FROM transactions s WHERE s.transfer_id = transactions.transfer_id " +
            "AND s.id <> transactions.id AND s.deleted_at_utc_millis IS NULL LIMIT 1) " +
            "AS counterpart_account_id " +
            "FROM transactions WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND (:accountId IS NULL OR account_id = :accountId) " +
            "AND (:categoryId IS NULL OR category_id = :categoryId) " +
            "AND (:type IS NULL OR type = :type) " +
            "AND (:source IS NULL OR source = :source) " +
            "AND (:fromIsoDate IS NULL OR booked_on_iso_date >= :fromIsoDate) " +
            "AND (:toIsoDate IS NULL OR booked_on_iso_date <= :toIsoDate) " +
            "AND (:minAmountMinor IS NULL OR ABS(amount_minor) >= :minAmountMinor) " +
            "AND (:maxAmountMinor IS NULL OR ABS(amount_minor) <= :maxAmountMinor) " +
            "AND (:tagId IS NULL OR EXISTS (SELECT 1 FROM transaction_tags tt " +
            "WHERE tt.transaction_id = transactions.id AND tt.tag_id = :tagId)) " +
            "AND (:queryPattern IS NULL OR merchant LIKE :queryPattern ESCAPE '\\' " +
            "OR note LIKE :queryPattern ESCAPE '\\' " +
            "OR (:queryAmountMinor IS NOT NULL AND ABS(amount_minor) = :queryAmountMinor) " +
            "OR EXISTS (SELECT 1 FROM transaction_tags tt JOIN tags g ON g.id = tt.tag_id " +
            "WHERE tt.transaction_id = transactions.id AND g.deleted_at_utc_millis IS NULL " +
            "AND g.name LIKE :queryPattern ESCAPE '\\')) " +
            "AND (transfer_id IS NULL OR :accountId IS NOT NULL OR type <> 'transfer_in') " +
            "ORDER BY occurred_at_utc_millis DESC, id DESC",
    )
    @Suppress("LongParameterList") // One parameter per FR-TXN-007 facet; a wrapper cannot cross into SQL.
    fun pagedFiltered(
        profileId: String,
        queryPattern: String?,
        queryAmountMinor: Long?,
        accountId: String?,
        categoryId: String?,
        type: String?,
        source: String?,
        tagId: String?,
        minAmountMinor: Long?,
        maxAmountMinor: Long?,
        fromIsoDate: String?,
        toIsoDate: String?,
    ): PagingSource<Int, TransactionListRow>

    /**
     * Each day's net total over the same filtered set (issue 3.6; FR-TXN-007's "daily totals").
     *
     * Why:    **this cannot be a fold over the loaded rows, and that is the whole reason it exists.**
     *         A page boundary can fall in the middle of a day, so a header that summed what was in
     *         memory would understate its own day until the user scrolled — a wrong number on screen
     *         is worse than a missing one. The database has every row; it does the sum.
     *
     *         **Transfer legs are excluded rather than both included.** A transfer's legs are `-X`
     *         and `+X`, so keeping both would contribute zero — which is exactly what
     *         `TransactionDay.total` has always produced for a collapsed pair — and excluding them
     *         reaches the same figure in one clause that cannot be broken by the account filter
     *         admitting only one leg. A transfer is not spending; it should move no day total.
     * Result: one row per day that has at least one non-transfer transaction, newest first. A day
     *         whose only activity was a transfer is absent, and reads as a zero total.
     * Input:  the same facets as [pagedFiltered], with the same `null`-means-unfiltered contract.
     * Output: `Flow<List<DayTotalRow>>`.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007).
     */
    @Query(
        "SELECT booked_on_iso_date AS iso_date, SUM(amount_minor) AS total_minor " +
            "FROM transactions WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND transfer_id IS NULL " +
            "AND (:accountId IS NULL OR account_id = :accountId) " +
            "AND (:categoryId IS NULL OR category_id = :categoryId) " +
            "AND (:type IS NULL OR type = :type) " +
            "AND (:source IS NULL OR source = :source) " +
            "AND (:fromIsoDate IS NULL OR booked_on_iso_date >= :fromIsoDate) " +
            "AND (:toIsoDate IS NULL OR booked_on_iso_date <= :toIsoDate) " +
            "AND (:minAmountMinor IS NULL OR ABS(amount_minor) >= :minAmountMinor) " +
            "AND (:maxAmountMinor IS NULL OR ABS(amount_minor) <= :maxAmountMinor) " +
            "AND (:tagId IS NULL OR EXISTS (SELECT 1 FROM transaction_tags tt " +
            "WHERE tt.transaction_id = transactions.id AND tt.tag_id = :tagId)) " +
            "AND (:queryPattern IS NULL OR merchant LIKE :queryPattern ESCAPE '\\' " +
            "OR note LIKE :queryPattern ESCAPE '\\' " +
            "OR (:queryAmountMinor IS NOT NULL AND ABS(amount_minor) = :queryAmountMinor) " +
            "OR EXISTS (SELECT 1 FROM transaction_tags tt JOIN tags g ON g.id = tt.tag_id " +
            "WHERE tt.transaction_id = transactions.id AND g.deleted_at_utc_millis IS NULL " +
            "AND g.name LIKE :queryPattern ESCAPE '\\')) " +
            "GROUP BY booked_on_iso_date ORDER BY booked_on_iso_date DESC",
    )
    @Suppress("LongParameterList") // Mirrors pagedFiltered's facets exactly; they must not drift.
    fun observeDayTotals(
        profileId: String,
        queryPattern: String?,
        queryAmountMinor: Long?,
        accountId: String?,
        categoryId: String?,
        type: String?,
        source: String?,
        tagId: String?,
        minAmountMinor: Long?,
        maxAmountMinor: Long?,
        fromIsoDate: String?,
        toIsoDate: String?,
    ): Flow<List<DayTotalRow>>

    /**
     * The distinct sources present in a profile's whole ledger (issue 3.6; FR-TXN-009).
     *
     * Why:    the source chips. Issue 3.5 derived them from the loaded rows, which was correct while
     *         the list *was* every row it had; with paging, "loaded" is the first page, so chips
     *         built from it would appear and vanish as the user scrolled. Unfiltered on purpose —
     *         chips derived from the filtered set would delete every alternative the moment one was
     *         chosen, stranding the user with no way back.
     * Result: emits on every change; soft-deleted rows excluded. Empty for an empty profile.
     * Input:  [profileId]. Output: `Flow<List<String>>` of stored source values.
     * Changelog: 2026-08-04 — Created for issue 3.6.
     */
    @Query(
        "SELECT DISTINCT source FROM transactions WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL",
    )
    fun observeDistinctSources(profileId: String): Flow<List<String>>

    /**
     * Observes the rows the recurring detector may look at (issue 3.7; FR-TXN-006).
     *
     * Why:    the detector is pure Kotlin and cannot decide *which* rows count, so every exclusion
     *         lives here — and each one is a requirement, not a preference:
     *         - `deleted_at_utc_millis IS NULL` — a tombstoned row is not evidence of anything.
     *         - `merchant IS NOT NULL AND TRIM(merchant) <> ''` — FR-TXN-006 matches on merchant,
     *           and "₹250 on the 3rd" with no payee is not a series a user could recognise. Filtered
     *           in SQL rather than in Kotlin so the rows never leave the database in the first place.
     *         - `transfer_id IS NULL` — money moving between the user's own accounts is not a bill
     *           (FR-TXN-003); a standing transfer to savings would otherwise be proposed as one.
     *         - `booked_on_iso_date <= :toIsoDate` — FR-TXN-010's scheduled rows are money that has
     *           not moved yet. Detecting a pattern in payments the user has merely *planned* would
     *           propose a rule from the app's own predictions.
     *         - `>= :fromIsoDate` — the window, so the query cost stays bounded on a long ledger.
     * Result: emits on every change to the ledger, oldest first. Empty for a new profile, which is
     *         a real answer rather than a missing one.
     * Input:  [profileId]; [fromIsoDate] and [toIsoDate] — ISO `yyyy-MM-dd` bounds, inclusive,
     *         derived by the caller from the injected `Clock` (TIM-001/TIM-002).
     * Output: `Flow<List<RecurringCandidateRow>>`.
     */
    @Query(
        "SELECT id, merchant, amount_minor, booked_on_iso_date, recurring_plan FROM transactions " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND merchant IS NOT NULL AND TRIM(merchant) <> '' AND transfer_id IS NULL " +
            "AND booked_on_iso_date >= :fromIsoDate AND booked_on_iso_date <= :toIsoDate " +
            "ORDER BY booked_on_iso_date, id",
    )
    fun observeRecurringCandidates(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<List<RecurringCandidateRow>>

    /**
     * Finds transactions that may already be this receipt (issue 3.8; FR-OCR-006).
     *
     * Why:    FR-OCR-006 is a MUST — *"if an SMS/manual transaction with same amount ±1% and date
     *         ±1 day exists, MUST offer merge instead of creating a duplicate"* — and every clause of
     *         it is in this `WHERE`:
     *         - `source IN ('manual', 'sms')` is the requirement's own wording, not a simplification.
     *           An existing **ocr** row is a different receipt someone scanned, not a duplicate of
     *           this one; offering to merge two scans would quietly delete a real purchase.
     *         - `ABS(amount_minor) BETWEEN :minMinor AND :maxMinor` — **the ±1% band is computed by
     *           the caller, in integer paise** (MNY-001). Doing it here would mean
     *           `amount_minor * 0.99` in SQL, which is floating-point arithmetic on money.
     *           Compared on the magnitude, because a receipt's total is unsigned and the ledger's
     *           spending is negative.
     *         - `booked_on_iso_date BETWEEN :fromIso AND :toIso` — TIM-002 makes this a string
     *           comparison that is also a date comparison, because ISO `yyyy-MM-dd` sorts
     *           lexicographically.
     *         - `transfer_id IS NULL` — money moved between your own accounts is not a purchase, so
     *           it can never be the thing a receipt duplicates (FR-TXN-003).
     * Result: the rows to offer as a merge, newest first. Empty is the common answer and means "save
     *         a new transaction".
     * Input:  [profileId]; [minMinor] and [maxMinor] — the magnitude band in paise, inclusive;
     *         [fromIsoDate] and [toIsoDate] — the date window, inclusive.
     * Output: `List<TransactionEntity>`.
     */
    @Query(
        "SELECT * FROM transactions WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND source IN ('manual', 'sms') AND transfer_id IS NULL " +
            "AND ABS(amount_minor) BETWEEN :minMinor AND :maxMinor " +
            "AND booked_on_iso_date BETWEEN :fromIsoDate AND :toIsoDate " +
            "ORDER BY booked_on_iso_date DESC, id",
    )
    suspend fun findDuplicateCandidates(
        profileId: String,
        minMinor: Long,
        maxMinor: Long,
        fromIsoDate: String,
        toIsoDate: String,
    ): List<TransactionEntity>

    /**
     * Finds transactions that may already be this bank alert (issue 3.9; FR-OCR-006's mirror).
     *
     * Why:    the same event seen from the other side. FR-OCR-006 makes a receipt check for a
     *         matching `manual` or `sms` row; an alert must check for a matching `manual` or **`ocr`**
     *         row, because the receipt the user photographed at the till and the alert the bank sent
     *         thirty seconds later are one purchase.
     *
     *         **A separate query rather than a `sources` parameter on
     *         [findDuplicateCandidates].** The source set is not a caller's preference, it is each
     *         requirement's own wording, and a shared query taking a list would let a call site pass
     *         a set nobody argued for — including one containing its own source, which would offer
     *         to merge two alerts and quietly delete a real transaction. Every other clause is
     *         identical and documented on [findDuplicateCandidates].
     * Result: the rows to offer as a merge, newest first. Empty is the common answer.
     * Input:  as [findDuplicateCandidates]. Output: `List<TransactionEntity>`.
     */
    @Query(
        "SELECT * FROM transactions WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND source IN ('manual', 'ocr') AND transfer_id IS NULL " +
            "AND ABS(amount_minor) BETWEEN :minMinor AND :maxMinor " +
            "AND booked_on_iso_date BETWEEN :fromIsoDate AND :toIsoDate " +
            "ORDER BY booked_on_iso_date DESC, id",
    )
    suspend fun findAlertDuplicateCandidates(
        profileId: String,
        minMinor: Long,
        maxMinor: Long,
        fromIsoDate: String,
        toIsoDate: String,
    ): List<TransactionEntity>

    /**
     * Sets the category on many transactions at once (issue 3.6; FR-TXN-008).
     *
     * Why:    FR-TXN-008's "multi-select recategorise", as one statement — a loop of single updates
     *         would be the same writes with a window in which half the selection is recategorised.
     *
     *         **Two rows are refused in SQL rather than filtered by the caller**, because both are
     *         invariants of other requirements and a caller that had to remember them is a caller
     *         that can forget:
     *         - `transfer_id IS NULL` — a transfer is not spending, so a leg has no category
     *           (FR-TXN-003). A categorised leg would count the user's own savings against a budget.
     *         - not a split parent — the lines carry the categories (FR-TXN-004), and a category on
     *           the parent as well is a second, contradictory answer to "what was this?".
     * Result: rows actually changed, which may be fewer than were asked for. The caller reports the
     *         count rather than assuming the selection size.
     * Input:  [ids]; [categoryId] — `null` clears the category, which is a legitimate bulk edit;
     *         [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-008).
     */
    @Query(
        "UPDATE transactions SET category_id = :categoryId, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE id IN (:ids) AND deleted_at_utc_millis IS NULL AND transfer_id IS NULL " +
            "AND id NOT IN (SELECT transaction_id FROM transaction_splits " +
            "WHERE deleted_at_utc_millis IS NULL)",
    )
    suspend fun recategoriseAll(
        ids: List<String>,
        categoryId: String?,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Counts what a category is currently attached to (issue 4.1; FR-SET-001).
     *
     * Why:    deleting a category does not delete the money spent in it — the rows keep their
     *         `category_id` and, because `CategoryDao.observeForProfile` excludes soft-deleted rows,
     *         they start reading as "Uncategorised". That is the right behaviour and a surprising
     *         one, so the editor states the consequence before the user confirms it (P-02). This is
     *         the number it states.
     * Result: the count of live transactions plus live split lines carrying [categoryId].
     * Input:  [categoryId]. Output: [Int].
     * Changelog: 2026-08-08 — Created for issue 4.1.
     *
     * **Split lines are counted, and counting only `transactions` would under-report badly.** A
     * split parent carries no category at all (FR-TXN-004 puts them on the lines), so a category
     * used exclusively inside splits would report zero and the dialog would promise nothing was
     * affected while every one of those lines went Uncategorised.
     */
    @Query(
        "SELECT (SELECT COUNT(*) FROM transactions " +
            "WHERE category_id = :categoryId AND deleted_at_utc_millis IS NULL) + " +
            "(SELECT COUNT(*) FROM transaction_splits " +
            "WHERE category_id = :categoryId AND deleted_at_utc_millis IS NULL)",
    )
    suspend fun countForCategory(categoryId: String): Int

    /**
     * How this profile has categorised one merchant before (issue 4.2; SRS §8.1(a)).
     *
     * Why:    §8.1's first precedence tier is "merchant-rule lookup from the user's **correction
     *         history**", and this table already *is* that history — every categorised transaction
     *         is a decision the user made or accepted. A separate `user_merchant_rule` table would
     *         be a second copy of the same fact, able to disagree with the ledger it was derived
     *         from, and it would need a migration to hold nothing new.
     *
     *         **The merchant is compared normalised on both sides.** `LOWER(TRIM(merchant))` is the
     *         SQL half of `normaliseMerchant`; the caller applies the Kotlin half to the argument.
     *         SQLite's `LOWER` folds ASCII only, so the two halves could differ on an accented Latin
     *         merchant name — a case that costs a suggestion, never a wrong one, because a
     *         mismatched key simply returns no rows.
     * Result: one row per category the user has used for this merchant, with how many live
     *         transactions carry it; empty when they have never categorised it. Ordered by count so
     *         a caller reading only the first row still gets the settled answer.
     * Input:  [profileId] — the active profile, so the demo's history never reaches a real one;
     *         [normalisedMerchant] — trimmed and lower-cased by the caller. Output:
     *         `List<MerchantCategoryCountRow>`.
     * Changelog: 2026-08-10 — Created for issue 4.2.
     *
     * **Split lines are deliberately *not* counted here, and that is the opposite of
     * [countForCategory]'s choice.** A split parent carries the merchant while its lines carry the
     * categories, so one such transaction is the user saying "this merchant is several things at
     * once" — evidence against a single suggestion, not for one. Joining the lines in would turn
     * every split into votes for two or three categories and suppress the tier by diluting it,
     * which is a worse answer than the honest one: a split contributes nothing.
     *
     * **Transfers are excluded** because they carry no merchant worth learning from — FR-TXN-003
     * gives them no payee, and no category either.
     */
    @Query(
        "SELECT category_id AS category_id, COUNT(*) AS occurrences FROM transactions " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND transfer_id IS NULL AND category_id IS NOT NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :normalisedMerchant " +
            "GROUP BY category_id ORDER BY occurrences DESC, category_id",
    )
    suspend fun categoryCountsForMerchant(
        profileId: String,
        normalisedMerchant: String,
    ): List<MerchantCategoryCountRow>

    /**
     * How this profile has re-natured one merchant before (issue 4.3; SRS §8.3.1 step 4).
     *
     * Why:    §8.3 makes nature "auto-assigned, user-correctable, **learned**", and `nature` holds
     *         nothing but corrections — the automatic value is derived on read and never written. So
     *         `nature IS NOT NULL` is not a filter on incomplete rows, it *is* the definition of the
     *         signal: every row this returns is a decision the user made on purpose.
     *
     *         The merchant is compared normalised on both sides, the SQL half of
     *         `normaliseMerchant`, exactly as [categoryCountsForMerchant] does — the two learned
     *         tiers must agree about what "the same merchant" means or one would fire where the
     *         other did not.
     * Result: one row per nature the user has chosen for this merchant, ordered by count so a caller
     *         reading only the first still gets the settled answer; empty when they never have.
     * Input:  [profileId]; [normalisedMerchant] — trimmed and lower-cased by the caller.
     * Output: `List<MerchantNatureCountRow>`.
     * Changelog: 2026-08-10 — Created for issue 4.3.
     */
    @Query(
        "SELECT nature AS nature, COUNT(*) AS occurrences FROM transactions " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND nature IS NOT NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :normalisedMerchant " +
            "GROUP BY nature ORDER BY occurrences DESC, nature",
    )
    suspend fun natureCountsForMerchant(
        profileId: String,
        normalisedMerchant: String,
    ): List<MerchantNatureCountRow>

    /**
     * Every nature override on this profile, by merchant (issue 4.3; SRS §8.3.1 step 4).
     *
     * Why:    the monthly breakdown classifies a whole month, and asking
     *         [natureCountsForMerchant] per row would be one query per transaction on the screen the
     *         user opens first. This is the same signal fetched once: the caller builds a map and
     *         hands each row its own slice.
     *
     *         **Deliberately not scoped to the month.** A correction the user made in March is still
     *         their decision about that merchant in August; scoping it would make a merchant's nature
     *         depend on which month happened to be on screen.
     * Result: one row per (merchant, nature) pair the user has chosen, merchant already normalised.
     * Input:  [profileId]. Output: `List<MerchantNatureOverrideRow>`.
     * Changelog: 2026-08-10 — Created for issue 4.3.
     */
    @Query(
        "SELECT LOWER(TRIM(merchant)) AS merchant, nature AS nature, COUNT(*) AS occurrences " +
            "FROM transactions " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND nature IS NOT NULL AND merchant IS NOT NULL AND TRIM(merchant) <> '' " +
            "GROUP BY LOWER(TRIM(merchant)), nature",
    )
    suspend fun natureOverridesByMerchant(profileId: String): List<MerchantNatureOverrideRow>

    /**
     * The typical size of a transaction in one category (issue 4.3; SRS §8.3.1 step 6).
     *
     * Why:    §8.3.1's context modifier asks whether an amount is "> 3× category median", and SQLite
     *         has no median function. The lower median — the middle row of an ordered list, or the
     *         earlier of the two middles — is one `ORDER BY … LIMIT 1 OFFSET n/2`, and picking the
     *         *lower* middle deterministically matters more than picking the average of two: it makes
     *         the flag reproducible (P-08) rather than dependent on a rounding choice.
     *
     *         **The count comes back with it, in one statement.** The rules require a minimum sample
     *         before a median means anything, and fetching the two separately would let a caller use
     *         a median it had not checked the size of — the second grocery run a user ever recorded
     *         compared against the first.
     *
     *         The **median of magnitudes**, not of signed amounts: expenses are negative, so a signed
     *         median would order them backwards and compare the largest spend against the smallest.
     * Result: the sample size and the median magnitude in paise (MNY-001); the median is `null` when
     *         the category has no transactions at all.
     * Input:  [profileId]; [categoryId]. Output: [CategoryMedianRow].
     * Changelog: 2026-08-10 — Created for issue 4.3.
     */
    @Query(
        "SELECT (SELECT COUNT(*) FROM transactions " +
            "WHERE profile_id = :profileId AND category_id = :categoryId " +
            "AND deleted_at_utc_millis IS NULL AND transfer_id IS NULL) AS sample_size, " +
            "(SELECT ABS(amount_minor) FROM transactions " +
            "WHERE profile_id = :profileId AND category_id = :categoryId " +
            "AND deleted_at_utc_millis IS NULL AND transfer_id IS NULL " +
            "ORDER BY ABS(amount_minor) LIMIT 1 OFFSET " +
            "(SELECT COUNT(*) FROM transactions " +
            "WHERE profile_id = :profileId AND category_id = :categoryId " +
            "AND deleted_at_utc_millis IS NULL AND transfer_id IS NULL) / 2) AS median_minor",
    )
    suspend fun categoryMedian(
        profileId: String,
        categoryId: String,
    ): CategoryMedianRow

    /**
     * Everything §8.3.1 needs about one transaction, in one row (issue 4.3).
     *
     * Why:    the decision order branches on the account's type, the counterpart account's type and
     *         the category's nature, which live in three tables. Fetching them per transaction would
     *         be three queries per row; this is the same information as one join, so a month costs
     *         one statement.
     *
     *         **The counterpart is found through `transfer_id`, not through a foreign key**, because
     *         a transfer is two `transactions` rows rather than a row with a destination (issue 3.2,
     *         DB-004). The subquery excludes the row itself and soft-deleted siblings; for anything
     *         that is not a transfer, `transfer_id` is null, the comparison matches nothing, and the
     *         column comes back null — which is exactly what "not a transfer leg" means to the engine.
     *
     *         **A split transaction is emitted as its lines, not as itself** (issue 4.4, ADR-0018).
     *         The `UNION ALL` is what makes that true: the first leg takes transactions with no live
     *         split lines, the second takes the lines. Each line carries its **own** amount and
     *         category while inheriting the parent's type, merchant, nature override and account
     *         types, because those are facts about the payment rather than about the line.
     *
     *         The first draft read `t.category_id` for every row, which for a split transaction is
     *         almost always null — so ₹4,000 divided between groceries and a gift arrived at §8.3.1
     *         with no category at all and fell to the low-confidence fallback. The natures were not
     *         merely imprecise; a fixture that was two-thirds NEED was being counted as entirely
     *         WANT, which inflates the true-spend figure Safe-to-Spend and the health score are
     *         calibrated against.
     * Result: the profile's rows in the date window, oldest first. **One row per unsplit transaction
     *         and one per live split line**, so `id` is the row's own identity — a split line's `id`,
     *         not its parent's. `transaction_id` is the parent either way.
     * Input:  [profileId]; [fromIsoDate] and [toIsoDate] — inclusive ISO `yyyy-MM-dd` bounds derived
     *         by the caller from the injected `Clock` (TIM-001/TIM-002).
     * Output: `Flow<List<NatureCandidateRow>>`.
     * Changelog: 2026-08-10 — Created for issue 4.3.
     *            2026-08-11 — Issue 4.4: split-line aware; gained `transaction_id` and
     *            `booked_on_iso_date` (the latter so the `UNION ALL` has an output column to order
     *            by).
     */
    @Query(
        "SELECT t.id AS id, t.id AS transaction_id, t.booked_on_iso_date AS booked_on_iso_date, " +
            "t.type AS type, t.amount_minor AS amount_minor, " +
            "t.nature AS override_nature, t.merchant AS merchant, t.category_id AS category_id, " +
            "c.nature AS category_nature, a.type AS account_type, " +
            "(SELECT a2.type FROM transactions t2 JOIN account a2 ON a2.id = t2.account_id " +
            "WHERE t2.transfer_id = t.transfer_id AND t2.id <> t.id " +
            "AND t2.deleted_at_utc_millis IS NULL LIMIT 1) AS counterpart_account_type, " +
            "t.recurring_plan AS recurring_plan " +
            "FROM transactions t " +
            "JOIN account a ON a.id = t.account_id " +
            "LEFT JOIN category c ON c.id = t.category_id " +
            "WHERE t.profile_id = :profileId AND t.deleted_at_utc_millis IS NULL " +
            "AND t.booked_on_iso_date >= :fromIsoDate AND t.booked_on_iso_date <= :toIsoDate " +
            "AND NOT EXISTS (SELECT 1 FROM transaction_splits s WHERE s.transaction_id = t.id " +
            "AND s.deleted_at_utc_millis IS NULL) " +
            "UNION ALL " +
            "SELECT s.id AS id, t.id AS transaction_id, t.booked_on_iso_date AS booked_on_iso_date, " +
            "t.type AS type, s.amount_minor AS amount_minor, " +
            "t.nature AS override_nature, t.merchant AS merchant, s.category_id AS category_id, " +
            "c.nature AS category_nature, a.type AS account_type, " +
            "(SELECT a2.type FROM transactions t2 JOIN account a2 ON a2.id = t2.account_id " +
            "WHERE t2.transfer_id = t.transfer_id AND t2.id <> t.id " +
            "AND t2.deleted_at_utc_millis IS NULL LIMIT 1) AS counterpart_account_type, " +
            "t.recurring_plan AS recurring_plan " +
            "FROM transaction_splits s " +
            "JOIN transactions t ON t.id = s.transaction_id " +
            "JOIN account a ON a.id = t.account_id " +
            "LEFT JOIN category c ON c.id = s.category_id " +
            "WHERE t.profile_id = :profileId AND t.deleted_at_utc_millis IS NULL " +
            "AND s.deleted_at_utc_millis IS NULL " +
            "AND t.booked_on_iso_date >= :fromIsoDate AND t.booked_on_iso_date <= :toIsoDate " +
            "ORDER BY booked_on_iso_date, id",
    )
    fun observeNatureCandidates(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<List<NatureCandidateRow>>

    /**
     * What each category actually cost in a date window (issue 4.4; FR-BUD-003).
     *
     * Why:    this is the first query in the app that totals spending **per category**, and it has
     *         three things to get right that no existing aggregation does.
     *
     *         **It sums split lines, not their parent** (ADR-0009, ADR-0018). A ₹4,000 payment
     *         divided between groceries and a gift belongs to two budgets, and the parent row's
     *         `category_id` is null in that case — so reading the parent would credit ₹0 to both and
     *         quietly make every split invisible to the feature whose whole job is to notice
     *         spending. The `UNION ALL` takes transactions with **no live split lines** from the
     *         first leg and the lines themselves from the second, so a payment is counted exactly
     *         once whichever shape it has.
     *
     *         **Transfers are excluded in SQL** (`transfer_id IS NULL`), the same way `dayTotals`
     *         and `categoryMedian` do it. Moving ₹50,000 from savings to current is not spending,
     *         and a budget that counted it would be unusable in the month someone rebalances.
     *
     *         **Only `expense` rows count.** A refund arrives as `income` and would otherwise
     *         subtract from a budget through `ABS`, which is the wrong sign and the wrong idea —
     *         `ABS` is here to make an outflow positive, not to fold two directions together.
     *
     *         Future-dated rows (FR-TXN-010) are excluded by the **caller's window**, not here: the
     *         repository passes today as `toIsoDate` for a live month, and a whole month for a
     *         closed one. Putting a `date('now')` in this statement would be a wall-clock read in
     *         SQL, which is TIM-001's whole complaint.
     * Result: one row per category that had spending, plus one with a null `category_id` for
     *         uncategorised spending. **Categories with no spending are absent** — the repository
     *         fills them in as zero, because a `GROUP BY` cannot invent rows that do not exist.
     * Input:  [profileId]; [fromIsoDate] and [toIsoDate] — inclusive ISO `yyyy-MM-dd` bounds derived
     *         by the caller from the injected `Clock` (TIM-001/TIM-002).
     * Output: `Flow<List<CategorySpendRow>>`.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Query(
        "SELECT category_id AS category_id, SUM(amount_minor) AS spent_minor FROM (" +
            "SELECT t.category_id AS category_id, ABS(t.amount_minor) AS amount_minor " +
            "FROM transactions t " +
            "WHERE t.profile_id = :profileId AND t.deleted_at_utc_millis IS NULL " +
            "AND t.transfer_id IS NULL AND t.type = 'expense' " +
            "AND t.booked_on_iso_date >= :fromIsoDate AND t.booked_on_iso_date <= :toIsoDate " +
            "AND NOT EXISTS (SELECT 1 FROM transaction_splits s WHERE s.transaction_id = t.id " +
            "AND s.deleted_at_utc_millis IS NULL) " +
            "UNION ALL " +
            "SELECT s.category_id AS category_id, ABS(s.amount_minor) AS amount_minor " +
            "FROM transaction_splits s " +
            "JOIN transactions t ON t.id = s.transaction_id " +
            "WHERE t.profile_id = :profileId AND t.deleted_at_utc_millis IS NULL " +
            "AND s.deleted_at_utc_millis IS NULL " +
            "AND t.transfer_id IS NULL AND t.type = 'expense' " +
            "AND t.booked_on_iso_date >= :fromIsoDate AND t.booked_on_iso_date <= :toIsoDate" +
            ") GROUP BY category_id",
    )
    fun observeCategorySpend(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<List<CategorySpendRow>>

    /**
     * The same totals as [observeCategorySpend], broken down by calendar month (issue 4.4).
     *
     * Why:    FR-BUD-002's suggestion is a **median over months**, so it needs the months kept
     *         apart. Running [observeCategorySpend] three times would be three statements and three
     *         windows for the caller to get right; grouping by the ISO date's `yyyy-MM` prefix costs
     *         one statement and cannot disagree with itself about where a month starts.
     *
     *         `substr(booked_on_iso_date, 1, 7)` works precisely because TIM-002 stores date-only
     *         fields as ISO strings — a midnight timestamp would need a timezone to slice, and would
     *         put a December 31st payment in January for anyone east of UTC.
     * Result: one row per (category, month) that had spending, ordered oldest first so the caller
     *         can take a window off the end without sorting.
     * Input:  [profileId]; [fromIsoDate] and [toIsoDate] — inclusive bounds spanning the months
     *         wanted, derived by the caller from the injected `Clock`.
     * Output: `Flow<List<MonthlyCategorySpendRow>>`.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Query(
        "SELECT category_id AS category_id, month_key AS month_key, " +
            "SUM(amount_minor) AS spent_minor FROM (" +
            "SELECT t.category_id AS category_id, ABS(t.amount_minor) AS amount_minor, " +
            "substr(t.booked_on_iso_date, 1, 7) AS month_key " +
            "FROM transactions t " +
            "WHERE t.profile_id = :profileId AND t.deleted_at_utc_millis IS NULL " +
            "AND t.transfer_id IS NULL AND t.type = 'expense' " +
            "AND t.booked_on_iso_date >= :fromIsoDate AND t.booked_on_iso_date <= :toIsoDate " +
            "AND NOT EXISTS (SELECT 1 FROM transaction_splits s WHERE s.transaction_id = t.id " +
            "AND s.deleted_at_utc_millis IS NULL) " +
            "UNION ALL " +
            "SELECT s.category_id AS category_id, ABS(s.amount_minor) AS amount_minor, " +
            "substr(t.booked_on_iso_date, 1, 7) AS month_key " +
            "FROM transaction_splits s " +
            "JOIN transactions t ON t.id = s.transaction_id " +
            "WHERE t.profile_id = :profileId AND t.deleted_at_utc_millis IS NULL " +
            "AND s.deleted_at_utc_millis IS NULL " +
            "AND t.transfer_id IS NULL AND t.type = 'expense' " +
            "AND t.booked_on_iso_date >= :fromIsoDate AND t.booked_on_iso_date <= :toIsoDate" +
            ") GROUP BY category_id, month_key ORDER BY month_key",
    )
    fun observeMonthlyCategorySpend(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<List<MonthlyCategorySpendRow>>

    /**
     * The same row shape as [observeNatureCandidates], for one transaction (issue 4.3).
     * Why:    the detail sheet classifies exactly one transaction, and re-using the month query with
     *         a one-day window would be a date filter standing in for an id lookup — right today and
     *         wrong the moment a row is back-dated (ADR-0012).
     *
     *         **This one is deliberately NOT split-aware**, unlike [observeNatureCandidates] since
     *         issue 4.4. The detail sheet labels the *transaction* the user tapped, and it shows one
     *         label; a split payment resolving to two natures would have to show two, which is a
     *         screen nobody has designed (ADR-0018). A breakdown sums lines because a total must; a
     *         label names the thing it is attached to.
     * Result: the row, or `null` when the id names nothing live. `id` and `transaction_id` hold the
     *         same value here, because the row *is* the transaction.
     * Input:  [transactionId]. Output: `NatureCandidateRow?`.
     * Changelog: 2026-08-10 — Created for issue 4.3.
     *            2026-08-11 — Issue 4.4: projects the two columns [NatureCandidateRow] gained.
     */
    @Query(
        "SELECT t.id AS id, t.id AS transaction_id, t.booked_on_iso_date AS booked_on_iso_date, " +
            "t.type AS type, t.amount_minor AS amount_minor, " +
            "t.nature AS override_nature, t.merchant AS merchant, t.category_id AS category_id, " +
            "c.nature AS category_nature, a.type AS account_type, " +
            "(SELECT a2.type FROM transactions t2 JOIN account a2 ON a2.id = t2.account_id " +
            "WHERE t2.transfer_id = t.transfer_id AND t2.id <> t.id " +
            "AND t2.deleted_at_utc_millis IS NULL LIMIT 1) AS counterpart_account_type, " +
            "t.recurring_plan AS recurring_plan " +
            "FROM transactions t " +
            "JOIN account a ON a.id = t.account_id " +
            "LEFT JOIN category c ON c.id = t.category_id " +
            "WHERE t.id = :transactionId AND t.deleted_at_utc_millis IS NULL",
    )
    suspend fun natureCandidate(transactionId: String): NatureCandidateRow?

    /**
     * Records or clears the user's nature override (issue 4.3; §8.3, P-07).
     * Why:    a targeted `UPDATE` rather than a read-modify-write of the whole entity, for the reason
     *         [softDelete] gives: two screens changing different fields of one transaction must not
     *         overwrite each other's work.
     * Result: the rows changed — `1`, or `0` when the id names nothing live, which the repository
     *         turns into `NotFound` rather than a silent success.
     * Input:  [transactionId]; [nature] — a `CategoryNature.storedValue`, or `null` to return the
     *         transaction to whatever §8.3.1 currently decides; [updatedAtUtcMillis] — TIM-001.
     * Output: [Int].
     * Changelog: 2026-08-10 — Created for issue 4.3.
     */
    @Query(
        "UPDATE transactions SET nature = :nature, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE id = :transactionId AND deleted_at_utc_millis IS NULL",
    )
    suspend fun setNature(
        transactionId: String,
        nature: String?,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Observes a named set of transactions (issue 7.4; FR-GOAL-004).
     *
     * Why:    a goal's contributions are stored as *links*, not as copies — so rendering them means
     *         resolving ids back to rows, and doing it as a `Flow` is what keeps an edited amount
     *         from leaving a stale figure on the goal screen.
     * What:   one `IN` read, tombstones excluded.
     * Result: emits on every change to any of the rows. **Rows that have been soft-deleted are
     *         simply absent**, which is what a link to a deleted transaction should look like: the
     *         link survives as provenance and contributes nothing.
     * Input:  [ids] — may be empty, which emits an empty list rather than every row.
     * Output: `Flow<List<TransactionEntity>>`.
     * Changelog: 2026-09-06 — Created for issue 7.4.
     */
    @Query(
        "SELECT * FROM transactions WHERE id IN (:ids) AND deleted_at_utc_millis IS NULL " +
            "ORDER BY occurred_at_utc_millis DESC, id DESC",
    )
    fun observeByIds(ids: List<String>): Flow<List<TransactionEntity>>

    /**
     * Marks many transactions deleted at once (issue 3.6; FR-TXN-008, DB-002).
     *
     * Why:    the bulk half of [softDelete], with the same `deleted_at_utc_millis IS NULL` guard —
     *         it is what makes the returned count mean "rows that actually went", so a repeat of the
     *         same delete reports zero rather than lying about work it did not do.
     * Result: they disappear from every read and every balance; the rows survive as tombstones, so
     *         [restoreAll] can bring them back.
     * Input:  [ids]; [deletedAtUtcMillis]. Output: rows affected.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-008).
     */
    @Query(
        "UPDATE transactions SET deleted_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE id IN (:ids) AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDeleteAll(
        ids: List<String>,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Brings soft-deleted transactions back (issue 3.6; FR-TXN-008's undo).
     *
     * Why:    "delete (with undo snackbar)" is only honest if the delete is genuinely reversible.
     *         DB-002's tombstones already keep the rows; this is the statement that makes them
     *         visible again, and it is the reason the delete is soft rather than a `DELETE`.
     *
     *         **Every balance recovers with no further write**, because a balance is a `SUM` over
     *         live transactions (DB-001, ADR-0007) — the same property that made the delete move it.
     * Result: the rows return to every read. Splits and tags come back with their parent untouched:
     *         the lines are restored by the caller in the same database transaction, and tag links
     *         were never removed.
     * Input:  [ids]; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: rows affected.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-008).
     */
    @Query(
        "UPDATE transactions SET deleted_at_utc_millis = NULL, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE id IN (:ids) AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restoreAll(
        ids: List<String>,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Finds the ids of every live leg of the transfers the given rows belong to (issue 3.6).
     *
     * Why:    FR-TXN-003's "deleting one side deletes both" has to survive being applied to a
     *         *selection*. The repository asks for the full set before it deletes, so the undo
     *         batch it hands back names both legs — undoing a bulk delete that silently pulled in a
     *         sibling must bring the sibling back too, or the money the transfer moved reappears in
     *         one account only.
     * Result: every live transaction sharing a `transfer_id` with one of [ids], **including** the
     *         rows named in [ids] themselves. Empty when none of them are transfers.
     * Input:  [ids]. Output: `List<String>`.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-008).
     */
    @Query(
        "SELECT id FROM transactions WHERE deleted_at_utc_millis IS NULL AND transfer_id IN " +
            "(SELECT transfer_id FROM transactions WHERE id IN (:ids) AND transfer_id IS NOT NULL)",
    )
    suspend fun findTransferSiblingIds(ids: List<String>): List<String>

    /**
     * The newest few transactions, unfiltered (issue 5.1; FR-DASH-*).
     *
     * Why:    the dashboard's recent-activity preview needs a handful of rows, not the whole ledger
     *         [pagedFiltered] pages over. **Bounded by count, not by time** — unlike the fixed
     *         30-day `observeRecent` issue 3.6 removed (see [TransactionRepository]'s doc comment),
     *         this cannot strand old data: the full ledger stays one tap away through the
     *         Transactions screen, and `LIMIT` costs the query nothing a time window would have
     *         saved. Mirrors [pagedFiltered]'s column shape (the counterpart-account subquery
     *         included) so the same [TransactionListRow] mapper serves both.
     * Result: newest first by instant; soft-deleted rows excluded; future-dated rows excluded via
     *         [toIsoDate] the same way [pagedFiltered]'s unfiltered case is (FR-TXN-010) — a
     *         scheduled payment belongs to `observeUpcoming`, not a preview of what already happened.
     * Input:  [profileId]; [toIsoDate] — today in the profile zone (TIM-001), from the caller's
     *         injected `Clock`; [limit] — how many rows at most.
     * Output: `Flow<List<TransactionListRow>>`.
     * Changelog: 2026-08-15 — Created for issue 5.1.
     */
    @Transaction
    @Query(
        "SELECT *, (SELECT s.account_id FROM transactions s WHERE s.transfer_id = transactions.transfer_id " +
            "AND s.id <> transactions.id AND s.deleted_at_utc_millis IS NULL LIMIT 1) " +
            "AS counterpart_account_id " +
            "FROM transactions WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND booked_on_iso_date <= :toIsoDate " +
            "ORDER BY occurred_at_utc_millis DESC, id DESC LIMIT :limit",
    )
    fun observeRecent(
        profileId: String,
        toIsoDate: String,
        limit: Int,
    ): Flow<List<TransactionListRow>>

    /**
     * This month's income and expense, summed in one statement (issue 5.1; FR-DASH-*).
     *
     * Why:    **one query, not two combined `Flow`s.** An earlier version called
     *         [observeDayTotals] twice — once per [com.aicfo.core.model.TransactionType] — and
     *         combined them; under `kotlinx.coroutines.test.UnconfinedTestDispatcher` two Room
     *         query flows meeting inside `combine` threw "Detected use of different schedulers",
     *         because Room's own invalidation-tracker coroutine and the test scheduler disagreed
     *         about which one was live. A single `CASE WHEN` sum sidesteps the whole class of bug
     *         and costs the database one pass over the same rows instead of two.
     * Result: one row, always — `COALESCE(...,0)` so a month with nothing in it is a real zero
     *         total, not an absent row the repository would have to invent one for.
     * Input:  [profileId]; [fromIsoDate]/[toIsoDate] — inclusive ISO `yyyy-MM-dd` bounds (TIM-002),
     *         the caller's current-month window. Output: `Flow<CashFlowTotalsRow>`.
     * Changelog: 2026-08-15 — Created for issue 5.1.
     */
    @Query(
        "SELECT " +
            "COALESCE(SUM(CASE WHEN type = 'income' THEN amount_minor ELSE 0 END), 0) AS income_minor, " +
            "COALESCE(SUM(CASE WHEN type = 'expense' THEN -amount_minor ELSE 0 END), 0) AS expense_minor " +
            "FROM transactions WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND transfer_id IS NULL " +
            "AND booked_on_iso_date >= :fromIsoDate AND booked_on_iso_date <= :toIsoDate",
    )
    fun observeMonthCashFlow(
        profileId: String,
        fromIsoDate: String,
        toIsoDate: String,
    ): Flow<CashFlowTotalsRow>
}

/**
 * This month's income and expense, as SQLite summed them (issue 5.1; FR-DASH-*).
 *
 * Why:  the projection [TransactionDao.observeMonthCashFlow] returns — both magnitudes
 *       non-negative (the `-amount_minor` flip is in the SQL, not left for the repository to get
 *       wrong), matching the convention [CategorySpendRow.spentMinor] already sets.
 * Result: what [com.aicfo.data.repository.CashFlowSummary] is built from.
 * Input:  [incomeMinor]; [expenseMinor] — paise (MNY-001). Output: a Room projection.
 * Changelog: 2026-08-15 — Created for issue 5.1.
 */
data class CashFlowTotalsRow(
    @ColumnInfo(name = "income_minor") val incomeMinor: Long,
    @ColumnInfo(name = "expense_minor") val expenseMinor: Long,
)

/**
 * One day's net total, as SQLite computes it (issue 3.6; FR-TXN-007).
 *
 * Why:  the projection [TransactionDao.observeDayTotals] returns. A pair rather than a `Map` because
 *       Room maps a query to rows, and building the map once in the repository keeps the ordering
 *       decision — newest day first — in the SQL where it can be read.
 * Result: the figure a day header shows.
 * Changelog: 2026-08-04 — Created for issue 3.6.
 *
 * Input:  [isoDate] — the profile-zone day (TIM-002); [totalMinor] — MNY-001 paise, signed, wrapped
 *         in `Money` by the repository so nothing above the data layer does arithmetic on a raw
 *         `Long`. Output: an immutable value.
 */
data class DayTotalRow(
    @ColumnInfo(name = "iso_date") val isoDate: String,
    @ColumnInfo(name = "total_minor") val totalMinor: Long,
)

/**
 * One decided recurring rule, as the detector's exclusion reads it (FR-TXN-006, 2026-12-20).
 * Why:  the name and the amount, because one payee can now hold several series told apart by price.
 * Result: compared against each proposal's label and amount by `RecurringRepository`.
 * Changelog: 2026-12-20 — Created.
 * Input: [name] — trimmed and lower-cased; [amountMinor] — the rule's signed paise. Output: a projection.
 */
data class DecidedRuleRow(
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "amountMinor") val amountMinor: Long,
)

/**
 * One transaction as the recurring detector sees it (issue 3.7; FR-TXN-006).
 *
 * Why:  four columns, not a whole [TransactionEntity]. The detector matches on merchant, amount and
 *       date and nothing else, and a projection this narrow means the query reads four columns
 *       instead of eighteen across a two-year window — but more importantly it means the engine
 *       *cannot* start matching on a field nobody agreed it should.
 * Result: mapped straight onto the engine's `RecurringCandidate` by the repository.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *
 * Input:  [id] — the transaction id; [merchant] — non-null and non-blank by the query's `WHERE`,
 *         but typed nullable because the column is; [amountMinor] — signed paise (MNY-001);
 *         [bookedOnIsoDate] — ISO `yyyy-MM-dd` (TIM-002).
 * Output: a Room projection.
 */
data class RecurringCandidateRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "merchant") val merchant: String?,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "booked_on_iso_date") val bookedOnIsoDate: String,
    /** The tagged recharge plan, or null (schema 35): the detector's override for price tiers. */
    @ColumnInfo(name = "recurring_plan") val recurringPlan: String? = null,
)

/**
 * How many times one merchant was filed under one category (issue 4.2; SRS §8.1(a)).
 *
 * Why:  two columns, not a whole [TransactionEntity]. The classifier's history tier decides on
 *       nothing but "which category, how often", and a projection this narrow means it *cannot*
 *       start deciding on an amount or a date — which is the same reason [RecurringCandidateRow] is
 *       four columns wide.
 * Result: mapped straight onto the engine's `MerchantHistoryRow` by the repository.
 * Changelog: 2026-08-10 — Created for issue 4.2.
 *
 * Input:  [categoryId] — non-null by the query's `WHERE`, but typed nullable because the column is;
 *         [occurrences] — live, non-transfer transactions with this merchant carrying it, always at
 *         least one because the row exists.
 * Output: a Room projection.
 */
data class MerchantCategoryCountRow(
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "occurrences") val occurrences: Int,
)

/**
 * How many times one merchant was re-natured to one nature (issue 4.3; SRS §8.3.1 step 4).
 *
 * Why:  the nature twin of [MerchantCategoryCountRow], kept the same shape on purpose — §8.3.1's
 *       learned step and §8.1's behave identically, and one reader should learn the rule once.
 * Result: mapped straight onto the engine's `NatureHistoryRow` by the repository.
 * Changelog: 2026-08-10 — Created for issue 4.3.
 *
 * Input:  [nature] — a `CategoryNature.storedValue`, non-null by the query's `WHERE` but typed
 *         nullable because the column is; [occurrences] — always at least one, because the row exists.
 * Output: a Room projection.
 */
data class MerchantNatureCountRow(
    @ColumnInfo(name = "nature") val nature: String?,
    @ColumnInfo(name = "occurrences") val occurrences: Int,
)

/**
 * The same counts, carrying the merchant they belong to (issue 4.3; SRS §8.3.1 step 4).
 *
 * Why:  the monthly breakdown needs every merchant's overrides at once rather than one merchant's,
 *       so this is [MerchantNatureCountRow] plus the key the caller groups by. Two projections
 *       rather than one shared nullable-merchant shape, because a row whose merchant *could* be
 *       null would push a null check into the grouping code for a case the query excludes.
 * Result: grouped into a map by the repository.
 * Changelog: 2026-08-10 — Created for issue 4.3.
 *
 * Input:  [merchant] — already trimmed and lower-cased by the query; [nature]; [occurrences].
 * Output: a Room projection.
 */
data class MerchantNatureOverrideRow(
    @ColumnInfo(name = "merchant") val merchant: String?,
    @ColumnInfo(name = "nature") val nature: String?,
    @ColumnInfo(name = "occurrences") val occurrences: Int,
)

/**
 * A category's sample size and median magnitude (issue 4.3; SRS §8.3.1 step 6).
 *
 * Why:  the two travel together because using one without the other is the mistake — a median over
 *       two transactions is not a typical amount, it is the two amounts. Carrying [sampleSize] here
 *       means the caller cannot reach the median without having been handed the reason to distrust it.
 * Result: the input to §8.3.1's `> 3x category median` comparison.
 * Changelog: 2026-08-10 — Created for issue 4.3.
 *
 * Input:  [sampleSize] — live, non-transfer transactions in the category; [medianMinor] — the lower
 *         median of their **magnitudes** in paise (MNY-001), `null` when the category has none.
 * Output: a Room projection.
 */
data class CategoryMedianRow(
    @ColumnInfo(name = "sample_size") val sampleSize: Int,
    @ColumnInfo(name = "median_minor") val medianMinor: Long?,
)

/**
 * One category's spending in a window (issue 4.4; FR-BUD-003).
 *
 * Why:  a projection rather than a `Map<String, Long>` so the null category — genuinely
 *       uncategorised spending — is a value the caller has to handle rather than a key it may
 *       forget. Budgets are per category, and the money that belongs to none of them is exactly the
 *       money a budget screen must not silently drop.
 * Result: the total, positive, already summed across split lines.
 * Changelog: 2026-08-11 — Created for issue 4.4.
 *
 * Input:  [categoryId] — the category, or `null` for uncategorised; [spentMinor] — paise (MNY-001),
 *         always positive because the query takes `ABS` of an outflow.
 * Output: a Room projection.
 */
data class CategorySpendRow(
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "spent_minor") val spentMinor: Long,
)

/**
 * One category's spending in one calendar month (issue 4.4; FR-BUD-002).
 *
 * Why:  the suggestion is a median **over months**, so the months have to arrive separated and
 *       labelled — a flat total cannot be turned back into the series it came from.
 * Result: a point in the history the median is taken over.
 * Changelog: 2026-08-11 — Created for issue 4.4.
 *
 * Input:  [categoryId] — the category, or `null` for uncategorised; [monthKey] — ISO `yyyy-MM`,
 *         sliced from `booked_on_iso_date` (TIM-002); [spentMinor] — paise, positive.
 * Output: a Room projection.
 */
data class MonthlyCategorySpendRow(
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "month_key") val monthKey: String,
    @ColumnInfo(name = "spent_minor") val spentMinor: Long,
)

/**
 * One classifiable amount as §8.3.1's decision order sees it (issue 4.3).
 *
 * Why:  eleven columns across three tables, and not one more. The decision order branches on the
 *       account, the counterpart account, the category's nature, the type, the amount and the
 *       user's own override — a projection this narrow means the engine *cannot* start deciding on
 *       a note, which is the same narrowing [RecurringCandidateRow] applies to the recurring
 *       detector.
 *
 *       **A row is not always a transaction.** Since 4.4 the query emits one row per *live split
 *       line* where a transaction has them, and one row per transaction where it does not, so a
 *       payment split across two categories is classified as the two things it bought rather than
 *       falling to the uncategorised fallback. [id] is therefore the row's own identity — a split
 *       line's id, not its parent's — and [transactionId] is what the caller groups by when it needs
 *       the payment back whole.
 * Result: mapped onto the engine's `NatureInput` by the repository.
 * Changelog: 2026-08-10 — Created for issue 4.3.
 *            2026-08-11 — Issue 4.4: split-line aware; gained [transactionId] and [bookedOnIsoDate].
 *
 * Input:  [id] — the split line's id, or the transaction's when it has no lines; [transactionId] —
 *         the parent either way; [bookedOnIsoDate] — ISO `yyyy-MM-dd` (TIM-002), the `UNION ALL`'s
 *         sort key; [type] — a `TransactionType.storedValue`; [amountMinor] — signed paise
 *         (MNY-001), the **line's** amount for a split line; [overrideNature] — the user's
 *         correction, `null` when they have not made one, which is the ordinary case; [merchant] —
 *         for the learned step, inherited from the parent; [categoryId] — the line's own category
 *         for a split line; [categoryNature] — a `CategoryNature.storedValue`, `null` when the row
 *         has no category or its category was deleted; [accountType] — an `AccountType.storedValue`;
 *         [counterpartAccountType] — the other leg's account type, `null` for anything that is not
 *         a transfer leg.
 * Output: a Room projection.
 */
data class NatureCandidateRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "booked_on_iso_date") val bookedOnIsoDate: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "override_nature") val overrideNature: String?,
    @ColumnInfo(name = "merchant") val merchant: String?,
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "category_nature") val categoryNature: String?,
    @ColumnInfo(name = "account_type") val accountType: String,
    @ColumnInfo(name = "counterpart_account_type") val counterpartAccountType: String?,
    /** The parent's tagged recharge plan, or null; tells which bill a payment paid (2026-12-29). */
    @ColumnInfo(name = "recurring_plan") val recurringPlan: String? = null,
)

/**
 * One row of the filtered ledger — a transaction with everything the list needs (issue 3.6).
 *
 * Why:  [TransactionWithSplits] carries the lines but not the tags, and neither carries the fact a
 *       transfer row most needs: **which account is on the other side**. The list renders "HDFC
 *       Savings → Cash Wallet" from one leg, and with paging it can no longer find the sibling by
 *       scanning the loaded rows (they may be pages apart). So the query projects it.
 * Result: a page row that renders without a second lookup.
 * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007, FR-TXN-003).
 *
 * **[splits] and [tags] both include tombstones**, for the reason [TransactionWithSplits] states:
 * `@Relation` cannot carry a `WHERE`. Both are filtered once, in the repository's mapper.
 *
 * Input:  [transaction] — the row; [counterpartAccountId] — the other leg's account for a transfer,
 *         `null` on every other row and on a transfer whose sibling is gone; [splits]; [tags].
 * Output: an immutable value.
 */
data class TransactionListRow(
    @Embedded val transaction: TransactionEntity,
    @ColumnInfo(name = "counterpart_account_id") val counterpartAccountId: String?,
    @Relation(parentColumn = "id", entityColumn = "transaction_id")
    val splits: List<TransactionSplitEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy =
            Junction(
                value = TransactionTagEntity::class,
                parentColumn = "transaction_id",
                entityColumn = "tag_id",
            ),
    )
    val tags: List<TagEntity>,
)

/**
 * A transaction with its split lines, as one row (issue 3.3; FR-TXN-004).
 *
 * Why:  the recent list needs every transaction's lines, and the alternatives are both worse than
 *       this. A query per transaction is N+1. **Combining two `Flow`s in the repository is what this
 *       replaced**: `combine` calls `yield()` internally, which `UnconfinedTestDispatcher` refuses,
 *       so every repository test that read the list died on the dispatcher rather than on anything
 *       about the data. Room's `@Relation` does the join itself and observes both tables, so one
 *       flow emits when either changes.
 * Result: a parent and its lines, arriving together and invalidating together.
 * Changelog: 2026-08-02 — Created for issue 3.3.
 *
 * **[splits] includes tombstones.** `@Relation` cannot carry a `WHERE`, so soft-deleted lines are
 * filtered once in the repository's mapper rather than pretended away here.
 */
data class TransactionWithSplits(
    @Embedded val transaction: TransactionEntity,
    @Relation(parentColumn = "id", entityColumn = "transaction_id")
    val splits: List<TransactionSplitEntity>,
)

/** Reads and writes the lines of split transactions (issue 3.3; FR-TXN-004). */
@Dao
interface TransactionSplitDao {
    /**
     * Inserts many lines at once, replacing any with the same id.
     * Why:    a split is written as one parent plus all of its lines inside a single database
     *         transaction (DB-004); inserting them one at a time would be the same number of
     *         statements with more chances for a caller to stop half-way.
     * Result: the lines exist. Input: [splits]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(splits: List<TransactionSplitEntity>)

    /**
     * Fetches one transaction's live lines.
     * Result: the lines, oldest first; empty when the transaction is not split.
     * Input:  [transactionId]. Output: `List<TransactionSplitEntity>`.
     */
    @Query(
        "SELECT * FROM transaction_splits WHERE transaction_id = :transactionId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis",
    )
    suspend fun findForTransaction(transactionId: String): List<TransactionSplitEntity>

    /**
     * Marks every live line of a transaction deleted (issue 3.3; DB-002).
     *
     * Why:    deleting a split parent must take its lines with it, in the same database transaction.
     *         A line whose parent is gone attributes an amount that no longer exists — and the
     *         windowed read above would still have to filter it out for ever.
     * Result: the lines disappear from every read; the rows survive as tombstones.
     * Input:  [transactionId], [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE transaction_splits SET deleted_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE transaction_id = :transactionId AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDeleteForTransaction(
        transactionId: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Brings a transaction's soft-deleted lines back (issue 3.6; FR-TXN-008's undo).
     *
     * Why:    the mirror of [softDeleteForTransaction]. A restored split parent whose lines stayed
     *         deleted would be an amount attributed to nothing — the transaction would reappear in
     *         every balance while the categories it was divided across stayed gone, and no screen
     *         would show why. Run in the same database transaction as the parent's restore.
     * Result: the lines return to every read. `0` when the transaction was never split, which is
     *         the normal case and not a failure.
     * Input:  [transactionId], [updatedAtUtcMillis]. Output: rows affected.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-008).
     */
    @Query(
        "UPDATE transaction_splits SET deleted_at_utc_millis = NULL, " +
            "updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE transaction_id = :transactionId AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restoreForTransaction(
        transactionId: String,
        updatedAtUtcMillis: Long,
    ): Int
}

/**
 * Reads and writes tags and their attachments to transactions (issue 3.6; FR-TXN-007, FR-TXN-008).
 *
 * **Detaching a tag is a hard `DELETE`, and that is a deliberate exception to DB-002.** A row in
 * `transaction_tags` is a pure link — it holds no amount, no date and nothing the user typed, so
 * there is nothing in it to recover. Soft-deleting one would be worse than useless here: Room's
 * `@Relation` with a `Junction` cannot carry a `WHERE`, so a tombstoned link would keep returning
 * its tag on every read and the untag would appear not to have happened. The `deleted_at_utc_millis`
 * column still exists because `MigrationSafetyTest` requires it on every table; nothing sets it.
 *
 * Deleting the *transaction* leaves its links alone, which is what makes undo restore the tags with
 * the row (FR-TXN-008) — the parent's tombstone already hides them from every read.
 */
@Dao
interface TagDao {
    /**
     * Inserts tags, replacing any with the same id.
     * Why:    a bulk retag creates every missing tag in one statement inside the same database
     *         transaction as the links (DB-004), so a half-applied retag cannot leave a link
     *         pointing at a tag that was never written.
     * Result: the tags exist. Input: [tags]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tags: List<TagEntity>)

    /**
     * Observes a profile's live tags, name-ordered (FR-TXN-007).
     * Why:    the filter sheet's tag chips. Read from the database rather than derived from the
     *         loaded rows: with paging, "loaded" is only the first page, so chips built from it
     *         would appear and disappear as the user scrolled.
     * Result: emits on every change; soft-deleted rows excluded. Empty is the normal state.
     * Input:  [profileId]. Output: `Flow<List<TagEntity>>`.
     */
    @Query(
        "SELECT * FROM tags WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY name",
    )
    fun observeForProfile(profileId: String): Flow<List<TagEntity>>

    /**
     * Finds a profile's existing tags by name, case-insensitively (FR-TXN-008).
     * Why:    a bulk retag must reuse the tag the user already has rather than minting a second
     *         one — `Travel` typed today and `travel` typed last week are one tag, and two rows
     *         would split its transactions across two chips. The unique index enforces the same
     *         rule; this is what lets the repository satisfy it without relying on a conflict.
     * Result: the matching live tags; empty when none of the names exist yet.
     * Input:  [profileId]; [loweredNames] — already lower-cased by the caller, because SQLite's
     *         `LOWER` is ASCII-only and the caller's `lowercase()` is not.
     * Output: `List<TagEntity>`.
     */
    @Query(
        "SELECT * FROM tags WHERE profile_id = :profileId " +
            "AND LOWER(name) IN (:loweredNames) AND deleted_at_utc_millis IS NULL",
    )
    suspend fun findByNames(
        profileId: String,
        loweredNames: List<String>,
    ): List<TagEntity>

    /**
     * Attaches tags to transactions, replacing any link with the same id.
     * Result: the links exist. Input: [links]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun attachAll(links: List<TransactionTagEntity>)

    /**
     * Removes every tag from the named transactions (FR-TXN-008).
     * Why:    a retag is "these transactions now carry exactly these tags", so it clears first and
     *         attaches second, both inside one database transaction. Expressing it as a set rather
     *         than as add/remove deltas is what makes the operation idempotent — applying the same
     *         retag twice leaves the same links.
     *
     *         A hard `DELETE` — see the interface comment.
     * Result: the links are gone. Input: [transactionIds]. Output: rows affected.
     */
    @Query("DELETE FROM transaction_tags WHERE transaction_id IN (:transactionIds)")
    suspend fun detachAllFor(transactionIds: List<String>): Int
}

/** Reads and writes categories. */
@Dao
interface CategoryDao {
    /** Inserts a category, replacing one with the same id. Input: [category]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    /** Inserts many at once — used to seed the system categories. Input: [categories]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    /**
     * Observes a profile's live categories.
     * Result: emits on every change; soft-deleted rows excluded.
     * Input:  [profileId]. Output: `Flow<List<CategoryEntity>>`.
     */
    @Query(
        "SELECT * FROM category WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY name",
    )
    fun observeForProfile(profileId: String): Flow<List<CategoryEntity>>

    /**
     * Counts every category row a profile has, **including soft-deleted ones** (issue 4.1).
     *
     * Why:    this is what decides whether `ensureSeeded` writes. Counting only live rows would make
     *         a user who deleted all fifteen defaults get them back on the next cold start — the app
     *         overruling a decision they made on purpose (P-07). The question being asked is "has
     *         this profile ever been seeded?", and a soft-deleted row is proof that it has.
     * Result: the total, zero for a profile that has never been seeded.
     * Input:  [profileId]. Output: [Int].
     * Changelog: 2026-08-08 — Created for issue 4.1.
     */
    @Query("SELECT COUNT(*) FROM category WHERE profile_id = :profileId")
    suspend fun countForProfile(profileId: String): Int

    /**
     * Reads one category, soft-deleted or not.
     * Why:    every write in `CategoryRepository` reads the row first — to prove it exists, and to
     *         keep the fields it is not changing. Excluding deleted rows here would turn "edit a row
     *         that was deleted on another screen" into "row not found", which is the right outcome
     *         but the wrong error; the repository decides that, not the query.
     * Result: the row, or `null`. Input: [id]. Output: `CategoryEntity?`.
     * Changelog: 2026-08-08 — Created for issue 4.1.
     */
    @Query("SELECT * FROM category WHERE id = :id")
    suspend fun findById(id: String): CategoryEntity?

    /**
     * Reads a profile's live categories once, rather than observing them.
     * Why:    the uniqueness and nesting checks in `CategoryRepository` need the current taxonomy
     *         inside the same transaction as the write that depends on it. Collecting the Flow for
     *         one value would read outside that transaction, which is the window where two saves
     *         race into two categories with the same name.
     * Result: the live rows. Input: [profileId]. Output: `List<CategoryEntity>`.
     * Changelog: 2026-08-08 — Created for issue 4.1.
     */
    @Query("SELECT * FROM category WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL")
    suspend fun liveForProfile(profileId: String): List<CategoryEntity>

    /**
     * Counts a category's live children (issue 4.1).
     * Why:    §8's taxonomy is one level deep, so a category with children may not be deleted out
     *         from under them — the alternative is orphan rows pointing at a `parent_id` that no
     *         longer resolves, which no query would report and no screen would show.
     * Result: the count. Input: [parentId]. Output: [Int].
     * Changelog: 2026-08-08 — Created for issue 4.1.
     */
    @Query(
        "SELECT COUNT(*) FROM category WHERE parent_id = :parentId AND deleted_at_utc_millis IS NULL",
    )
    suspend fun countLiveChildren(parentId: String): Int

    /** Updates a category in place. Input: [category]. Output: none. */
    @Update
    suspend fun update(category: CategoryEntity)
}

/** Reads and writes budgets (issue 2.3; FR-BUD-001, FR-ONB-002). */
@Dao
interface BudgetDao {
    /**
     * Inserts many budgets at once, replacing any with the same id.
     * Why:    quick setup writes three envelopes that only make sense together, and REPLACE on a
     *         **derived** id is what makes re-running onboarding update the same three rows rather
     *         than accumulate a new set each time (P-08 determinism, applied to storage).
     * Result: the rows are present afterwards. Input: [budgets]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(budgets: List<BudgetEntity>)

    /**
     * Observes a profile's live budgets for one month.
     * Why:    scoped to a period because every budget question is "this month" — loading every
     *         month a user has ever had to filter in memory would grow without bound.
     * Result: emits on every change; soft-deleted rows excluded.
     * Input:  [profileId], [periodStartIsoDate] — the month's first day. Output: `Flow<List<BudgetEntity>>`.
     */
    @Query(
        "SELECT * FROM budget WHERE profile_id = :profileId " +
            "AND period_start_iso_date = :periodStartIsoDate " +
            "AND deleted_at_utc_millis IS NULL ORDER BY nature, category_id",
    )
    fun observeForPeriod(
        profileId: String,
        periodStartIsoDate: String,
    ): Flow<List<BudgetEntity>>

    /**
     * Observes a profile's most recent monthly plan: the needs, wants and savings envelopes.
     * Why:    the dashboard has to render before anything tells it which month to ask for, and
     *         "the newest period that exists" is the honest answer for a screen whose only budgets
     *         so far came from onboarding. Issue 5.1 replaces this with the current month once the
     *         dashboard reads the profile clock.
     *
     *         **Category budgets are left out, in the newest month as well as in the rows.** They
     *         continue into every month (ADR-0095) and the plan does not, so with them the newest month
     *         was one with no plan in it.
     * Result: emits the plan of the latest period that has one, or an empty list when there is none.
     * Input:  [profileId]. Output: `Flow<List<BudgetEntity>>`.
     * Changelog: 2026-12-30 — Category budgets left out.
     */
    @Query(
        "SELECT * FROM budget WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND category_id IS NULL AND period_start_iso_date = (" +
            "SELECT MAX(period_start_iso_date) FROM budget " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL AND category_id IS NULL) " +
            "ORDER BY nature",
    )
    fun observeLatestPeriod(profileId: String): Flow<List<BudgetEntity>>

    /**
     * Marks a budget deleted without removing the row.
     * Result: it disappears from reads. Input: [id], [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query("UPDATE budget SET deleted_at_utc_millis = :deletedAtUtcMillis WHERE id = :id")
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Writes one budget (issue 4.4; FR-BUD-001).
     * Why: [upsertAll] exists because quick setup writes three envelopes at once; the budget
     *         editor writes exactly one, and passing a singleton list to say so reads as an
     *         accident. `REPLACE` is safe here only because the id is **derived** from the profile,
     *         category and period (`categoryBudgetId`), so saving the same budget twice updates one
     *         row rather than minting a second (P-08).
     * Result: the row is created or replaced. Input: [budget]. Output: none.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    /**
     * Reads one budget by id, **including tombstones** (issue 4.4).
     * Why:    the same reasoning `CategoryDao.findById` gives — filtering the soft-deleted here would
     *         turn "you are editing a budget someone deleted on another screen" into "row not
     *         found", which is the right outcome but the wrong error. The repository decides that.
     * Result: the row, or `null`. Input: [id]. Output: `BudgetEntity?`.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Query("SELECT * FROM budget WHERE id = :id")
    suspend fun findById(id: String): BudgetEntity?

    /**
     * Reads a profile's live per-category budgets for a period, once (issue 4.4; FR-BUD-001).
     * Why:    rollover needs **last** month's budgets and last month's spend to work out what was
     *         left over, and it needs them inside the same read as this month's — collecting a Flow
     *         for one value would be a subscription standing in for a lookup.
     *
     *         `category_id IS NOT NULL` is the filter that separates these from quick setup's
     *         nature-level envelopes, which share the table and are read by
     *         `observeLatestEnvelopes` instead. One table, two shapes, and neither read sees the
     *         other's rows (ADR-0004).
     * Result: the live per-category rows for that period. Input: [profileId];
     *         [periodStartIsoDate] — the first of the month, ISO (TIM-002).
     * Output: `List<BudgetEntity>`.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Query(
        "SELECT * FROM budget WHERE profile_id = :profileId " +
            "AND period_start_iso_date = :periodStartIsoDate " +
            "AND category_id IS NOT NULL AND deleted_at_utc_millis IS NULL",
    )
    suspend fun categoryBudgetsForPeriod(
        profileId: String,
        periodStartIsoDate: String,
    ): List<BudgetEntity>

    /**
     * Observes a profile's live per-category budgets for a period (issue 4.4; FR-BUD-001).
     * Why:    the budget screen has to move when a transaction is added on another screen, which is
     *         what makes this a Flow rather than the suspend read above.
     * Result: the live per-category rows, re-emitted on every write.
     * Input:  [profileId]; [periodStartIsoDate]. Output: `Flow<List<BudgetEntity>>`.
     * Changelog: 2026-08-11 — Created for issue 4.4.
     */
    @Query(
        "SELECT * FROM budget WHERE profile_id = :profileId " +
            "AND period_start_iso_date = :periodStartIsoDate " +
            "AND category_id IS NOT NULL AND deleted_at_utc_millis IS NULL " +
            "ORDER BY category_id",
    )
    fun observeCategoryBudgets(
        profileId: String,
        periodStartIsoDate: String,
    ): Flow<List<BudgetEntity>>

    /**
     * Reads each category's newest budget up to a period, **including tombstones** (ADR-0095).
     * Why:    a budget continues into the next month until it is changed. A removed one must stay
     *         removed, so its tombstone has to be seen rather than the older live row behind it.
     * Result: at most one row per category. Input: [profileId]; [periodStartIsoDate] — inclusive.
     * Output: `List<BudgetEntity>`. Changelog: 2026-12-29 — Created for ADR-0095.
     */
    @Query(
        "SELECT * FROM budget AS newest WHERE newest.profile_id = :profileId " +
            "AND newest.category_id IS NOT NULL AND newest.period_start_iso_date = (" +
            "SELECT MAX(period_start_iso_date) FROM budget WHERE profile_id = :profileId " +
            "AND category_id = newest.category_id AND period_start_iso_date <= :periodStartIsoDate)",
    )
    suspend fun newestCategoryBudgets(
        profileId: String,
        periodStartIsoDate: String,
    ): List<BudgetEntity>

    /**
     * Writes the budgets a new month inherits, leaving any that exist alone (ADR-0095).
     * Why:    `IGNORE`, not `REPLACE`: two screens may open the month together, and a budget the user
     *         has just set must never be overwritten by last month's.
     * Result: only the missing rows are added. Input: [budgets]. Output: none (suspends).
     * Changelog: 2026-12-29 — Created for ADR-0095.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(budgets: List<BudgetEntity>)
}

/**
 * Records and reads what the user has already been told about their budgets (issue 4.5; FR-BUD-004).
 *
 * Why:  this DAO exists to answer one question — "has this person already heard about this?" — and
 *       to make the answer binding. Every write goes through [insertIfNew], whose `IGNORE` leans on
 *       the table's unique index rather than on the caller checking first, so a duplicate
 *       notification is impossible even if two workers run at once.
 * What: one guarded insert, one live read for the screen, one point read for the worker.
 * Result: at most one notification per budget, per month, per band (`RULE-BUD-ALERT`).
 * Changelog: 2026-08-13 — Created for issue 4.5.
 */
@Dao
interface BudgetAlertDao {
    /**
     * Records that the user was notified, unless they already had been.
     *
     * Why:    `IGNORE`, and this is the whole design. The alternative — read the existing bands,
     *         decide, then insert — has a window between the read and the write, and a worker that
     *         retried after a partial failure would sit in exactly that window. Here the database
     *         refuses the duplicate, so "told once" is a property of the schema rather than a
     *         property of the code being careful. `REPLACE` would be the opposite of what is wanted:
     *         it would happily overwrite the first alert and let the caller believe it was new.
     * Result: `-1` when the row already existed (nothing was written, and nothing should be sent);
     *         the new rowid otherwise.
     * Input:  [alert]. Output: [Long] rowid, or `-1`.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(alert: BudgetAlertEntity): Long

    /**
     * Observes every alert recorded for a profile's month.
     * Why:    the in-app banner is not deduplicated the way the notification is — a band that has
     *         been crossed stays true until the month ends, and a banner that vanished because the
     *         notification had already been sent would hide the state it exists to show (P-02).
     * Result: the month's rows, re-emitted on every write.
     * Input:  [profileId]; [monthStartIsoDate] — TIM-002. Output: `Flow<List<BudgetAlertEntity>>`.
     */
    @Query(
        "SELECT * FROM budget_alert WHERE profile_id = :profileId " +
            "AND month_start_iso_date = :monthStartIsoDate ORDER BY budget_id, band",
    )
    fun observeForMonth(
        profileId: String,
        monthStartIsoDate: String,
    ): Flow<List<BudgetAlertEntity>>

    /**
     * Reads the month's alerts once.
     * Why:    the worker needs to know what has already been sent before it decides what to send,
     *         and collecting a Flow for one value would be a subscription standing in for a lookup —
     *         the same argument `BudgetDao.categoryBudgetsForPeriod` makes.
     * Result: the month's rows. Input: [profileId]; [monthStartIsoDate]. Output: the list.
     */
    @Query(
        "SELECT * FROM budget_alert WHERE profile_id = :profileId " +
            "AND month_start_iso_date = :monthStartIsoDate",
    )
    suspend fun forMonth(
        profileId: String,
        monthStartIsoDate: String,
    ): List<BudgetAlertEntity>
}

/**
 * Records and reads whether a closed month's budget review has been shown (issue 4.6; §5.5).
 *
 * Why:  the same one-question shape as [BudgetAlertDao] — "has this been claimed?" — and the same
 *       reason for [insertIfNew]: the table's unique index on (profile, month) is what makes
 *       "reviewed once" true, not the caller checking first.
 * What: one guarded insert, one live read the repository folds into `observeReview`.
 * Result: at most one open review card per profile, per closed month (`RULE-BUD-REVIEW`).
 * Changelog: 2026-08-15 — Created for issue 4.6.
 */
@Dao
interface BudgetReviewDao {
    /**
     * Records that this month's review has been dismissed or acted on, unless it already was.
     * Result: `-1` when a claim already existed; the new rowid otherwise.
     * Input:  [review]. Output: [Long] rowid, or `-1`.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(review: BudgetReviewEntity): Long

    /**
     * Observes whether a profile's reviewed month has been claimed.
     * Why:    `observeReview` combines this with the freshly computed [BudgetReviewEntity] to decide
     *         whether the card should still show — a non-null row collapses the result to `null`,
     *         the same fold `pendingAlerts` does with `forMonth`'s rows.
     * Result: the claim row, or `null` when nothing has been claimed yet.
     * Input:  [profileId]; [monthStartIsoDate] — the reviewed month, TIM-002.
     * Output: `Flow<BudgetReviewEntity?>`.
     */
    @Query(
        "SELECT * FROM budget_review WHERE profile_id = :profileId " +
            "AND month_start_iso_date = :monthStartIsoDate LIMIT 1",
    )
    fun observeForMonth(
        profileId: String,
        monthStartIsoDate: String,
    ): Flow<BudgetReviewEntity?>
}

/** Reads and writes recurring rules (issue 2.3; FR-ONB-002, FR-TXN-006). */
@Dao
interface RecurringRuleDao {
    /**
     * Inserts many rules at once, replacing any with the same id.
     * Result: the rows are present afterwards. Input: [rules]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<RecurringRuleEntity>)

    /**
     * One rule by id (ADR-0094).
     * Result: the row, deleted or not, or `null`. Input: [id]. Output: `RecurringRuleEntity?`.
     */
    @Query("SELECT * FROM recurring_rule WHERE id = :id")
    suspend fun find(id: String): RecurringRuleEntity?

    /**
     * Observes a profile's live recurring rules, soonest due first.
     * Result: emits on every change; soft-deleted rows excluded.
     * Input:  [profileId]. Output: `Flow<List<RecurringRuleEntity>>`.
     */
    @Query(
        "SELECT * FROM recurring_rule WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL AND dismissed_at_utc_millis IS NULL " +
            "ORDER BY next_due_iso_date, id",
    )
    fun observeForProfile(profileId: String): Flow<List<RecurringRuleEntity>>

    /**
     * Observes the bills the user confirmed and later stopped (ADR-0094).
     * Why:    their old payments stay in the ledger, and the forecast must not read them as spending
     *         that will go on.
     * Result: confirmed, soft-deleted outflows. Input: [profileId]. Output: `Flow<List<RecurringRuleEntity>>`.
     * Changelog: 2026-12-29 — Created.
     */
    @Query(
        "SELECT * FROM recurring_rule WHERE profile_id = :profileId AND deleted_at_utc_millis IS NOT NULL " +
            "AND dismissed_at_utc_millis IS NULL AND is_confirmed = 1 AND amount_minor < 0 " +
            "AND name IS NOT NULL ORDER BY id",
    )
    fun observeStopped(profileId: String): Flow<List<RecurringRuleEntity>>

    /**
     * Observes the names of every rule a profile has *decided about* (issue 3.7; FR-TXN-006).
     *
     * Why:    FR-TXN-006's detector must propose a merchant only once. What stops it re-proposing
     *         is not code but data — this list — which is what "decisions feed back as data, not
     *         code" means in practice.
     *
     *         **No filter at all, deliberately.** Confirmed, still-pending, dismissed and
     *         soft-deleted rows all count: each one is a merchant the user has already been shown.
     *         Filtering tombstones here would resurrect a proposal the moment someone deleted the
     *         rule it produced, which reads to the user as the app forgetting.
     * Result: the merchant names to exclude from detection, lower-cased so the comparison matches
     *         the engine's own normalisation without a second pass in Kotlin.
     * Input:  [profileId]. Output: `Flow<List<String>>`; empty for a profile with no rules.
     */
    @Query("SELECT DISTINCT LOWER(name) FROM recurring_rule WHERE profile_id = :profileId AND name IS NOT NULL")
    fun observeDecidedNames(profileId: String): Flow<List<String>>

    /**
     * Observes every decided rule's name **and amount** (FR-TXN-006, 2026-12-20).
     *
     * Why:    one payee can now have several series — Jio's ₹299 and ₹719 plans. Matching on the
     *         name alone, answering one would hide the other; the amount tells the tiers apart. The
     *         same "no filter at all" reasoning as [observeDecidedNames] applies.
     * Result: one row per rule, name trimmed and lower-cased.
     * Input:  [profileId]. Output: `Flow<List<DecidedRuleRow>>`.
     */
    @Query(
        "SELECT LOWER(TRIM(name)) AS name, amount_minor AS amountMinor FROM recurring_rule " +
            "WHERE profile_id = :profileId AND name IS NOT NULL",
    )
    fun observeDecidedRules(profileId: String): Flow<List<DecidedRuleRow>>

    /**
     * Records that the user rejected a proposed series (issue 3.7; FR-TXN-006).
     * Why:    P-07 — the app proposes and the user decides, so "no" has to be as durable as "yes".
     *         Stamped rather than flagged so a future review can say *when* the user declined.
     * Result: the rule leaves [observeForProfile] and its merchant stays in [observeDecidedNames].
     * Input:  [id]; [dismissedAtUtcMillis] and [updatedAtUtcMillis] — from the injected `Clock`
     *         (TIM-001). Output: rows affected.
     */
    @Query(
        "UPDATE recurring_rule SET dismissed_at_utc_millis = :dismissedAtUtcMillis, " +
            "updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id",
    )
    suspend fun dismiss(
        id: String,
        dismissedAtUtcMillis: Long,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Points a profile's unattached rules of one source at an account (issue 2.5; FR-ONB-001).
     *
     * Why:    issue 2.3 wrote the quick-setup rules with no account, because none existed yet. This
     *         attaches the account onboarding's new fourth step creates.
     *
     *         **Three conditions, and each excludes a rule that is not this call's to touch.**
     *         `account_id IS NULL` leaves alone anything the user already attached by hand;
     *         `source = :source` leaves alone the rules issue 3.7 will detect from the transaction
     *         stream; `deleted_at_utc_millis IS NULL` leaves alone tombstones, which must not be
     *         quietly edited back into a state they never had.
     * Result: the rules start naming an account. `0` when there were none, which is the normal
     *         outcome for a user who skipped quick setup — not an error.
     * Input:  [profileId]; [accountId]; [source] — the provenance code to match, e.g. `quick_setup`;
     *         [updatedAtUtcMillis] — from the injected `Clock` (TIM-001). Output: rows affected.
     */
    @Query(
        "UPDATE recurring_rule SET account_id = :accountId, " +
            "updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE profile_id = :profileId AND account_id IS NULL AND source = :source " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun attachAccountToUnattached(
        profileId: String,
        accountId: String,
        source: String,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Marks a recurring rule deleted without removing the row.
     * Result: it stops being proposed. Input: [id], [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query("UPDATE recurring_rule SET deleted_at_utc_millis = :deletedAtUtcMillis WHERE id = :id")
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Brings back a rule [softDelete] marked, exactly as it was.
     * Result: rows affected; 0 when nothing in the profile is deleted under that id.
     * Input:  [profileId]; [id]. Output: [Int]. Changelog: 2026-12-29 — Created for ADR-0094.
     */
    @Query(
        "UPDATE recurring_rule SET deleted_at_utc_millis = NULL " +
            "WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NOT NULL",
    )
    suspend fun restore(
        profileId: String,
        id: String,
    ): Int
}

/**
 * Erases one profile's rows outright — the demo wipe, and nothing else (issue 2.4; FR-ONB-004).
 *
 * Why:  **this is the one DAO in the app that hard-deletes, and that is deliberate.** Every other
 *       query here sets `deleted_at_utc_millis` instead, because a user's own row must stay
 *       recoverable and visible to a future sync. Demo rows have neither property: they were
 *       fabricated by the app, nobody can want them back, and issue 2.4's acceptance criterion is
 *       that exiting the demo leaves **no residue** — a tombstone is residue. Recorded in
 *       `docs/adr/0006-demo-mode-profile-isolation-and-hard-delete.md`.
 * What: one `DELETE` per profile-scoped table, plus the profile row itself.
 * Result: once every query here has run for a profile id, [countRowsFor] returns `0`.
 * Changelog: 2026-07-28 — Created for issue 2.4.
 *
 * **Every query is scoped by `profile_id` and takes it as a parameter** — there is no
 * "delete everything" here. That is what keeps a mistyped call survivable: the worst a bug can do is
 * erase the profile it was handed.
 *
 * **Issue 5.4 gave it a second caller, and a real profile id.** Until then the only id ever handed
 * to this DAO was the demo one, and this comment said so as part of the safety argument. That is no
 * longer true: `ArchiveRepository.import` replaces the active profile's rows, and reusing this wipe
 * is deliberate — a second "delete every table for a profile" written beside it is one that drifts
 * from it, and the table this one forgets is the residue ADR-0006 forbids *and* the row a restore
 * would silently keep. The safety now rests entirely on the parameterisation and on
 * [countRowsFor], which is what it should have rested on all along; the caller being the demo was
 * never the mechanism, only a fact about the day it was written.
 *
 * **`audit_log` is not touched.** It has no `profile_id` — the app lock gates the whole app before
 * any profile is chosen — and it is append-only by design (see [AuditLogDao]). Security events are
 * not the demo's to erase.
 */
@Dao
// One delete per profile-scoped table, which is exactly what ADR-0006 requires: a table this DAO
// cannot reach is residue the demo wipe leaves behind. The count tracks the schema.
@Suppress("TooManyFunctions")
interface DemoDao {
    /** Result: rows removed from `budget`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM budget WHERE profile_id = :profileId")
    suspend fun deleteBudgets(profileId: String): Int

    /**
     * Result: rows removed from `budget_alert`. Input: [profileId]. Output: the count.
     *
     * Added by issue 4.5, which introduced the table. Called **before** [deleteBudgets]: an alert is
     * a child of a budget, and clearing the parents first would orphan it if the caller failed in
     * between — the ordering argument [deleteTransactionSplits] makes.
     *
     */
    @Query("DELETE FROM budget_alert WHERE profile_id = :profileId")
    suspend fun deleteBudgetAlerts(profileId: String): Int

    /**
     * Result: rows removed from `insight`. Input: [profileId]. Output: the count.
     *
     * Issue 9.5: the orchestrator writes these while the user browses, so a demo exit that left
     * them behind would be exactly the residue ADR-0006 forbids. No ordering requirement — an
     * insight points at nothing by foreign key; it only names a subject.
     */
    @Query("DELETE FROM insight WHERE profile_id = :profileId")
    suspend fun deleteInsights(profileId: String): Int

    /**
     * Result: rows removed from `notification_log`. Input: [profileId]. Output: the count.
     *
     * Issue 9.6: the policy records what it sent while the user browses the demo; leaving that
     * behind would carry the demo's caps into the real profile's first day.
     */
    @Query("DELETE FROM notification_log WHERE profile_id = :profileId")
    suspend fun deleteNotificationLog(profileId: String): Int

    /**
     * Result: rows removed from `purchase_trace`. Input: [profileId]. Output: the count.
     *
     * Issue 10.1: a verdict about a sample household's money is not advice about anyone's, and
     * leaving it behind would put a stranger's purchase in the user's own history.
     */
    @Query("DELETE FROM purchase_trace WHERE profile_id = :profileId")
    suspend fun deletePurchaseTraces(profileId: String): Int

    /** Result: rows removed from `purchase_trace_gate`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM purchase_trace_gate WHERE profile_id = :profileId")
    suspend fun deletePurchaseTraceGates(profileId: String): Int

    /**
     * Result: rows removed from `wishlist_item`. Input: [profileId]. Output: the count.
     *
     * Issue 10.2: a sample household's wishes are not the user's, and a list that kept them would
     * suggest buying things nobody ever wanted.
     */
    @Query("DELETE FROM wishlist_item WHERE profile_id = :profileId")
    suspend fun deleteWishlistItems(profileId: String): Int

    /** Result: rows removed from `interview_answer`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM interview_answer WHERE profile_id = :profileId")
    suspend fun deleteInterviewAnswers(profileId: String): Int

    /** Result: rows removed from `market_close` (issue 10.7). Input: [profileId]. */
    @Query("DELETE FROM market_close WHERE profile_id = :profileId")
    suspend fun deleteMarketCloses(profileId: String): Int

    /** Result: rows removed from `vehicle_odometer` (issue 10.4). Input: [profileId]. */
    @Query("DELETE FROM vehicle_odometer WHERE profile_id = :profileId")
    suspend fun deleteVehicleOdometer(profileId: String): Int

    /** Result: rows removed from `vehicle_service` (issue 10.4). Input: [profileId]. */
    @Query("DELETE FROM vehicle_service WHERE profile_id = :profileId")
    suspend fun deleteVehicleServices(profileId: String): Int

    /** Result: rows removed from `vehicle_renewal` (issue 10.4). Input: [profileId]. */
    @Query("DELETE FROM vehicle_renewal WHERE profile_id = :profileId")
    suspend fun deleteVehicleRenewals(profileId: String): Int

    /**
     * Result: rows removed from `vehicle` (issue 10.4). Input: [profileId]. Output: the count.
     *
     * Last of the four, for the ordering argument [deleteTransactionSplits] makes: a reading, a
     * service and a renewal are all children of a vehicle.
     */
    @Query("DELETE FROM vehicle WHERE profile_id = :profileId")
    suspend fun deleteVehicles(profileId: String): Int

    /**
     * Result: rows removed from `card_alert`. Input: [profileId]. Output: the count.
     *
     * Cleared with the profile like every other claim table, and before `credit_card` for the
     * ordering argument [deleteTransactionSplits] makes: a claim is a child of a card.
     */
    @Query("DELETE FROM card_alert WHERE profile_id = :profileId")
    suspend fun deleteCardAlerts(profileId: String): Int

    /**
     * Result: rows removed from `credit_card`. Input: [profileId]. Output: the count.
     *
     * A card's terms are a child of an account, so this runs before the accounts are cleared —
     * otherwise a failure in between would leave card rows pointing at nothing, which the demo
     * residue count would then report for ever.
     */
    @Query("DELETE FROM credit_card WHERE profile_id = :profileId")
    suspend fun deleteCreditCards(profileId: String): Int

    /**
     * Result: rows removed from `loan`. Input: [profileId]. Output: the count.
     *
     * A loan's terms are a child of an account, like a card's, so this runs before the accounts are
     * cleared. No companion wipe for a schedule: none is stored (ADR-0026).
     */
    @Query("DELETE FROM loan WHERE profile_id = :profileId")
    suspend fun deleteLoans(profileId: String): Int

    /**
     * Result: rows removed from `investment_lot`. Input: [profileId]. Output: the count.
     *
     * Runs before [deleteInvestmentHoldings] for the reason [deleteBudgetAlerts] runs before its
     * budgets: lots are children, and a wipe that clears the parents first leaves rows whose
     * holding no longer exists - invisible to every screen and permanently counted by
     * [countRowsFor].
     */
    @Query("DELETE FROM investment_lot WHERE profile_id = :profileId")
    suspend fun deleteInvestmentLots(profileId: String): Int

    /**
     * Result: rows removed from `investment_holding`. Input: [profileId]. Output: the count.
     *
     * A holding is a child of an account, like a card's terms, so this runs before the accounts are
     * cleared and after [deleteInvestmentLots].
     */
    @Query("DELETE FROM investment_holding WHERE profile_id = :profileId")
    suspend fun deleteInvestmentHoldings(profileId: String): Int

    /**
     * Result: rows removed from `budget_review`. Input: [profileId]. Output: the count.
     *
     * Added by issue 4.6, which introduced the table. Unlike [deleteBudgetAlerts] there is no
     * ordering requirement against [deleteBudgets] — `budget_review` carries no `budget_id`, since
     * it claims a whole reviewed month rather than one budget (ADR-0020) — but it is still a
     * profile-scoped table the wipe must reach, per [countRowsFor].
     */
    @Query("DELETE FROM budget_review WHERE profile_id = :profileId")
    suspend fun deleteBudgetReviews(profileId: String): Int

    /**
     * Result: rows removed from `net_worth_snapshot`. Input: [profileId]. Output: the count.
     *
     * Added by issue 2.6, which introduced the table. A profile-scoped table that the wipe does not
     * reach is exactly the residue ADR-0006 forbids — and [countRowsFor] below now counts it, so
     * forgetting this would have reddened the residue test rather than shipping quietly.
     */
    @Query("DELETE FROM net_worth_snapshot WHERE profile_id = :profileId")
    suspend fun deleteNetWorthSnapshots(profileId: String): Int

    /** Result: rows removed from `recurring_rule`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM recurring_rule WHERE profile_id = :profileId")
    suspend fun deleteRecurringRules(profileId: String): Int

    /**
     * Result: rows removed from `transaction_splits`. Input: [profileId]. Output: the count.
     *
     * Added by issue 3.3, which introduced the table. Called **before** [deleteTransactions]: the
     * lines are children, and clearing the parents first would leave them orphaned if the caller
     * failed in between — the same ordering argument [deleteProfile] makes for going last.
     */
    @Query("DELETE FROM transaction_splits WHERE profile_id = :profileId")
    suspend fun deleteTransactionSplits(profileId: String): Int

    /**
     * Result: rows removed from `transaction_tags`. Input: [profileId]. Output: the count.
     *
     * Added by issue 3.6, which introduced the table. Called **before** [deleteTransactions] and
     * [deleteTags], for the ordering reason [deleteTransactionSplits] gives: a link outlives neither
     * of the rows it joins.
     */
    @Query("DELETE FROM transaction_tags WHERE profile_id = :profileId")
    suspend fun deleteTransactionTags(profileId: String): Int

    /**
     * Removes the demo's attachment rows (issue 3.8; ADR-0006).
     * Why:    a table the demo wipe cannot reach is residue, and this one is the worst kind — a
     *         receipt row surviving a wipe would point at a blob the erase also has to remove.
     *         **Deleting the ciphertext is the repository's job, not this query's**: a DAO cannot
     *         touch the filesystem, so the wipe reads the file names first and erases them itself.
     * Result: rows removed from `attachments`. Input: [profileId]. Output: the count.
     */
    @Query("DELETE FROM attachments WHERE profile_id = :profileId")
    suspend fun deleteAttachments(profileId: String): Int

    /**
     * Lists the blob file names the wipe still has to erase (issue 3.8).
     * Why:    read **before** [deleteAttachments], because after it there is nothing left to say
     *         which files on disk belonged to this profile — and an orphaned ciphertext blob is data
     *         a "delete everything" did not delete (P-01). Includes tombstoned rows: a row whose
     *         blob failed to erase earlier is exactly the one this must catch.
     * Result: the file names. Input: [profileId]. Output: `List<String>`.
     */
    @Query("SELECT file_name FROM attachments WHERE profile_id = :profileId")
    suspend fun attachmentFileNames(profileId: String): List<String>

    /**
     * Result: rows removed from `goal_contribution`. Input: [profileId]. Output: the count.
     *
     * Issue 7.4: called **before** [deleteGoals] and [deleteTransactions], because it is the child
     * of both — the ordering [deleteProfile] documents, applied one level down.
     */
    @Query("DELETE FROM goal_contribution WHERE profile_id = :profileId")
    suspend fun deleteGoalContributions(profileId: String): Int

    /** Result: rows removed from `goal_funding_account`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM goal_funding_account WHERE profile_id = :profileId")
    suspend fun deleteGoalFundingAccounts(profileId: String): Int

    /**
     * Result: rows removed from `goal`. Input: [profileId]. Output: the count.
     *
     * **Issue 7.1 shipped `goal` without this**, and without a term in [countRowsFor], so exiting
     * the demo left every demo goal behind under a profile that no longer existed — the residue
     * ADR-0006 exists to prevent, invisible because the assertion that would have caught it was
     * itself missing the table. Added in issue 7.4, alongside the two tables that hang off it.
     */
    @Query("DELETE FROM goal WHERE profile_id = :profileId")
    suspend fun deleteGoals(profileId: String): Int

    /** Result: rows removed from `tags`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM tags WHERE profile_id = :profileId")
    suspend fun deleteTags(profileId: String): Int

    /** Result: rows removed from `transactions`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM transactions WHERE profile_id = :profileId")
    suspend fun deleteTransactions(profileId: String): Int

    /** Result: rows removed from `category`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM category WHERE profile_id = :profileId")
    suspend fun deleteCategories(profileId: String): Int

    /** Result: rows removed from `account`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM account WHERE profile_id = :profileId")
    suspend fun deleteAccounts(profileId: String): Int

    /**
     * Result: rows removed from `sms_draft`. Input: [profileId]. Output: the count.
     *
     * Issue 3.9: **not written by `enter()`**, but produced while the user browses — the daily scan
     * writes drafts against whichever profile is active, so a demo session on a phone whose owner
     * opted in accumulates inferences drawn from their *real* inbox under the demo profile. A
     * profile-scoped table the wipe does not reach is the residue ADR-0006 forbids, and this one
     * would be residue about the user's spending.
     *
     * **All statuses, not just pending.** `SmsRepository.onConsentRevoked` keeps accepted and
     * dismissed rows because they are decisions the user made; the demo wipe keeps nothing, because
     * the profile they belonged to is being destroyed.
     */
    @Query("DELETE FROM sms_draft WHERE profile_id = :profileId")
    suspend fun deleteSmsDrafts(profileId: String): Int

    /**
     * Result: rows removed from `chat_message`. Input: [profileId]. Output: the count.
     *
     * **Issue 10.5 shipped `chat_message` without this, and `WipeCoverageTest` found it.** Every
     * question the user asked the assistant — and every answer, which quotes their own figures —
     * survived both the demo exit and a restore. On a restore that is a stranger's conversation
     * left under the restored profile; on a demo exit it is advice about a sample household kept
     * as if it were the user's. CHT-004's delete is a real delete, so this one is too.
     */
    @Query("DELETE FROM chat_message WHERE profile_id = :profileId")
    suspend fun deleteChatMessages(profileId: String): Int

    /**
     * Result: rows removed from `appliance_service`. Input: [profileId]. Output: the count.
     *
     * Issue 13.2 shipped the three `appliance*` tables without any of these three queries. Run
     * **before** [deleteAppliances], like every other child here — a failure in between would
     * otherwise leave service rows pointing at an appliance that no longer exists, which the
     * residue count would then report for ever.
     */
    @Query("DELETE FROM appliance_service WHERE profile_id = :profileId")
    suspend fun deleteApplianceServices(profileId: String): Int

    /** Result: rows removed from `appliance_consumable`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM appliance_consumable WHERE profile_id = :profileId")
    suspend fun deleteApplianceConsumables(profileId: String): Int

    /** Result: rows removed from `yearly_renewal` (ADR-0090). Input: [profileId]. Output: the count. */
    @Query("DELETE FROM yearly_renewal WHERE profile_id = :profileId")
    suspend fun deleteYearlyRenewals(profileId: String): Int

    /** Result: rows removed from `appliance`. Input: [profileId]. Output: the count. */
    @Query("DELETE FROM appliance WHERE profile_id = :profileId")
    suspend fun deleteAppliances(profileId: String): Int

    /**
     * Result: rows removed from `import_batches`. Input: [profileId]. Output: the count.
     *
     * Run **after** [deleteTransactions] (ADR-0078): the transactions are what point at a batch, so
     * clearing the batches first would leave rows naming provenance that no longer exists — the
     * dangling pointer `TransactionRepository` refuses to create on the way in.
     */
    @Query("DELETE FROM import_batches WHERE profile_id = :profileId")
    suspend fun deleteImportBatches(profileId: String): Int

    /**
     * Removes the profile row itself.
     * Why:    called **last**, after everything scoped to it — deleting the parent first would leave
     *         orphans behind if the caller failed mid-way, which is exactly the residue this exists
     *         to prevent.
     * Result: rows removed from `profile`. Input: [profileId]. Output: the count.
     */
    @Query("DELETE FROM profile WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String): Int

    /**
     * Counts every row still carrying a profile id, across every table above.
     * Why:    "no residue" has to be *assertable*, not asserted table by table in a test that a new
     *         table would silently fall out of. This is the one query that answers it, and adding a
     *         profile-scoped table means adding a term here — which the reviewer will see.
     *         Deliberately **not** filtered by `deleted_at_utc_millis`: a soft-deleted row is
     *         precisely the residue being looked for, so it must count.
     * Result: `0` once the profile has been erased.
     * Input:  [profileId]. Output: the total row count across every profile-scoped table.
     *
     * Issue 7.4 added the last five. `goal`, `investment_holding` and `investment_lot` had been
     * absent since 7.1 and 6.3 — the demo wipe left all three behind, and this query said the
     * profile was clean. A count that omits a table is not a weaker assertion; it is a false one.
     */
    @Query(
        "SELECT (SELECT COUNT(*) FROM profile WHERE id = :profileId) + " +
            "(SELECT COUNT(*) FROM account WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM transactions WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM transaction_splits WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM transaction_tags WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM attachments WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM tags WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM category WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM budget WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM budget_alert WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM budget_review WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM recurring_rule WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM net_worth_snapshot WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM sms_draft WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM credit_card WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM card_alert WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM loan WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM investment_holding WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM investment_lot WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM goal WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM goal_contribution WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM goal_funding_account WHERE profile_id = :profileId) + " +
            // Issue 9.5: the orchestrator's feed is profile-scoped residue like every other claim
            // table, so it is counted here or the wipe could miss it and no test would say so.
            "(SELECT COUNT(*) FROM insight WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM notification_log WHERE profile_id = :profileId) + " +
            // Issue 10.4 found the next four absent: 10.1's kept verdicts and 10.2's buy list were
            // written while browsing the demo and never counted, so the wipe could leave them and
            // this query would still call the profile clean — the exact false assertion the note
            // above describes, made again by the two issues that came after it.
            "(SELECT COUNT(*) FROM purchase_trace WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM purchase_trace_gate WHERE trace_id IN " +
            "(SELECT id FROM purchase_trace WHERE profile_id = :profileId)) + " +
            "(SELECT COUNT(*) FROM wishlist_item WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM interview_answer WHERE profile_id = :profileId) + " +
            // Issue 10.4's own four.
            "(SELECT COUNT(*) FROM vehicle WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM vehicle_odometer WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM vehicle_service WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM vehicle_renewal WHERE profile_id = :profileId) + " +
            // Issue 10.7's own.
            "(SELECT COUNT(*) FROM market_close WHERE profile_id = :profileId) + " +
            // `WipeCoverageTest`'s own four, absent since 10.5 and 13.2 — the third time this
            // query has been found short, and the first time a test rather than a person found
            // it. Plus `import_batches` (ADR-0078), added under that test.
            "(SELECT COUNT(*) FROM chat_message WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM appliance WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM appliance_service WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM appliance_consumable WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM yearly_renewal WHERE profile_id = :profileId) + " +
            "(SELECT COUNT(*) FROM import_batches WHERE profile_id = :profileId)",
    )
    suspend fun countRowsFor(profileId: String): Int
}

/**
 * Reads and restores every row of a profile, for §5.10's archive (issue 5.4).
 *
 * Why:  the reads that already exist cannot be reused for this, and the reason matters. They are
 *       `Flow`s that filter tombstones (`deleted_at_utc_millis IS NULL`), because a screen must not
 *       show a deleted row. An archive must carry it: a soft-deleted transaction that came back to
 *       life on import would be a deletion the user made and the app quietly undid. So these are
 *       one-shot, unfiltered, and ordered by primary key so two exports of unchanged data are
 *       byte-identical (P-08).
 * What: one `SELECT *` and one `@Insert(REPLACE)` per profile-scoped table — the read mirror of
 *       [DemoDao]'s deletes, plus the writes that put them back.
 * Result: `ArchiveRepository` can dump and restore a profile without touching a DAO of its own.
 *
 * **The inserts live here rather than reusing each table's own DAO, deliberately.** Those fourteen
 * `upsertAll`s disagree about conflict strategy — `BudgetAlertDao` and `BudgetReviewDao` use
 * `IGNORE`, correctly, because their rows are once-per-band and once-per-month *claims*. A restore
 * that went through them would silently drop rows whenever a claim already existed, which is
 * exactly the data loss an archive exists to prevent. Here every write is `REPLACE`, which is the
 * right rule for restoring into a profile the import has just wiped.
 * Changelog: 2026-08-16 — Created for issue 5.4.
 *
 * **`audit_log` is absent, and the schema forces it**: that table has no `profile_id` to scope by.
 * See [com.aicfo.core.database.entity.AuditLogEntity] and ADR-0023.
 *
 * **A table missing from here is user data silently dropped from every export**, which is why the
 * count tracks the schema exactly as [DemoDao]'s does — and why `ArchiveRoundTripTest` seeds every
 * table rather than the interesting ones.
 */
@Dao
// One read per profile-scoped table. The count is the schema's, not a design choice (as DemoDao).
@Suppress("TooManyFunctions")
interface ArchiveDao {
    /** Result: the profile row itself. Input: [profileId]. Output: 0 or 1 rows. */
    @Query("SELECT * FROM profile WHERE id = :profileId")
    suspend fun profiles(profileId: String): List<ProfileEntity>

    /** Result: every account, tombstones included. Input: [profileId]. */
    @Query("SELECT * FROM account WHERE profile_id = :profileId ORDER BY id")
    suspend fun accounts(profileId: String): List<AccountEntity>

    /** Result: every transaction, tombstones and future-dated rows included. Input: [profileId]. */
    @Query("SELECT * FROM transactions WHERE profile_id = :profileId ORDER BY id")
    suspend fun transactions(profileId: String): List<TransactionEntity>

    /** Result: every split line (ADR-0009). Input: [profileId]. */
    @Query("SELECT * FROM transaction_splits WHERE profile_id = :profileId ORDER BY id")
    suspend fun transactionSplits(profileId: String): List<TransactionSplitEntity>

    /** Result: every tag. Input: [profileId]. */
    @Query("SELECT * FROM tags WHERE profile_id = :profileId ORDER BY id")
    suspend fun tags(profileId: String): List<TagEntity>

    /**
     * Result: every transaction↔tag link. Input: [profileId].
     * Ordered by both halves of the composite key — the table has no single id column.
     */
    @Query("SELECT * FROM transaction_tags WHERE profile_id = :profileId ORDER BY transaction_id, tag_id")
    suspend fun transactionTags(profileId: String): List<TransactionTagEntity>

    /** Result: the whole category taxonomy, including the user's edits. Input: [profileId]. */
    @Query("SELECT * FROM category WHERE profile_id = :profileId ORDER BY id")
    suspend fun categories(profileId: String): List<CategoryEntity>

    /** Result: every budget, nature-level and per-category. Input: [profileId]. */
    @Query("SELECT * FROM budget WHERE profile_id = :profileId ORDER BY id")
    suspend fun budgets(profileId: String): List<BudgetEntity>

    /** Result: every alert already sent, so a restore does not re-notify (FR-BUD-004). Input: [profileId]. */
    @Query("SELECT * FROM budget_alert WHERE profile_id = :profileId ORDER BY id")
    suspend fun budgetAlerts(profileId: String): List<BudgetAlertEntity>

    /** Result: every month-end review claim (ADR-0020). Input: [profileId]. */
    @Query("SELECT * FROM budget_review WHERE profile_id = :profileId ORDER BY id")
    suspend fun budgetReviews(profileId: String): List<BudgetReviewEntity>

    /** Result: every card's terms, tombstones included (FR-ACC-002). Input: [profileId]. */
    @Query("SELECT * FROM credit_card WHERE profile_id = :profileId ORDER BY account_id")
    suspend fun creditCards(profileId: String): List<CreditCardEntity>

    /** Result: every card alert already sent, so a restore does not re-notify. Input: [profileId]. */
    @Query("SELECT * FROM card_alert WHERE profile_id = :profileId ORDER BY id")
    suspend fun cardAlerts(profileId: String): List<CardAlertEntity>

    /**
     * Result: every loan's terms, tombstones included (FR-ACC-003). Input: [profileId].
     *
     * Five columns and no schedule — the rows are derived from them on read (ADR-0026), so an
     * archive that carried a schedule would be carrying a cache of its own contents.
     */
    @Query("SELECT * FROM loan WHERE profile_id = :profileId ORDER BY account_id")
    suspend fun loans(profileId: String): List<LoanEntity>

    /**
     * Result: every holding, tombstones included (§11). Input: [profileId].
     *
     * No quantity or value column to carry: both are sums of the lots exported beside them, so an
     * archive holding either would be carrying a cache of its own contents.
     */
    @Query("SELECT * FROM investment_holding WHERE profile_id = :profileId ORDER BY id")
    suspend fun investmentHoldings(profileId: String): List<InvestmentHoldingEntity>

    /** Result: every lot, tombstones included - the flows XIRR needs (§11). Input: [profileId]. */
    @Query("SELECT * FROM investment_lot WHERE profile_id = :profileId ORDER BY id")
    suspend fun investmentLots(profileId: String): List<InvestmentLotEntity>

    /**
     * Result: every goal, tombstones included (§15). Input: [profileId].
     *
     * **Missing until issue 7.4.** `goal` shipped in 7.1 and was never added here, so every export
     * taken between 7.1 and 7.4 silently dropped the user's goals — the exact failure this class's
     * own KDoc warns about, in the table added two issues after the warning was written.
     */
    @Query("SELECT * FROM goal WHERE profile_id = :profileId ORDER BY id")
    suspend fun goals(profileId: String): List<GoalEntity>

    /** Result: every goal-to-transaction link, tombstones included (FR-GOAL-004). Input: [profileId]. */
    @Query("SELECT * FROM goal_contribution WHERE profile_id = :profileId ORDER BY id")
    suspend fun goalContributions(profileId: String): List<GoalContributionEntity>

    /** Result: every dedicated funding account, tombstones included (FR-GOAL-002). Input: [profileId]. */
    @Query("SELECT * FROM goal_funding_account WHERE profile_id = :profileId ORDER BY id")
    suspend fun goalFundingAccounts(profileId: String): List<GoalFundingAccountEntity>

    /**
     * Result: every insight the orchestrator has raised, whatever the user said about it — the
     *   status and its suppression are what a restore has to bring back, or a dismissal would be
     *   undone by a backup (issue 9.5). Input: [profileId].
     */
    @Query("SELECT * FROM insight WHERE profile_id = :profileId ORDER BY id")
    suspend fun insights(profileId: String): List<InsightEntity>

    /**
     * Result: every notification decision, so a restore keeps the caps and the never-twice rule —
     *   otherwise a restored phone would re-send every alert it had already sent (issue 9.6).
     *   Input: [profileId].
     */
    @Query("SELECT * FROM notification_log WHERE profile_id = :profileId ORDER BY id")
    suspend fun notificationLog(profileId: String): List<NotificationLogEntity>

    /**
     * Result: every kept Purchase Advisor verdict, so a restored phone can still show why a past
     *   decision was made (issue 10.1; §13.2, AI-ARC-006). Input: [profileId].
     */
    @Query("SELECT * FROM purchase_trace WHERE profile_id = :profileId ORDER BY id")
    suspend fun purchaseTraces(profileId: String): List<PurchaseTraceEntity>

    /** Result: the gate tables behind those verdicts (issue 10.1). Input: [profileId]. */
    @Query("SELECT * FROM purchase_trace_gate WHERE profile_id = :profileId ORDER BY id")
    suspend fun purchaseTraceGates(profileId: String): List<PurchaseTraceGateEntity>

    /** Result: the buy list, so a restored phone still has the wishes (issue 10.2). Input: [profileId]. */
    @Query("SELECT * FROM wishlist_item WHERE profile_id = :profileId ORDER BY id")
    suspend fun wishlistItems(profileId: String): List<WishlistItemEntity>

    /** Result: the answers behind those wishes — §13.3's "answers are stored, not wasted". */
    @Query("SELECT * FROM interview_answer WHERE profile_id = :profileId ORDER BY id")
    suspend fun interviewAnswers(profileId: String): List<InterviewAnswerEntity>

    /** Result: the vehicles (issue 10.4). Input: [profileId]. */
    @Query("SELECT * FROM vehicle WHERE profile_id = :profileId ORDER BY id")
    suspend fun vehicles(profileId: String): List<VehicleEntity>

    /** Result: every odometer reading — the history a prediction is made of. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_odometer WHERE profile_id = :profileId ORDER BY id")
    suspend fun vehicleOdometer(profileId: String): List<VehicleOdometerEntity>

    /** Result: every service the household paid for. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_service WHERE profile_id = :profileId ORDER BY id")
    suspend fun vehicleServices(profileId: String): List<VehicleServiceEntity>

    /** Result: every renewal row, with what it last cost. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_renewal WHERE profile_id = :profileId ORDER BY id")
    suspend fun vehicleRenewals(profileId: String): List<VehicleRenewalEntity>

    /**
     * Result: every cached close (issue 10.7). Input: [profileId].
     *
     * Carried by the archive deliberately: the series **is** AI-MKT's input, and a restored phone
     * that lost it would go back to "not enough history" for months.
     */
    @Query("SELECT * FROM market_close WHERE profile_id = :profileId ORDER BY id")
    suspend fun marketCloses(profileId: String): List<MarketCloseEntity>

    /** Result: every recurring rule, confirmed and dismissed alike (FR-TXN-006). Input: [profileId]. */
    @Query("SELECT * FROM recurring_rule WHERE profile_id = :profileId ORDER BY id")
    suspend fun recurringRules(profileId: String): List<RecurringRuleEntity>

    /** Result: the whole net-worth series (FR-ACC-005, issue 6.6's chart). Input: [profileId]. */
    @Query("SELECT * FROM net_worth_snapshot WHERE profile_id = :profileId ORDER BY id")
    suspend fun netWorthSnapshots(profileId: String): List<NetWorthSnapshotEntity>

    /**
     * Result: the attachment **rows**, never the images. Input: [profileId].
     *
     * The blobs stay on the device: a plaintext archive that carried decrypted receipts would take
     * them wherever the user sends the file (ADR-0023, P-01). The row keeps `file_name`, so an
     * archive imported on the same device still finds its images.
     */

    @Query("SELECT * FROM attachments WHERE profile_id = :profileId ORDER BY id")
    suspend fun attachments(profileId: String): List<AttachmentEntity>

    /**
     * Result: the one household [profileId] belongs to (issue 13.1; ADR-0069).
     *
     * Scoped *through* the profile rather than by a `profile_id` column, because `household` has
     * none — it is the row above the profile. So this selects the household the profile points at,
     * which keeps the export per-profile even for a table that is not profile-scoped.
     * Input:  [profileId]. Output: at most one row.
     */
    @Query(
        "SELECT * FROM household WHERE id = " +
            "(SELECT household_id FROM profile WHERE id = :profileId) ORDER BY id",
    )
    suspend fun households(profileId: String): List<HouseholdEntity>

    /** Result: every appliance (issue 13.2; §12). Input: [profileId]. */
    @Query("SELECT * FROM appliance WHERE profile_id = :profileId ORDER BY id")
    suspend fun appliances(profileId: String): List<ApplianceEntity>

    /** Result: every appliance service visit. Input: [profileId]. */
    @Query("SELECT * FROM appliance_service WHERE profile_id = :profileId ORDER BY id")
    suspend fun applianceServices(profileId: String): List<ApplianceServiceEntity>

    /** Result: every consumable replacement. Input: [profileId]. */
    @Query("SELECT * FROM appliance_consumable WHERE profile_id = :profileId ORDER BY id")
    suspend fun applianceConsumables(profileId: String): List<ApplianceConsumableEntity>

    /** Result: every yearly renewal (ADR-0090). Input: [profileId]. */
    @Query("SELECT * FROM yearly_renewal WHERE profile_id = :profileId ORDER BY id")
    suspend fun yearlyRenewals(profileId: String): List<YearlyRenewalEntity>

    /**
     * Result: every import batch (schema 33; ADR-0078). Input: [profileId].
     *
     * In the archive because `transactions.import_batch_id` is: restoring the rows without their
     * batches would leave every imported transaction pointing at provenance that no longer exists,
     * which is the dangling state the write path refuses to create.
     */
    @Query("SELECT * FROM import_batches WHERE profile_id = :profileId ORDER BY id")
    suspend fun importBatches(profileId: String): List<ImportBatchEntity>

    /** Result: every SMS draft, in whatever state the user left it (§18, §23). Input: [profileId]. */
    @Query("SELECT * FROM sms_draft WHERE profile_id = :profileId ORDER BY id")
    suspend fun smsDrafts(profileId: String): List<SmsDraftEntity>

    // --- restore: one write per table, REPLACE, into a profile the import has just wiped --------

    /**
     * Result: the household row is present (issue 13.1). Input: [rows]. Output: none (suspends).
     *
     * Written before the profiles, because the profile points at it.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHouseholds(rows: List<HouseholdEntity>)

    /** Result: the profile row is present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(rows: List<ProfileEntity>)

    /** Result: the accounts are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(rows: List<AccountEntity>)

    /** Result: the appliances are present (issue 13.2). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppliances(rows: List<ApplianceEntity>)

    /** Result: the appliance service history is present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApplianceServices(rows: List<ApplianceServiceEntity>)

    /** Result: the consumable replacements are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApplianceConsumables(rows: List<ApplianceConsumableEntity>)

    /** Result: the yearly renewals are present (ADR-0090). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertYearlyRenewals(rows: List<YearlyRenewalEntity>)

    /**
     * Result: the import batches are present (schema 33; ADR-0078). Input: [rows]. Output: none.
     *
     * Restored **before** the transactions that name them, on the parents-before-children rule the
     * rest of this restore follows.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImportBatches(rows: List<ImportBatchEntity>)

    /** Result: the taxonomy is present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(rows: List<CategoryEntity>)

    /** Result: the ledger is present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(rows: List<TransactionEntity>)

    /** Result: the split lines are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionSplits(rows: List<TransactionSplitEntity>)

    /** Result: the tags are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(rows: List<TagEntity>)

    /** Result: the tag links are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionTags(rows: List<TransactionTagEntity>)

    /** Result: the budgets are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(rows: List<BudgetEntity>)

    /**
     * Result: the alert claims are present. Input: [rows]. Output: none (suspends).
     * REPLACE, unlike `BudgetAlertDao`'s IGNORE — see this interface's doc comment for why a
     * restore must not go through the claim-shaped writer.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetAlerts(rows: List<BudgetAlertEntity>)

    /** Result: the month-end review claims are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetReviews(rows: List<BudgetReviewEntity>)

    /** Result: the cards' terms are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditCards(rows: List<CreditCardEntity>)

    /** Result: the loans' terms are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoans(rows: List<LoanEntity>)

    /** Result: the holdings are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestmentHoldings(rows: List<InvestmentHoldingEntity>)

    /** Result: the lots are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestmentLots(rows: List<InvestmentLotEntity>)

    /** Result: the goals are present (§15). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(rows: List<GoalEntity>)

    /** Result: the goal-to-transaction links are present (FR-GOAL-004). Input: [rows]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalContributions(rows: List<GoalContributionEntity>)

    /** Result: the dedicated funding accounts are present (FR-GOAL-002). Input: [rows]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalFundingAccounts(rows: List<GoalFundingAccountEntity>)

    /**
     * Result: the insight feed, with each card's verdict, is present. Input: [rows]. Output: none.
     *
     * Restored like any other row (issue 9.5): the cards themselves would be recomputed within a
     * day, but what the user *said* about them would not be, and that is the part worth carrying.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInsights(rows: List<InsightEntity>)

    /** Result: the notification record is present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotificationLog(rows: List<NotificationLogEntity>)

    /** Result: the kept verdicts are present (issue 10.1). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseTraces(rows: List<PurchaseTraceEntity>)

    /** Result: their gate tables are present (issue 10.1). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseTraceGates(rows: List<PurchaseTraceGateEntity>)

    /** Result: the buy list is present (issue 10.2). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItems(rows: List<WishlistItemEntity>)

    /** Result: the stored answers are present (issue 10.2). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterviewAnswers(rows: List<InterviewAnswerEntity>)

    /** Result: the vehicles are present (issue 10.4). Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicles(rows: List<VehicleEntity>)

    /** Result: every odometer reading is present (issue 10.4). Input: [rows]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicleOdometer(rows: List<VehicleOdometerEntity>)

    /** Result: every service is present (issue 10.4). Input: [rows]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicleServices(rows: List<VehicleServiceEntity>)

    /** Result: every renewal row is present (issue 10.4). Input: [rows]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicleRenewals(rows: List<VehicleRenewalEntity>)

    /** Result: the cached closes are present (issue 10.7). Input: [rows]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketCloses(rows: List<MarketCloseEntity>)

    /**
     * Result: the card alerts already sent are present. Input: [rows]. Output: none (suspends).
     *
     * REPLACE, unlike `CardAlertDao`'s IGNORE — a restore is not a claim, and going through the
     * claim-shaped writer would silently drop every row whose key already existed.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardAlerts(rows: List<CardAlertEntity>)

    /** Result: the recurring rules are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringRules(rows: List<RecurringRuleEntity>)

    /** Result: the net-worth series is present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetWorthSnapshots(rows: List<NetWorthSnapshotEntity>)

    /**
     * Result: the attachment rows are present. Input: [rows]. Output: none (suspends).
     * The rows only — the archive never carried the images (ADR-0023), so a restore on another
     * device leaves `file_name` pointing at a blob that is not there. `AttachmentDao`'s reads
     * already tolerate a missing file; the transaction keeps its record of having had a receipt.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(rows: List<AttachmentEntity>)

    /** Result: the SMS drafts are present. Input: [rows]. Output: none (suspends). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsDrafts(rows: List<SmsDraftEntity>)
}

/**
 * Reads and writes the daily net-worth snapshots (issue 2.6; FR-ACC-005).
 *
 * Why:  the whole table exists so history cannot drift, and two queries here carry that. [upsertAll]
 *       relies on a **derived** id, so the daily job is idempotent by construction rather than by
 *       remembering to check first. And [findLatestAsOfDate] is what makes the backfill possible:
 *       "which day did we last record?" is the only state the job needs, and asking SQL for it beats
 *       keeping a cursor somewhere that could disagree with the rows.
 * Result: an exact, reproducible series for issue 6.6's trend chart to read.
 * Changelog: 2026-08-01 — Created for issue 2.6.
 */
@Dao
interface NetWorthSnapshotDao {
    /**
     * Inserts snapshots, replacing any for the same day.
     * Why:    REPLACE on a derived id (`<profile>:networth:<date>`) is what makes running the job
     *         twice in a day update one row rather than leave two figures for one date — the same
     *         mechanism `BudgetDao.upsertAll` uses. A backfill writes several days at once, so this
     *         takes a list and the caller wraps it in one transaction.
     * Result: the rows are present afterwards. Input: [snapshots]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(snapshots: List<NetWorthSnapshotEntity>)

    /**
     * Observes a profile's most recent snapshot.
     * Why:    the dashboard shows one figure — the latest — and a `Flow` so it updates when tonight's
     *         job lands without the screen polling.
     * Result: emits the newest row, or `null` when the profile has none yet. **`null` is a real
     *         state**: a user who has just onboarded has no snapshot, and the screen must render
     *         that as "not computed yet" rather than as ₹0 (P-03).
     * Input:  [profileId]. Output: `Flow<NetWorthSnapshotEntity?>`.
     */
    @Query(
        "SELECT * FROM net_worth_snapshot WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY as_of_iso_date DESC LIMIT 1",
    )
    fun observeLatest(profileId: String): Flow<NetWorthSnapshotEntity?>

    /**
     * The newest day this profile has a snapshot for.
     * Why:    the backfill's only input. Returning the **date** rather than the row keeps the job
     *         from accidentally reusing a stale figure instead of recomputing.
     * Result: an ISO `yyyy-MM-dd`, or `null` when there are none — which the job reads as "first
     *         ever run", and writes today only rather than inventing a history (P-03).
     * Input:  [profileId]. Output: `String?`.
     */
    @Query(
        "SELECT MAX(as_of_iso_date) FROM net_worth_snapshot " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL",
    )
    suspend fun findLatestAsOfDate(profileId: String): String?

    /**
     * Fetches one day's snapshot.
     * Result: the row, or `null`. Input: [profileId], [asOfIsoDate]. Output: `NetWorthSnapshotEntity?`.
     */
    @Query(
        "SELECT * FROM net_worth_snapshot WHERE profile_id = :profileId " +
            "AND as_of_iso_date = :asOfIsoDate AND deleted_at_utc_millis IS NULL",
    )
    suspend fun findForDate(
        profileId: String,
        asOfIsoDate: String,
    ): NetWorthSnapshotEntity?

    /**
     * The earliest stored day whose figure a later write has invalidated (ADR-0012).
     *
     * Why:    a snapshot is frozen on purpose — a *trend* must not move under the user (FR-ACC-005),
     *         and `snapshotUpToToday` therefore never rewrites a day it has already recorded. That
     *         is right for the ordinary case and wrong for exactly one: a transaction **booked into
     *         a day that has already been snapshotted**. Back-dating a receipt, or deleting an old
     *         row, changes what those days were worth, and without this nothing would ever correct
     *         them.
     *
     *         **The staleness is derived, not tracked.** No flag, no queue, no "dirty" column a
     *         write path could forget to set: a stored day is wrong iff some transaction booked on or
     *         before it was written or removed *after* that day's figure was computed. Both halves
     *         are needed — `updated_at` catches a row created or edited, and `deleted_at` catches one
     *         removed, because `softDelete` deliberately does not touch `updated_at`. Tombstoned rows
     *         are therefore **not** filtered out here, unlike every other query in this file: a
     *         deleted transaction is precisely the change being looked for.
     *
     *         **A row older than its account's stated balance reaches backwards** (ADR-0092). The
     *         stated amount is fixed, so such a row changes what the account held *before* it.
     * Result: the earliest affected `as_of_iso_date`, or `null` when the stored history is correct —
     *         which is the normal answer, and the one this returns on almost every run.
     * Input:  [profileId]. Output: `String?` — ISO `yyyy-MM-dd` (TIM-002).
     */
    @Query(
        "SELECT MIN(s.as_of_iso_date) FROM net_worth_snapshot s " +
            "JOIN transactions t ON t.profile_id = s.profile_id " +
            "LEFT JOIN account a ON a.id = t.account_id " +
            "WHERE (t.booked_on_iso_date <= s.as_of_iso_date " +
            "OR t.booked_on_iso_date < a.balance_stated_on_iso_date) " +
            "AND s.profile_id = :profileId AND s.deleted_at_utc_millis IS NULL " +
            "AND (t.updated_at_utc_millis > s.computed_at_utc_millis " +
            "OR t.deleted_at_utc_millis > s.computed_at_utc_millis)",
    )
    suspend fun findEarliestStaleDay(profileId: String): String?
}

/**
 * Appends and reads security events (issue 2.2; §21.6, ARC-005).
 *
 * Append-only by design: there is no update and no delete. A security log a caller can rewrite is
 * not evidence of anything, and rows leave only when the whole database does (erase-all, SEC-006).
 */
@Dao
interface AuditLogDao {
    /**
     * Appends one event.
     * Why:    `@Insert` with no conflict strategy — every event is a new row. `REPLACE` would let a
     *         supplied id overwrite an earlier event, which is the one thing an append-only log
     *         must not permit.
     * Result: the row is present afterwards. Input: [event]. Output: none (suspends).
     */
    @Insert
    suspend fun append(event: AuditLogEntity)

    /**
     * Observes the most recent events, newest first.
     * Why:    a Flow so a future security screen (issue 11.3) re-renders as events arrive. Bounded
     *         by [limit] because this table only grows, and no screen wants every row.
     * Result: emits on every append.
     * Input:  [limit] — how many rows at most. Output: `Flow<List<AuditLogEntity>>`.
     */
    @Query("SELECT * FROM audit_log ORDER BY occurred_at_utc_millis DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<AuditLogEntity>>

    /**
     * Counts events of one kind since an instant.
     * Why:    the question a security review actually asks — "how many failed unlocks this week?" —
     *         answered in SQL rather than by pulling every row into memory.
     * Result: the count, 0 when there are none.
     * Input:  [event] — an `AuditEvent` constant name; [sinceUtcMillis] — inclusive lower bound.
     * Output: `Int`.
     */
    @Query(
        "SELECT COUNT(*) FROM audit_log WHERE event = :event " +
            "AND occurred_at_utc_millis >= :sinceUtcMillis",
    )
    suspend fun countSince(
        event: String,
        sinceUtcMillis: Long,
    ): Int
}

/**
 * Reads and writes the files linked to a transaction (issue 3.8; FR-OCR-005).
 *
 * Why:  four queries, and the shape of two of them is the requirement. [softDelete] tombstones the
 *       row while the caller erases the blob, which together are FR-OCR-005's "delete image while
 *       keeping the transaction" — the transaction is never touched. And [findById] exists **without
 *       a soft-delete filter**, because erasing a blob needs the file name of a row that may already
 *       be tombstoned; every other read here filters, as §20 requires.
 * Result: the receipt a transaction carries, and the ability to lose it on purpose.
 * Changelog: 2026-08-06 — Created for issue 3.8.
 */
@Dao
interface AttachmentDao {
    /**
     * Inserts an attachment, replacing any with the same id.
     * Why:    REPLACE with a **derived** id, the mechanism `netWorthSnapshotId` and `recurringRuleId`
     *         already use: re-scanning the same receipt onto the same transaction updates one row
     *         rather than accumulating a second pointing at an orphaned blob.
     * Result: the row is present. Input: [attachment]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attachment: AttachmentEntity)

    /**
     * Observes the live attachments on one transaction.
     * Result: emits on every change; empty when the image was deleted or never existed — both real
     *         answers rather than errors.
     * Input:  [transactionId]. Output: `Flow<List<AttachmentEntity>>`, oldest first.
     */
    @Query(
        "SELECT * FROM attachments WHERE transaction_id = :transactionId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis",
    )
    fun observeForTransaction(transactionId: String): Flow<List<AttachmentEntity>>

    /**
     * Finds one attachment by id, **tombstoned or not**.
     * Why:    the one query here that does not filter `deleted_at_utc_millis`, deliberately. Erasing
     *         a blob needs its file name, and a caller retrying a failed erase would otherwise be
     *         unable to find the row it is trying to finish deleting — leaving ciphertext on disk
     *         with nothing pointing at it, which is the opposite of what FR-OCR-005 asks for.
     * Result: the row, or `null`. Input: [id]. Output: `AttachmentEntity?`.
     */
    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun findById(id: String): AttachmentEntity?

    /**
     * Tombstones one attachment (FR-OCR-005).
     * Why:    the transaction is untouched — that is the requirement's whole second half. The blob
     *         itself is erased by the caller; a row with no blob is recoverable-looking and wrong, so
     *         the repository does both inside one operation.
     * Result: the number of rows stamped, `0` when the id names nothing.
     * Input:  [id]; [deletedAtUtcMillis] — from the injected `Clock` (TIM-001). Output: [Int].
     */
    @Query("UPDATE attachments SET deleted_at_utc_millis = :deletedAtUtcMillis WHERE id = :id")
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int
}

/**
 * Reads and writes the drafts parsed from bank alerts (issue 3.9; §18, §23, P-01).
 *
 * Why:  the queries are shaped by two obligations rather than by convenience. **Revocation has to
 *       bite** — [deletePending] is what makes the consent revocable in the sense P-01 means, which
 *       is that the data goes, not merely that the toggle flips. And **a decision has to stick**:
 *       [findBySmsId] is how a re-scan discovers that an alert has already been judged, so a
 *       dismissed message is never proposed twice.
 *
 *       Nothing here selects a message body, because the table has no column for one — see
 *       [com.aicfo.core.database.entity.SmsDraftEntity].
 * Result: the review screen's list, and the guarantees around it.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 */
@Dao
interface SmsDraftDao {
    /**
     * Inserts a draft, ignoring one whose alert is already recorded.
     * Why:    **IGNORE, not REPLACE**, and it is the difference between a working dismissal and a
     *         broken one. The unique index is `(profile_id, sms_id)`, so a re-scan of an already
     *         judged alert conflicts — and REPLACE would overwrite the user's `dismissed` row with a
     *         fresh `pending` one, re-proposing exactly what they said no to. IGNORE keeps the
     *         decision. (Contrast `AttachmentDao.upsert`, where REPLACE is right because re-scanning
     *         a receipt genuinely supersedes the previous read.)
     * Result: the row is present, either newly inserted or as it already was.
     * Input:  [draft]. Output: the new rowid, or `-1` when the insert was ignored.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(draft: SmsDraftEntity): Long

    /**
     * Observes this profile's drafts awaiting a decision.
     * Result: emits on every change; empty when nothing is pending, which is the ordinary state.
     * Input:  [profileId]. Output: `Flow<List<SmsDraftEntity>>`, newest **day** first, then newest
     *         alert within the day — the order the user thinks in. By `booked_on` since 2026-12-09:
     *         a re-scan adds older alerts after newer ones, so `sms_id` alone no longer follows the
     *         calendar once a year's alerts are re-read.
     */
    @Query(
        "SELECT * FROM sms_draft WHERE profile_id = :profileId AND status = 'pending' " +
            "ORDER BY booked_on DESC, sms_id DESC",
    )
    fun observePending(profileId: String): Flow<List<SmsDraftEntity>>

    /**
     * Finds a draft by id.
     * Result: the row, or `null`. Input: [id]. Output: `SmsDraftEntity?`.
     */
    @Query("SELECT * FROM sms_draft WHERE id = :id")
    suspend fun findById(id: String): SmsDraftEntity?

    /**
     * Finds the draft already recorded for one alert, whatever the user decided about it.
     * Why:    **unfiltered by status on purpose.** A scan asks "have I judged this message?", not
     *         "is this message pending?" — filtering would make a dismissed alert look unseen and
     *         re-propose it on the next scan.
     * Result: the row, or `null` when this alert has never been drafted.
     * Input:  [profileId]; [smsId]. Output: `SmsDraftEntity?`.
     */
    @Query("SELECT * FROM sms_draft WHERE profile_id = :profileId AND sms_id = :smsId")
    suspend fun findBySmsId(
        profileId: String,
        smsId: Long,
    ): SmsDraftEntity?

    /**
     * Records what the user decided about one draft.
     * Result: the number of rows changed, `0` when the id names nothing.
     * Input:  [id]; [status] — `accepted` or `dismissed`; [transactionId] — the row it became, or
     *         `null` for a dismissal; [updatedAtUtcMillis] — from the injected `Clock` (TIM-001).
     * Output: [Int].
     */
    @Query(
        "UPDATE sms_draft SET status = :status, transaction_id = :transactionId, " +
            "updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id",
    )
    suspend fun setStatus(
        id: String,
        status: String,
        transactionId: String?,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Deletes every undecided draft for a profile — what revoking the consent does (P-01).
     *
     * Why:    a **hard** delete, and the only one in this schema. Everywhere else a tombstone is
     *         right because the row is the user's financial history and a sync may need to know it
     *         was removed. This row is not history: it is a proposal derived from a message the user
     *         has just withdrawn permission to read. Leaving a tombstone would mean the app still
     *         held what it inferred from their inbox after being told to stop — which is what P-01's
     *         "revocable" exists to prevent.
     *
     *         **Only the pending ones.** An accepted draft has become a transaction the user
     *         deliberately saved; deleting its provenance would leave a row in the ledger that could
     *         no longer explain where it came from (AI-ARC-003). A dismissed one is kept for the
     *         same reason `insertIfNew` ignores conflicts — so that if the consent is granted again,
     *         a decision already made is not re-asked.
     * Result: the number of rows deleted. Input: [profileId]. Output: [Int].
     */
    @Query("DELETE FROM sms_draft WHERE profile_id = :profileId AND status = 'pending'")
    suspend fun deletePending(profileId: String): Int

    // DEVICE-WIDE: SMS consent is given for the device, not for a profile, so a revocation scoped to
    // whichever profile happened to be showing would leave the other's drafts on disk. Issue 13.1
    // made this marker explicit rather than inferred from the prose above: `ProfileScopingTest`
    // requires every query that crosses profiles to declare it here, so adding a second is a
    // deliberate act somebody has to write down (ADR-0069).

    /**
     * Deletes every undecided draft, **for every profile** — what revoking the consent does (P-01).
     *
     * Why:    the **only unscoped query in this schema**, and it is unscoped on purpose. Every other
     *         read and write here is bounded by `profile_id` so no query can span the demo and the
     *         user's own data (ADR-0006). But the SMS consent is not per profile — there is one
     *         `ConsentFeature.SMS_PARSING` for the device — so a revocation scoped to whichever
     *         profile happened to be active would leave the other's inferences on disk. A user who
     *         revoked while browsing the demo would keep every draft drawn from their real inbox,
     *         which is precisely the outcome "revocable" is supposed to prevent.
     *
     *         Safe to leave unscoped because of what it deletes rather than where: only `pending`
     *         rows, which are proposals the app made and nobody accepted. No row the user created,
     *         confirmed or dismissed is reachable from here.
     * Result: the number of rows deleted. Input: none. Output: [Int].
     */
    @Query("DELETE FROM sms_draft WHERE status = 'pending'")
    suspend fun deleteAllPending(): Int
}

/**
 * Reads and writes a credit card's terms (issue 6.1; FR-ACC-002, §5.7).
 *
 * Why:  a card's limit and dates change rarely and are read on every card screen, which is the
 *       opposite shape from the ledger's DAOs. So there is no paging and no window here — one
 *       upsert, one live read per profile, one point read.
 * What: the CRUD `credit_card` needs and nothing more.
 * Result: the card detail the engine turns into ratios and dates.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 */
@Dao
interface CreditCardDao {
    /**
     * Writes the card's terms, replacing any that were there.
     * Why:    `REPLACE` is right here where it is wrong for a claim table: the row is keyed by
     *         `account_id` and describes the *current* terms, so a second write is an edit rather
     *         than a duplicate. There is no history to lose — a changed credit limit is a new fact,
     *         not an event.
     * Result: the row is present with these values.
     * Input:  [card]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(card: CreditCardEntity)

    /**
     * Observes every live card for a profile.
     * Why:    the accounts list renders a utilisation bar per card, so it needs them all at once and
     *         needs to re-render when one is edited.
     * Result: the profile's undeleted cards, re-emitted on every write.
     * Input:  [profileId]. Output: `Flow<List<CreditCardEntity>>`.
     */
    @Query(
        "SELECT * FROM credit_card WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY account_id",
    )
    fun observeForProfile(profileId: String): Flow<List<CreditCardEntity>>

    /**
     * Reads every live card once.
     * Why:    the alert worker needs one reading, and collecting a Flow for one value would be a
     *         subscription standing in for a lookup.
     * Result: the profile's undeleted cards. Input: [profileId]. Output: the list.
     */
    @Query("SELECT * FROM credit_card WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL")
    suspend fun forProfile(profileId: String): List<CreditCardEntity>

    /**
     * Reads one card.
     * Result: the row, or `null` when the account has no card detail — which is the ordinary state
     *         of a credit-card account the user has not filled in yet, not an error.
     * Input:  [accountId]. Output: [CreditCardEntity]?.
     */
    @Query("SELECT * FROM credit_card WHERE account_id = :accountId AND deleted_at_utc_millis IS NULL")
    suspend fun find(accountId: String): CreditCardEntity?

    /**
     * Soft-deletes a card's detail.
     * Why:    tombstoned rather than removed, like every other profile-scoped row — DB-003 and the
     *         export format both assume nothing vanishes.
     * Result: the number of rows changed, 0 or 1.
     * Input:  [accountId]; [deletedAtUtcMillis] — from the injected `Clock`. Output: [Int].
     */
    @Query(
        "UPDATE credit_card SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis WHERE account_id = :accountId",
    )
    suspend fun softDelete(
        accountId: String,
        deletedAtUtcMillis: Long,
    ): Int
}

/**
 * Reads and writes a loan's terms (issue 6.2; FR-ACC-003, §5.8).
 *
 * Why:  the same shape as [CreditCardDao] and for the same reason — a loan's principal, rate and
 *       tenure change almost never and are read on every accounts screen, which is the opposite of
 *       the ledger's paged DAOs. So one upsert, one live read per profile, one point read.
 * What: the CRUD `loan` needs and nothing more. **No schedule queries**, because no schedule is
 *       stored — the engine derives it from these five columns (ADR-0026).
 * Result: the terms the amortisation engine turns into an EMI and a principal/interest split.
 * Changelog: 2026-08-19 — Created for issue 6.2.
 */
@Dao
interface LoanDao {
    /**
     * Writes the loan's terms, replacing any that were there.
     * Why:    `REPLACE` for the reason [CreditCardDao.upsert] gives — the row is keyed by
     *         `account_id` and describes the *current* terms, so a second write is an edit and not a
     *         duplicate. A restructured loan is a new fact, not an event with history to keep.
     * Result: the row is present with these values.
     * Input:  [loan]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(loan: LoanEntity)

    /**
     * Observes every live loan for a profile.
     * Why:    the accounts list shows the next instalment's split under each loan, so it needs them
     *         all at once and needs to re-render when one is edited.
     * Result: the profile's undeleted loans, re-emitted on every write.
     * Input:  [profileId]. Output: `Flow<List<LoanEntity>>`.
     */
    @Query(
        "SELECT * FROM loan WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY account_id",
    )
    fun observeForProfile(profileId: String): Flow<List<LoanEntity>>

    /**
     * Reads every live loan once.
     * Why:    the export archive needs one reading, and collecting a Flow for one value would be a
     *         subscription standing in for a lookup.
     * Result: the profile's undeleted loans. Input: [profileId]. Output: the list.
     */
    @Query("SELECT * FROM loan WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL")
    suspend fun forProfile(profileId: String): List<LoanEntity>

    /**
     * Reads one loan.
     * Result: the row, or `null` when the account has no loan detail — the ordinary state of a loan
     *         account the user has not filled in yet, not an error.
     * Input:  [accountId]. Output: [LoanEntity]?.
     */
    @Query("SELECT * FROM loan WHERE account_id = :accountId AND deleted_at_utc_millis IS NULL")
    suspend fun find(accountId: String): LoanEntity?

    /**
     * Soft-deletes a loan's detail.
     * Why:    tombstoned rather than removed, like every other profile-scoped row — DB-003 and the
     *         export format both assume nothing vanishes.
     * Result: the number of rows changed, 0 or 1.
     * Input:  [accountId]; [deletedAtUtcMillis] — from the injected `Clock`. Output: [Int].
     */
    @Query(
        "UPDATE loan SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis WHERE account_id = :accountId",
    )
    suspend fun softDelete(
        accountId: String,
        deletedAtUtcMillis: Long,
    ): Int
}

/**
 * Records that the user has been told something about a card, at most once per cycle (issue 6.1).
 *
 * Why:  the same one-question shape as [BudgetAlertDao] — "has this been claimed?" — and the same
 *       reason for [insertIfNew]: the unique index on (profile, account, cycle, kind) is what makes
 *       "told once" true, not the caller checking first. A payment reminder that re-fires daily is
 *       not three reminders, it is a muted channel.
 * What: one guarded insert and one point read for the worker.
 * Result: at most one notification per card, per cycle, per kind.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 */
@Dao
interface CardAlertDao {
    /**
     * Records that the user was notified, unless they already had been.
     * Why:    `IGNORE`, never `REPLACE` — see [BudgetAlertDao.insertIfNew]. The database refusing
     *         the duplicate is what removes the read-then-write window a retrying worker sits in.
     * Result: `-1` when the row already existed (send nothing); the new rowid otherwise.
     * Input:  [alert]. Output: [Long] rowid, or `-1`.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(alert: CardAlertEntity): Long

    /**
     * Reads what has already been claimed for a profile.
     * Why:    the worker asks once per run and filters the engine's answer against it. Unbounded by
     *         cycle deliberately: a profile has a handful of cards and a handful of cycles, so
     *         narrowing the query would add a parameter and save nothing measurable.
     * Result: every claim for the profile. Input: [profileId]. Output: the list.
     */
    @Query("SELECT * FROM card_alert WHERE profile_id = :profileId")
    suspend fun forProfile(profileId: String): List<CardAlertEntity>
}

/**
 * The holdings inside an investment account (issue 6.3; §11, FR-ACC-001).
 *
 * Why:  the shape [LoanDao] argues for, with one difference that changes every query: holdings are
 *       1:N per account, so nothing here is keyed by `account_id` and every read is a list. The
 *       accounts screen wants one live read per profile, the holdings screen wants one live read
 *       per account, and the editor wants a point read — so that is exactly what this exposes.
 * What: the CRUD `investment_holding` needs and nothing more. **No value or quantity queries**,
 *       because neither is stored: both are derived from the lots and the unit price.
 * Result: the holdings the investment engine turns into a value, a gain and an XIRR.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 */
@Dao
interface InvestmentHoldingDao {
    /**
     * Writes a holding, replacing any row with the same id.
     * Why:    `REPLACE` for the reason [LoanDao.upsert] gives — the row describes a holding's
     *         *current* facts, so a second write with the same id is an edit, not a duplicate.
     *         Unlike a loan, the id is a surrogate, so a genuinely new holding brings a new id and
     *         cannot collide.
     * Result: the row is present with these values.
     * Input:  [holding]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(holding: InvestmentHoldingEntity)

    /**
     * Observes every live holding for a profile.
     * Why:    the accounts list shows a value and a return under each investment account, so it
     *         needs them all at once and must re-render when a lot or a price is edited.
     * Result: the profile's undeleted holdings, re-emitted on every write.
     * Input:  [profileId]. Output: `Flow<List<InvestmentHoldingEntity>>`.
     */
    @Query(
        "SELECT * FROM investment_holding WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY name",
    )
    fun observeForProfile(profileId: String): Flow<List<InvestmentHoldingEntity>>

    /**
     * Observes the live holdings inside one account.
     * Why:    the holdings screen is per-account, and filtering the profile-wide Flow in Kotlin
     *         would re-render every account's screen whenever any other account changed.
     * Result: that account's undeleted holdings, re-emitted on every write.
     * Input:  [accountId]. Output: `Flow<List<InvestmentHoldingEntity>>`.
     */
    @Query(
        "SELECT * FROM investment_holding WHERE account_id = :accountId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY name",
    )
    fun observeForAccount(accountId: String): Flow<List<InvestmentHoldingEntity>>

    /**
     * Reads every live holding once.
     * Why:    the export archive needs one reading, and collecting a Flow for one value would be a
     *         subscription standing in for a lookup.
     * Result: the profile's undeleted holdings. Input: [profileId]. Output: the list.
     */
    @Query(
        "SELECT * FROM investment_holding WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun forProfile(profileId: String): List<InvestmentHoldingEntity>

    /**
     * Reads one holding.
     * Result: the row, or `null` when no live holding has that id — deleted or never written.
     * Input:  [id]. Output: [InvestmentHoldingEntity]?.
     */
    @Query("SELECT * FROM investment_holding WHERE id = :id AND deleted_at_utc_millis IS NULL")
    suspend fun find(id: String): InvestmentHoldingEntity?

    /**
     * Soft-deletes a holding.
     * Why:    tombstoned rather than removed, like every other profile-scoped row — DB-003 and the
     *         export format both assume nothing vanishes. The lots beneath it are tombstoned by
     *         their own call: cascading here would need a foreign key, and this schema has none.
     *
     *         **`AND deleted_at_utc_millis IS NULL`** (ADR-0091): a second tap on Delete re-stamped the
     *         holding but not its lots, and the shared stamp is how Undo finds those lots.
     * Result: the number of rows changed, 0 or 1.
     * Input:  [id]; [deletedAtUtcMillis] — from the injected `Clock`. Output: [Int].
     */
    @Query(
        "UPDATE investment_holding SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis WHERE id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * The instrument identifiers this profile actually needs a price for (issue 6.5; EXT-003).
     * Why:    the refresh path must never learn more than it needs, and the cheapest way to
     *         guarantee that is a query that **cannot return anything else**. This projects one
     *         column; there is no holding name, no quantity and no amount in its result type, so no
     *         later edit to the caller can accidentally put one in a request. `DISTINCT` because two
     *         holdings of the same instrument are one question to ask the proxy, not two.
     *
     *         A null [InvestmentHoldingEntity.priceKey] is the opt-in switch: a hand-priced holding
     *         has none, is not returned here, and is therefore never overwritten by a refresh.
     * Result: the distinct non-null price keys of the profile's live holdings; empty when nothing is
     *         market-priced, which is every profile until the user sets a key.
     * Input:  [profileId]. Output: `List<String>` — raw column values; `PriceKey` validates them.
     * Changelog: 2026-08-29 — Created for issue 6.5.
     */
    @Query(
        "SELECT DISTINCT price_key FROM investment_holding WHERE profile_id = :profileId " +
            "AND price_key IS NOT NULL AND deleted_at_utc_millis IS NULL",
    )
    suspend fun distinctPriceKeys(profileId: String): List<String>

    /**
     * Writes a fetched price onto every holding of one instrument (issue 6.5; §16.1, MNY-001).
     * Why:    an `UPDATE` of four named columns rather than a read-modify-`upsert`, and that choice
     *         is the anti-clobber guarantee. `upsert` uses `REPLACE`, so a refresh that raced a user
     *         renaming a holding would write back the stale name it had read. **This statement
     *         cannot reach `name`, `asset_class` or any lot** — not by convention but because those
     *         identifiers do not appear in it — so the two writers cannot collide however they
     *         interleave.
     *
     *         Scoped by [profileId] as well as [priceKey] so a fetch for one profile can never touch
     *         another's rows, even though price keys are global.
     * Result: the number of rows updated — 0 when the user deleted or unkeyed the holding between
     *         the read and the write, which is not an error.
     * Input:  [profileId]; [priceKey]; [unitPriceMinor] — paise per unit, must be positive;
     *         [pricedOnIsoDate] — the day the market priced it (TIM-002); [fetchedAtUtcMillis] — when
     *         this device heard it, from the injected `Clock` (TIM-001).
     * Output: [Int].
     * Changelog: 2026-08-29 — Created for issue 6.5.
     */
    @Query(
        "UPDATE investment_holding SET unit_price_minor = :unitPriceMinor, " +
            "priced_on_iso_date = :pricedOnIsoDate, " +
            "price_fetched_at_utc_millis = :fetchedAtUtcMillis, " +
            "updated_at_utc_millis = :fetchedAtUtcMillis " +
            "WHERE profile_id = :profileId AND price_key = :priceKey " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun updatePriceByKey(
        profileId: String,
        priceKey: String,
        unitPriceMinor: Long,
        pricedOnIsoDate: String,
        fetchedAtUtcMillis: Long,
    ): Int
}

/**
 * The dated cash movements inside a holding (issue 6.3; §11).
 *
 * Why:  XIRR is money-weighted, so the engine needs every lot of every holding it is asked about,
 *       ordered by date. [observeForProfile] exists because the accounts screen prices every
 *       holding at once, and N per-holding subscriptions would be N queries per render.
 * What: the CRUD `investment_lot` needs, plus the profile-wide read the engine consumes.
 * Result: the cash flows XIRR runs over.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 */
@Dao
interface InvestmentLotDao {
    /** Result: the lot is present with these values. Input: [lot]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(lot: InvestmentLotEntity)

    /**
     * Observes every live lot for a profile, oldest first.
     * Why:    the ordering is the engine's, not the screen's: cash flows are weighted by date, and
     *         sorting once in SQL beats sorting per holding in Kotlin on every emission.
     * Result: the profile's undeleted lots, re-emitted on every write.
     * Input:  [profileId]. Output: `Flow<List<InvestmentLotEntity>>`.
     */
    @Query(
        "SELECT * FROM investment_lot WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY transacted_on_iso_date, id",
    )
    fun observeForProfile(profileId: String): Flow<List<InvestmentLotEntity>>

    /**
     * Observes the live lots of one holding, oldest first.
     * Result: that holding's undeleted lots, for the screen that lists them.
     * Input:  [holdingId]. Output: `Flow<List<InvestmentLotEntity>>`.
     */
    @Query(
        "SELECT * FROM investment_lot WHERE holding_id = :holdingId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY transacted_on_iso_date, id",
    )
    fun observeForHolding(holdingId: String): Flow<List<InvestmentLotEntity>>

    /**
     * Reads every live lot once, for the export archive.
     * Result: the profile's undeleted lots. Input: [profileId]. Output: the list.
     */
    @Query(
        "SELECT * FROM investment_lot WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun forProfile(profileId: String): List<InvestmentLotEntity>

    /**
     * Reads one lot.
     * Why:    an edit must keep the row's original `created_at`, and this is the only way to know
     *         it — the same reason [InvestmentHoldingDao.find] exists.
     * Result: the row, or `null` when no live lot has that id.
     * Input:  [id]. Output: [InvestmentLotEntity]?.
     */
    @Query("SELECT * FROM investment_lot WHERE id = :id AND deleted_at_utc_millis IS NULL")
    suspend fun findRow(id: String): InvestmentLotEntity?

    /**
     * Soft-deletes one lot.
     * Result: the number of rows changed, 0 or 1.
     * Input:  [id]; [deletedAtUtcMillis] — from the injected `Clock`. Output: [Int].
     */
    @Query(
        "UPDATE investment_lot SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis WHERE id = :id",
    )
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Soft-deletes every lot of a holding.
     * Why:    a deleted holding whose lots stayed live would leave the engine summing cash flows
     *         for something the user removed. There is no foreign key to cascade through — this
     *         schema has none, by convention — so the repository calls this beside
     *         [InvestmentHoldingDao.softDelete], in one transaction.
     * Result: the number of rows changed.
     * Input:  [holdingId]; [deletedAtUtcMillis]. Output: [Int].
     */
    @Query(
        "UPDATE investment_lot SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE holding_id = :holdingId AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDeleteForHolding(
        holdingId: String,
        deletedAtUtcMillis: Long,
    ): Int
}

/**
 * Reads and writes `goal` (issue 7.1; §15).
 *
 * Why:  the goals engine is pure arithmetic over rows somebody has to fetch, and ARC-005 makes a
 *       repository the only thing allowed to fetch them.
 * What: an observed list for the screen, a plain read for the export archive, one lookup, an upsert
 *       and a soft delete.
 * Result: every query is profile-scoped and excludes soft-deleted rows, so no caller can forget
 *         either.
 * Changelog: 2026-08-30 — Created for issue 7.1.
 *   2026-09-03 — Issue 7.3: both list queries lead on `sort_order`, and [setSortOrder] writes it.
 *   2026-09-06 — Issue 7.4 added [observeEvidenced]: progress stopped being a number the user
 *   typed and became a sum over their own ledger (FR-GOAL-004).
 */
@Dao
interface GoalDao {
    /** Input: [goal]. Output: none. Result: inserted, or replaced when the id already exists. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    /**
     * Input:  [profileId]. Output: a [Flow] of this profile's live goals, in waterfall order.
     * Result: ordered by the user's own priority first (issue 7.3), then by date rather than by
     *         name, because a goals list is a queue — the thing needing money first is the thing
     *         worth seeing first, and that is the fallback until the user says otherwise.
     */
    @Query(
        "SELECT * FROM goal WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY sort_order, target_date_iso, name",
    )
    fun observeForProfile(profileId: String): Flow<List<GoalEntity>>

    /**
     * Input:  [profileId]. Output: this profile's live goals, once.
     * Result: the non-Flow read the export archive and one-shot engine calls need, in the same
     *         order as [observeForProfile] — the two must not disagree, or an export would restore
     *         a different waterfall from the one the user arranged.
     */
    @Query(
        "SELECT * FROM goal WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY sort_order, target_date_iso, name",
    )
    suspend fun forProfile(profileId: String): List<GoalEntity>

    /**
     * Moves one goal to a position in the waterfall (issue 7.3; §15).
     *
     * Why:    a targeted `UPDATE` rather than an upsert of the whole row, because the caller is
     *         reordering a list it read a moment ago and an upsert would write back every other
     *         column too — silently reviving whatever the user had edited in between.
     * What:   sets `sort_order` and stamps `updated_at_utc_millis`.
     * Result: rows affected — zero when the id is absent or already soft-deleted, which is how the
     *         repository notices a goal deleted on another screen mid-drag.
     * Input:  [id]; [sortOrder] — the goal's position, zero-based; [updatedAtUtcMillis] — from the
     *   injected `Clock` (TIM-001). Output: [Int].
     */
    @Query(
        "UPDATE goal SET sort_order = :sortOrder, updated_at_utc_millis = :updatedAtUtcMillis " +
            "WHERE id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun setSortOrder(
        id: String,
        sortOrder: Int,
        updatedAtUtcMillis: Long,
    ): Int

    /** Input: [id]. Output: the goal, or null when it is absent or soft-deleted. */
    @Query("SELECT * FROM goal WHERE id = :id AND deleted_at_utc_millis IS NULL")
    suspend fun find(id: String): GoalEntity?

    /**
     * Soft-deletes one goal.
     * Why:    §21.4 — rows are never removed, so an export taken before the delete still reconciles.
     * Input:  [id]; [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE goal SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE id = :id AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDelete(
        id: String,
        deletedAtUtcMillis: Long,
    ): Int

    /**
     * Sums every goal's evidenced progress in one pass (issue 7.4; §15, FR-GOAL-004).
     *
     * Why:    §15 says progress is transaction-evidenced. Two things can evidence it and they add
     *         up differently, so one `UNION ALL` produces both halves and one `GROUP BY` adds them
     *         — a single query rather than two round trips the repository would have to reconcile.
     * What:   the explicit links, at the **magnitude** of the transaction, plus every movement in a
     *         dedicated funding account on or after its link day, at the **signed** amount.
     * Result: one row per goal that has any evidence; a goal with none is simply absent, which the
     *         repository reads as zero rather than as missing.
     *
     * **The two halves sign differently on purpose.** An explicit link is the user pointing at one
     * movement and saying it funded the goal — a ₹5,000 SIP debit is stored negative and is still a
     * contribution, so `ABS` is what the goal receives. A funding account is a claim about a pot, so
     * what counts is how much the pot *grew*: an outflow reduces it, and dedicating both sides of an
     * internal transfer to the same goal nets to zero instead of counting twice.
     *
     * **Nothing is counted twice.** A transaction inside a funding account that is *also* explicitly
     * linked to that same goal is excluded from the account half — the explicit link wins, because
     * it is the more specific statement. The exclusion is per goal: the same movement may still
     * evidence a different goal, which is a separate claim.
     *
     * **Bounded by today at both ends.** A future-dated transaction (issue 3.4) has not happened, so
     * it cannot be progress; `booked_on_iso_date <= :todayIsoDate` is the same bound the balance
     * queries use, and [linkedFromIsoDate] is what stops a newly dedicated account crediting a goal
     * with two years of unrelated history the instant it is linked.
     *
     * Input:  [profileId] — the active profile, so no query can span profiles; [todayIsoDate] — the
     *   profile-zone day from the injected `Clock` (TIM-001, TIM-002).
     * Output: a [Flow] of one [GoalEvidenceRow] per goal with evidence.
     */
    @Query(
        "SELECT goal_id, SUM(amount_minor) AS amount_minor FROM (" +
            "SELECT gc.goal_id AS goal_id, ABS(t.amount_minor) AS amount_minor " +
            "FROM goal_contribution gc " +
            "JOIN transactions t ON t.id = gc.transaction_id " +
            "WHERE gc.profile_id = :profileId AND gc.deleted_at_utc_millis IS NULL " +
            "AND t.deleted_at_utc_millis IS NULL AND t.booked_on_iso_date <= :todayIsoDate " +
            "UNION ALL " +
            "SELECT fa.goal_id AS goal_id, t.amount_minor AS amount_minor " +
            "FROM goal_funding_account fa " +
            "JOIN transactions t ON t.account_id = fa.account_id " +
            "AND t.profile_id = fa.profile_id " +
            "WHERE fa.profile_id = :profileId AND fa.deleted_at_utc_millis IS NULL " +
            "AND t.deleted_at_utc_millis IS NULL " +
            "AND t.booked_on_iso_date >= fa.linked_from_iso_date " +
            "AND t.booked_on_iso_date <= :todayIsoDate " +
            "AND NOT EXISTS (SELECT 1 FROM goal_contribution gc2 " +
            "WHERE gc2.goal_id = fa.goal_id AND gc2.transaction_id = t.id " +
            "AND gc2.deleted_at_utc_millis IS NULL)" +
            ") GROUP BY goal_id",
    )
    fun observeEvidenced(
        profileId: String,
        todayIsoDate: String,
    ): Flow<List<GoalEvidenceRow>>
}

/**
 * One goal's evidenced progress, as SQLite computes it (issue 7.4; §15, FR-GOAL-004).
 *
 * Why:  [GoalDao.observeEvidenced] returns one of these per goal that has any evidence at all.
 *       A row per goal rather than a `Map` for the reason [DayTotalRow] is one — Room maps a query
 *       to rows, and the repository builds the map, so the grouping stays visible in the SQL.
 * What: the goal, and the paise its linked movements add up to.
 * Result: the figure that replaces a hand-typed `goal.saved_minor` as the app's answer to "how far
 *         along is this goal".
 * Changelog: 2026-09-06 — Created for issue 7.4.
 *
 * Input:  [goalId] — the goal; [amountMinor] — MNY-001 paise, wrapped in `Money` by the repository
 *         so nothing above the data layer does arithmetic on a raw `Long`. **It can be negative**:
 *         a funding account that has paid out more than it took in since the link date is a real
 *         state, and clamping it here would hide it.
 * Output: an immutable value.
 */
data class GoalEvidenceRow(
    @ColumnInfo(name = "goal_id") val goalId: String,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
)

/**
 * Reads and writes `goal_contribution` (issue 7.4; §15, FR-GOAL-004).
 *
 * Why:  linking a transaction to a goal is a write like any other, and ARC-005 makes a repository
 *       the only thing allowed to make it.
 * What: an observed list for one goal's detail screen, a plain read for the export archive, the
 *       lookup that decides between reviving and minting, an upsert and a soft delete.
 * Result: every query is profile- or goal-scoped; every read but [findIncludingDeleted] excludes
 *         soft-deleted rows, so no caller can forget either.
 * Changelog: 2026-09-06 — Created for issue 7.4.
 */
@Dao
interface GoalContributionDao {
    /** Input: [link]. Output: none. Result: inserted, or replaced when the id already exists. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(link: GoalContributionEntity)

    /**
     * Input:  [goalId]. Output: a [Flow] of this goal's live links, newest link first.
     * Result: what the detail screen lists. Ordered by when the *link* was made rather than by the
     *         transaction's date, because the list is a record of the user's own actions and the
     *         thing they just linked is the thing they are looking for.
     */
    @Query(
        "SELECT * FROM goal_contribution WHERE goal_id = :goalId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis DESC, id",
    )
    fun observeForGoal(goalId: String): Flow<List<GoalContributionEntity>>

    /**
     * Input:  [goalId], [transactionId]. Output: the link, **including a soft-deleted one**.
     * Result: how the repository tells "never linked" from "linked and then unlinked". The second
     *         must revive the existing row rather than insert a second one — the unique index on
     *         the pair would refuse the insert, and the user would see a failure for an action that
     *         is obviously legitimate.
     */
    @Query(
        "SELECT * FROM goal_contribution " +
            "WHERE goal_id = :goalId AND transaction_id = :transactionId",
    )
    suspend fun findIncludingDeleted(
        goalId: String,
        transactionId: String,
    ): GoalContributionEntity?

    /** Input: [profileId]. Output: this profile's live links, once — the export archive's read. */
    @Query(
        "SELECT * FROM goal_contribution WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis, id",
    )
    suspend fun forProfile(profileId: String): List<GoalContributionEntity>

    /**
     * Unlinks one transaction from one goal.
     *
     * Why:    a soft delete, so the progress reverses while *when this was linked* survives — 7.4
     *         asks for both in one sentence, and a hard `DELETE` would answer only the first.
     * Input:  [goalId], [transactionId]; [deletedAtUtcMillis] — from the injected `Clock`
     *   (TIM-001). Output: rows affected — zero when it was already unlinked.
     */
    @Query(
        "UPDATE goal_contribution SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE goal_id = :goalId AND transaction_id = :transactionId " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDelete(
        goalId: String,
        transactionId: String,
        deletedAtUtcMillis: Long,
    ): Int
}

/**
 * Reads and writes `goal_funding_account` (issue 7.4; §15, FR-GOAL-002).
 *
 * Why:  dedicating an account to a goal is a write like any other (ARC-005).
 * What: the same five operations [GoalContributionDao] exposes, over the standing link rather than
 *       the one-off one.
 * Result: profile- or goal-scoped, soft-delete-aware queries.
 * Changelog: 2026-09-06 — Created for issue 7.4.
 */
@Dao
interface GoalFundingAccountDao {
    /** Input: [link]. Output: none. Result: inserted, or replaced when the id already exists. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(link: GoalFundingAccountEntity)

    /**
     * Input:  [goalId]. Output: a [Flow] of this goal's live funding accounts, newest first.
     * Result: what the detail screen lists, ordered as [GoalContributionDao.observeForGoal] is and
     *         for the same reason.
     */
    @Query(
        "SELECT * FROM goal_funding_account WHERE goal_id = :goalId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis DESC, id",
    )
    fun observeForGoal(goalId: String): Flow<List<GoalFundingAccountEntity>>

    /**
     * Input:  [goalId], [accountId]. Output: the dedication, **including a soft-deleted one**.
     * Result: the revive-or-mint decision, exactly as [GoalContributionDao.findIncludingDeleted]
     *         makes it.
     */
    @Query(
        "SELECT * FROM goal_funding_account " +
            "WHERE goal_id = :goalId AND account_id = :accountId",
    )
    suspend fun findIncludingDeleted(
        goalId: String,
        accountId: String,
    ): GoalFundingAccountEntity?

    /** Input: [profileId]. Output: this profile's live dedications, once — the archive's read. */
    @Query(
        "SELECT * FROM goal_funding_account WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis, id",
    )
    suspend fun forProfile(profileId: String): List<GoalFundingAccountEntity>

    /**
     * Un-dedicates one account from one goal.
     * Why:    soft, for [GoalContributionDao.softDelete]'s reason.
     * Input:  [goalId], [accountId]; [deletedAtUtcMillis]. Output: rows affected.
     */
    @Query(
        "UPDATE goal_funding_account SET deleted_at_utc_millis = :deletedAtUtcMillis, " +
            "updated_at_utc_millis = :deletedAtUtcMillis " +
            "WHERE goal_id = :goalId AND account_id = :accountId " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun softDelete(
        goalId: String,
        accountId: String,
        deletedAtUtcMillis: Long,
    ): Int
}

/**
 * The persisted insight feed (issue 9.5; §7.2, §20.2 `insights`, AI-ARC-005).
 *
 * Why:  the orchestrator writes rows and the screen reads them — never the other way round, so a
 *       dashboard never waits for a pipeline. Everything here scopes by profile, and the feed query
 *       does the suppression (RULE-INS-DEDUP) in SQL rather than in a `filter` a caller might
 *       forget: a dismissed card stays gone until its date passes, wherever it is read from.
 * What: upsert by fingerprint, the live feed, the verdict writes, and the demo wipe's delete.
 * Result: one row per fingerprint per profile, and a feed that already knows what to hide.
 * Changelog: 2026-09-20 — Created for issue 9.5.
 */
@Dao
interface InsightDao {
    /**
     * Inserts, or replaces the row with the same id.
     * Result: the row exists. Input: [insight]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(insight: InsightEntity)

    /**
     * Input:  [profileId]; [fingerprint]. Output: the stored row, or `null`.
     * Result: what the caller needs to decide between updating a card and raising a new one
     *         (RULE-INS-DEDUP), including the verdict the user already gave it.
     */
    @Query("SELECT * FROM insight WHERE profile_id = :profileId AND fingerprint = :fingerprint")
    suspend fun find(
        profileId: String,
        fingerprint: String,
    ): InsightEntity?

    /**
     * The feed the screen shows.
     * Why:    **the suppression is in the query.** A row is hidden while its `suppressed_until` is
     *         still in the future; on the day it passes, the same row is live again — which is what
     *         makes a dismissal "not now" rather than "never" (§7.2).
     * Result: the profile's live rows, worst first, then by the amount at stake, then by fingerprint
     *         — RULE-INS-RANK's order, so the stored feed reads back in the order it was ranked in.
     * Input:  [profileId]; [todayIsoDate] — the profile's today (TIM-002).
     * Output: `Flow<List<InsightEntity>>`.
     */
    @Query(
        "SELECT * FROM insight WHERE profile_id = :profileId " +
            "AND (suppressed_until_iso_date IS NULL OR suppressed_until_iso_date <= :todayIsoDate) " +
            "ORDER BY CASE severity WHEN 'CRITICAL' THEN 0 WHEN 'WARNING' THEN 1 ELSE 2 END, " +
            "CASE WHEN amount_minor IS NULL THEN 1 ELSE 0 END, amount_minor DESC, fingerprint",
    )
    fun observeFeed(
        profileId: String,
        todayIsoDate: String,
    ): Flow<List<InsightEntity>>

    /**
     * Records the user's verdict on one card.
     * Result: the row's status and suppression change; its figures do not. Input: [id]; [status];
     *         [suppressedUntilIsoDate] — `null` to unsuppress; [updatedAtUtcMillis].
     * Output: the number of rows changed — 0 when the id is not this profile's.
     */
    @Query(
        "UPDATE insight SET status = :status, suppressed_until_iso_date = :suppressedUntilIsoDate, " +
            "updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id AND profile_id = :profileId",
    )
    suspend fun setStatus(
        profileId: String,
        id: String,
        status: String,
        suppressedUntilIsoDate: String?,
        updatedAtUtcMillis: Long,
    ): Int

    /**
     * Removes the rows whose fingerprints the orchestrator no longer raises.
     * Why:    an insight is a statement about now. When the overspend is corrected the card should
     *         go, and leaving it would be the app repeating something that is no longer true.
     *         **Rows the user has ruled on are kept** while their suppression lasts, so a dismissal
     *         is not undone by a recomputation.
     * Result: the stale rows are gone. Input: [profileId]; [keep] — the fingerprints just raised;
     *         [todayIsoDate]. Output: how many rows went.
     */
    @Query(
        "DELETE FROM insight WHERE profile_id = :profileId AND fingerprint NOT IN (:keep) " +
            "AND (suppressed_until_iso_date IS NULL OR suppressed_until_iso_date <= :todayIsoDate)",
    )
    suspend fun deleteStale(
        profileId: String,
        keep: List<String>,
        todayIsoDate: String,
    ): Int

    /** Input: [profileId]. Output: how many rows went. Result: the profile's feed is empty (the demo wipe). */
    @Query("DELETE FROM insight WHERE profile_id = :profileId")
    suspend fun deleteForProfile(profileId: String): Int
}

/**
 * The notification policy's memory (issue 9.6; §17.2, §20.1 `notifications_log`).
 *
 * Why:  AI-NTF is pure and has no memory of its own; the caps (NTF-001) are counts over this table,
 *       and so is the rule that a message is never sent twice.
 * What: the rows the policy reads (what was sent in the window, and every key already sent), the
 *       one write it makes per decision, and the demo wipe's delete.
 * Result: one row per key per profile.
 * Changelog: 2026-09-20 — Created for issue 9.6.
 */
@Dao
interface NotificationLogDao {
    /** Result: the row exists, replacing any with the same id. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: NotificationLogEntity)

    /** Result: the stored decision for [key], or `null`. Input: [profileId]; [key]. */
    @Query("SELECT * FROM notification_log WHERE profile_id = :profileId AND `key` = :key")
    suspend fun find(
        profileId: String,
        key: String,
    ): NotificationLogEntity?

    /**
     * Everything actually sent since a moment.
     * Why:    the caps count sends, not decisions — a message folded into the digest cost nothing —
     *         so the query reads `sent_at`, and only rows that have one.
     * Result: the sends, oldest first. Input: [profileId]; [sinceUtcMillis]. Output: the rows.
     */
    @Query(
        "SELECT * FROM notification_log WHERE profile_id = :profileId AND sent_at_utc_millis IS NOT NULL " +
            "AND sent_at_utc_millis >= :sinceUtcMillis ORDER BY sent_at_utc_millis",
    )
    suspend fun sentSince(
        profileId: String,
        sinceUtcMillis: Long,
    ): List<NotificationLogEntity>
}

/**
 * The Purchase Advisor's kept verdicts (issue 10.1; §13.2, AI-ARC-006).
 *
 * Why:  a verdict is only arguable later if its figures survive, so the card is written once and
 *       read back whole. Nothing here updates a stored card: a new question about the same item is
 *       a new decision on new figures, and overwriting the old one would erase the history §13.2
 *       exists to keep.
 * What: the two inserts that store a card, the reads the advisor screen needs, and the demo wipe's
 *       deletes.
 * Result: one header row per verdict, and its gate table beside it.
 * Changelog: 2026-09-25 — Created for issue 10.1.
 */
@Dao
interface PurchaseTraceDao {
    /** Result: the card's header is stored. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrace(row: PurchaseTraceEntity)

    /** Result: the card's gate table is stored. Input: [rows]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGates(rows: List<PurchaseTraceGateEntity>)

    /**
     * The kept verdicts, newest first.
     * Result: a flow that re-emits on every write; soft-deleted cards are absent.
     * Input:  [profileId]; [limit]. Output: `Flow<List<PurchaseTraceEntity>>`.
     */
    @Query(
        "SELECT * FROM purchase_trace WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY decided_at_utc_millis DESC LIMIT :limit",
    )
    fun observeRecent(
        profileId: String,
        limit: Int,
    ): Flow<List<PurchaseTraceEntity>>

    /** Result: one kept verdict, or `null`. Input: [profileId]; [id]. */
    @Query("SELECT * FROM purchase_trace WHERE profile_id = :profileId AND id = :id AND deleted_at_utc_millis IS NULL")
    suspend fun findTrace(
        profileId: String,
        id: String,
    ): PurchaseTraceEntity?

    /** Result: that verdict's gate table, in §13.1's order. Input: [profileId]; [traceId]. */
    @Query(
        "SELECT * FROM purchase_trace_gate WHERE profile_id = :profileId AND trace_id = :traceId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY ordinal",
    )
    suspend fun gatesFor(
        profileId: String,
        traceId: String,
    ): List<PurchaseTraceGateEntity>

    /** Result: every stored header for the profile — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM purchase_trace WHERE profile_id = :profileId")
    suspend fun allTraces(profileId: String): List<PurchaseTraceEntity>

    /** Result: every stored gate row for the profile — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM purchase_trace_gate WHERE profile_id = :profileId")
    suspend fun allGates(profileId: String): List<PurchaseTraceGateEntity>
}

/**
 * The buy list and its stored answers (issue 10.2; §13.3).
 *
 * Why:  the list is read whole on every screen refresh and written one answer at a time, so the
 *       reads are flows and the writes are small. Answers are upserted by `(item, question)`: a
 *       user who changes their mind replaces an answer rather than adding a second one, which is
 *       also what keeps a score from depending on the order rows were written in.
 * What: the list's reads and writes, the answers, and the demo wipe's deletes.
 * Result: one row per wish, and one per answered question.
 * Changelog: 2026-09-26 — Created for issue 10.2.
 */
@Dao
interface BuyListDao {
    /** Result: the wish exists, replacing any with the same id. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(row: WishlistItemEntity)

    /** Result: the answer exists, replacing the previous answer to that question. Input: [row]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswer(row: InterviewAnswerEntity)

    /**
     * The live list, newest wish first, with removed ones left out.
     * Result: re-emits on every write. Input: [profileId]. Output: `Flow<List<WishlistItemEntity>>`.
     */
    @Query(
        "SELECT * FROM wishlist_item WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND status != 'removed' ORDER BY created_at_utc_millis DESC",
    )
    fun observeItems(profileId: String): Flow<List<WishlistItemEntity>>

    /** Result: every answer for the profile's wishes, for the screen's one read. Input: [profileId]. */
    @Query("SELECT * FROM interview_answer WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL")
    fun observeAnswers(profileId: String): Flow<List<InterviewAnswerEntity>>

    /** Result: one wish, or `null`. Input: [profileId]; [id]. */
    @Query("SELECT * FROM wishlist_item WHERE profile_id = :profileId AND id = :id")
    suspend fun findItem(
        profileId: String,
        id: String,
    ): WishlistItemEntity?

    /** Result: one wish's answers, oldest first. Input: [profileId]; [itemId]. */
    @Query(
        "SELECT * FROM interview_answer WHERE profile_id = :profileId AND item_id = :itemId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY answered_at_utc_millis",
    )
    suspend fun answersFor(
        profileId: String,
        itemId: String,
    ): List<InterviewAnswerEntity>

    /** Result: every wish for the profile — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM wishlist_item WHERE profile_id = :profileId")
    suspend fun allItems(profileId: String): List<WishlistItemEntity>

    /** Result: every stored answer — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM interview_answer WHERE profile_id = :profileId")
    suspend fun allAnswers(profileId: String): List<InterviewAnswerEntity>
}

/**
 * The vehicle tables (issue 10.4; §12, ARC-005).
 *
 * Why:  AI-VEH predicts from a whole history, not a summary, so the screen needs every reading and
 *       every service for every vehicle in one subscription — four flows that re-emit together
 *       rather than four round trips each time a number changes.
 * What: upserts for each table, the live reads the screen subscribes to, the per-vehicle reads a
 *       single prediction needs, and the unfiltered reads the archive takes.
 * Result: one place that touches these four tables (ARC-005).
 * Changelog: 2026-09-26 — Created for issue 10.4.
 */
@Dao
@Suppress("TooManyFunctions") // Four tables, each needing an upsert, a live read and an archive read.
interface VehicleDao {
    /** Result: the vehicle exists, replacing any with the same id. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicle(row: VehicleEntity)

    /** Result: the reading exists; a second reading for the same day replaces the first. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOdometer(row: VehicleOdometerEntity)

    /** Result: the service exists, replacing any with the same id. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertService(row: VehicleServiceEntity)

    /** Result: the renewal exists; one row per item per vehicle. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRenewal(row: VehicleRenewalEntity)

    /** Result: the profile's vehicles, oldest first. Input: [profileId]. */
    @Query(
        "SELECT * FROM vehicle WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY created_at_utc_millis",
    )
    fun observeVehicles(profileId: String): Flow<List<VehicleEntity>>

    /** Result: every live reading for the profile, oldest first. Input: [profileId]. */
    @Query(
        "SELECT * FROM vehicle_odometer WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY read_iso_date",
    )
    fun observeOdometer(profileId: String): Flow<List<VehicleOdometerEntity>>

    /** Result: every live service for the profile, oldest first. Input: [profileId]. */
    @Query(
        "SELECT * FROM vehicle_service WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY serviced_iso_date",
    )
    fun observeServices(profileId: String): Flow<List<VehicleServiceEntity>>

    /** Result: every live renewal row for the profile. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_renewal WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL")
    fun observeRenewals(profileId: String): Flow<List<VehicleRenewalEntity>>

    /** Result: one vehicle, or `null`. Input: [profileId]; [id]. */
    @Query("SELECT * FROM vehicle WHERE profile_id = :profileId AND id = :id")
    suspend fun findVehicle(
        profileId: String,
        id: String,
    ): VehicleEntity?

    /** Result: a soft delete — the row stays for the archive and for sync (DB-002). */
    @Query("UPDATE vehicle SET deleted_at_utc_millis = :nowUtcMillis WHERE profile_id = :profileId AND id = :id")
    suspend fun softDeleteVehicle(
        profileId: String,
        id: String,
        nowUtcMillis: Long,
    )

    /**
     * Result: one odometer reading soft-deleted (DB-002), so a mistyped figure stops steering the
     *         rate while the archive keeps it. Input: [profileId]; [id]; [nowUtcMillis].
     * Changelog: 2026-12-08 — Created: the vehicle screen can now take back a reading.
     */
    @Query(
        "UPDATE vehicle_odometer SET deleted_at_utc_millis = :nowUtcMillis, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id",
    )
    suspend fun softDeleteOdometer(
        profileId: String,
        id: String,
        nowUtcMillis: Long,
    )

    /**
     * Result: one service soft-deleted (DB-002); the next interval and the price index stop using
     *         it. Input: [profileId]; [id]; [nowUtcMillis].
     * Changelog: 2026-12-08 — Created: the vehicle screen can now take back a service.
     */
    @Query(
        "UPDATE vehicle_service SET deleted_at_utc_millis = :nowUtcMillis, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id",
    )
    suspend fun softDeleteService(
        profileId: String,
        id: String,
        nowUtcMillis: Long,
    )

    /**
     * Result: one renewal soft-deleted (DB-002); it stops being chased and forecast.
     * Input:  [profileId]; [id]; [nowUtcMillis]. Changelog: 2027-01-02 — Created.
     */
    @Query(
        "UPDATE vehicle_renewal SET deleted_at_utc_millis = :nowUtcMillis, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND id = :id",
    )
    suspend fun softDeleteRenewal(
        profileId: String,
        id: String,
        nowUtcMillis: Long,
    )

    /**
     * Result: the live reading for one day, or `null`; there is at most one (the unique index).
     * Input:  [profileId]; [vehicleId]; [isoDate]. Changelog: 2027-01-02 — Created.
     */
    @Query(
        "SELECT * FROM vehicle_odometer WHERE profile_id = :profileId AND vehicle_id = :vehicleId " +
            "AND read_iso_date = :isoDate AND deleted_at_utc_millis IS NULL",
    )
    suspend fun findOdometerOn(
        profileId: String,
        vehicleId: String,
        isoDate: String,
    ): VehicleOdometerEntity?

    /** Result: one reading, or `null`. Input: [profileId]; [id]. Changelog: 2027-01-02 — Created. */
    @Query("SELECT * FROM vehicle_odometer WHERE profile_id = :profileId AND id = :id")
    suspend fun findOdometer(
        profileId: String,
        id: String,
    ): VehicleOdometerEntity?

    /** Result: one service, or `null`. Input: [profileId]; [id]. Changelog: 2027-01-02 — Created. */
    @Query("SELECT * FROM vehicle_service WHERE profile_id = :profileId AND id = :id")
    suspend fun findService(
        profileId: String,
        id: String,
    ): VehicleServiceEntity?

    /**
     * Result: the vehicle's row for one kind of renewal, or `null`.
     * Input:  [profileId]; [vehicleId]; [item]. Changelog: 2027-01-02 — Created.
     */
    @Query("SELECT * FROM vehicle_renewal WHERE profile_id = :profileId AND vehicle_id = :vehicleId AND item = :item")
    suspend fun findRenewal(
        profileId: String,
        vehicleId: String,
        item: String,
    ): VehicleRenewalEntity?

    /** Result: every vehicle row — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM vehicle WHERE profile_id = :profileId")
    suspend fun allVehicles(profileId: String): List<VehicleEntity>

    /** Result: every odometer row — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_odometer WHERE profile_id = :profileId")
    suspend fun allOdometer(profileId: String): List<VehicleOdometerEntity>

    /** Result: every service row — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_service WHERE profile_id = :profileId")
    suspend fun allServices(profileId: String): List<VehicleServiceEntity>

    /** Result: every renewal row — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM vehicle_renewal WHERE profile_id = :profileId")
    suspend fun allRenewals(profileId: String): List<VehicleRenewalEntity>
}

/**
 * The conversation (issue 10.5; §19, CHT-004, ARC-005).
 *
 * Why:  chat's own table, and the only one whose delete is **hard**: §19 promises a conversation
 *       can be forgotten, and a tombstone is not forgetting.
 * What: one upsert, the live read, and the clear.
 * Result: one place that touches `chat_message`.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
@Dao
interface ChatDao {
    /** Result: the turn exists, replacing any with the same id. Input: [row]. Output: none. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: ChatMessageEntity)

    /** Result: the conversation, oldest first. Input: [profileId]. */
    @Query("SELECT * FROM chat_message WHERE profile_id = :profileId ORDER BY asked_at_utc_millis")
    fun observeMessages(profileId: String): Flow<List<ChatMessageEntity>>

    /**
     * Result: the conversation is gone — a hard delete (CHT-004). Input: [profileId].
     * Output: the number of rows removed.
     */
    @Query("DELETE FROM chat_message WHERE profile_id = :profileId")
    suspend fun deleteAll(profileId: String): Int
}

/**
 * The cached daily closes AI-MKT scores (issue 10.7; §30, ARC-005).
 *
 * Why:  the series is the engine's entire input, so this is the one place it is written and read.
 *       The upsert replaces by `(profile, key, day)` rather than appending, because a second
 *       refresh on the same day is a correction and two points for one day would weight that day
 *       twice in every average the engine takes.
 * What: the upsert, the per-instrument read, the archive read, and the pruning query.
 * Result: one place that touches `market_close`.
 * Changelog: 2026-09-27 — Created for issue 10.7.
 */
@Dao
interface MarketCloseDao {
    /** Result: the close exists; a second one for the same day replaces it. Input: [row]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: MarketCloseEntity)

    /** Result: every live close for the profile, oldest first. Input: [profileId]. */
    @Query(
        "SELECT * FROM market_close WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY price_key, close_iso_date",
    )
    fun observeCloses(profileId: String): Flow<List<MarketCloseEntity>>

    /** Result: one instrument's series, oldest first. Input: [profileId]; [priceKey]. */
    @Query(
        "SELECT * FROM market_close WHERE profile_id = :profileId AND price_key = :priceKey " +
            "AND deleted_at_utc_millis IS NULL ORDER BY close_iso_date",
    )
    suspend fun seriesFor(
        profileId: String,
        priceKey: String,
    ): List<MarketCloseEntity>

    /** Result: every row — the archive's read. Input: [profileId]. */
    @Query("SELECT * FROM market_close WHERE profile_id = :profileId")
    suspend fun allCloses(profileId: String): List<MarketCloseEntity>
}

/**
 * Reads and writes appliances and what has been done to them (issue 13.2; §12, ADR-0070).
 *
 * Why:  AI-APP is pure and reads nothing; these are the rows a repository would hand it. Every
 *       query here filters on `profile_id`, which is what `ProfileScopingTest` requires of a table
 *       carrying one — an appliance belongs to a household member, and so does what they paid to
 *       service it.
 * What: one observe and one upsert per table, plus the two history reads a prediction needs.
 * Result: the storage side of §12's appliance clause; [OwnershipDao] adds what its screen needs
 *       (ADR-0090).
 */
@Dao
interface ApplianceDao {
    /**
     * Inserts an appliance, replacing one with the same id.
     * Result: the row is present afterwards. Input: [appliance]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(appliance: ApplianceEntity)

    /**
     * Observes a profile's live appliances.
     * Result: emits on every change; excludes soft-deleted rows; oldest first so the order a list
     *         renders in is stable rather than whatever SQLite returns.
     * Input:  [profileId]. Output: `Flow<List<ApplianceEntity>>`.
     */
    @Query(
        "SELECT * FROM appliance WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY created_at_utc_millis",
    )
    fun observeAll(profileId: String): Flow<List<ApplianceEntity>>

    /**
     * Records a service visit.
     * Result: the row is present. Input: [service]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertService(service: ApplianceServiceEntity)

    /**
     * One appliance's service history, newest first.
     * Result: what the engine dates the next service from. Input: [profileId]; [applianceId].
     * Output: `List<ApplianceServiceEntity>`.
     */
    @Query(
        "SELECT * FROM appliance_service WHERE profile_id = :profileId " +
            "AND appliance_id = :applianceId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY serviced_iso_date DESC",
    )
    suspend fun servicesFor(
        profileId: String,
        applianceId: String,
    ): List<ApplianceServiceEntity>

    /**
     * Records a consumable replacement.
     * Result: the row is present. Input: [consumable]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsumable(consumable: ApplianceConsumableEntity)

    /**
     * One appliance's consumable replacements, newest first.
     * Result: what restarts each item's own clock. Input: [profileId]; [applianceId].
     * Output: `List<ApplianceConsumableEntity>`.
     */
    @Query(
        "SELECT * FROM appliance_consumable WHERE profile_id = :profileId " +
            "AND appliance_id = :applianceId AND deleted_at_utc_millis IS NULL " +
            "ORDER BY replaced_iso_date DESC",
    )
    suspend fun consumablesFor(
        profileId: String,
        applianceId: String,
    ): List<ApplianceConsumableEntity>
}

/**
 * Where imported rows came from (schema 33; §20.1, §33, ADR-0078).
 *
 * Why:  §33 promises "statement-grade provenance" and nothing could supply it, because the table
 *       did not exist. These are the queries that answer the question the promise implies: given a
 *       transaction, which run brought it in, and what did that run cover?
 * What: writes a batch, lists a profile's batches, and resolves a transaction back to its batch.
 * Result: the storage side of §33's second AA promise, with no ingest path on it yet.
 * Changelog: 2026-10-10 — Created (schema 33).
 */
@Dao
interface ImportBatchDao {
    /**
     * Inserts a batch, replacing one with the same id.
     * Result: the row is present afterwards. Input: [batch]. Output: none (suspends).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(batch: ImportBatchEntity)

    /**
     * Observes a profile's import history, newest first.
     * Result: what a future "where did this data come from" screen renders.
     * Input:  [profileId]. Output: a `Flow` of the live batches.
     */
    @Query(
        "SELECT * FROM import_batches WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL ORDER BY started_at_utc_millis DESC, id",
    )
    fun observeFor(profileId: String): Flow<List<ImportBatchEntity>>

    /**
     * Finds one batch, scoped to the profile that owns it.
     * Why:    **both** parameters, never the id alone. This is the lookup
     *         `TransactionRepository` uses to refuse a write naming a batch that does not exist,
     *         and an id-only read would accept another profile's batch — turning the integrity
     *         check into a way to link one profile's transaction to another's import.
     * Result: the batch, or `null` when no live batch in that profile has that id.
     * Input:  [profileId]; [id]. Output: `ImportBatchEntity?`.
     */
    @Query(
        "SELECT * FROM import_batches WHERE profile_id = :profileId AND id = :id " +
            "AND deleted_at_utc_millis IS NULL",
    )
    suspend fun find(
        profileId: String,
        id: String,
    ): ImportBatchEntity?

    /**
     * Whether a batch exists in the same profile as an account — the integrity check, as one read.
     * Why:    `TransactionRepository` holds an account id and a batch id, and must refuse a write
     *         unless both belong to one profile. Asking for the account and then the batch would be
     *         two round trips and would put the profile comparison in Kotlin, where a later edit
     *         could drop it; the join states the rule once, in the place the rule is about.
     * Result: true only when a live batch with that id shares a profile with that account.
     * Input:  [batchId]; [accountId]. Output: `Boolean`.
     */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM import_batches b " +
            "INNER JOIN account a ON a.profile_id = b.profile_id " +
            "WHERE b.id = :batchId AND a.id = :accountId " +
            "AND b.deleted_at_utc_millis IS NULL)",
    )
    suspend fun existsForAccount(
        batchId: String,
        accountId: String,
    ): Boolean

    /**
     * The batch one transaction arrived in — §33's question, asked directly.
     * Why:    a join rather than two reads, because the caller holds a transaction id and nothing
     *         else; making it fetch the row first only to read one column back out would put the
     *         `null`-means-not-imported case in two places instead of one.
     * Result: the batch, or `null` when the row was not imported or its batch is gone.
     * Input:  [transactionId]. Output: `ImportBatchEntity?`.
     */
    @Query(
        "SELECT b.* FROM import_batches b " +
            "INNER JOIN transactions t ON t.import_batch_id = b.id AND t.profile_id = b.profile_id " +
            "WHERE t.id = :transactionId AND b.deleted_at_utc_millis IS NULL",
    )
    suspend fun forTransaction(transactionId: String): ImportBatchEntity?
}
