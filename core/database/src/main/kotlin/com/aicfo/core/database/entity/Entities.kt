package com.aicfo.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/*
 * The base schema: profile, account, transaction, category (SRS §20; MNY-001, TIM-001/002, DB-003).
 *
 * Why:  these four are what issue 1.6's acceptance criteria name, and they are the tables whose
 *       shape is already settled by the SRS. The design spec lists nine more (budget, goal,
 *       investment_lot, insight, consent, audit_log …), but each is defined by its own feature
 *       issue — and under DB-003 a wrong column guessed today costs a migration tomorrow, while a
 *       table added later is a trivial non-destructive one. So the expensive mistake is building
 *       ahead, not building narrow.
 * What: Room entities carrying the three invariants that apply to every table in this app —
 *       money as `Long` paise, timestamps as UTC epoch millis with date-only fields as ISO
 *       strings, and soft delete plus per-profile scoping on every row.
 * Result: an encrypted schema later features extend rather than rewrite.
 *
 * **Why every profile-scoped entity carries `@Serializable` (issue 5.4).** §5.10's export is a
 * lossless dump of these tables, so the archive's shape *is* the schema — and the obvious
 * alternative, a parallel set of hand-written DTOs with mappers both ways, is less safe rather than
 * more. Fifteen tables and 156 columns of mapper have exactly one failure mode: somebody adds a
 * column, forgets the DTO, and every future export silently drops that data with no test able to
 * notice. Serialising the entities makes that unrepresentable — a new column is in the archive the
 * moment it is in the table.
 *
 * The cost is that a **Kotlin property rename changes the archive format**, because kotlinx
 * serialises by property name. `ArchiveFormatTest` pins every field name for exactly that reason:
 * the format is a contract with files already on users' phones, and it should take a red build to
 * change it. `AuditLogEntity` is deliberately *not* serialisable — see [AuditLogEntity].
 * Changelog: 2026-07-25 — Created for issue 1.6 (profile, account, transaction, category).
 *
 * **Invariants, enforced by review and by the `:lint` detectors from issue 1.5:**
 * - **MNY-001** — every amount column is `Long` minor units (paise). A `Double` here fails lint.
 * - **TIM-001/002** — instants are `…UtcMillis: Long`; a date the user picked is an ISO
 *   `LocalDate` string, never a midnight timestamp, because midnight depends on a time zone that
 *   can change under a stored value.
 * - **Soft delete** — `deletedAtUtcMillis` is set instead of deleting the row, so an accidental
 *   delete is recoverable and a sync can still see the tombstone. Every query filters it.
 * - **Per-profile scoping** — every row carries `profileId`; no query may span profiles.
 */

/**
 * A household — the row above the profile (issue 13.1; §27, §33, ADR-0069).
 *
 * Why:  §27/§33 describe several people sharing one app. ADR-0069 §1 models that as one row above
 *       the profile rather than a column inside it, and rejected a `household_member` join table:
 *       nothing in the SRS asks for a profile in two households, and a join would turn "which
 *       household is this profile in?" into a query when the app already has the profile row
 *       loaded.
 *
 *       This table deliberately carries **no** `profile_id` and **no** money. It is not a
 *       profile-scoped table, so `ProfileScopingTest` does not govern it, and there is nothing in
 *       it that could leak between members — a display name and when it was created. Every figure
 *       a household view shows is composed from per-profile engine runs instead (ADR-0069 §3).
 * What: the identity of the household an installation's profiles belong to.
 * Result: a Room row in `household`, one per installation in v1 (household mode is off —
 *       `HouseholdMode.IS_ENABLED`).
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-10-03 — Created for issue 13.1 at schema version 30.
 */
@Serializable
@Entity(tableName = "household")
data class HouseholdEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    /** What the user calls this household. Never a person's name by default. */
    @ColumnInfo(name = "display_name")
    val displayName: String,
    /** UTC epoch millis (TIM-001). For the row the migration backfills, the oldest profile's date. */
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
) {
    companion object {
        /**
         * The household every v1 installation has.
         *
         * Why:  household mode is off, so there is exactly one. Holding its id as a constant means
         *       the migration's SQL default, a fresh install's seed and any test all name the same
         *       row instead of three string literals drifting apart.
         */
        const val DEFAULT_ID: String = "household-default"

        /** The name the default household is created with; the user can change it later. */
        const val DEFAULT_DISPLAY_NAME: String = "My household"
    }
}

/**
 * A person using the app. One profile per household member.
 * Why:    every other row is scoped to a profile, and the profile owns the time zone all calendar
 *         logic resolves in (TIM-001) — which is why `Clock` reads its zone from settings rather
 *         than the device.
 * Result: the root record everything else hangs off.
 * Input:  see the constructor. Output: a Room row in `profile`.
 * Changelog: 2026-07-25 — Created for issue 1.6.
 */
@Serializable
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    /** IANA zone id, e.g. `Asia/Kolkata`. The profile time zone TIM-001 refers to. */
    @ColumnInfo(name = "time_zone_id")
    val timeZoneId: String,
    /** ISO-4217, e.g. `INR`. A `Money` is single-currency; this says which. */
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    /**
     * The household this profile belongs to (issue 13.1, schema 30; ADR-0069 §1).
     *
     * Not null: every profile is in exactly one household. The migration adds the column with
     * [HouseholdEntity.DEFAULT_ID] as its SQL default, so an upgrading user and a fresh install
     * land in the same shape and the value is never absent. The same default is declared here, so
     * Room's exported schema and the hand-written migration agree rather than merely coinciding.
     *
     * **Declared last on purpose.** `ALTER TABLE ... ADD COLUMN` appends, so a column declared
     * mid-list would make the exported `createSql` disagree with the column order a migrated
     * database actually has. Keeping it last also leaves every positional `ProfileEntity(...)` in
     * the test fixtures compiling unchanged.
     */
    @ColumnInfo(name = "household_id", defaultValue = "'${HouseholdEntity.DEFAULT_ID}'")
    val householdId: String = HouseholdEntity.DEFAULT_ID,
)

/**
 * A place money sits — one of the eleven types FR-ACC-001 names.
 * Why:    balances are the input to net worth and Safe-to-Spend, so the amount columns are the
 *         first place MNY-001 has to hold.
 * Result: a Room row in `account`, scoped to one profile.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-07-25 — Created for issue 1.6.
 *            2026-07-28 — Issue 2.5: `institution` and `archived_at_utc_millis` added at schema
 *            version 4; the type list moved to `AccountType`, which is now its only definition.
 */
@Serializable
@Entity(
    tableName = "account",
    indices = [Index("profile_id"), Index("profile_id", "deleted_at_utc_millis")],
)
data class AccountEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "name")
    val name: String,
    /**
     * An `AccountType.storedValue` (`:core:model`) — the §20.2 vocabulary, e.g. `credit_card`.
     *
     * A plain string with no CHECK constraint, so **a new type is not a migration**; the enum is
     * what keeps a typo from becoming a row every query silently misses. Issue 1.6's doc comment
     * listed six types including `wallet`, which is in no SRS list; issue 2.5 replaced that guess
     * with the enum and dropped `wallet`.
     */
    @ColumnInfo(name = "type")
    val type: String,
    /** MNY-001: paise, never a floating-point rupee value. */
    @ColumnInfo(name = "opening_balance_minor")
    val openingBalanceMinor: Long,
    /**
     * TIM-002: the day the user said the account held [openingBalanceMinor] (schema 37, ADR-0092).
     *
     * Transactions booked before this day are already inside that amount, so they never move the
     * current balance. `null` on every account created before schema 37, and on the demo's: there the
     * amount is what the account held before its first transaction, and every transaction counts.
     */
    @ColumnInfo(name = "balance_stated_on_iso_date")
    val balanceStatedOnIsoDate: String? = null,
    /**
     * MNY-001: paise. **A cache, not the truth (DB-001).**
     *
     * The current balance "is derivable from opening balance + transactions" and is "never mutated
     * ad hoc", so every read derives it — see `AccountDao.observeWithBalances`. This column stays
     * for the nightly integrity job DB-001 describes, which compares the two and raises an
     * adjustment prompt when they disagree (FR-ACC-006, issue 2.7). Recorded in ADR-0007.
     */
    @ColumnInfo(name = "current_balance_minor")
    val currentBalanceMinor: Long,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    /** The bank, issuer or custodian. Free text and optional — cash has none (issue 2.5). */
    @ColumnInfo(name = "institution")
    val institution: String? = null,
    /**
     * Whether this account counts towards net worth (issue 2.6; §20.2, FR-ACC-005).
     *
     * **Distinct from [archivedAtUtcMillis], and both from [deletedAtUtcMillis].** Archiving retires
     * an account the user has closed; this excludes one that is still open and still transacting but
     * is not theirs to count — a company card, or an account held for someone else. An account can
     * be active, used daily, and legitimately outside the total.
     *
     * Defaults to counting: the migration fills every existing row with `1`, and an account the user
     * has said nothing about is one they expect to see in their net worth.
     */
    @ColumnInfo(name = "include_in_networth", defaultValue = "1")
    val includeInNetWorth: Boolean = true,
    /**
     * FR-ACC-007: when the user retired this account, or null while it is active.
     *
     * **Distinct from [deletedAtUtcMillis] on purpose.** A deleted account is a mistake being
     * undone; an archived one is a real account the user closed, and FR-ACC-007 requires its
     * history to survive while it drops out of active totals. Conflating them would lose a closed
     * card's transactions from every past month.
     */
    @ColumnInfo(name = "archived_at_utc_millis")
    val archivedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A single movement of money.
 * Why:    the highest-volume table and the one every engine reads. It carries **both** an instant
 *         and a date on purpose: `occurred_at_utc_millis` orders events exactly, while
 *         `booked_on_iso_date` is the day the user considers it to have happened in their own zone
 *         (TIM-002). Deriving the second from the first at read time would re-open the 23:30 IST
 *         bug `Clock` exists to close.
 * Result: a Room row in `transactions`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-07-25 — Created for issue 1.6.
 *            2026-08-02 — Issue 3.2: `type` and `transfer_id`, so a transfer is one logical record
 *            across two rows (FR-TXN-003) and so transfers can be excluded from spend totals.
 *            2026-08-03 — Issue 3.4: `posted_at_utc_millis`, the record that a future-dated row's
 *            date has arrived (FR-TXN-010).
 *
 * Table named `transactions`: `transaction` is a reserved SQL keyword.
 */
@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index("profile_id", "booked_on_iso_date"),
        Index("account_id"),
        Index("category_id"),
        // Issue 3.2: every read of a transfer starts from this column — collapsing the pair for the
        // list, and finding the sibling leg to delete alongside it.
        Index("transfer_id"),
    ],
)
data class TransactionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "account_id")
    val accountId: String,
    /** MNY-001: paise. Negative is an outflow, positive an inflow. */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    /** TIM-001: the exact instant, UTC epoch millis. */
    @ColumnInfo(name = "occurred_at_utc_millis")
    val occurredAtUtcMillis: Long,
    /** TIM-002: the profile-zone day this belongs to, ISO `yyyy-MM-dd`. Never a midnight timestamp. */
    @ColumnInfo(name = "booked_on_iso_date")
    val bookedOnIsoDate: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    @ColumnInfo(name = "merchant")
    val merchant: String? = null,
    @ColumnInfo(name = "note")
    val note: String? = null,
    /**
     * `manual` | `ocr` | `sms` | `import` | `reconciliation`. Provenance, so the UI can show where a
     * row came from (P-02).
     *
     * `reconciliation` (issue 2.7, FR-ACC-006) marks an adjustment the app posted to close the gap
     * between the derived balance and a statement the user typed. **On that row the source is the
     * rule that fired** — nothing else about it says why it exists, and `note` is deliberately left
     * null rather than holding an un-localised sentence repeating the amount in the column beside it.
     */
    @ColumnInfo(name = "source")
    val source: String,
    /**
     * `expense` | `income` | `transfer_out` | `transfer_in` | `adjustment` (issue 3.2; §20.2).
     *
     * **Direction is stored twice — here and as [amountMinor]'s sign — and they must never
     * disagree.** The guard is that nothing outside `:data:repository` ever supplies this: it is
     * derived at one mapping site from the amount and the write path, and `TransactionType.matches`
     * states the rule once. SQLite cannot carry §20.2's `CHECK` constraint here because `ALTER TABLE
     * … ADD COLUMN` cannot add one, so the invariant lives in a test instead of in the schema.
     *
     * **`defaultValue` is not decoration.** The 5 → 6 migration must add a `NOT NULL` column, which
     * SQLite only permits with a `DEFAULT`; if this annotation omitted it, Room's schema validation
     * would fail against the committed `6.json` at open time on every upgraded install. The
     * migration then rewrites the placeholder into the right value per row.
     */
    @ColumnInfo(name = "type", defaultValue = "'expense'")
    val type: String,
    /**
     * Links the two legs of a transfer (issue 3.2; FR-TXN-003). Null on every other row.
     *
     * Two rows share one id: the outflow from the source account and the inflow to the destination.
     * That is what makes a transfer "a single logical record affecting two accounts atomically" —
     * the pair is found, rendered and deleted by this column, never by matching amounts and dates.
     */
    @ColumnInfo(name = "transfer_id")
    val transferId: String? = null,
    /**
     * When this row's booked day arrived and the app recorded it as posted (issue 3.4; FR-TXN-010).
     * Null while the row is still future-dated.
     *
     * **This column does not gate a single balance, and that is deliberate.** Every amount query —
     * `AccountDao.observeWithBalances`, the net-worth as-of read — bounds on
     * `booked_on_iso_date <= :asOfIsoDate` and continues to, so a scheduled row is out of the
     * figures because of its *date*. If posting were gated on this column instead, a
     * `ScheduledTransactionWorker` deferred by Doze, a powered-off device or a locked session
     * (SEC-002) would leave real money missing from the user's balance until the job next ran. The
     * date cannot be deferred; a job can.
     *
     * What it is for: the worker's **idempotence key** — the `WHERE … IS NULL` clause is what makes
     * a second run in the same day affect zero rows — and a durable record that the rollover
     * happened, which issue 3.7's recurring-auto series and any later "posted today" surface read.
     *
     * Nullable, so `ALTER TABLE … ADD COLUMN` needs no `DEFAULT` and the entity needs no
     * `@ColumnInfo(defaultValue = …)` — the trap [type] documents applies only to `NOT NULL`. The
     * 7 → 8 migration still has to **backfill** it, or every row written before issue 3.4 reads as
     * an unposted one.
     */
    @ColumnInfo(name = "posted_at_utc_millis")
    val postedAtUtcMillis: Long? = null,
    /**
     * The user's nature override, or `null` (issue 4.3; §8.3, `CategoryNature.storedValue`).
     *
     * **`null` does not mean "unknown".** §8.3 makes nature "auto-assigned, user-correctable,
     * learned", and only the middle word needs a column: the automatic nature is derived on read by
     * `:domain:engines:nature` from the account, the category and the user's past corrections. So
     * `null` means "whatever §8.3.1's decision order currently says", and a value here means "the
     * user disagreed, and this is what they said instead".
     *
     * Storing the *resolved* nature would put a derived value on disk, where a rulebook edit leaves
     * it stale and needs a recompute job — the shape that already bit the net-worth series in issue
     * 3.10. It would also make this column's meaning ambiguous: there would be no way to tell a
     * value the engine wrote from one the user chose, and the learned tier (§8.3.1 step 4) reads
     * exactly that distinction.
     */
    @ColumnInfo(name = "nature")
    val nature: String? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    /**
     * The tax on this bill — in practice GST — in paise (MNY-001). Schema 32; §33, ADR-0077.
     *
     * Why:  §33's forward-compatibility table promised "GST fields captured by OCR are stored even
     *       before business reports exist", and until now they were not. The receipt engine has
     *       extracted the figure since issue 3.8 and `ReceiptReviewScreen` has **shown it to the
     *       user**, but `TransactionDraft` had nowhere to put it and this table had no column, so
     *       every GST figure the app read was discarded the moment the screen closed.
     *
     *       That was not an ordinary missing feature. Receipt images stay on-device and out of
     *       backups (ADR-0023, P-01) and the erase path destroys them, so a figure not captured at
     *       scan time cannot be recovered later — which is exactly what the forward-compatibility
     *       promise existed to prevent. The column is cheap; the history is not replaceable.
     *
     * **Null, not zero.** `null` means "no tax figure was read", which is the common case for a
     * manually typed row and for a receipt with no GST line. Zero means "the bill said zero tax" —
     * a real and different statement, and a zero-rated supply is a thing. Collapsing them would
     * make the business reports this enables unable to tell "unknown" from "exempt" (P-03).
     *
     * **Declared last on purpose.** `ALTER TABLE ... ADD COLUMN` appends, so a column declared
     * mid-list would make the exported `createSql` disagree with the column order a migrated
     * database actually has — the same reasoning `profile.household_id` carries (issue 13.1).
     */
    @ColumnInfo(name = "tax_minor")
    val taxMinor: Long? = null,
    /**
     * The import run this row arrived in — §33's "statement-grade provenance". Schema 33; ADR-0078.
     *
     * Why:  §33 promised `import_batches` from v1 and ADR-0074 found it had never been built, so
     *       there was nowhere to record **which fetch a row came from**. Without it a duplicate
     *       import cannot be traced to the pull that caused it, and a user who imports the same
     *       statement twice has no way to tell the app which copy to keep.
     *
     * **Null, not a sentinel batch.** `null` means this row was not imported at all — which is
     * every manual, OCR, SMS and recurring row, and will stay the overwhelming majority. It never
     * means "imported, origin unknown": a non-null value always names a row in `import_batches`,
     * and `TransactionRepository` refuses a write whose batch does not exist in the same profile.
     * There are no foreign keys in this schema (issue 1.6 chose application-level integrity), so
     * that refusal **is** the constraint.
     *
     * **Declared last on purpose**, for the reason [taxMinor] gives: `ALTER TABLE ... ADD COLUMN`
     * appends, and a column declared mid-list makes the exported `createSql` disagree with the
     * column order a migrated database actually has.
     */
    @ColumnInfo(name = "import_batch_id")
    val importBatchId: String? = null,
    /**
     * The payee name this row arrived with, kept once the user edits the name, category or type
     * (schema 34, FR-TXN-005).
     *
     * Null until the first edit, then never overwritten: a second rename ("Claude" → "Anthropic")
     * keeps the first spelling ("playstore@ybl"), because the bank's spelling is what the next SMS
     * will carry. `MerchantEditRepository` reads it to give a new import the user's name, category
     * and type, so the rename is learned from the ledger itself rather than a separate alias table.
     *
     * Changelog: 2026-12-20 — Created (merchant edit, schema 34).
     */
    @ColumnInfo(name = "merchant_raw")
    val merchantRaw: String? = null,
    /**
     * The recharge plan the user tagged this row with ("₹299 · 28 days"), or null (schema 35,
     * FR-TXN-006).
     *
     * One payee can carry several recurring costs — Jio's 28-day and 84-day plans, and data add-ons
     * between them. The detector splits a payee into price tiers on its own; this tag is the user's
     * override, so a plan stays one series through a price rise.
     *
     * Changelog: 2026-12-20 — Created.
     */
    @ColumnInfo(name = "recurring_plan")
    val recurringPlan: String? = null,
)

/**
 * One line of a split transaction (issue 3.3; FR-TXN-004, §20.1).
 *
 * Why:    a ₹1,000 supermarket trip is groceries *and* household *and* a bottle of wine, and
 *         FR-TXN-004 requires "N lines with independent categories" whose amounts "sum exactly to
 *         the parent amount". One `category_id` on the parent cannot express that, so the lines get
 *         their own rows.
 *
 *         **A line does not move money.** The parent transaction holds the amount and is what every
 *         balance sums (DB-001, ADR-0007); these rows only say how that one amount is *attributed*.
 *         That is the whole reason this is a child table rather than more rows in `transactions`,
 *         where the parent and its lines would both land in the balance and double-count it —
 *         see `docs/adr/0009-splits-as-a-child-table.md`.
 * Result: a Room row in `transaction_splits`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-02 — Created for issue 3.3 (FR-TXN-004).
 *
 * **`profile_id` is denormalised onto the line**, duplicating the parent's. It is not redundant
 * bookkeeping: `DemoDao`'s wipe and its residue count are both profile-scoped single-table queries
 * (ADR-0006), and a table they cannot reach by `profile_id` alone would leave residue behind when a
 * demo is exited. `MigrationSafetyTest` enforces the same rule on every table but `audit_log`.
 */
@Serializable
@Entity(
    tableName = "transaction_splits",
    indices = [
        // Every read starts from the parent: "what are this transaction's lines?".
        Index("transaction_id"),
        // The demo wipe and the residue count both scope by profile.
        Index("profile_id"),
        Index("category_id"),
    ],
)
data class TransactionSplitEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "transaction_id")
    val transactionId: String,
    /**
     * MNY-001: paise, signed **the same way as the parent**.
     *
     * A line of an expense is negative like its parent, so `SUM(lines) = parent.amount_minor` is a
     * plain comparison of two signed figures rather than a rule about magnitudes — which is exactly
     * what FR-TXN-004's "sum exactly to the parent amount" asks to be checkable.
     */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    /**
     * The category this line is attributed to. Null until issue 4.1 gives a real profile any
     * categories at all — the same state `transactions.category_id` is in.
     */
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A free-text label the user can attach to any number of transactions (issue 3.6; §20.1).
 *
 * Why:    FR-TXN-007 requires the list to be searchable by tag and FR-TXN-008 requires bulk retag,
 *         and neither is expressible with a column on `transactions` — a transaction has "tags
 *         (many)" (SRS §5.3) and a tag belongs to many transactions. §20.1 names the two tables this
 *         and [TransactionTagEntity] implement.
 *
 *         **A tag is not a category, and the difference is load-bearing.** A category answers "what
 *         kind of spending was this?", is exactly one per transaction, and drives budgets and the
 *         need/want/invest nature (issue 4.3). A tag answers "what was this *for*?" — `goa-trip`,
 *         `reimbursable`, `business` — is unlimited per transaction, and drives nothing but search.
 *         Modelling them as one thing would put `goa-trip` in a budget envelope.
 * Result: a Room row in `tags`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007, FR-TXN-008).
 *
 * **The unique index is on `(profile_id, name)`, not on `name`.** Two profiles — a real one and the
 * demo — may each have a `travel` tag, and they are different rows; a global unique index would make
 * entering the demo fail on the second profile's first collision.
 */
@Serializable
@Entity(
    tableName = "tags",
    indices = [Index(value = ["profile_id", "name"], unique = true)],
)
data class TagEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /**
     * The label as the user typed it, trimmed.
     *
     * **Case is preserved but uniqueness is not case-sensitive** — the repository lower-cases before
     * looking a tag up, so `Travel` and `travel` resolve to one row rather than becoming two chips
     * the user cannot tell apart. Storing what they typed is what keeps the chip reading `Travel`.
     */
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * Attaches one [TagEntity] to one [TransactionEntity] (issue 3.6; §20.1).
 *
 * Why:    the many-to-many join. A row here is the *only* statement that a transaction carries a
 *         tag — there is no denormalised copy on `transactions`, so retagging touches this table
 *         alone and no second representation can drift out of step with it.
 * Result: a Room row in `transaction_tags`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007, FR-TXN-008).
 *
 * **`profile_id` is denormalised onto the join**, for exactly the reason [TransactionSplitEntity]
 * carries one: `DemoDao`'s wipe and its residue count are profile-scoped single-table deletes
 * (ADR-0006), and a table they cannot reach by `profile_id` alone leaves residue behind when the
 * demo is exited. `MigrationSafetyTest` enforces it on every table but `audit_log`.
 *
 * **Soft-deleted rather than removed**, like everything else here (DB-002): untagging is undoable,
 * and a hard `DELETE` in a bulk retag would be the one irreversible step in an otherwise reversible
 * feature.
 */
@Serializable
@Entity(
    tableName = "transaction_tags",
    indices = [
        // "which tags does this transaction have?" — the detail sheet and the list projection.
        Index("transaction_id"),
        // "which transactions carry this tag?" — the tag filter's `EXISTS` clause.
        Index("tag_id"),
        // The demo wipe and the residue count both scope by profile.
        Index("profile_id"),
    ],
)
data class TransactionTagEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "transaction_id")
    val transactionId: String,
    @ColumnInfo(name = "tag_id")
    val tagId: String,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A spending category, optionally nested one level under a parent.
 * Why:    categorisation drives budgets and every insight, and `nature` is what separates a need
 *         from a want from an investment — the distinction the advice layer is built on.
 * Result: a Room row in `category`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-07-25 — Created for issue 1.6.
 */
@Serializable
@Entity(
    tableName = "category",
    indices = [Index("profile_id"), Index("parent_id")],
)
data class CategoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "parent_id")
    val parentId: String? = null,
    /** `need` | `want` | `invest` | `asset` | `liability`. Set by issue 4.3's classifier. */
    @ColumnInfo(name = "nature")
    val nature: String,
    /** True for the seeded defaults, so a user-created category can be told apart from ours. */
    @ColumnInfo(name = "is_system")
    val isSystem: Boolean,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A planned amount for one kind of spending in one month (issue 2.3; FR-BUD-001, FR-ONB-002).
 *
 * Why:    FR-BUD-001 allows a budget "per category or category-group", and at first run there are
 *         no categories at all — issue 4.1 builds the editor. So the row supports both: a budget
 *         either names a [categoryId] or, when it does not, carries a [nature] and is an envelope
 *         for a whole group. Quick setup writes the second kind; issue 4.4's editor will write the
 *         first, into these same columns rather than a new table.
 * Result: a Room row in `budget`, added at schema version 3 by issue 2.3.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-07-27 — Created for issue 2.3 (FR-ONB-002, FR-BUD-001).
 *
 * **Both foreign keys are deliberately nullable**, and both are filled in by a later issue: 4.1
 * attaches categories, and neither exists at onboarding. Under DB-003 a nullable column added now
 * is free, while a NOT NULL one guessed now would need a migration to relax.
 *
 * **[source], [ruleId] and [ruleVersion] are the P-02 trail.** A budget the app proposed must be
 * able to say which rule proposed it and at what version, or the user's drill-down shows a number
 * with no derivation (AI-ARC-006). A budget the user typed carries `source = manual` and no rule.
 */
@Serializable
@Entity(
    tableName = "budget",
    indices = [
        Index("profile_id", "period_start_iso_date"),
        Index("category_id"),
    ],
)
data class BudgetEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** Set when this budget is for one category (issue 4.4); null for a nature-level envelope. */
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    /** `need` | `want` | `invest`. Set when [categoryId] is null — the group this envelope covers. */
    @ColumnInfo(name = "nature")
    val nature: String? = null,
    /** TIM-002: the first day of the budget month, ISO `yyyy-MM-dd`. Never a midnight timestamp. */
    @ColumnInfo(name = "period_start_iso_date")
    val periodStartIsoDate: String,
    /** MNY-001: paise. */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    /** FR-BUD-001's optional rollover of an unused amount. Off by default. */
    @ColumnInfo(name = "rollover_enabled")
    val rolloverEnabled: Boolean = false,
    /** `quick_setup` | `manual` | `suggested`. Where the figure came from (P-02). */
    @ColumnInfo(name = "source")
    val source: String,
    /** The rulebook row that produced this amount, or null when the user typed it (AI-ARC-006). */
    @ColumnInfo(name = "rule_id")
    val ruleId: String? = null,
    @ColumnInfo(name = "rule_version")
    val ruleVersion: String? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A record that the user has already been told about one budget crossing one band (issue 4.5;
 * FR-BUD-004).
 *
 * Why:    "alert at 80% and 100%" is only half a requirement — the other half is *not* alerting
 *         again on the next transaction, and the one after that. A user notified every time they
 *         spend a rupee past 80% learns to dismiss the channel, which costs them the 100% message
 *         that mattered. Something therefore has to remember what has been said.
 *
 *         **The unique index is that memory, not a flag on `budget`.** `UNIQUE(profile_id,
 *         budget_id, month_start, band)` makes re-notification structurally impossible rather than
 *         conditionally avoided: the insert of a second WARN for the same month fails, whatever the
 *         calling code believes. A boolean column would have needed a read-then-write that two
 *         concurrent workers could interleave, and would have had no room for the *second* band —
 *         crossing 80% and later 100% must produce two messages, and does, because the band is part
 *         of the key.
 *
 *         It doubles as the §29 audit row: it records which rule fired, at which version, and when
 *         the user was told (AI-ARC-006, P-02).
 * What:   one row per (budget, month, band) the app has notified.
 * Result: a Room row in `budget_alert`, added at schema version 14 by issue 4.5.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-13 — Created for issue 4.5 (FR-BUD-004).
 *
 * **No amounts are stored.** The figures the notification quoted are derivable from the budget and
 * the transactions at any time, and a copy here would be a second version of the truth that could
 * disagree with the screen. What cannot be re-derived — that a person was interrupted — is what the
 * row holds.
 */
@Serializable
@Entity(
    tableName = "budget_alert",
    indices = [
        Index("profile_id", "budget_id", "month_start_iso_date", "band", unique = true),
        Index("profile_id", "month_start_iso_date"),
    ],
)
data class BudgetAlertEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The `budget` row this alert is about. */
    @ColumnInfo(name = "budget_id")
    val budgetId: String,
    /** Denormalised from the budget so the banner can group without a join. Null for an envelope. */
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    /** TIM-002: the first day of the budget month, ISO `yyyy-MM-dd`. Part of the unique key. */
    @ColumnInfo(name = "month_start_iso_date")
    val monthStartIsoDate: String,
    /** `WARN` | `EXCEEDED` — `BudgetAlertBand.name`. Part of the unique key, so both can fire. */
    @ColumnInfo(name = "band")
    val band: String,
    /** The rulebook row that set this band, and its version (AI-ARC-006, P-02). */
    @ColumnInfo(name = "rule_id")
    val ruleId: String,
    @ColumnInfo(name = "rule_version")
    val ruleVersion: String,
    /** TIM-001: when the user was actually told, UTC epoch millis. */
    @ColumnInfo(name = "notified_at_utc_millis")
    val notifiedAtUtcMillis: Long,
)

/**
 * The record that a closed month's budget review has been shown to the user (issue 4.6; §5.5).
 *
 * Why:    `RULE-BUD-REVIEW.review_once_per_month` is documentation, not enforcement — the same
 *         split `BudgetAlertEntity` draws. Without a persisted claim, reopening the budgets screen
 *         after dismissing last month's review would compute the identical `BudgetReview` again
 *         and show the card straight back, since the engine is pure and the closed month's data
 *         does not change. **Keyed by (profile, month) alone, not per category** — this is a
 *         review-and-move-on card, not a persistent per-finding status like the alert bands, so
 *         one dismissal closes the whole month (ADR-0020).
 * What:   one row per (profile, reviewed month) once the user has dismissed or acted on it.
 * Result: a Room row in `budget_review`, added at schema version 15 by issue 4.6.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-15 — Created for issue 4.6 (FR-BUD-*, §5.5).
 *
 * **No per-category detail is stored**, for the reason `BudgetAlertEntity` gives for amounts: the
 * totals are derivable from the budget and the transactions at any time, and a copy here could
 * disagree with the screen. The totals are still stamped, purely as an audit trail (AI-ARC-006,
 * P-02) of what the reviewed month looked like at the moment it was dismissed.
 */
@Serializable
@Entity(
    tableName = "budget_review",
    indices = [
        Index("profile_id", "month_start_iso_date", unique = true),
    ],
)
data class BudgetReviewEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** TIM-002: the first day of the **reviewed** (closed) month, ISO `yyyy-MM-dd`. */
    @ColumnInfo(name = "month_start_iso_date")
    val monthStartIsoDate: String,
    /** The rulebook row that produced this review, and its version (AI-ARC-006, P-02). */
    @ColumnInfo(name = "rule_id")
    val ruleId: String,
    @ColumnInfo(name = "rule_version")
    val ruleVersion: String,
    /** Audit-only snapshot of the reviewed month's totals (MNY-001), not re-read by the app. */
    @ColumnInfo(name = "total_budgeted_minor")
    val totalBudgetedMinor: Long,
    @ColumnInfo(name = "total_actual_minor")
    val totalActualMinor: Long,
    /** TIM-001: when the user dismissed or acted on the review, UTC epoch millis. */
    @ColumnInfo(name = "reviewed_at_utc_millis")
    val reviewedAtUtcMillis: Long,
)

/**
 * A money movement the user expects to repeat (issue 2.3; FR-ONB-002, FR-TXN-006).
 *
 * Why:    quick setup captures a salary and a rent that recur every month, and FR-TXN-006 describes
 *         the same shape arriving the other way — proposed by the detector in issue 3.7 and
 *         confirmed by the user. Both are the same row, which is why [isConfirmed] exists rather
 *         than the two living in separate tables: a rule the user has not confirmed must not start
 *         creating transactions.
 * Result: a Room row in `recurring_rule`, added at schema version 3 by issue 2.3.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-07-27 — Created for issue 2.3 (FR-ONB-002, FR-TXN-006).
 *
 * **[amountMinor] is signed exactly as `transactions` is** — positive is an inflow, negative an
 * outflow — so a rule that fires produces a transaction without anything re-deciding the sign.
 *
 * **[seedKind] rather than a stored English label.** §21.6 puts every user-visible string in
 * `strings.xml`; a row holding "Rent or EMI" could never be translated. Quick setup writes a code
 * the UI resolves to a string resource, and [name] stays null and reserved for issue 3.7's rules,
 * which are named after a real merchant and so *are* data rather than copy.
 */
@Serializable
@Entity(
    tableName = "recurring_rule",
    indices = [
        Index("profile_id", "next_due_iso_date"),
        Index("account_id"),
    ],
)
data class RecurringRuleEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** Which account it moves through. Null until issue 2.5 gives the user an account to attach. */
    @ColumnInfo(name = "account_id")
    val accountId: String? = null,
    /** Attached by issue 4.1/4.3 once categories exist. */
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    /** A user- or merchant-supplied name (issue 3.7). Null for quick-setup rows — see [seedKind]. */
    @ColumnInfo(name = "name")
    val name: String? = null,
    /** `income` | `rent_emi` | `savings` for a quick-setup row; null otherwise. A code, not copy. */
    @ColumnInfo(name = "seed_kind")
    val seedKind: String? = null,
    /** MNY-001: paise, signed. Negative is an outflow, positive an inflow — as in `transactions`. */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    /** `monthly`. A string, so a new cadence is not a migration. */
    @ColumnInfo(name = "cadence")
    val cadence: String,
    /** TIM-002: the next occurrence, ISO `yyyy-MM-dd`. */
    @ColumnInfo(name = "next_due_iso_date")
    val nextDueIsoDate: String,
    /** `quick_setup` | `detected` | `manual`. Provenance, so the UI can show where it came from. */
    @ColumnInfo(name = "source")
    val source: String,
    /** FR-TXN-006: false until the user confirms. An unconfirmed rule creates nothing. */
    @ColumnInfo(name = "is_confirmed")
    val isConfirmed: Boolean = false,
    /**
     * FR-TXN-006: when the user said "not recurring", UTC epoch millis (TIM-001); null otherwise.
     *
     * **Deliberately not [deletedAtUtcMillis].** A tombstone means "this rule is gone"; a dismissal
     * means "the detector was right that this merchant repeats, and the user still does not want a
     * rule for it". Only the second must stop the detector proposing the same series next week, and
     * a soft-deleted row cannot say that without also lying to every read that filters tombstones.
     */
    @ColumnInfo(name = "dismissed_at_utc_millis")
    val dismissedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * One security event. Never anything about the person it happened to.
 *
 * Why:    §21.6 bans PII and amounts from logs and routes security events here instead. That only
 *         works if the table has nowhere to put PII, which is why there is no free-text column:
 *         [event] and [method] hold `AuditEvent`/`AuditMethod` constant names, both closed sets.
 *         A reviewer can confirm the rule by reading the four columns rather than by auditing every
 *         call site.
 * Result: a Room row in `audit_log`, added at schema version 2 by issue 2.2.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-07-26 — Created for issue 2.2 (SEC-002, §21.6).
 *
 * **Three deliberate absences.**
 * - **No `profile_id`.** Unlike every other table this is not per-profile: the app lock gates the
 *   whole app before any profile is selected, so at unlock time there is no profile to scope to.
 * - **No soft delete.** A security log a caller can quietly retire is not a security log. Rows go
 *   only when the whole database does (erase-all, SEC-006).
 * - **No `updated_at`.** An event happened at an instant; it is never edited.
 *
 * **A fourth absence, added by issue 5.4: no `@Serializable`, so it is not in the export.** The
 * first absence forces it — with no `profile_id` there is no way to scope this table to the profile
 * being exported, and 5.4's import *replaces* what it restores, so including it would mean either
 * erasing security events or duplicating them. The design spec's data-model bullet lists
 * `audit_log` among the portable tables; the schema it describes cannot support that, and the
 * schema is right. See ADR-0023. A security log is also a record of what happened on *this device*,
 * not the user's financial data to carry to another one.
 */
@Entity(
    tableName = "audit_log",
    indices = [Index("occurred_at_utc_millis")],
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    /** An `AuditEvent` constant name. A code from a closed set, never a sentence. */
    @ColumnInfo(name = "event")
    val event: String,
    /** TIM-001: the exact instant, UTC epoch millis, from the injected `Clock`. */
    @ColumnInfo(name = "occurred_at_utc_millis")
    val occurredAtUtcMillis: Long,
    /** An `AuditMethod` constant name, or null where the event had no factor. */
    @ColumnInfo(name = "method")
    val method: String? = null,
)

/**
 * One day's net worth, computed and frozen (issue 2.6; FR-ACC-005, AI-ARC-006).
 *
 * Why:    FR-ACC-005 requires net worth to be "snapshotted daily", and the reason is that a *trend*
 *         must not move under the user. Recomputing history from today's accounts would silently
 *         rewrite it every time an account is archived, an opening balance corrected, or a
 *         transaction back-dated — the chart would show a past that never happened. A stored row is
 *         what makes issue 6.6's history exact rather than merely plausible.
 * Result: a Room row in `net_worth_snapshot`, added at schema version 5 by issue 2.6.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-01 — Created for issue 2.6 (FR-ACC-005).
 *
 * **[id] is derived, never generated** — `<profile>:networth:<as-of-date>` — which is what makes the
 * daily job idempotent under REPLACE: running twice on the same day updates one row rather than
 * leaving two figures for one date. The same reasoning as `budgetId()` in `:data:repository`.
 *
 * **[engineId] and [engineVersion] are stored on every row (AI-ARC-006).** A snapshot outlives the
 * code that produced it, and "why did it say ₹2,92,000 in August?" has an answer only if the row
 * remembers which formula ran. Without them a future engine change would make the whole series
 * unexplainable.
 *
 * **All three figures are stored, not just [netWorthMinor].** Recomputing the split from the total
 * is impossible, and P-02 requires the working — a history point the user cannot break down into
 * assets and liabilities is a number with no derivation.
 */
@Serializable
@Entity(
    tableName = "net_worth_snapshot",
    indices = [Index("profile_id", "as_of_iso_date")],
)
data class NetWorthSnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** TIM-002: the profile-zone day this figure describes, ISO `yyyy-MM-dd`. Never a timestamp. */
    @ColumnInfo(name = "as_of_iso_date")
    val asOfIsoDate: String,
    /** MNY-001: paise. Signed — an overdrawn asset account legitimately reduces this. */
    @ColumnInfo(name = "assets_minor")
    val assetsMinor: Long,
    /** MNY-001: paise, a positive magnitude — what the user owes, as the engine reports it. */
    @ColumnInfo(name = "liabilities_minor")
    val liabilitiesMinor: Long,
    /** MNY-001: paise. `assets_minor - liabilities_minor`, stored so history cannot drift. */
    @ColumnInfo(name = "net_worth_minor")
    val netWorthMinor: Long,
    /** The engine that produced this row (AI-ARC-003). */
    @ColumnInfo(name = "engine_id")
    val engineId: String,
    /** That engine's version at the moment it ran (AI-ARC-006). */
    @ColumnInfo(name = "engine_version")
    val engineVersion: String,
    /** TIM-001: when it was computed, which is not the same as the day it describes. */
    @ColumnInfo(name = "computed_at_utc_millis")
    val computedAtUtcMillis: Long,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A file attached to a transaction — for now, a scanned receipt (issue 3.8; FR-OCR-005, §20.1).
 *
 * Why:    FR-OCR-005 is a MUST with two halves: *"The original image MUST be stored encrypted and
 *         linked as an attachment; user can delete image while keeping the transaction."* The second
 *         half is what decides this table's shape. **There is no BLOB column here, deliberately.**
 *         Putting the image bytes in the row would mean the receipt lives inside the database file,
 *         and "delete the image, keep the transaction" would become a rewrite of the row rather than
 *         the deletion of a file — with the old bytes still recoverable from SQLite's freelist until
 *         a VACUUM nobody scheduled. [fileName] names a separately encrypted blob in app-private
 *         storage instead, so erasing the image is `File.delete()` and is complete.
 * Result: a Room row in `attachments`, added at schema version 11 by issue 3.8.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-06 — Created for issue 3.8 (FR-OCR-005).
 *
 * **No foreign key on [transactionId], matching every other table here.** §20 asks for foreign keys,
 * and this schema has consistently used soft delete plus scoped queries instead: with `deleted_at`
 * tombstones a real `ON DELETE CASCADE` would fire on a *hard* delete that never happens, while the
 * tombstoned parent it should have followed stays behind. The link is enforced by the repository,
 * which is the only class allowed to write either side (ARC-005).
 */
@Serializable
@Entity(
    tableName = "attachments",
    indices = [Index("transaction_id"), Index("profile_id")],
)
data class AttachmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The transaction this belongs to. One transaction may hold several attachments. */
    @ColumnInfo(name = "transaction_id")
    val transactionId: String,
    /**
     * `receipt` today. A code from a closed set, never copy — the UI maps it to a word, so a
     * translation never reaches the database (§21.6).
     */
    @ColumnInfo(name = "kind")
    val kind: String,
    /**
     * The ciphertext blob's file name inside app-private storage — **not a path**.
     *
     * A stored absolute path would break the moment Android moved the app's data directory, which it
     * does on restore-to-a-new-device. The directory is resolved at read time by the image store.
     */
    @ColumnInfo(name = "file_name")
    val fileName: String,
    /** e.g. `image/jpeg`. What the *plaintext* was, so a future export knows what it is handing over. */
    @ColumnInfo(name = "mime_type")
    val mimeType: String,
    /** The plaintext size in bytes, so a settings screen can say what receipts are costing. */
    @ColumnInfo(name = "byte_size")
    val byteSize: Long,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    /**
     * FR-OCR-005's "delete image while keeping the transaction": this is stamped **and** the blob is
     * erased. The tombstone stays so a later sync can see the attachment was removed rather than
     * never having existed.
     */
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * What the parser concluded one bank alert says, awaiting the user's decision (issue 3.9; §18, §23).
 *
 * Why:    the message itself stays in the inbox that already owns it. **There is no body column
 *         here, and that is the acceptance criterion made structural** — 3.9 requires that "no raw
 *         SMS [is] stored beyond what is needed", and the cheapest way to guarantee that is for the
 *         schema to have nowhere to put one. The row holds a conclusion and the [smsId] it was
 *         drawn from; anyone wanting the original text can read it where it lives, under the
 *         permission the user granted for exactly that.
 *
 *         It is a table rather than a list recomputed on each screen open for one reason: **a
 *         dismissal has to stick**. Re-deriving the drafts from the inbox would re-propose every
 *         alert the user has already said no to, for ever, which is the fastest way to make a
 *         review screen worth ignoring.
 * Result: a Room row in `sms_draft`, added at schema version 12 by issue 3.9.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 *
 * **No foreign key on [transactionId], matching every other table here** — soft-delete tombstones
 * make `ON DELETE CASCADE` fire on a hard delete that never happens. The link is enforced by
 * `SmsRepository`, the only class allowed to write either side (ARC-005).
 */
@Serializable
@Entity(
    tableName = "sms_draft",
    indices = [
        // UNIQUE, and it is the guard that stops one alert becoming two drafts when a scan overlaps
        // — a crash between reading a batch and advancing the cursor re-reads it, and without this
        // the user would find the same purchase offered twice. Scoped by profile because the demo
        // lives under a second profile id (ADR-0006).
        Index(value = ["profile_id", "sms_id"], unique = true),
        // The review screen's only query: this profile's pending drafts.
        Index(value = ["profile_id", "status"]),
    ],
)
data class SmsDraftEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /**
     * `Telephony.Sms._ID` of the message this was read from.
     *
     * Kept so the same alert is never proposed twice, and so a draft can be traced back to its
     * source while that message still exists. **Not a copy of the message** — an id whose meaning
     * lives entirely in a provider this app can only read with the user's permission.
     */
    @ColumnInfo(name = "sms_id")
    val smsId: Long,
    /** The DLT header the alert came from, e.g. `VM-HDFCBK`. Shown so the user can recognise it. */
    @ColumnInfo(name = "sender")
    val sender: String,
    /** MNY-001: paise, as a positive magnitude. The sign comes from [direction]. */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    /** `debit` or `credit`. A code from a closed set, never copy (§21.6). */
    @ColumnInfo(name = "direction")
    val direction: String,
    /** TIM-002: ISO `yyyy-MM-dd`, the day the message arrived in the profile zone. */
    @ColumnInfo(name = "booked_on")
    val bookedOn: String,
    /** The payee or payer as the alert printed it. Null when it named none — best-effort. */
    @ColumnInfo(name = "counterparty")
    val counterparty: String? = null,
    /** The masked account or card digits the alert quoted, e.g. `4521`. Null when it quoted none. */
    @ColumnInfo(name = "account_tail")
    val accountTail: String? = null,
    /** MNY-002: basis points. Below the rulebook's floor the review screen flags the draft. */
    @ColumnInfo(name = "confidence_bps")
    val confidenceBps: Int,
    /**
     * The parser version and the rulebook version that produced this reading (AI-ARC-006).
     *
     * Stored on the row rather than assumed from the current build, because a draft can sit
     * unreviewed across an app update — and "why did it say ₹1,250?" has an answer only if the row
     * remembers which code and which thresholds ran.
     */
    @ColumnInfo(name = "engine_version")
    val engineVersion: String,
    @ColumnInfo(name = "rule_version")
    val ruleVersion: String,
    /** `pending`, `accepted` or `dismissed`. A code from a closed set, never copy. */
    @ColumnInfo(name = "status")
    val status: String,
    /** The transaction this draft became, once accepted. Null while pending or dismissed. */
    @ColumnInfo(name = "transaction_id")
    val transactionId: String? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * What a credit card is, beyond an `account` row with a balance (issue 6.1; FR-ACC-002, §5.7).
 *
 * Why:    `AccountEntity` has carried eleven types and one balance since issue 1.6, and
 *         `AccountType`'s own doc comment has been promising this table since 2.5: *"A credit
 *         card's limit and statement day (FR-ACC-002) … live in their own tables."* Putting the six
 *         fields on `account` instead would add six always-null columns to the ten types that can
 *         never use them — and would do it again for every loan field 6.2 adds, and every holding
 *         field 6.3 adds. One table per type-specific shape keeps `account` the thing every type
 *         genuinely shares.
 *
 *         **Keyed by `account_id`, not by an id of its own.** A card *is* an account here; a second
 *         identity would allow two card rows for one account, which nothing in the app could then
 *         choose between.
 * What:   the card's terms and the last statement cut against them.
 * Result: a Room row in `credit_card`, added at schema version 16 by issue 6.1.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-17 — Created for issue 6.1 (FR-ACC-002).
 *
 * **"Current unbilled" is absent although FR-ACC-002 names it.** It is
 * `outstanding − last_statement`, and the ledger already knows the first term — storing the
 * difference would be a second version of a number the app can always re-derive, which is the
 * argument [BudgetAlertEntity] makes for storing no amounts at all. The card engine derives it.
 *
 * **The days are days-of-month, not dates**, because that is what FR-ACC-002 says and what a card
 * does: it bills on the 5th every month. Storing dates would mean rewriting this row twelve times a
 * year and still having no answer for next February. The clamp to a short month is the engine's.
 */
@Serializable
@Entity(
    tableName = "credit_card",
    indices = [
        Index("profile_id"),
        Index("profile_id", "deleted_at_utc_millis"),
    ],
)
data class CreditCardEntity(
    /** The `account` row this describes. One card per account, which is why it is the key. */
    @PrimaryKey
    @ColumnInfo(name = "account_id")
    val accountId: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** MNY-001: paise. Positive — utilisation divides by it, and the model refuses zero. */
    @ColumnInfo(name = "credit_limit_minor")
    val creditLimitMinor: Long,
    /** 1..31, clamped to the month's length when resolved into a date. */
    @ColumnInfo(name = "statement_day")
    val statementDay: Int,
    /** 1..31. May precede [statementDay] — the payment then falls in the following month. */
    @ColumnInfo(name = "due_day")
    val dueDay: Int,
    /** MNY-001: paise on the most recent statement. Null until one is recorded — not zero (P-03). */
    @ColumnInfo(name = "last_statement_minor")
    val lastStatementMinor: Long? = null,
    /** TIM-002: when that statement was cut, ISO `yyyy-MM-dd`. */
    @ColumnInfo(name = "last_statement_iso_date")
    val lastStatementIsoDate: String? = null,
    /** MNY-001: paise. The minimum payment on that statement, when the user has entered it. */
    @ColumnInfo(name = "minimum_due_minor")
    val minimumDueMinor: Long? = null,
    /** MNY-002: the purchase APR in integer basis points. Never a `Double`. */
    @ColumnInfo(name = "apr_bps")
    val aprBps: Int? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * What a loan is, beyond an `account` row with a negative balance (issue 6.2; FR-ACC-003, §5.8).
 *
 * Why:    the second half of the promise [CreditCardEntity] answered the first half of —
 *         `AccountType`'s doc comment has said since issue 2.5 that *"a loan's principal, rate and
 *         EMI (FR-ACC-003) live in their own tables"*. Same shape, same reason: five columns that
 *         mean nothing on the other ten account types.
 *
 *         **Five columns and no schedule.** The amortisation rows are a pure function of these
 *         fields, so they are derived on every read and never stored (ADR-0026). ADR-0016 names a
 *         `loan_amortization_rows` table; this is the considered answer to it — a stored schedule is
 *         a cache that can disagree with the terms that produced it, and the disagreement would be
 *         silent. It is the argument [CreditCardEntity] makes for storing no "current unbilled" and
 *         ADR-0007 makes for storing no account balance.
 *
 *         **Keyed by `account_id`**, for the reason [CreditCardEntity] is: a loan *is* an account
 *         here, and a second identity would allow two loan rows for one account.
 * What:   the sanctioned terms, and the instalment the lender actually charges when it differs.
 * Result: a Room row in `loan`, added at schema version 17 by issue 6.2.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-19 — Created for issue 6.2 (FR-ACC-003).
 *
 * **No EMI day column.** A loan bills on the day of month its first instalment fell on, so a column
 * for it would be a second copy of [firstEmiIsoDate]'s day and a chance for the two to disagree.
 *
 * **No outstanding column.** DB-001 already makes the account's current balance derivable rather
 * than authoritative; a second running total here would be a third opinion about the same rupee.
 */
@Serializable
@Entity(
    tableName = "loan",
    indices = [
        Index("profile_id"),
        Index("profile_id", "deleted_at_utc_millis"),
    ],
)
data class LoanEntity(
    /** The `account` row this describes. One loan per account, which is why it is the key. */
    @PrimaryKey
    @ColumnInfo(name = "account_id")
    val accountId: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** MNY-001: the sanctioned amount in paise. Positive — the model refuses zero and below. */
    @ColumnInfo(name = "principal_minor")
    val principalMinor: Long,
    /** MNY-002: the annual rate in integer basis points. Never a `Double`. `0` is a real 0% EMI. */
    @ColumnInfo(name = "annual_rate_bps")
    val annualRateBps: Int,
    /** The number of instalments, 1..600 (fifty years — longer than any Indian retail loan). */
    @ColumnInfo(name = "tenure_months")
    val tenureMonths: Int,
    /** TIM-002: when the first instalment falls, ISO `yyyy-MM-dd`. Its day is the loan's EMI day. */
    @ColumnInfo(name = "first_emi_iso_date")
    val firstEmiIsoDate: String,
    /**
     * MNY-001: paise. The instalment the lender actually charges, when the user has entered it.
     * Null means "derive it" — not zero, which would be an instalment that never repays anything.
     */
    @ColumnInfo(name = "emi_override_minor")
    val emiOverrideMinor: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * A record that the user has already been told one thing about one card in one billing cycle
 * (issue 6.1; FR-ACC-002, §17.1).
 *
 * Why:    the same problem [BudgetAlertEntity] solves, with a worse failure mode. A payment
 *         reminder that re-fires every day for three days is not three reminders, it is a channel
 *         the user mutes — and this is the channel §17.1 classes as a **Critical money event**,
 *         the one that must still work in eleven months when it actually matters.
 *
 *         **The unique index is the memory**, not a flag: `UNIQUE(profile_id, account_id,
 *         cycle_start_iso_date, kind)` makes a second identical notification structurally
 *         impossible rather than conditionally avoided.
 *
 *         **`kind` is part of the key** for the reason `band` is part of the budget one: a card can
 *         be both due and over its utilisation line in the same cycle, and those are two different
 *         messages on two different Android channels (NTF-006). Collapsing them would drop one.
 *
 *         **The cycle start is the statement date, not the month**, which is the whole reason this
 *         key is not `month_start_iso_date`. A card billing on the 25th has a cycle straddling two
 *         calendar months; keyed by month, the reminder would fire twice for one statement.
 * What:   one row per (card, cycle, kind) the app has notified.
 * Result: a Room row in `card_alert`, added at schema version 16 by issue 6.1.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 *
 * **No amounts and no tombstone.** The figures are re-derivable from the card and the ledger, so a
 * copy here could disagree with the screen; and a claim that a person was interrupted is not
 * something a soft delete could honestly undo. That makes this the fifth table exempt from the
 * per-row invariants `MigrationSafetyTest` enforces, and the exemption is argued there by name.
 */
@Serializable
@Entity(
    tableName = "card_alert",
    indices = [
        Index("profile_id", "account_id", "cycle_start_iso_date", "kind", unique = true),
        Index("profile_id", "cycle_start_iso_date"),
    ],
)
data class CardAlertEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The `credit_card` / `account` row this alert is about. Part of the unique key. */
    @ColumnInfo(name = "account_id")
    val accountId: String,
    /** TIM-002: the statement date opening the cycle, ISO `yyyy-MM-dd`. Part of the unique key. */
    @ColumnInfo(name = "cycle_start_iso_date")
    val cycleStartIsoDate: String,
    /** `DUE_SOON` | `UTILISATION` — `CardAlertKind.name`. Part of the key, so both can fire. */
    @ColumnInfo(name = "kind")
    val kind: String,
    /** The rulebook row that fired this alert, and its version (AI-ARC-006, P-02). */
    @ColumnInfo(name = "rule_id")
    val ruleId: String,
    @ColumnInfo(name = "rule_version")
    val ruleVersion: String,
    /** TIM-001: when the user was actually told, UTC epoch millis. */
    @ColumnInfo(name = "notified_at_utc_millis")
    val notifiedAtUtcMillis: Long,
)

/**
 * One instrument the user owns inside an investment account (issue 6.3; §11, §20.1).
 *
 * Why:    §20.1 names `holdings` as its own table because a single broker account or MF folio holds
 *         many instruments, each with its own asset class and its own return. Until this existed
 *         the app could show what an investment account was worth in total but never what any part
 *         of it had earned, and `ai/knowledge/classification-kb.json` recorded the gap from the
 *         other side: `CLS-NAT-003` carries an `_unimplemented` note saying its holdings need a
 *         holdings table, so nature classification fires on the account TYPE instead (ADR-0016).
 *
 *         **This is the first Epic-6 table not keyed on `account_id`**, and the break is
 *         deliberate. [CreditCardEntity] and [LoanEntity] are 1:1 with their account, so the
 *         account is their natural key; holdings are 1:N, so they need a surrogate id and an index
 *         on `account_id` for the read path instead.
 *
 *         **The price is stored though the value is not.** Everything a holding is worth is derived
 *         from its lots and this price — the argument ADR-0007 makes for account balances and
 *         ADR-0026 for amortisation schedules. A market price is the exception because it is an
 *         *observation the device cannot compute*: nothing else in the row implies it. Issue 6.5
 *         replaces only where it comes from, leaving this column and every derived figure alone.
 * What:   the identity, its account, the user's label, its asset class, and the last observed price
 *         per unit with the day it was observed.
 * Result: a Room row in `investment_holding`, added at schema version 18 by issue 6.3.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-24 — Created for issue 6.3 (§11). See ADR-0027 for why `asset_class` is a
 *            column here rather than a derivation from the account's type.
 *
 * **The price key arrived with issue 6.5**, as the note that stood here promised it would. Every
 * issue adds the columns it can argue for, which is why this schema has survived eighteen versions
 * without a destructive change.
 *
 * **No stored total quantity or cost.** Both are sums of the lots beneath this row, and a cached
 * total is a second opinion that goes stale the first time a lot is corrected.
 */
@Serializable
@Entity(
    tableName = "investment_holding",
    indices = [
        Index("profile_id"),
        Index("profile_id", "deleted_at_utc_millis"),
        Index("account_id"),
    ],
)
data class InvestmentHoldingEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The `account` row this sits in. Indexed, not the key: an account holds many of these. */
    @ColumnInfo(name = "account_id")
    val accountId: String,
    /** The user's own label, e.g. "Parag Parikh Flexi Cap". Never blank — the model refuses it. */
    @ColumnInfo(name = "name")
    val name: String,
    /** `AssetClass.storedValue`. Issue 6.4's allocation dimension; `RULE-GOLD-CAP` names two. */
    @ColumnInfo(name = "asset_class")
    val assetClass: String,
    /**
     * MNY-001: paise **per unit** as last observed. Null means never priced — not zero, which would
     * read as a worthless holding rather than an unvalued one (P-03).
     */
    @ColumnInfo(name = "unit_price_minor")
    val unitPriceMinor: Long? = null,
    /**
     * TIM-002: the day [unitPriceMinor] was observed, ISO `yyyy-MM-dd`. Both-or-neither with the
     * price: it is XIRR's terminal flow date, and without it the answer would drift by the day.
     * It is also where issue 6.5 hangs its staleness label.
     */
    @ColumnInfo(name = "priced_on_iso_date")
    val pricedOnIsoDate: String? = null,
    /**
     * The instrument identifier a market-data proxy resolves (issue 6.5; §16 EXT-003, §22.2), e.g.
     * `gold:inr.gram.24k`. Null means this holding is priced by hand.
     *
     * **Null is also the opt-out.** The refresh selects `DISTINCT price_key ... WHERE price_key IS
     * NOT NULL`, so a holding without one is never asked about and never overwritten — the user
     * keeps whatever they typed. Validated by `PriceKey` on the way in, whose character set is what
     * makes "a request carries only instrument identifiers" true by construction rather than by
     * convention.
     *
     * Deliberately unindexed: this table holds tens of rows per profile, the existing
     * `profile_id, deleted_at_utc_millis` index already covers the filter, and an index here would
     * cost a write on every priced row of every refresh to speed up a scan of thirty.
     */
    @ColumnInfo(name = "price_key")
    val priceKey: String? = null,
    /**
     * TIM-001: when a *fetched* price was last written, UTC epoch millis. Null when the current
     * price was typed by the user rather than fetched (issue 6.5).
     *
     * **Not the same date as [pricedOnIsoDate], and the difference is load-bearing.** That one is
     * the day the market priced the instrument; this is when this device last heard about it. A
     * Monday fetch of Friday's closing gold price has a Friday price date and a Monday fetch time.
     * The first decides whether to tell the user the number is old, in days; the second decides
     * whether to spend a network call, in minutes — crypto refreshes every fifteen (SRS §16.1), a
     * cadence no date column can express.
     */
    @ColumnInfo(name = "price_fetched_at_utc_millis")
    val priceFetchedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * One dated cash movement inside a holding — a purchase, a sale or a payout (issue 6.3; §11, §20.1).
 *
 * Why:    XIRR is money-weighted, so it needs every movement with its own date. A single "total
 *         invested" column cannot express a SIP, and a return computed from one is not wrong by a
 *         rounding but wrong by the whole shape of the contributions. §20.1 names `holding_lots`
 *         for exactly this.
 *
 *         **`profile_id` is denormalised** rather than reached through the holding, for the reason
 *         [TransactionSplitEntity] gives: the demo wipe and the export both address every table by
 *         `profile_id` alone (ADR-0006), and a table that can only be reached by a join is a table
 *         one of them will eventually miss.
 * What:   the identity, its holding, what the movement was, when, how many units and how much cash.
 * Result: a Room row in `investment_lot`, added at schema version 18 by issue 6.3.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-08-24 — Created for issue 6.3 (§11).
 *
 * **Units and cash are magnitudes; direction lives in `kind`.** Storing a signed amount would give
 * two spellings of "sold ten units" and let a row disagree with itself — the argument
 * `AccountType.isLiability` makes about classifying by type rather than by sign.
 *
 * **Charges are folded into `amount_minor`**, which is the cash that actually moved. A separate fee
 * column would be a second figure that can disagree with the first, and the user's statement shows
 * the total.
 */
@Serializable
@Entity(
    tableName = "investment_lot",
    indices = [
        Index("profile_id"),
        Index("profile_id", "deleted_at_utc_millis"),
        Index("holding_id"),
    ],
)
data class InvestmentLotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The `investment_holding` row this belongs to. Indexed: a holding has many lots. */
    @ColumnInfo(name = "holding_id")
    val holdingId: String,
    /** `buy` | `sell` | `income` — `LotKind.storedValue`. The only source of the cash direction. */
    @ColumnInfo(name = "kind")
    val kind: String,
    /** TIM-002: the day the money moved, ISO `yyyy-MM-dd`. XIRR weights by this. */
    @ColumnInfo(name = "transacted_on_iso_date")
    val transactedOnIsoDate: String,
    /** Units moved x 10^9, as a magnitude. Zero for an income lot: a dividend moves no units. */
    @ColumnInfo(name = "quantity_nano")
    val quantityNano: Long,
    /** MNY-001: cash moved in paise, as a magnitude, charges included. Always positive. */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * `goal` — a target amount, a date, and what has been put towards it (issue 7.1; §15, FR-GOAL).
 *
 * Why:  §15 asks the app to turn a target and a date into a required monthly contribution. Until
 *       this table existed there was nowhere to keep either, so `AI-GOAL` had nothing to read and
 *       Safe-to-Spend substituted the user's whole quick-setup INVEST envelope as a stand-in for
 *       goal contributions (ADR-0021). This is the row that ends both.
 * What: one goal. The user's label, what it needs, when, what is set aside, and what they intend to
 *       contribute each month.
 * Result: the input `GoalRepository` hands `GoalEngine`. Nothing derived is stored — the required
 *         monthly, the ETA and the horizon are recomputed on every read, because storing them would
 *         let a figure survive a change to the goal that produced it (the argument
 *         [InvestmentHoldingEntity] makes for not storing a holding's total).
 * Changelog: 2026-08-30 — Created at version 20 for issue 7.1.
 *   2026-09-03 — Issue 7.3 added [sortOrder] at version 21: the waterfall needs an order the user
 *   owns, because "which goal gets the surplus first" is a preference, not something the data knows.
 *
 * **`saved_minor` is hand-entered, and that is temporary by design.** Issue 7.4 (Linked
 * contributions) derives it from real movements; until then it is a number the user maintains, the
 * same way a holding's unit price was hand-typed between issues 6.3 and 6.5.
 */
@Serializable
@Entity(
    tableName = "goal",
    indices = [
        Index("profile_id"),
        Index("profile_id", "deleted_at_utc_millis"),
    ],
)
data class GoalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The user's own label, e.g. "Emergency fund" or "Kerala trip". Never blank — the model refuses it. */
    @ColumnInfo(name = "name")
    val name: String,
    /**
     * MNY-001: what the goal needs in total, in paise. Zero is legitimate and means "no target set
     * yet" — an ordinary state for a goal the user has just created, reported as `NO_TARGET` rather
     * than refused.
     */
    @ColumnInfo(name = "target_minor")
    val targetMinor: Long,
    /**
     * TIM-002: the day the money is needed, ISO `yyyy-MM-dd`. A date, not a timestamp — "the 1st of
     * April" is the same day in every time zone, and storing it as an instant invites a bug at
     * every read. May be in the past; that is `PAST_DUE`, not corruption.
     */
    @ColumnInfo(name = "target_date_iso")
    val targetDateIso: String,
    /** MNY-001: what is set aside so far, in paise. May exceed [targetMinor] — that is over-funded. */
    @ColumnInfo(name = "saved_minor")
    val savedMinor: Long = 0L,
    /**
     * MNY-001: what the user intends to contribute each month, in paise.
     *
     * Zero means "no plan yet", and the engine then reports no ETA rather than a date infinitely far
     * away. Kept separate from [savedMinor] because the two answer different questions: one is what
     * has happened, the other is what the user says will happen, and the gap between them is the
     * whole point of the goal card.
     */
    @ColumnInfo(name = "planned_monthly_minor")
    val plannedMonthlyMinor: Long = 0L,
    /**
     * Where the user dragged this goal in the contribution waterfall (issue 7.3; §15).
     *
     * The order the surplus is poured in, and therefore the only input to the waterfall the user
     * sets directly — which is why it is stored rather than derived. Nothing else about a goal says
     * "this one matters more to me than that one".
     *
     * **Zero means "never dragged", and it is a default rather than a null on purpose.** Every row
     * that existed before version 21 gets zero, and the queries below tie-break on
     * `target_date_iso, name` — so an upgraded profile sees the list in exactly the order it saw
     * yesterday, and stays there until the user moves something. A nullable column would say the
     * same thing while forcing every read to decide what null meant.
     */
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * Links one [TransactionEntity] to one [GoalEntity] — a movement the user says funded a goal
 * (issue 7.4; §15, FR-GOAL-004).
 *
 * Why:    until this table existed, `goal.saved_minor` was a number the user typed, and §15 asks
 *         for the opposite: *"progress is transaction-evidenced"*. A row here is the evidence —
 *         the user pointing at a real movement in their own ledger and saying "that one was for
 *         this goal".
 * What:   the many-to-many join between goals and transactions.
 * Result: a Room row in `goal_contribution`, summed by `GoalDao` into a goal's evidenced progress.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-06 — Created at version 22 for issue 7.4 (FR-GOAL-004).
 *
 * **It holds no amount, and that is the decision.** The contribution *is* the linked transaction's
 * `amount_minor`, read at query time. A stored copy would drift the moment the transaction was
 * edited or deleted — the argument [TransactionSplitEntity] makes for lines that carry no money of
 * their own (ADR-0009), and the one [AccountEntity]'s balance makes for deriving rather than
 * storing (ADR-0007). MNY-001 is then satisfied trivially: no new column holds money at all.
 *
 * **The sum takes `ABS(amount_minor)`.** A ₹5,000 SIP debit is stored negative and is still a
 * contribution; the act of linking is the user asserting the direction, so the magnitude is what
 * the goal receives. [GoalFundingAccountEntity] sums the *signed* amount instead, for a reason
 * stated on that class.
 *
 * **`profile_id` is denormalised onto the join**, for the reason [TransactionTagEntity] carries
 * one: `DemoDao`'s wipe and its residue count are profile-scoped single-table deletes (ADR-0006),
 * and a table they cannot reach by `profile_id` alone leaves residue behind when the demo is
 * exited. `MigrationSafetyTest` enforces it on every table but `audit_log`.
 *
 * **Soft-deleted rather than removed** (DB-002). Unlinking must reverse the progress *and* keep the
 * provenance — 7.4's acceptance criteria ask for both in the same sentence — so the row survives
 * with its [createdAtUtcMillis] intact and simply stops counting. Re-linking the same transaction
 * revives this row rather than minting a second, which is what the unique index below is for.
 */
@Serializable
@Entity(
    tableName = "goal_contribution",
    indices = [
        // "what has been linked to this goal?" — the detail screen and the evidenced sum.
        Index("goal_id"),
        // "is this transaction already linked?" — the picker, and the funding-account dedupe.
        Index("transaction_id"),
        // The demo wipe and the residue count both scope by profile.
        Index("profile_id"),
        // One link per pair, live or soft-deleted: re-linking revives, it never duplicates.
        Index(value = ["goal_id", "transaction_id"], unique = true),
    ],
)
data class GoalContributionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "goal_id")
    val goalId: String,
    @ColumnInfo(name = "transaction_id")
    val transactionId: String,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * Dedicates one [AccountEntity] to one [GoalEntity] — a standing link, not a one-off
 * (issue 7.4; §15, FR-GOAL-002 "funding accounts", FR-GOAL-004).
 *
 * Why:    FR-GOAL-004 says contributions link to transactions **or accounts**, and the two are
 *         different promises. Pointing at a transaction is a claim about one movement; dedicating
 *         an account is a claim about a pot — "everything that lands in my Kerala-trip RD is for
 *         the trip", including movements that have not happened yet.
 * What:   the many-to-many join between goals and accounts, with the day the dedication starts.
 * Result: a Room row in `goal_funding_account`, summed by `GoalDao` into the same evidenced
 *         progress figure [GoalContributionEntity] feeds.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-06 — Created at version 22 for issue 7.4 (FR-GOAL-002, FR-GOAL-004).
 *
 * **The sum is signed, where [GoalContributionEntity]'s is not.** What this row claims is how much
 * the pot *grew*, so an outflow has to reduce it, and linking both sides of an internal transfer to
 * one goal has to net to zero rather than count twice. That is the opposite convention from an
 * explicit transaction link, deliberately: the two answer different questions.
 *
 * **A transaction that is both inside a funding account and explicitly linked counts once**, via
 * the explicit link — `GoalDao` excludes the explicit set from this sum. Two representations of one
 * movement is the double-count ADR-0009 exists to prevent.
 *
 * **[linkedFromIsoDate] is what stops history arriving by surprise.** Dedicating an account that
 * has held money for two years would otherwise credit the goal with all of it the instant the user
 * tapped. The chooser offers "from today" or "count everything in this account", and stores the day
 * either way, so the answer is a stated input rather than a hidden policy.
 */
@Serializable
@Entity(
    tableName = "goal_funding_account",
    indices = [
        // "which accounts fund this goal?" — the detail screen and the evidenced sum.
        Index("goal_id"),
        // "is this account already dedicated?" — the chooser.
        Index("account_id"),
        // The demo wipe and the residue count both scope by profile.
        Index("profile_id"),
        // One dedication per pair, live or soft-deleted: re-linking revives, it never duplicates.
        Index(value = ["goal_id", "account_id"], unique = true),
    ],
)
data class GoalFundingAccountEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "goal_id")
    val goalId: String,
    @ColumnInfo(name = "account_id")
    val accountId: String,
    /**
     * TIM-002: the first day whose movements count, ISO `yyyy-MM-dd`. A date, not a timestamp, for
     * the reason [GoalEntity.targetDateIso] is one — the boundary every ledger query already bounds
     * on is `transactions.booked_on_iso_date`, and comparing a day to a day needs no time zone.
     */
    @ColumnInfo(name = "linked_from_iso_date")
    val linkedFromIsoDate: String,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
)

/**
 * One insight the orchestrator raised, persisted so the UI never awaits computation
 * (issue 9.5; §7.2, §20.2 `insights`, AI-ARC-005/006).
 *
 * Why:    §7.2's pipeline ends "persist Insights → notify", and AI-ARC-005 is the reason: screens
 *         read published rows, not a pipeline they have to wait for. Persisting is also what makes
 *         **dismissal possible at all** — a feed recomputed from scratch every read has nowhere to
 *         remember that the user said "not now" (RULE-INS-DEDUP).
 * What:   the card's own fields, the engine that published its figure, and the user's verdict on it.
 * Result: a Room row in `insight`, one per fingerprint per profile.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-20 — Created at version 23 for issue 9.5 (§7.2, AI-ORCH).
 *
 * **Typed columns, not an `evidence_json` blob.** §20.2 sketches `evidence_json` and DB-005 then has
 * to version those blobs so old insights still render. Every figure a card shows is one of a fixed
 * few — an amount, a supporting amount, a date, a count — so they are columns, and the question
 * DB-005 exists to answer does not arise (ADR-0046).
 *
 * **`amount_minor` is paise (MNY-001)**, and it is also the feed's tie-break, so it is stored rather
 * than recomputed: the order the user saw is the order the row can reproduce.
 */
@Serializable
@Entity(
    tableName = "insight",
    indices = [
        // The feed reads one profile's rows, and the demo wipe scopes by profile.
        Index("profile_id"),
        // RULE-INS-DEDUP: one row per fingerprint per profile — a recomputation updates it.
        Index(value = ["profile_id", "fingerprint"], unique = true),
    ],
)
data class InsightEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "fingerprint")
    val fingerprint: String,
    @ColumnInfo(name = "type")
    val type: String,
    @ColumnInfo(name = "severity")
    val severity: String,
    @ColumnInfo(name = "subject")
    val subject: String? = null,
    @ColumnInfo(name = "subject_label")
    val subjectLabel: String? = null,
    @ColumnInfo(name = "period")
    val period: String,
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long? = null,
    @ColumnInfo(name = "secondary_minor")
    val secondaryMinor: Long? = null,
    @ColumnInfo(name = "date_iso")
    val dateIso: String? = null,
    @ColumnInfo(name = "quantity")
    val quantity: Int? = null,
    @ColumnInfo(name = "confidence_bps")
    val confidenceBps: Int? = null,
    /** The cited rules as `ID vVERSION`, comma-separated — the card's "why", rendered as it is stored. */
    @ColumnInfo(name = "citations")
    val citations: String,
    @ColumnInfo(name = "source_engine_id")
    val sourceEngineId: String,
    @ColumnInfo(name = "source_engine_version")
    val sourceEngineVersion: String,
    /** `active`, `dismissed`, `snoozed` or `acted` (§20.2). */
    @ColumnInfo(name = "status")
    val status: String,
    /** ISO date the suppression ends, for a dismissed or snoozed row (TIM-002). */
    @ColumnInfo(name = "suppressed_until_iso_date")
    val suppressedUntilIsoDate: String? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One decision the notification policy made, and — when it was to send — the send
 * (issue 9.6; §17.2 NTF-001/002, §20.1 `notifications_log`).
 *
 * Why:    NTF-001's caps are a count of what has already been sent today and this week, and a count
 *         needs a record. The same record is what stops a message being sent twice: a key that is
 *         already here with outcome `deliver` is not delivered again (AI-NTF's `ALREADY_SENT`).
 * What:   the message's key and taxonomy row, the outcome, when it was decided, and when a held
 *         message may go.
 * Result: a Room row in `notification_log`, one per key per profile — the latest decision about it.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-20 — Created at version 24 for issue 9.6 (§17.2, AI-NTF).
 *
 * **One row per key, updated.** A message folded into the digest on Monday and still true on
 * Tuesday is the same message; a second row would be counted twice against Tuesday's cap if it
 * were ever delivered. The unique index enforces it, which is also why this table has no tombstone
 * (the argument is in `MigrationSafetyTest`).
 */
@Serializable
@Entity(
    tableName = "notification_log",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "key"], unique = true),
    ],
)
data class NotificationLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** What makes this message this message — an insight's fingerprint, an alert's id. */
    @ColumnInfo(name = "key")
    val key: String,
    /** The §17.1 taxonomy row, as `NotificationKind.name`. */
    @ColumnInfo(name = "kind")
    val kind: String,
    /** `deliver`, `wait_for_quiet_hours`, `fold_into_digest` or `already_sent`. */
    @ColumnInfo(name = "outcome")
    val outcome: String,
    @ColumnInfo(name = "decided_at_utc_millis")
    val decidedAtUtcMillis: Long,
    /** When it was sent — set only for `deliver`, and what the caps count. */
    @ColumnInfo(name = "sent_at_utc_millis")
    val sentAtUtcMillis: Long? = null,
    /** When a held message may go (NTF-002). */
    @ColumnInfo(name = "deliver_after_utc_millis")
    val deliverAfterUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One Purchase Advisor verdict, kept so the reasoning can be read again (issue 10.1; §13.2,
 * AI-ARC-006).
 *
 * Why:    §13.2 ends "the full trace object is persisted so the user can revisit why a past
 *         decision was made". That is not a nicety: a verdict the user disagreed with, or followed
 *         and regretted, is only arguable if the figures behind it survive. The engine version is
 *         stored with it, so a card written under AI-PA 1.0 still reads as AI-PA 1.0 decided it
 *         even after the gates change (AI-ARC-006).
 * What:   the request, the verdict, the impact strip and the alternatives — every part of the card
 *         except the gate table, which is [PurchaseTraceGateEntity].
 * Result: a Room row in `purchase_trace`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-25 — Created at version 25 for issue 10.1 (§13, AI-PA).
 */
@Serializable
@Entity(
    tableName = "purchase_trace",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "decided_at_utc_millis"]),
    ],
)
data class PurchaseTraceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The user's own words for the thing. Their data, never the app's copy. */
    @ColumnInfo(name = "item")
    val item: String,
    @ColumnInfo(name = "price_minor")
    val priceMinor: Long,
    /** `CASH`, `CARD` or `EMI`. */
    @ColumnInfo(name = "method")
    val method: String,
    /** `ROUTINE`, `SOON` or `URGENT` — what the user said when asked. */
    @ColumnInfo(name = "urgency")
    val urgency: String,
    @ColumnInfo(name = "monthly_emi_minor")
    val monthlyEmiMinor: Long? = null,
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    /** `COMFORTABLE`, `STRETCH` or `NOT_NOW`. */
    @ColumnInfo(name = "verdict")
    val verdict: String,
    /** Whether a gate failed outright — what urgency was not allowed to soften. */
    @ColumnInfo(name = "hard_fail")
    val hardFail: Boolean,
    @ColumnInfo(name = "liquid_before_minor")
    val liquidBeforeMinor: Long,
    @ColumnInfo(name = "liquid_after_minor")
    val liquidAfterMinor: Long,
    /** Months of essentials covered, in tenths (MNY-001 keeps floats away from money). */
    @ColumnInfo(name = "runway_before_tenths")
    val runwayBeforeTenths: Int,
    @ColumnInfo(name = "runway_after_tenths")
    val runwayAfterTenths: Int,
    @ColumnInfo(name = "goal_delay_days")
    val goalDelayDays: Int,
    @ColumnInfo(name = "comfortable_price_minor")
    val comfortablePriceMinor: Long? = null,
    /** ISO date the price would stop crossing the emergency floor (TIM-002). */
    @ColumnInfo(name = "comfortable_from_iso_date")
    val comfortableFromIsoDate: String? = null,
    @ColumnInfo(name = "cool_off_suggested")
    val coolOffSuggested: Boolean,
    @ColumnInfo(name = "engine_id")
    val engineId: String,
    @ColumnInfo(name = "engine_version")
    val engineVersion: String,
    /**
     * The card's own cited rules as `ID vVERSION`, comma-separated.
     *
     * Not derivable from the gate rows: RULE-COOL-OFF decides the cooling-off suggestion and is
     * cited by the card without belonging to any gate. A read-back test caught the omission.
     */
    @ColumnInfo(name = "citations")
    val citations: String,
    /** The day the advice was given, in the profile's zone (TIM-002). */
    @ColumnInfo(name = "decided_on_iso_date")
    val decidedOnIsoDate: String,
    @ColumnInfo(name = "decided_at_utc_millis")
    val decidedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One line of a kept verdict's gate table (issue 10.1; §13.2).
 *
 * Why:    P-02 is the whole point of the card: each gate, its numbers, and pass/warn/fail. Stored
 *         as **typed columns rather than a JSON blob**, so DB-005's "how do you version a blob"
 *         question never arises and a figure is still a figure a query can read.
 * What:   one row per figure, carrying the gate it belongs to and that gate's outcome. A gate with
 *         nothing to show — budget fit where no budget is set — keeps one row with no figure.
 * Result: a Room row in `purchase_trace_gate`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-25 — Created at version 25 for issue 10.1 (§13, AI-PA).
 *
 * **The outcome repeats across a gate's figures**, which is denormalised on purpose: the honest
 * alternative was a third table for figures, and two tables keep the archive, the demo wipe and the
 * restore drill to two places rather than three (ADR-0049).
 */
@Serializable
@Entity(
    tableName = "purchase_trace_gate",
    indices = [
        Index("profile_id"),
        Index("trace_id"),
    ],
)
data class PurchaseTraceGateEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "trace_id")
    val traceId: String,
    /** The `GateId` name — `AFFORDABILITY`, `CASH_FLOW`, and so on. */
    @ColumnInfo(name = "gate")
    val gate: String,
    /** `PASS`, `WARN` or `FAIL`. */
    @ColumnInfo(name = "outcome")
    val outcome: String,
    /** §13.1's order, kept so the card reads the way it was decided. */
    @ColumnInfo(name = "ordinal")
    val ordinal: Int,
    /** The gate's cited rules as `ID vVERSION`, comma-separated (P-02, AI-ARC-006). */
    @ColumnInfo(name = "citations")
    val citations: String,
    /** The figure's stable key, or `null` for a gate that judged nothing. */
    @ColumnInfo(name = "figure_key")
    val figureKey: String? = null,
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long? = null,
    @ColumnInfo(name = "count_value")
    val countValue: Int? = null,
    @ColumnInfo(name = "bps_value")
    val bpsValue: Int? = null,
    @ColumnInfo(name = "text_value")
    val textValue: String? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One wish on the buy list (issue 10.2; §13.3).
 *
 * Why:    §13.3's whole idea is that a wish goes on a list instead of into a basket, and that the
 *         list remembers what the user said about it. The score lives here rather than being
 *         recomputed silently, so a suggestion to remove something can be shown with the date it
 *         was last asked about — and so the thirty-day re-interview has something to count from.
 * What:   the wish, what it is expected to cost, the interview's score and outcome, and where it
 *         has got to.
 * Result: a Room row in `wishlist_item`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-26 — Created at version 26 for issue 10.2 (§13.3, AI-PA-INT).
 */
@Serializable
@Entity(
    tableName = "wishlist_item",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "status"]),
    ],
)
data class WishlistItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** The user's own words for the thing. */
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "est_price_minor")
    val estPriceMinor: Long,
    @ColumnInfo(name = "category_id")
    val categoryId: String? = null,
    /** `CASH`, `CARD` or `EMI` — an instalment makes any wish heavy (§13.3.1). */
    @ColumnInfo(name = "method")
    val method: String,
    @ColumnInfo(name = "monthly_emi_minor")
    val monthlyEmiMinor: Long? = null,
    /** `ROUTINE`, `SOON` or `URGENT`. */
    @ColumnInfo(name = "urgency")
    val urgency: String,
    /** §13.3.2's WantScore, as it stood after the last answer. */
    @ColumnInfo(name = "want_score")
    val wantScore: Int,
    /** `watching`, `parked`, `removed` or `bought` (§13.3). */
    @ColumnInfo(name = "status")
    val status: String,
    /** An optional price to watch for. */
    @ColumnInfo(name = "target_price_minor")
    val targetPriceMinor: Long? = null,
    /** When the interview last ran, so the thirty-day window has something to count from. */
    @ColumnInfo(name = "last_interviewed_at_utc_millis")
    val lastInterviewedAtUtcMillis: Long? = null,
    /** The last Purchase Advisor card for this wish, when one has been asked for (issue 10.1). */
    @ColumnInfo(name = "last_trace_id")
    val lastTraceId: String? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One answer the user gave about a wish (issue 10.2; §13.3.2).
 *
 * Why:    "answers are stored, not wasted" — §13.3 keeps them so the questions get fewer over time
 *         and so a removal suggestion can quote the user back to themselves. Stored as **one typed
 *         row per answer** rather than the `answers_json` §13.3 sketches: a JSON blob would need
 *         DB-005's versioning, and could not be counted or queried when the value model (§32)
 *         eventually reads it.
 * What:   which question, which answer, and what it was worth at the time.
 * Result: a Room row in `interview_answer`.
 * Input:  see the constructor. Output: a Room row.
 * Changelog: 2026-09-26 — Created at version 26 for issue 10.2 (§13.3, AI-PA-INT).
 */
@Serializable
@Entity(
    tableName = "interview_answer",
    indices = [
        Index("profile_id"),
        Index("item_id"),
        Index(value = ["profile_id", "item_id", "question"], unique = true),
    ],
)
data class InterviewAnswerEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "item_id")
    val itemId: String,
    /** The `InterviewQuestion` name. */
    @ColumnInfo(name = "question")
    val question: String,
    /** The answer's stable key — `need`, `uses_high`, `owns_similar` — which is also the delta's name. */
    @ColumnInfo(name = "answer_key")
    val answerKey: String,
    /** What the answer was worth when it was given, kept so an old score stays explicable (AI-ARC-006). */
    @ColumnInfo(name = "points")
    val points: Int,
    /** An amount the answer carried, where it had one (total cost of ownership). */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long? = null,
    @ColumnInfo(name = "answered_at_utc_millis")
    val answeredAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * A vehicle the household owns (issue 10.4; §12).
 *
 * Why:  AI-VEH predicts from a class, a history of readings and a history of services. The class is
 *       the one field a prediction cannot be made without, because it selects every interval and
 *       cost range in the knowledge base.
 * What: one row per vehicle, optionally linked to the account that holds its loan.
 * Result: the engine's `Vehicle`, rebuilt by the repository.
 * Changelog: 2026-09-26 — Created for issue 10.4 (schema 27).
 *
 * Input:  [id]; [profileId]; [label] — the user's own name for it; [vehicleClass] — the KB class
 *         (`2W`, `hatch`, `sedan`, `SUV`, `EV`); [accountId] — the loan or asset account, when the
 *         user linked one; [deletedAtUtcMillis] — the soft-delete tombstone (DB-002);
 *         [createdAtUtcMillis]; [updatedAtUtcMillis].
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "vehicle",
    indices = [Index("profile_id")],
)
data class VehicleEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "label")
    val label: String,
    /** The knowledge base's own class string, so a row and a KB row cannot drift apart. */
    @ColumnInfo(name = "vehicle_class")
    val vehicleClass: String,
    @ColumnInfo(name = "account_id")
    val accountId: String? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One odometer reading (issue 10.4; §12).
 *
 * Why:  the readings **are** the prediction: their slope is the distance the vehicle covers, and
 *       one row per reading is what lets a median ignore a mistyped one. A single "current
 *       odometer" column on the vehicle could not.
 * Result: the engine's `OdometerReading`.
 * Changelog: 2026-09-26 — Created for issue 10.4 (schema 27).
 *
 * Input:  [id]; [profileId]; [vehicleId]; [readIsoDate] — a date-only ISO string (TIM-002);
 *         [km] — whole kilometres; the tombstone and timestamps as elsewhere.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "vehicle_odometer",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "vehicle_id"]),
        Index(value = ["profile_id", "vehicle_id", "read_iso_date"], unique = true),
    ],
)
data class VehicleOdometerEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "read_iso_date")
    val readIsoDate: String,
    @ColumnInfo(name = "km")
    val km: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One service that was paid for (issue 10.4; §12).
 *
 * Why:  it is both the clock the next interval runs from and the evidence for what a service costs
 *       *this* household — which is what moves the knowledge base's national range onto the user's
 *       own prices.
 * Result: the engine's `ServiceRecord`.
 * Changelog: 2026-09-26 — Created for issue 10.4 (schema 27).
 *
 * Input:  [id]; [profileId]; [vehicleId]; [servicedIsoDate]; [odometerKm] — the reading at the
 *         time; [costMinor] — paise (MNY-001); [note]; the tombstone and timestamps.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "vehicle_service",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "vehicle_id"]),
    ],
)
data class VehicleServiceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "serviced_iso_date")
    val servicedIsoDate: String,
    @ColumnInfo(name = "odometer_km")
    val odometerKm: Long,
    @ColumnInfo(name = "cost_minor")
    val costMinor: Long,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * When a policy or certificate was last renewed, and what it cost (issue 10.4; §12).
 *
 * Why:  the knowledge base has the cadence but no price, and it should not have one — a premium
 *       depends on the vehicle, the city and the claim history. [lastCostMinor] is the household's
 *       own figure, and it is what lets a renewal enter the forecast at all (P-03).
 * Result: the engine's `RenewalRecord`. One row per item per vehicle, enforced by a unique index.
 * Changelog: 2026-09-26 — Created for issue 10.4 (schema 27).
 *
 * Input:  [id]; [profileId]; [vehicleId]; [item] — `insurance` or `PUC`; [lastDoneIsoDate];
 *         [lastCostMinor] — paise, or `null` when the user has not recorded it; the tombstone and
 *         timestamps.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "vehicle_renewal",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "vehicle_id", "item"], unique = true),
    ],
)
data class VehicleRenewalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "item")
    val item: String,
    @ColumnInfo(name = "last_done_iso_date")
    val lastDoneIsoDate: String,
    @ColumnInfo(name = "last_cost_minor")
    val lastCostMinor: Long? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One exchange with the assistant (issue 10.5; §19, CHT-004).
 *
 * Why:  §19 says conversations live on the device, are deletable, and are **excluded from backup by
 *       default** — so this table is the one profile-scoped table the archive deliberately does not
 *       carry, alongside `audit_log`'s own exclusion. What is kept is the words and why they were
 *       said; **the figures are not stored**, because a figure checked against today's data cannot
 *       honestly be re-shown next month without being checked again.
 * What: the question, the answer as it was shown, the refusal if there was one, and which model
 *       wrote it.
 * Result: a conversation the user can read back and delete.
 * Changelog: 2026-09-26 — Created for issue 10.5 (schema 28).
 *
 * Input:  [id]; [profileId]; [question] — as typed; [answer] — the guardrailed text, empty when
 *         refused; [intent] — what it was taken to mean, for the screen; [refusal] — a
 *         `RefusalReason` name, or `null`; [modelId] — `template`, `on-device` or `cloud` (P-02);
 *         [citations] — comma-separated rule ids; [askedAtUtcMillis]; the timestamps.
 * Output: a Room row.
 *
 * **There is no tombstone column on purpose.** A conversation the user asked to forget is hard
 * deleted (CHT-004); a soft delete would leave the words in the table with nothing to show for it.
 */
@Serializable
@Entity(
    tableName = "chat_message",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "asked_at_utc_millis"]),
    ],
)
data class ChatMessageEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "question")
    val question: String,
    @ColumnInfo(name = "answer")
    val answer: String,
    @ColumnInfo(name = "intent")
    val intent: String? = null,
    @ColumnInfo(name = "refusal")
    val refusal: String? = null,
    @ColumnInfo(name = "model_id")
    val modelId: String,
    @ColumnInfo(name = "citations")
    val citations: String = "",
    @ColumnInfo(name = "asked_at_utc_millis")
    val askedAtUtcMillis: Long,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One day's closing price for one instrument (issue 10.7; §30, §16).
 *
 * Why:  AI-MKT scores a **history**, and this app has no history feed — it has a daily quote. So
 *       every refresh appends one row here, and the series accumulates locally. That is not a
 *       workaround: it is what makes the engine work offline (P-04) and means no extra data leaves
 *       the device to get it (P-01). The consequence is honest and visible — a fresh install has no
 *       history and the engine says so rather than scoring three weeks as if it were three years.
 * What: one row per instrument per day, unique on `(profile, price_key, close_iso_date)`, so a
 *       second refresh on the same day corrects the price rather than adding a second point.
 * Result: the series `MarketSignalRepository` hands AI-MKT.
 * Changelog: 2026-09-27 — Created for issue 10.7 (schema 29).
 *
 * Input:  [id]; [profileId]; [priceKey] — the same key the quote API uses; [closeIsoDate] — the day
 *         the price applies to, not the day it was fetched (TIM-002); [closeMinor] — paise
 *         (MNY-001); [source] — `quote` today, so a future backfill can be told apart; the
 *         tombstone and timestamps as elsewhere.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "market_close",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "price_key"]),
        Index(value = ["profile_id", "price_key", "close_iso_date"], unique = true),
    ],
)
data class MarketCloseEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "price_key")
    val priceKey: String,
    @ColumnInfo(name = "close_iso_date")
    val closeIsoDate: String,
    @ColumnInfo(name = "close_minor")
    val closeMinor: Long,
    @ColumnInfo(name = "source")
    val source: String = "quote",
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * A household appliance (issue 13.2; §12's appliance clause, ADR-0070).
 *
 * Why:  §12 ends with "Appliances (Phase 4): same engine, different knowledge base". An appliance
 *       takes money three predictable ways — the service, the consumable, and the electricity — and
 *       the only one of the three the household can see on a bill is the third, mixed in with
 *       everything else. This row is what lets AI-APP put a figure on each.
 * Result: a Room row in `appliance`, scoped to one profile.
 * Changelog: 2026-10-03 — Created for issue 13.2 (schema 31).
 *
 * Input:  [id]; [profileId]; [label] — what the user calls it; [applianceClass] — the KB class name,
 *         stored as the enum's own `name` so a row is readable without a lookup; [purchasedOnIsoDate]
 *         — ISO `yyyy-MM-dd` (TIM-002), the anchor for the warranty; [ratedWatts], [minutesPerDay]
 *         and [tariffPaisePerKwh] — this household's own figures where it gave them, `null` meaning
 *         "use the knowledge base", which is a distinction the evidence line depends on (P-02); the
 *         tombstone and timestamps.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "appliance",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "deleted_at_utc_millis"]),
    ],
)
data class ApplianceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "label")
    val label: String,
    @ColumnInfo(name = "appliance_class")
    val applianceClass: String,
    @ColumnInfo(name = "purchased_on_iso_date")
    val purchasedOnIsoDate: String,
    /** Null means the knowledge base's figure for the class, not zero. */
    @ColumnInfo(name = "rated_watts")
    val ratedWatts: Int? = null,
    /** Minutes, never hours: a fraction of an hour would put a decimal into money arithmetic. */
    @ColumnInfo(name = "minutes_per_day")
    val minutesPerDay: Int? = null,
    /** What this household pays for a unit, in paise (MNY-001). Null means the KB's default. */
    @ColumnInfo(name = "tariff_paise_per_kwh")
    val tariffPaisePerKwh: Int? = null,
    /** What was paid, in paise (schema 36, ADR-0090). Null means not on file, never zero (P-03). */
    @ColumnInfo(name = "purchase_price_minor")
    val purchasePriceMinor: Long? = null,
    /** How long the user expects it to last (schema 36). Null means the usual life for its kind. */
    @ColumnInfo(name = "life_months")
    val lifeMonths: Int? = null,
    /** The warranty's length (schema 36). Null means unknown, so nothing is claimed about it. */
    @ColumnInfo(name = "warranty_months")
    val warrantyMonths: Int? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * A service an appliance has actually had (issue 13.2; §12).
 *
 * Why:  the knowledge base says how often; this says when it last happened, which is what turns a
 *       cadence into a date. [costMinor] is nullable on purpose — a user who remembers the visit but
 *       not the bill should be able to record the visit, and a zero would be a figure the engine
 *       would then average into something (P-03).
 * Result: the engine's `ApplianceServiceRecord`.
 * Changelog: 2026-10-03 — Created for issue 13.2 (schema 31).
 *
 * Input:  [id]; [profileId]; [applianceId]; [servicedIsoDate] — ISO date (TIM-002); [costMinor] —
 *         paise or `null`; [note]; the tombstone and timestamps.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "appliance_service",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "appliance_id"]),
    ],
)
data class ApplianceServiceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "appliance_id")
    val applianceId: String,
    @ColumnInfo(name = "serviced_iso_date")
    val servicedIsoDate: String,
    @ColumnInfo(name = "cost_minor")
    val costMinor: Long? = null,
    /** `SERVICE` or `REPAIR` (schema 36, ADR-0090). Every row before it was a service. */
    @ColumnInfo(name = "care_type", defaultValue = "SERVICE")
    val careType: String = "SERVICE",
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * A consumable replacement — the filter, the lamp, the anode rod (issue 13.2; §12).
 *
 * Why:  §12 names "water-purifier filters" specifically, and the reason is that the consumable is
 *       the running cost of a purifier: the machine is serviced once a year and the cartridge twice.
 *       A replacement restarts that item's own clock, which is why this is a row per replacement and
 *       not a column on the appliance.
 * Result: the engine's `ConsumableRecord`.
 * Changelog: 2026-10-03 — Created for issue 13.2 (schema 31).
 *
 * Input:  [id]; [profileId]; [applianceId]; [item] — the KB's `consumables[].item` key, so a row
 *         joins to the knowledge base by name; [replacedIsoDate]; [costMinor] — paise or `null`;
 *         the tombstone and timestamps.
 * Output: a Room row.
 */
@Serializable
@Entity(
    tableName = "appliance_consumable",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "appliance_id", "item"]),
    ],
)
data class ApplianceConsumableEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    @ColumnInfo(name = "appliance_id")
    val applianceId: String,
    @ColumnInfo(name = "item")
    val item: String,
    @ColumnInfo(name = "replaced_iso_date")
    val replacedIsoDate: String,
    @ColumnInfo(name = "cost_minor")
    val costMinor: Long? = null,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

/**
 * One ingest run — a bank fetch or a file import (schema 33; §20.1, §33, ADR-0078).
 *
 * Why:  §33 promises "`import_batches` supports statement-grade provenance", and §20.1 lists the
 *       table among the system tables. Neither existed. ADR-0074 recorded the gap when it designed
 *       Account Aggregator ingest and could find nowhere to write down which fetch produced a row.
 *
 *       "Statement-grade" is the demanding word. A bank statement is evidence: it covers a stated
 *       period, it is either whole or truncated, and it was true as at a moment. A provenance
 *       record that only said "imported" would answer none of those, so this row carries the
 *       window, the completeness and the fetch instant alongside the counts.
 * What: the parent row every imported transaction points at through `transactions.import_batch_id`.
 * Result: given any transaction, the app can say which run brought it in, what that run covered,
 *         whether the run was complete, and how much of it was kept.
 * Changelog: 2026-10-10 — Created (schema 33).
 *
 * **It holds no account number, no bank name and no file name**, which is deliberate and not an
 * oversight. This is the row a diagnostic or a support log would quote, and §21.6 bans personal
 * data from logs; a file name alone can name the bank and the last four digits of the account.
 * [source] says *how* the data arrived, which is all a provenance answer needs.
 *
 * Input:  [id]; [profileId] — scoped like every other row (ADR-0069 §5); [source] — a
 *         `TransactionSource.storedValue`, reusing the vocabulary the rows themselves carry rather
 *         than inventing a second one; [startedAtUtcMillis] — when the app ran the import
 *         (TIM-001, from the injected clock); [fetchedAtUtcMillis] — when the *data* was true,
 *         which for an AA pull is `FetchedStatements.fetchedAtUtcMillis` and is null for a file
 *         the user supplied; [windowStartIsoDate], [windowEndIsoDate] — the period the statement
 *         covered, ISO dates (TIM-002), null when the source did not state one;
 *         [complete] — false when the window was truncated, so a partial history is never shown as
 *         a whole one (P-04); [lineCount] — how many rows the source offered; [acceptedCount] —
 *         how many became transactions, so the difference is visibly the duplicates and rejects;
 *         the tombstone and timestamps.
 * Output: a Room row.
 *
 * Table named `import_batches`, plural, exactly as §20.1 and §33 name it — like `transactions`,
 * and unlike every other table here, because the SRS is the vocabulary and renaming it would make
 * the promise and the thing that keeps it look like two different objects.
 */
@Serializable
@Entity(
    tableName = "import_batches",
    indices = [
        Index("profile_id"),
        Index(value = ["profile_id", "started_at_utc_millis"]),
    ],
)
data class ImportBatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String,
    /** `aa` | `import` — a `TransactionSource.storedValue`, the same vocabulary the rows carry. */
    @ColumnInfo(name = "source")
    val source: String,
    /** TIM-001: when the app ran this import, from the injected clock. */
    @ColumnInfo(name = "started_at_utc_millis")
    val startedAtUtcMillis: Long,
    /**
     * TIM-001: when the data was true at the source. Null for a file, which has no fetch instant.
     *
     * Separate from [startedAtUtcMillis] because they answer different questions and can be days
     * apart: a statement downloaded this morning may have been generated last week, and a staleness
     * label (P-04) has to render the second, not the first.
     */
    @ColumnInfo(name = "fetched_at_utc_millis")
    val fetchedAtUtcMillis: Long? = null,
    /** TIM-002: the first day the statement covered, ISO `yyyy-MM-dd`. Null when unstated. */
    @ColumnInfo(name = "window_start_iso_date")
    val windowStartIsoDate: String? = null,
    /** TIM-002: the last day the statement covered. Null when unstated. */
    @ColumnInfo(name = "window_end_iso_date")
    val windowEndIsoDate: String? = null,
    /**
     * False when the source truncated the window — `FetchedStatements.complete`.
     *
     * `NOT NULL` with a default, which the [taxMinor] column deliberately refused. The difference
     * is that this table is **new**: it has no historical rows for a default to make a false claim
     * about, so the default only ever applies to a row this build is writing right now.
     */
    @ColumnInfo(name = "complete", defaultValue = "1")
    val complete: Boolean,
    /** How many rows the source offered. */
    @ColumnInfo(name = "line_count", defaultValue = "0")
    val lineCount: Int,
    /**
     * How many became transactions.
     *
     * Stored rather than counted from `transactions`, and the difference is the point: a row the
     * user later deletes would make a derived count drop, turning "this import dropped four
     * duplicates" into "this import dropped five" a month after the fact. A provenance record that
     * changes when the ledger changes is not evidence.
     */
    @ColumnInfo(name = "accepted_count", defaultValue = "0")
    val acceptedCount: Int,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)
