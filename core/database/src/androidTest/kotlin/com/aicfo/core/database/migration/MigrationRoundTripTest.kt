package com.aicfo.core.database.migration

import android.database.sqlite.SQLiteConstraintException
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aicfo.core.database.CfoDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The row-level half of the migration harness: data must survive a version bump (DB-003, §21.5).
 *
 * Why:  [MigrationSafetyTest] proves the *shape* of the schema never loses anything, and it runs
 *       everywhere. It cannot prove that a hand-written `Migration` actually carries the rows
 *       across — that needs a real SQLite database, which needs a device. The two together are
 *       the harness: the structural guard catches the common mistake on every build, and this
 *       catches a migration whose SQL is wrong.
 * What: creates a database at version N with real rows, runs the migrations, and asserts the data
 *       is still there and readable.
 * Result: at the first version bump, a migration that drops or corrupts data fails here.
 * Changelog: 2026-07-25 — Created for issue 1.7.
 *
 * **These have now run.** Issue 2.4 opened the emulator gate for the first time in this project and
 * every case here passed against real SQLite: `emulator -avd CfoTest`, then
 * `./gradlew :core:database:connectedDebugAndroidTest`. Before that they compiled and had never
 * executed anywhere, so DB-003 was taken on the structural guard's word alone.
 *
 * **Version 2 (issue 2.2) is the first real bump**, so there is now a migration with data to carry
 * across — see `migrate1To2_preservesTransactionsAndAddsAuditLog`. It is the template for every
 * later bump: insert real rows at the old version, migrate, assert the exact values survived.
 * Changelog: 2026-07-26 — Issue 2.2: added the 1 → 2 case.
 *            2026-07-27 — Issue 2.3: added the 2 → 3 case (`budget`, `recurring_rule`).
 *            2026-07-28 — Issue 2.4: first execution on a device; both cases passed.
 *            2026-07-28 — Issue 2.5: added the 3 → 4 case — **the first migration that alters an
 *            existing table rather than creating new ones**, so the first with a row that has to
 *            survive a change to its own definition.
 *            2026-08-02 — Issue 3.2: added the 5 → 6 case — **the first migration that rewrites the
 *            content of existing rows** rather than only adding empty columns, so the first where
 *            the SQL can be structurally valid and still leave the data saying the wrong thing.
 *            2026-08-02 — Issue 3.3: added the 6 → 7 case (`transaction_splits`). Additive again,
 *            so the risk here is the opposite one: a migration that quietly recreates the table it
 *            was meant to leave alone would validate perfectly and lose every row.
 *            2026-08-03 — Issue 3.4: added the 7 → 8 case (`transactions.posted_at_utc_millis`).
 *            **The backfill is the whole test.** `ADD COLUMN` alone validates, preserves every row
 *            and still ships a broken app — every pre-existing transaction would read as unposted.
 *            2026-08-04 — Issue 3.6: added the 8 → 9 case (`tags`, `transaction_tags`). Additive,
 *            so it asserts the *index* as well as the rows: a `UNIQUE` index a migration forgot to
 *            create is invisible until a user happens to have two of something.
 *            2026-08-15 — Issue 4.6: added the 14 → 15 case (`budget_review`), the same
 *            refusal-not-declaration shape `migrate13To14` uses, keyed one level coarser.
 *            2026-08-19 — Issue 6.2: added the 16 → 17 case (`loan`). It asserts one thing the
 *            others do not — that a table is *absent*: the amortisation schedule is derived from
 *            `loan`'s columns and never stored (ADR-0026), so a schedule table appearing later is a
 *            reversed decision rather than an addition, and this is where that gets noticed.
 */
@RunWith(AndroidJUnit4::class)
class MigrationRoundTripTest {
    /**
     * Room's helper, pointed at the schemas the build exports.
     * The instrumentation build copies `schemas/` into assets (see `build.gradle.kts`), which is
     * how the fixture reaches the device.
     */
    @get:Rule
    val helper: MigrationTestHelper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            CfoDatabase::class.java,
        )

    /**
     * Input:  a database created at the current version from the exported fixture.
     * Output: asserts Room validates it — i.e. the committed schema JSON is a truthful description
     *         of what the entities actually produce. A fixture that has drifted from the code
     *         would make every future migration test meaningless, so this is worth asserting even
     *         with nothing to migrate yet.
     */
    @Test
    fun currentSchemaMatchesItsExportedFixture() {
        helper.createDatabase(TEST_DB, CfoDatabase.VERSION).close()
        helper.runMigrationsAndValidate(TEST_DB, CfoDatabase.VERSION, true).close()
    }

    /**
     * The first real bump: 1 → 2 adds `audit_log` (issue 2.2).
     *
     * Input:  a version-1 database holding a transaction with an exact paise amount.
     * Output: asserts the amount survives the migration byte for byte, and that the new table
     *         exists and is writable afterwards.
     *
     * The amount is the assertion DB-003 exists for: `-12345678` paise is ₹1,23,456.78, and a
     * migration that round-tripped it through a floating-point column would come back as
     * `-12345677` or `-12345679`. Checking the row still exists would not catch that; checking the
     * exact `Long` does (MNY-001).
     *
     * `runMigrationsAndValidate` also re-checks the schema against `schemas/2.json`, so a migration
     * whose hand-written DDL has drifted from what Room generates fails here rather than on a
     * user's phone.
     */
    @Test
    fun migrate1To2_preservesTransactionsAndAddsAuditLog() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, " +
                    "currency_code, occurred_at_utc_millis, booked_on_iso_date, source, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a1',-12345678,'INR',1767312000000,'2026-01-02'," +
                    "'manual',1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true, Migrations.MIGRATION_1_2)

        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals(-12345678L, cursor.getLong(0))
        }
        // The new table must be usable, not merely present: a CREATE TABLE with a column Room did
        // not expect would pass validation above and still reject every insert.
        migrated.execSQL(
            "INSERT INTO audit_log (event, occurred_at_utc_millis, method) " +
                "VALUES ('APP_UNLOCK_SUCCESS', 1767312000000, 'PIN')",
        )
        migrated.query("SELECT COUNT(*) FROM audit_log").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * 2 → 3 adds `budget` and `recurring_rule` for the quick-setup seeds (issue 2.3, FR-ONB-002).
     *
     * Input:  a version-2 database holding a transaction and an audit event — one row from each of
     *         the two versions that came before, so the test proves the *chain* survives rather
     *         than just the newest step.
     * Output: asserts both rows are intact afterwards and that the two new tables accept a write.
     *
     * The budget amount is checked as an exact `Long` for the same reason the transaction is: a
     * planned ₹42,500.00 is `4250000` paise, and a column that had been created as `REAL` would
     * return it as a value that no longer compares equal (MNY-001). `runMigrationsAndValidate` also
     * re-checks the hand-written DDL in `MIGRATION_2_3` against the committed `schemas/3.json`, so
     * a typo in a column name fails here rather than on a user's phone.
     */
    @Test
    fun migrate2To3_preservesEarlierRowsAndAddsBudgetAndRecurringRule() {
        helper.createDatabase(TEST_DB, 2).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, " +
                    "currency_code, occurred_at_utc_millis, booked_on_iso_date, source, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a1',-12345678,'INR',1767312000000,'2026-01-02'," +
                    "'manual',1767312000000,1767312000000)",
            )
            db.execSQL(
                "INSERT INTO audit_log (event, occurred_at_utc_millis, method) " +
                    "VALUES ('APP_UNLOCK_SUCCESS', 1767312000000, 'PIN')",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 3, true, Migrations.MIGRATION_2_3)

        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals(-12345678L, cursor.getLong(0))
        }
        migrated.query("SELECT COUNT(*) FROM audit_log").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("the audit log added at v2 must survive v3", 1, cursor.getInt(0))
        }

        migrated.execSQL(
            "INSERT INTO budget (id, profile_id, category_id, nature, period_start_iso_date, " +
                "amount_minor, rollover_enabled, source, rule_id, rule_version, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('b1','p1',NULL,'need','2026-07-01',4250000,0,'quick_setup'," +
                "'RULE-50-30-20','1.0',1767312000000,1767312000000)",
        )
        migrated.query("SELECT amount_minor FROM budget WHERE id = 'b1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(4250000L, cursor.getLong(0))
        }

        migrated.execSQL(
            "INSERT INTO recurring_rule (id, profile_id, account_id, category_id, name, seed_kind, " +
                "amount_minor, cadence, next_due_iso_date, source, is_confirmed, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('r1','p1',NULL,NULL,NULL,'rent_emi',-2400000,'monthly','2026-08-01'," +
                "'quick_setup',0,1767312000000,1767312000000)",
        )
        migrated.query("SELECT amount_minor FROM recurring_rule WHERE id = 'r1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("an outflow stays negative, as in transactions", -2400000L, cursor.getLong(0))
        }
        migrated.close()
    }

    /**
     * 3 → 4 adds `institution` and `archived_at_utc_millis` to `account` (issue 2.5, FR-ACC-007).
     *
     * Input:  a version-3 database holding an account with an exact opening balance, plus a
     *         transaction against it — the row whose own table is about to change, and a row that
     *         references it.
     * Output: asserts the account survives with its balance intact, that the two new columns arrive
     *         **NULL** on the existing row, and that both are writable afterwards.
     *
     * **This is the first migration in the app that alters an existing table.** 1 → 2 and 2 → 3 both
     * only created new ones, where the worst outcome is a table that does not appear. Here the worst
     * outcome is a user's account being rewritten, which is exactly what DB-003 exists to prevent —
     * so the assertion that matters is `1_85_000_00` coming back byte for byte, not the row merely
     * existing.
     *
     * The NULL assertions are not decoration either: SQLite's `ADD COLUMN` fills existing rows with
     * the column default, and a migration written with `NOT NULL DEFAULT 0` would silently mark
     * every pre-existing account as archived at the epoch.
     */
    @Test
    fun migrate3To4_preservesAccountsAndAddsInstitutionAndArchivedAt() {
        helper.createDatabase(TEST_DB, 3).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a1','p1','HDFC Savings','bank',18500000,18500000,'INR'," +
                    "1767312000000,1767312000000)",
            )
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, " +
                    "currency_code, occurred_at_utc_millis, booked_on_iso_date, source, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a1',-12345678,'INR',1767312000000,'2026-01-02'," +
                    "'manual',1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 4, true, Migrations.MIGRATION_3_4)

        migrated.query(
            "SELECT opening_balance_minor, institution, archived_at_utc_millis " +
                "FROM account WHERE id = 'a1'",
        ).use { cursor ->
            assertTrue("the pre-migration account must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the opening balance must survive byte for byte", 18500000L, cursor.getLong(0))
            assertTrue("institution must arrive NULL on an existing row", cursor.isNull(1))
            assertTrue("an existing account must not come back archived", cursor.isNull(2))
        }
        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the account's transaction must survive too", cursor.moveToFirst())
            assertEquals(-12345678L, cursor.getLong(0))
        }

        // Both new columns must be usable, not merely present.
        migrated.execSQL(
            "UPDATE account SET institution = 'HDFC Bank', archived_at_utc_millis = 1767312000000 " +
                "WHERE id = 'a1'",
        )
        migrated.query("SELECT institution, archived_at_utc_millis FROM account WHERE id = 'a1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("HDFC Bank", cursor.getString(0))
            assertEquals(1767312000000L, cursor.getLong(1))
        }
        migrated.close()
    }

    /**
     * 4 → 5 adds `net_worth_snapshot` and `account.include_in_networth` (issue 2.6, FR-ACC-005).
     *
     * Input:  a version-4 database holding an account with an exact opening balance.
     * Output: asserts the account survives, that the new column arrives **set to 1** on the existing
     *         row, and that the new table accepts a write.
     *
     * **The `1` is the assertion that matters.** `ADD COLUMN … NOT NULL DEFAULT 1` fills existing
     * rows with the default, and getting it wrong the other way — `DEFAULT 0`, or a nullable column
     * read as "null means no" — would silently drop every account a user already had out of their
     * net worth, with no error anywhere. The figure would just be wrong.
     */
    @Test
    fun migrate4To5_preservesAccountsAndCountsThemInNetWorthByDefault() {
        helper.createDatabase(TEST_DB, 4).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a1','p1','HDFC Savings','bank',18500000,18500000,'INR'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 5, true, Migrations.MIGRATION_4_5)

        migrated.query("SELECT opening_balance_minor, include_in_networth FROM account WHERE id = 'a1'")
            .use { cursor ->
                assertTrue("the pre-migration account must still be there", cursor.moveToFirst())
                assertEquals("MNY-001: the balance must survive byte for byte", 18500000L, cursor.getLong(0))
                assertEquals("an existing account must keep counting towards net worth", 1, cursor.getInt(1))
            }

        migrated.execSQL(
            "INSERT INTO net_worth_snapshot (id, profile_id, as_of_iso_date, assets_minor, " +
                "liabilities_minor, net_worth_minor, engine_id, engine_version, " +
                "computed_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('p1:networth:2026-08-01','p1','2026-08-01',31000000,1800000,29200000," +
                "'net-worth','1.0',1767312000000,1767312000000,1767312000000)",
        )
        migrated.query("SELECT net_worth_minor, engine_version FROM net_worth_snapshot").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(29200000L, cursor.getLong(0))
            assertEquals("AI-ARC-006: the row remembers which formula produced it", "1.0", cursor.getString(1))
        }
        migrated.close()
    }

    /**
     * Input:  a v5 database holding one ordinary expense, one salary credit, and one FR-ACC-006
     *         adjustment — the three shapes of row that exist before transfers do.
     * Output: asserts all three survive **and that the backfill classified each correctly**.
     *
     * **The backfill is what this case exists for.** SQLite can only add a `NOT NULL` column with a
     * `DEFAULT`, so without the `UPDATE` every pre-upgrade row would read as an `expense` — the
     * user's salary would be typed as spending and issue 2.7's adjustments would be indistinguishable
     * from things they bought. Nothing about that is visible in the schema shape, so
     * `MigrationSafetyTest` cannot catch it; only running the SQL can.
     */
    @Test
    fun migrate5To6_preservesTransactionsAndClassifiesThemByTypeAndSign() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, created_at_utc_millis, " +
                    "updated_at_utc_millis) VALUES " +
                    "('t1','p1','a1',-12345678,'INR',1767312000000,'2026-01-02','manual'," +
                    "1767312000000,1767312000000)," +
                    "('t2','p1','a1',9500000,'INR',1767312000000,'2026-01-01','manual'," +
                    "1767312000000,1767312000000)," +
                    "('t3','p1','a1',-250000,'INR',1767312000000,'2026-01-03','reconciliation'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 6, true, Migrations.MIGRATION_5_6)

        migrated.query("SELECT id, amount_minor, type, transfer_id FROM transactions ORDER BY id")
            .use { cursor ->
                assertTrue("the pre-migration expense must still be there", cursor.moveToFirst())
                assertEquals("t1", cursor.getString(0))
                assertEquals("MNY-001: the amount must survive byte for byte", -12345678L, cursor.getLong(1))
                assertEquals("a negative row is an expense", "expense", cursor.getString(2))
                assertTrue("no pre-existing row can be part of a transfer", cursor.isNull(3))

                assertTrue(cursor.moveToNext())
                assertEquals("t2", cursor.getString(0))
                assertEquals(9500000L, cursor.getLong(1))
                assertEquals("a positive row is income, not an expense", "income", cursor.getString(2))

                assertTrue(cursor.moveToNext())
                assertEquals("t3", cursor.getString(0))
                // Source wins over the sign: FR-ACC-006 corrections are §20.2's `adjustment`, and
                // classifying them as spending would put every balance correction into spend totals.
                assertEquals("a reconciliation row is an adjustment", "adjustment", cursor.getString(2))
            }

        // The columns must be writable, not merely present: a transfer's two legs share one id.
        migrated.execSQL(
            "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                "occurred_at_utc_millis, booked_on_iso_date, source, type, transfer_id, " +
                "created_at_utc_millis, updated_at_utc_millis) VALUES " +
                "('t4','p1','a1',-500000,'INR',1767312000000,'2026-01-04','manual','transfer_out'," +
                "'tfr1',1767312000000,1767312000000)," +
                "('t5','p1','a2',500000,'INR',1767312000000,'2026-01-04','manual','transfer_in'," +
                "'tfr1',1767312000000,1767312000000)",
        )
        migrated.query("SELECT SUM(amount_minor), COUNT(*) FROM transactions WHERE transfer_id = 'tfr1'")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("FR-TXN-003: a transfer's legs must balance exactly", 0L, cursor.getLong(0))
                assertEquals("both legs must be findable by the shared id", 2, cursor.getInt(1))
            }
        migrated.close()
    }

    /**
     * Input:  a v6 database holding one ordinary transaction.
     * Output: asserts it survives untouched and that the new `transaction_splits` table accepts
     *         lines that sum exactly to their parent (FR-TXN-004).
     *
     * **The parent row is the point of the first half.** 6 → 7 adds a table and touches nothing, so
     * the risk is not corruption but a migration that accidentally recreates `transactions` — which
     * would look identical in the schema and lose every row. Asserting the pre-existing amount
     * byte-for-byte is what separates the two.
     */
    @Test
    fun migrate6To7_preservesTransactionsAndAcceptsSplitLines() {
        helper.createDatabase(TEST_DB, 6).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, created_at_utc_millis, " +
                    "updated_at_utc_millis) VALUES " +
                    "('t1','p1','a1',-100000,'INR',1767312000000,'2026-01-02','manual','expense'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 7, true, Migrations.MIGRATION_6_7)

        migrated.query("SELECT amount_minor, type FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", -100000L, cursor.getLong(0))
            assertEquals("expense", cursor.getString(1))
        }

        // Every existing transaction is simply unsplit, which is the truth about it.
        migrated.query("SELECT COUNT(*) FROM transaction_splits").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("a migration cannot invent split lines", 0, cursor.getInt(0))
        }

        migrated.execSQL(
            "INSERT INTO transaction_splits (id, profile_id, transaction_id, amount_minor, " +
                "category_id, note, created_at_utc_millis, updated_at_utc_millis) VALUES " +
                "('spl1','p1','t1',-60000,'cat:groceries',NULL,1767312000000,1767312000000)," +
                "('spl2','p1','t1',-40000,NULL,NULL,1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT SUM(s.amount_minor), COUNT(*) FROM transaction_splits s WHERE s.transaction_id = 't1'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            // FR-TXN-004's whole requirement, expressed in SQL: the lines sum to the parent exactly.
            assertEquals("lines must sum exactly to the parent", -100000L, cursor.getLong(0))
            assertEquals(2, cursor.getInt(1))
        }
        // A line with no category is legal - a real profile has none until issue 4.1.
        migrated.query("SELECT category_id FROM transaction_splits WHERE id = 'spl2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
        }
        migrated.close()
    }

    /**
     * Input:  a v7 database holding two transactions, one of them soft-deleted.
     * Output: asserts both survive, that **every** row comes out of the migration posted, and that
     *         the column then accepts `NULL` for a genuinely future-dated row (FR-TXN-010).
     *
     * **The backfill is what this test exists for.** `ALTER TABLE … ADD COLUMN` gives every existing
     * row `NULL`, which is precisely the value that means "not yet posted" — so a migration that
     * stopped there would validate, preserve every byte, and still leave the user's entire history
     * sitting in the Scheduled group with an empty recent list. The tombstone is included because a
     * `WHERE deleted_at IS NULL` accidentally added to the backfill would leave exactly one row
     * behind, and undeleting is issue 3.6's job.
     */
    @Test
    fun migrate7To8_backfillsPostedAtOnEveryExistingRow() {
        helper.createDatabase(TEST_DB, 7).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, created_at_utc_millis, " +
                    "updated_at_utc_millis, deleted_at_utc_millis) VALUES " +
                    "('t1','p1','a1',-100000,'INR',1767312000000,'2026-01-02','manual','expense'," +
                    "1767312000000,1767312000000,NULL)," +
                    "('t2','p1','a1',-250000,'INR',1767398400000,'2026-01-03','manual','expense'," +
                    "1767398400000,1767398400000,1767484800000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 8, true, Migrations.MIGRATION_7_8)

        migrated.query("SELECT amount_minor, posted_at_utc_millis FROM transactions WHERE id = 't1'")
            .use { cursor ->
                assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
                assertEquals("MNY-001: the amount must survive byte for byte", -100000L, cursor.getLong(0))
                // Backfilled from `occurred_at_utc_millis`: every row written before issue 3.4 was
                // booked on the day it was created, so that instant is when it posted.
                assertEquals(
                    "a row that existed before 3.4 is posted, not scheduled",
                    1767312000000L,
                    cursor.getLong(1),
                )
            }

        migrated.query("SELECT COUNT(*) FROM transactions WHERE posted_at_utc_millis IS NULL").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("the backfill must reach tombstones too", 0, cursor.getInt(0))
        }

        // The column must be writable as NULL: that is what a future-dated row looks like.
        migrated.execSQL(
            "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                "occurred_at_utc_millis, booked_on_iso_date, source, type, posted_at_utc_millis, " +
                "created_at_utc_millis, updated_at_utc_millis) VALUES " +
                "('t3','p1','a1',-2500000,'INR',1769904000000,'2026-02-01','manual','expense',NULL," +
                "1767312000000,1767312000000)",
        )
        migrated.query("SELECT posted_at_utc_millis FROM transactions WHERE id = 't3'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue("FR-TXN-010: a scheduled row carries no posted stamp", cursor.isNull(0))
        }
        migrated.close()
    }

    /**
     * 8 → 9 adds `tags` and `transaction_tags` (issue 3.6; FR-TXN-007, FR-TXN-008).
     *
     * Input:  a version-8 database holding a transaction with an exact paise amount.
     * Output: asserts the transaction survives untouched, both new tables exist and are writable,
     *         and the unique index actually rejects a duplicate tag name within a profile while
     *         allowing the same name under a different profile.
     *
     * **Additive, so the risk is the 6 → 7 one rather than the 7 → 8 one**: nothing needs
     * backfilling, but a migration that recreated `transactions` on its way to adding a table would
     * validate perfectly against `schemas/9.json` and lose every row. The amount is asserted byte
     * for byte for the reason `migrate1To2` gives (MNY-001).
     *
     * **The unique index is asserted, not assumed.** It is the only thing stopping `travel` existing
     * twice under one profile and splitting a tag's transactions across two chips — and an index a
     * migration forgot to create is invisible until a user has two of something.
     */
    @Test
    fun migrate8To9_preservesTransactionsAndAcceptsTags() {
        helper.createDatabase(TEST_DB, 8).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, posted_at_utc_millis, " +
                    "created_at_utc_millis, updated_at_utc_millis) VALUES " +
                    "('t1','p1','a1',-12345678,'INR',1767312000000,'2026-01-02','manual','expense'," +
                    "1767312000000,1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 9, true, Migrations.MIGRATION_8_9)

        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", -12345678L, cursor.getLong(0))
        }

        migrated.execSQL(
            "INSERT INTO tags (id, profile_id, name, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('g1','p1','travel',1767312000000,1767312000000)",
        )
        migrated.execSQL(
            "INSERT INTO transaction_tags (id, profile_id, transaction_id, tag_id, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('tt1','p1','t1','g1',1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT g.name FROM transaction_tags tt JOIN tags g ON g.id = tt.tag_id " +
                "WHERE tt.transaction_id = 't1'",
        ).use { cursor ->
            assertTrue("the join must resolve a tag back to its transaction", cursor.moveToFirst())
            assertEquals("travel", cursor.getString(0))
        }

        // The same name under a second profile is a different tag — the demo profile depends on it.
        migrated.execSQL(
            "INSERT INTO tags (id, profile_id, name, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('g2','p2','travel',1767312000000,1767312000000)",
        )
        // The same name under the *same* profile is not.
        val duplicateRejected =
            runCatching {
                migrated.execSQL(
                    "INSERT INTO tags (id, profile_id, name, created_at_utc_millis, updated_at_utc_millis) " +
                        "VALUES ('g3','p1','travel',1767312000000,1767312000000)",
                )
            }.isFailure
        assertTrue("the unique index must reject a duplicate tag name within a profile", duplicateRejected)
        migrated.close()
    }

    /**
     * 9 → 10 adds `recurring_rule.dismissed_at_utc_millis` (issue 3.7; FR-TXN-006).
     *
     * Input:  a version-9 database holding a confirmed quick-setup rule with an exact paise amount.
     * Output: asserts the rule survives untouched with `dismissed_at_utc_millis` null — the truth
     *         for every pre-existing row, which is why the migration backfills nothing — and that
     *         the column is writable, which is what a rejection is.
     *
     * **Nullable, so the trap is the 8 → 9 one rather than the 5 → 6 one**: there is no `DEFAULT` to
     * keep in step with an entity annotation, but a migration that recreated `recurring_rule` on its
     * way to adding the column would validate perfectly against `schemas/10.json` and lose the
     * user's rules. The amount is asserted byte for byte for the reason `migrate1To2` gives
     * (MNY-001).
     *
     * **The distinction is asserted, not assumed.** A dismissed rule must leave `observeForProfile`
     * while still being *found* by `observeDecidedNames` — that difference is the whole mechanism
     * stopping a rejected proposal from coming back, and a column that quietly behaved like
     * `deleted_at_utc_millis` would break it invisibly.
     */
    @Test
    fun migrate9To10_preservesRulesAndAcceptsDismissal() {
        helper.createDatabase(TEST_DB, 9).use { db ->
            db.execSQL(
                "INSERT INTO recurring_rule (id, profile_id, name, amount_minor, cadence, " +
                    "next_due_iso_date, source, is_confirmed, created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('r1','p1','Landlord',-2500000,'monthly','2026-09-03','quick_setup',1," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 10, true, Migrations.MIGRATION_9_10)

        migrated.query(
            "SELECT amount_minor, dismissed_at_utc_millis FROM recurring_rule WHERE id = 'r1'",
        ).use { cursor ->
            assertTrue("the pre-migration rule must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", -2500000L, cursor.getLong(0))
            assertTrue("no backfill: an existing rule has not been dismissed", cursor.isNull(1))
        }

        migrated.execSQL(
            "INSERT INTO recurring_rule (id, profile_id, name, amount_minor, cadence, " +
                "next_due_iso_date, source, is_confirmed, dismissed_at_utc_millis, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('r2','p1','Netflix',-64900,'monthly','2026-09-04','detected',0,1767312000000," +
                "1767312000000,1767312000000)",
        )

        // Dismissed rows leave the ordinary read...
        migrated.query(
            "SELECT COUNT(*) FROM recurring_rule WHERE profile_id = 'p1' " +
                "AND deleted_at_utc_millis IS NULL AND dismissed_at_utc_millis IS NULL",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("only the confirmed rule is live", 1, cursor.getInt(0))
        }
        // ...but stay on record as a merchant the user has already answered.
        migrated.query(
            "SELECT COUNT(DISTINCT LOWER(name)) FROM recurring_rule WHERE profile_id = 'p1' AND name IS NOT NULL",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("a rejection is a decision, not an absence", 2, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * 10 → 11 adds `attachments` (issue 3.8; FR-OCR-005).
     *
     * Input:  a version-10 database holding a transaction with an exact paise amount.
     * Output: asserts the transaction survives untouched, the new table exists and accepts a
     *         receipt row, and — the half of FR-OCR-005 that matters — tombstoning that row leaves
     *         the transaction alone.
     *
     * **Purely additive, so the failure this guards against is a migration that recreated an
     * existing table on its way to adding a new one**: that would validate perfectly against
     * `schemas/11.json` and lose the user's ledger. The amount is asserted byte for byte for the
     * reason `migrate1To2` gives (MNY-001).
     */
    @Test
    fun migrate10To11_preservesTransactionsAndAcceptsAttachments() {
        helper.createDatabase(TEST_DB, 10).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a1',-36580,'INR',1767312000000,'2026-08-04','ocr','expense'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 11, true, Migrations.MIGRATION_10_11)

        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", -36580L, cursor.getLong(0))
        }

        migrated.execSQL(
            "INSERT INTO attachments (id, profile_id, transaction_id, kind, file_name, mime_type, " +
                "byte_size, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('at1','p1','t1','receipt','at1.bin','image/jpeg',48213," +
                "1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT COUNT(*) FROM attachments WHERE transaction_id = 't1' AND deleted_at_utc_millis IS NULL",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("the receipt must be linked to its transaction", 1, cursor.getInt(0))
        }

        // FR-OCR-005's second half: the image goes, the transaction stays.
        migrated.execSQL("UPDATE attachments SET deleted_at_utc_millis = 1767312000000 WHERE id = 'at1'")
        migrated.query("SELECT COUNT(*) FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("deleting the image must not touch the transaction", 1, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * 12 → 13: `transactions.nature`, the user's nature override (issue 4.3; §8.3).
     *
     * Why:    additive and one column, so the structural risk is the small one — a migration that
     *         recreated `transactions` on its way to altering it would validate against
     *         `schemas/13.json` and lose the ledger. But the **semantic** claim is the one worth a
     *         test, and it is the opposite of `migrate7To8`'s: there, the absent backfill *was* the
     *         bug, because every pre-existing row read as unposted. Here `NULL` is the correct and
     *         complete value for every existing transaction — nobody has overridden anything yet,
     *         and the automatic nature is derived on read rather than stored.
     *
     *         So this asserts the column arrives **empty**, not merely present. A migration that
     *         helpfully backfilled it with a guessed nature would pass a shape check and quietly
     *         convert five engine-derived guesses into five user decisions, which is exactly the
     *         distinction §8.3.1 step 4 learns from.
     * Input:  a transaction written at version 12. Output: it survives, with a null override that
     *         then accepts a value.
     */
    @Test
    fun migrate12To13_preservesTransactionsAndLeavesTheNatureOverrideEmpty() {
        helper.createDatabase(TEST_DB, 12).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, category_id, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a1',-940000,'INR',1767312000000,'2026-08-10','c1','manual','expense'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 13, true, Migrations.MIGRATION_12_13)

        migrated.query("SELECT amount_minor, nature FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", -940000L, cursor.getLong(0))
            assertTrue(
                "the override column must arrive empty — a backfilled guess would read as the user's decision",
                cursor.isNull(1),
            )
        }

        // And it is writable: an override set after the upgrade is the one thing this column stores.
        migrated.execSQL("UPDATE transactions SET nature = 'want' WHERE id = 't1'")
        migrated.query("SELECT nature FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("want", cursor.getString(0))
        }
        migrated.close()
    }

    /**
     * 13 → 14: `budget_alert`, the record of what the user has already been told (issue 4.5;
     * FR-BUD-004).
     *
     * Why:    the structural claim is the usual one — an existing budget must survive an additive
     *         migration. The **semantic** claim is the one this feature lives or dies on, and it is
     *         a claim about the *index*, not the table: FR-BUD-004 promises one alert per band per
     *         month, and that promise is only as good as the constraint behind it.
     *
     *         So this test does not assert the index exists. It tries to insert the duplicate and
     *         requires the database to refuse — because "the index is declared" and "the second WARN
     *         cannot be written" are different statements, and only the second one is the
     *         requirement. It then inserts the *other* band for the same budget and month and
     *         requires that to succeed, since crossing 80% and later 100% must produce two messages;
     *         an over-wide unique key would pass the first half of this test and silently swallow the
     *         message that mattered most.
     * Input:  a budget written at version 13. Output: it survives; the duplicate band is rejected and
     *         the second band is accepted.
     */
    @Test
    fun migrate13To14_preservesBudgetsAndMakesASecondAlertForOneBandImpossible() {
        helper.createDatabase(TEST_DB, 13).use { db ->
            db.execSQL(
                "INSERT INTO budget (id, profile_id, category_id, period_start_iso_date, amount_minor, " +
                    "rollover_enabled, source, created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('b1','p1','c1','2026-08-01',1000000,0,'manual',1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 14, true, Migrations.MIGRATION_13_14)

        migrated.query("SELECT amount_minor FROM budget WHERE id = 'b1'").use { cursor ->
            assertTrue("the pre-migration budget must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", 1000000L, cursor.getLong(0))
        }

        migrated.execSQL(insertAlert(id = "a1", band = "WARN"))

        // The requirement, tested as a refusal rather than as a declaration.
        assertThrows(SQLiteConstraintException::class.java) {
            migrated.execSQL(insertAlert(id = "a2", band = "WARN"))
        }

        // ...but the promotion to the second band must still get through.
        migrated.execSQL(insertAlert(id = "a3", band = "EXCEEDED"))
        migrated.query("SELECT COUNT(*) FROM budget_alert WHERE budget_id = 'b1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("80% then 100% is two alerts, not one", 2, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * Builds one `budget_alert` insert.
     * Why:    the three inserts above differ in exactly two values, and spelling the column list out
     *         three times would hide that.
     * Result: the SQL. Input: [id]; [band]. Output: [String].
     */
    private fun insertAlert(
        id: String,
        band: String,
    ): String =
        "INSERT INTO budget_alert (id, profile_id, budget_id, category_id, month_start_iso_date, " +
            "band, rule_id, rule_version, notified_at_utc_millis) " +
            "VALUES ('$id','p1','b1','c1','2026-08-01','$band','RULE-BUD-ALERT','1.0',1767312000000)"

    /**
     * 14 → 15: `budget_review`, the record that a closed month's review has been shown (issue 4.6;
     * §5.5).
     *
     * Why:    the structural claim is the usual one — an existing budget survives an additive
     *         migration. The **semantic** claim, as with `migrate13To14`, is about the unique index
     *         rather than the table: `RULE-BUD-REVIEW.review_once_per_month` promises one review
     *         card per profile per closed month, keyed by month alone (ADR-0020) — unlike
     *         `budget_alert`, which is keyed one level finer, by band too, because two different
     *         bands are two different messages. Here there is only ever one card for a month, so a
     *         second claim for the same month must be refused, and a claim for a *different* month
     *         must succeed.
     * Input:  a budget written at version 14. Output: it survives; a duplicate claim for the same
     *         month is rejected and a claim for a different month is accepted.
     */
    @Test
    fun migrate14To15_preservesBudgetsAndMakesASecondClaimForOneMonthImpossible() {
        helper.createDatabase(TEST_DB, 14).use { db ->
            db.execSQL(
                "INSERT INTO budget (id, profile_id, category_id, period_start_iso_date, amount_minor, " +
                    "rollover_enabled, source, created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('b1','p1','c1','2026-08-01',1000000,0,'manual',1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 15, true, Migrations.MIGRATION_14_15)

        migrated.query("SELECT amount_minor FROM budget WHERE id = 'b1'").use { cursor ->
            assertTrue("the pre-migration budget must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", 1000000L, cursor.getLong(0))
        }

        migrated.execSQL(insertReviewClaim(id = "rv1", monthStartIsoDate = "2026-07-01"))

        // The requirement, tested as a refusal rather than as a declaration.
        assertThrows(SQLiteConstraintException::class.java) {
            migrated.execSQL(insertReviewClaim(id = "rv2", monthStartIsoDate = "2026-07-01"))
        }

        // ...but a different reviewed month must still get through.
        migrated.execSQL(insertReviewClaim(id = "rv3", monthStartIsoDate = "2026-08-01"))
        migrated.query("SELECT COUNT(*) FROM budget_review WHERE profile_id = 'p1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("two different months are two different claims", 2, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * 15 → 16 adds `credit_card` and `card_alert` (issue 6.1; FR-ACC-002, §17.1).
     *
     * Input:  a version-15 database holding an account with an exact paise balance.
     * Output: asserts the account survives untouched, a card's terms round-trip, and the guarantee
     *         `card_alert` was shaped around actually holds in SQL: **one cycle cannot be notified
     *         about twice for the same kind, but the two kinds and the next cycle still get
     *         through**.
     *
     * The unique index is exercised rather than assumed. It is the only thing standing between a
     * worker that retries after a partial failure and a payment reminder that fires three days
     * running — and an index present in `schemas/16.json` but never inserted against is a claim,
     * not a guarantee. The key includes `kind` precisely so a card that is both due and over its
     * limit produces two messages, so that is asserted too rather than left to the schema to imply.
     *
     * **Purely additive, so the failure this guards against is a migration that recreated an
     * existing table on its way to adding new ones**: that would validate perfectly against
     * `schemas/16.json` and lose the user's accounts. The balance is asserted byte for byte
     * (MNY-001).
     */
    @Test
    fun migrate15To16_preservesAccountsAndMakesASecondAlertForOneCycleImpossible() {
        helper.createDatabase(TEST_DB, 15).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, include_in_networth, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a1','p1','HDFC Card','credit_card',0,-7000000,'INR',1," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 16, true, Migrations.MIGRATION_15_16)

        migrated.query("SELECT current_balance_minor FROM account WHERE id = 'a1'").use { cursor ->
            assertTrue("the pre-migration account must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the balance must survive byte for byte", -7000000L, cursor.getLong(0))
        }

        migrated.execSQL(
            "INSERT INTO credit_card (account_id, profile_id, credit_limit_minor, statement_day, " +
                "due_day, last_statement_minor, last_statement_iso_date, minimum_due_minor, apr_bps, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('a1','p1',20000000,5,25,7000000,'2026-03-05',350000,4200," +
                "1767312000000,1767312000000)",
        )
        migrated.query("SELECT credit_limit_minor, apr_bps FROM credit_card WHERE account_id = 'a1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("MNY-001: the limit is paise", 20000000L, cursor.getLong(0))
            assertEquals("MNY-002: the rate is integer basis points", 4200, cursor.getInt(1))
        }

        migrated.execSQL(insertCardClaim(id = "ca1", cycle = "2026-03-05", kind = "DUE_SOON"))

        // The requirement, tested as a refusal rather than as a declaration.
        assertThrows(SQLiteConstraintException::class.java) {
            migrated.execSQL(insertCardClaim(id = "ca2", cycle = "2026-03-05", kind = "DUE_SOON"))
        }

        // ...but the other kind, and the next cycle, must still get through.
        migrated.execSQL(insertCardClaim(id = "ca3", cycle = "2026-03-05", kind = "UTILISATION"))
        migrated.execSQL(insertCardClaim(id = "ca4", cycle = "2026-04-05", kind = "DUE_SOON"))
        migrated.query("SELECT COUNT(*) FROM card_alert WHERE profile_id = 'p1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("two kinds in one cycle and one in the next are three claims", 3, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * 16 → 17 adds `loan` (issue 6.2; FR-ACC-003, §5.8).
     *
     * Input:  a version-16 database holding a loan account with an exact paise balance.
     * Output: asserts the account survives untouched and a loan's terms round-trip through SQL with
     *         the paise and the basis points intact.
     *
     * **What is asserted by its absence: there is no schedule table.** The amortisation rows are
     * derived from these five columns on every read (ADR-0026), so a `loan_amortization_rows`
     * appearing here later would be a decision reversed, not a table added — the query below fails
     * loudly if one ever shows up.
     *
     * Purely additive, so the failure this guards against is the same one 15 → 16 guards against: a
     * migration that recreated `account` on its way to adding `loan` would validate perfectly
     * against `schemas/17.json` and lose the user's accounts. The balance is asserted byte for byte
     * (MNY-001).
     */
    @Test
    fun migrate16To17_preservesAccountsAndRoundTripsLoanTermsWithoutStoringASchedule() {
        helper.createDatabase(TEST_DB, 16).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, include_in_networth, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a2','p1','SBI Home Loan','loan',0,-300000000,'INR',1," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 17, true, Migrations.MIGRATION_16_17)

        migrated.query("SELECT current_balance_minor FROM account WHERE id = 'a2'").use { cursor ->
            assertTrue("the pre-migration account must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the balance must survive byte for byte", -300000000L, cursor.getLong(0))
        }

        migrated.execSQL(
            "INSERT INTO loan (account_id, profile_id, principal_minor, annual_rate_bps, " +
                "tenure_months, first_emi_iso_date, emi_override_minor, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('a2','p1',300000000,850,240,'2026-09-05',NULL," +
                "1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT principal_minor, annual_rate_bps, tenure_months, first_emi_iso_date, " +
                "emi_override_minor FROM loan WHERE account_id = 'a2'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("MNY-001: the principal is paise", 300000000L, cursor.getLong(0))
            assertEquals("MNY-002: the rate is integer basis points", 850, cursor.getInt(1))
            assertEquals(240, cursor.getInt(2))
            assertEquals("TIM-002: a date-only field is an ISO string", "2026-09-05", cursor.getString(3))
            assertTrue("an absent override is NULL, never 0 — 0 would repay nothing", cursor.isNull(4))
        }

        // The schedule is derived, never stored (ADR-0026). If this ever finds a table, the decision
        // was reversed somewhere and this test is the place that says so.
        migrated.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name LIKE '%amorti%'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("no schedule table: the rows are a pure function of loan's columns", 0, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * 17 -> 18: the holdings and their lots arrive, and everything already there survives
     * (issue 6.3; §11, DB-003).
     *
     * Why:    purely additive, so the failure this guards against is the one 16 -> 17 guards
     *         against: a migration that recreated `account` on its way to adding the holdings would
     *         validate perfectly against `schemas/18.json` and lose the user's accounts. The
     *         balance is asserted byte for byte (MNY-001).
     *
     * **What is asserted by its absence: no stored value, quantity or cost.** A holding is worth
     *         its lots times its unit price, computed on read (ADR-0027) - so a `current_value` or
     *         `total_quantity` column appearing here later would be a decision reversed, not a
     *         column added, and the query below fails loudly if one ever shows up.
     */
    @Test
    fun migrate17To18_preservesAccountsAndRoundTripsHoldingsAndLotsWithoutStoringAValue() {
        helper.createDatabase(TEST_DB, 17).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, include_in_networth, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a3','p1','Zerodha','investment',0,4500000,'INR',1," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 18, true, Migrations.MIGRATION_17_18)

        migrated.query("SELECT current_balance_minor FROM account WHERE id = 'a3'").use { cursor ->
            assertTrue("the pre-migration account must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the balance must survive byte for byte", 4500000L, cursor.getLong(0))
        }

        migrated.execSQL(
            "INSERT INTO investment_holding (id, profile_id, account_id, name, asset_class, " +
                "unit_price_minor, priced_on_iso_date, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('h1','p1','a3','Parag Parikh Flexi Cap','equity',7843,'2026-08-20'," +
                "1767312000000,1767312000000)",
        )
        migrated.execSQL(
            "INSERT INTO investment_lot (id, profile_id, holding_id, kind, transacted_on_iso_date, " +
                "quantity_nano, amount_minor, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('l1','p1','h1','buy','2026-01-15',100000000000,750000," +
                "1767312000000,1767312000000)",
        )

        migrated.query(
            "SELECT asset_class, unit_price_minor, priced_on_iso_date FROM investment_holding " +
                "WHERE id = 'h1'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("the rulebook's own spelling of the class", "equity", cursor.getString(0))
            assertEquals("MNY-001: the unit price is paise", 7843L, cursor.getLong(1))
            assertEquals("TIM-002: a date-only field is an ISO string", "2026-08-20", cursor.getString(2))
        }
        migrated.query(
            "SELECT kind, transacted_on_iso_date, quantity_nano, amount_minor FROM investment_lot " +
                "WHERE id = 'l1'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("direction lives in the kind, never in a sign", "buy", cursor.getString(0))
            assertEquals("TIM-002: a date-only field is an ISO string", "2026-01-15", cursor.getString(1))
            assertEquals("units are scaled by 10^9", 100000000000L, cursor.getLong(2))
            assertEquals("MNY-001: the cash moved is paise, a magnitude", 750000L, cursor.getLong(3))
        }

        // A holding whose price was never entered is NULL, not zero (P-03).
        migrated.execSQL(
            "INSERT INTO investment_holding (id, profile_id, account_id, name, asset_class, " +
                "unit_price_minor, priced_on_iso_date, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('h2','p1','a3','Unpriced','debt',NULL,NULL,1767312000000,1767312000000)",
        )
        migrated.query("SELECT unit_price_minor FROM investment_holding WHERE id = 'h2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue("an unentered price is NULL, never 0 - 0 would read as worthless", cursor.isNull(0))
        }

        // The value is derived, never stored (ADR-0027). If this ever finds a column, the decision
        // was reversed somewhere and this test is the place that says so.
        migrated.query("PRAGMA table_info(investment_holding)").use { cursor ->
            val columns = mutableListOf<String>()
            while (cursor.moveToNext()) columns += cursor.getString(1)
            assertEquals(
                "no stored value or quantity: both are a pure function of the lots and the price",
                emptyList<String>(),
                columns.filter {
                    it.contains("value") || it.contains("quantity") || it.contains("cost")
                },
            )
        }
        migrated.close()
    }

    /**
     * 18 -> 19: a priced holding keeps its price, and gains somewhere to record where it came from
     * (issue 6.5; §16 EXT-002, FR-ACC-004).
     *
     * The assertion that matters is the *preservation* one. This migration exists so a fetched
     * price has a key to be fetched by and a stamp saying when — but it runs against installations
     * whose every price was typed by hand, and not one of those may move. A migration that added
     * the columns while disturbing a rupee would be worse than no migration at all.
     */
    @Test
    fun migrate18To19_keepsHandTypedPricesAndAddsSomewhereToRecordAFetch() {
        helper.createDatabase(TEST_DB, 18).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, include_in_networth, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a4','p1','Zerodha','investment',0,0,'INR',1," +
                    "1767312000000,1767312000000)",
            )
            db.execSQL(
                "INSERT INTO investment_holding (id, profile_id, account_id, name, asset_class, " +
                    "unit_price_minor, priced_on_iso_date, created_at_utc_millis, " +
                    "updated_at_utc_millis) " +
                    "VALUES ('h9','p1','a4','SGB 2030','gold',783412,'2026-08-20'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 19, true, Migrations.MIGRATION_18_19)

        migrated.query(
            "SELECT name, asset_class, unit_price_minor, priced_on_iso_date, price_key, " +
                "price_fetched_at_utc_millis FROM investment_holding WHERE id = 'h9'",
        ).use { cursor ->
            assertTrue("the pre-migration holding must still be there", cursor.moveToFirst())
            assertEquals("SGB 2030", cursor.getString(0))
            assertEquals("gold", cursor.getString(1))
            assertEquals("MNY-001: the hand-typed price survives byte for byte", 783412L, cursor.getLong(2))
            assertEquals("TIM-002: and so does the day it was observed", "2026-08-20", cursor.getString(3))
            assertTrue(
                "a price nobody fetched has no key - NULL is the opt-out, not a default",
                cursor.isNull(4),
            )
            assertTrue(
                "and no fetch stamp: this price was typed, and claiming otherwise would be a lie " +
                    "about where it came from",
                cursor.isNull(5),
            )
        }

        // The new columns must accept what issue 6.5 will write through them.
        migrated.execSQL(
            "UPDATE investment_holding SET unit_price_minor = 790000, " +
                "priced_on_iso_date = '2026-08-28', price_key = 'gold:inr.gram.24k', " +
                "price_fetched_at_utc_millis = 1767398400000 WHERE id = 'h9'",
        )
        migrated.query(
            "SELECT price_key, price_fetched_at_utc_millis FROM investment_holding WHERE id = 'h9'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("gold:inr.gram.24k", cursor.getString(0))
            assertEquals(1767398400000L, cursor.getLong(1))
        }
        migrated.close()
    }

    /**
     * Builds one `card_alert` insert.
     * Why:    the four inserts above differ in three values, and spelling the column list out four
     *         times would hide that.
     * Result: the SQL. Input: [id]; [cycle]; [kind]. Output: [String].
     */
    private fun insertCardClaim(
        id: String,
        cycle: String,
        kind: String,
    ): String =
        "INSERT INTO card_alert (id, profile_id, account_id, cycle_start_iso_date, kind, rule_id, " +
            "rule_version, notified_at_utc_millis) " +
            "VALUES ('$id','p1','a1','$cycle','$kind','RULE-CC-DUE','1.0',1767312000000)"

    /**
     * Builds one `budget_review` insert.
     * Why:    the three inserts above differ in exactly two values, and spelling the column list out
     *         three times would hide that.
     * Result: the SQL. Input: [id]; [monthStartIsoDate]. Output: [String].
     */
    private fun insertReviewClaim(
        id: String,
        monthStartIsoDate: String,
    ): String =
        "INSERT INTO budget_review (id, profile_id, month_start_iso_date, rule_id, rule_version, " +
            "total_budgeted_minor, total_actual_minor, reviewed_at_utc_millis) " +
            "VALUES ('$id','p1','$monthStartIsoDate','RULE-BUD-REVIEW','1.0',1000000,850000,1767312000000)"

    /**
     * 11 → 12 adds `sms_draft` (issue 3.9; §18, §23, P-01).
     *
     * Input:  a version-11 database holding a transaction with an exact paise amount.
     * Output: asserts the transaction survives untouched, the new table exists and accepts a draft,
     *         and the two guarantees the table was shaped around actually hold in SQL: **one alert
     *         cannot become two drafts**, and **revoking the consent removes the pending inference
     *         while leaving what the user already accepted**.
     *
     * The unique index is exercised rather than assumed. It is the only thing standing between an
     * overlapping re-scan — a crash between reading a batch and advancing the cursor — and the same
     * purchase being offered to the user twice, and an index that exists in `schemas/12.json` but
     * was never inserted against is a claim rather than a guarantee.
     *
     * **Purely additive, so the failure this guards against is a migration that recreated an
     * existing table on its way to adding a new one**: that would validate perfectly against
     * `schemas/12.json` and lose the user's ledger. The amount is asserted byte for byte for the
     * reason `migrate1To2` gives (MNY-001).
     */

    @Test
    fun migrate11To12_preservesTransactionsAndEnforcesTheDraftGuarantees() {
        helper.createDatabase(TEST_DB, 11).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a1',-125000,'INR',1767312000000,'2026-08-07','sms','expense'," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 12, true, Migrations.MIGRATION_11_12)

        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue("the pre-migration transaction must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: the amount must survive byte for byte", -125000L, cursor.getLong(0))
        }

        migrated.execSQL(draftInsert(id = "d1", smsId = 71L, status = "pending"))
        migrated.execSQL(draftInsert(id = "d2", smsId = 72L, status = "accepted"))

        // One alert, one draft: an overlapping re-scan must not offer the same purchase twice.
        migrated.execSQL("INSERT OR IGNORE INTO sms_draft " + draftValues(id = "d3", smsId = 71L, status = "pending"))
        migrated.query("SELECT COUNT(*) FROM sms_draft WHERE profile_id = 'p1' AND sms_id = 71").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("the unique index must collapse a re-scanned alert to one draft", 1, cursor.getInt(0))
        }

        // Revoking the consent: the pending inference goes, the accepted transaction's provenance stays.
        migrated.execSQL("DELETE FROM sms_draft WHERE profile_id = 'p1' AND status = 'pending'")
        migrated.query("SELECT COUNT(*) FROM sms_draft WHERE profile_id = 'p1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("revocation must clear pending drafts and keep accepted ones", 1, cursor.getInt(0))
        }
        migrated.query("SELECT COUNT(*) FROM transactions WHERE id = 't1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("revoking the SMS consent must not touch the ledger", 1, cursor.getInt(0))
        }
        migrated.close()
    }

    /**
     * Result: a full `INSERT` for one draft. Input: [id], [smsId], [status]. Output: SQL.
     * Why:    three inserts differing in three values; spelling out sixteen columns each time would
     *         bury what the test is actually varying.
     */
    private fun draftInsert(
        id: String,
        smsId: Long,
        status: String,
    ): String = "INSERT INTO sms_draft " + draftValues(id, smsId, status)

    /** Result: the column list and values of [draftInsert], for reuse by an `INSERT OR IGNORE`. */
    private fun draftValues(
        id: String,
        smsId: Long,
        status: String,
    ): String =
        "(id, profile_id, sms_id, sender, amount_minor, direction, booked_on, confidence_bps, " +
            "engine_version, rule_version, status, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('$id','p1',$smsId,'VM-HDFCBK',125000,'debit','2026-08-07',9000," +
            "'1.0','1.0','$status',1767312000000,1767312000000)"

    /**
     * 19 -> 20: the `goal` table arrives without disturbing anything already there (issue 7.1; §15).
     *
     * This migration adds a table rather than altering one, so the risk is not that a column moves —
     * it is that the `CREATE TABLE` disagrees with what Room expects.
     *
     * **`runMigrationsAndValidate` does not catch a wrong index name.** That was verified rather
     * than assumed: renaming `index_goal_profile_id` in the migration left all twenty tests in this
     * file green on Room 2.7.1. An upgraded installation would then carry a differently-named index
     * from a fresh one, for ever, and nothing would say so. The `sqlite_master` assertion below is
     * therefore not belt-and-braces — it is the only thing checking.
     *
     * The pre-existing row is asserted for the same reason every other case here does: a migration
     * that added a table while disturbing a rupee would be worse than no migration at all (DB-003).
     */
    @Test
    fun migrate19To20_addsGoalsAndLeavesEverythingElseAlone() {
        helper.createDatabase(TEST_DB, 19).use { db ->
            db.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, include_in_networth, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('a5','p1','HDFC Savings','bank',10000000," +
                    "10000000,'INR',1,1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 20, true, Migrations.MIGRATION_19_20)

        migrated.query("SELECT name, opening_balance_minor FROM account WHERE id = 'a5'").use { cursor ->
            assertTrue("the pre-migration account must still be there", cursor.moveToFirst())
            assertEquals("HDFC Savings", cursor.getString(0))
            assertEquals("MNY-001: the balance survives byte for byte", 10000000L, cursor.getLong(1))
        }

        migrated.execSQL(
            "INSERT INTO goal (id, profile_id, name, target_minor, target_date_iso, saved_minor, " +
                "planned_monthly_minor, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('g1','p1','Kerala trip',50000000,'2028-04-30',10000000,1500000," +
                "1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT name, target_minor, target_date_iso, saved_minor, planned_monthly_minor, " +
                "deleted_at_utc_millis FROM goal WHERE id = 'g1'",
        ).use { cursor ->
            assertTrue("the new table must accept a row", cursor.moveToFirst())
            assertEquals("Kerala trip", cursor.getString(0))
            assertEquals("MNY-001: paise, not rupees", 50000000L, cursor.getLong(1))
            assertEquals("TIM-002: a date, never a timestamp", "2028-04-30", cursor.getString(2))
            assertEquals(10000000L, cursor.getLong(3))
            assertEquals(1500000L, cursor.getLong(4))
            assertTrue("a live goal is not soft-deleted", cursor.isNull(5))
        }

        val indices = mutableSetOf<String>()
        migrated.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'goal'")
            .use { cursor ->
                while (cursor.moveToNext()) indices += cursor.getString(0)
            }
        assertTrue(
            "the migration must create the indices Room names, or an upgraded database diverges " +
                "from a fresh one for ever. Room does not check this: $indices",
            indices.containsAll(
                listOf("index_goal_profile_id", "index_goal_profile_id_deleted_at_utc_millis"),
            ),
        )
    }

    /**
     * 20 -> 21: `goal.sort_order` arrives, and the goals already there do not move (issue 7.3; §15).
     *
     * The interesting risk in this one is **not** the DDL — `ADD COLUMN` with a default is about as
     * safe as SQLite gets. It is that the migration changes what the user sees. `sort_order` is the
     * leading term of the list's `ORDER BY`, so if the default were anything but a single shared
     * value, upgrading would silently reshuffle a list the user had arranged by target date. Two
     * pre-existing goals are inserted **in the opposite order to their target dates**, and the
     * assertion is that after the migration they come back sorted by date, exactly as at version 20.
     *
     * The amounts are checked byte for byte for the reason every case here checks them: a migration
     * that added a column while disturbing a rupee would be worse than no migration at all (DB-003).
     */
    @Test
    fun migrate20To21_addsSortOrderAndLeavesTheExistingOrderAlone() {
        helper.createDatabase(TEST_DB, 20).use { db ->
            db.execSQL(
                "INSERT INTO goal (id, profile_id, name, target_minor, target_date_iso, " +
                    "saved_minor, planned_monthly_minor, created_at_utc_millis, " +
                    "updated_at_utc_millis) " +
                    "VALUES ('g2','p1','New laptop',15000000,'2027-06-30',2500000,500000," +
                    "1767312000000,1767312000000)",
            )
            db.execSQL(
                "INSERT INTO goal (id, profile_id, name, target_minor, target_date_iso, " +
                    "saved_minor, planned_monthly_minor, created_at_utc_millis, " +
                    "updated_at_utc_millis) " +
                    "VALUES ('g1','p1','Kerala trip',50000000,'2026-12-31',10000000,1500000," +
                    "1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 21, true, Migrations.MIGRATION_20_21)

        migrated.query(
            "SELECT id, sort_order, target_minor, saved_minor FROM goal " +
                "WHERE profile_id = 'p1' AND deleted_at_utc_millis IS NULL " +
                "ORDER BY sort_order, target_date_iso, name",
        ).use { cursor ->
            assertTrue("the pre-migration goals must still be there", cursor.moveToFirst())
            assertEquals(
                "the sooner target still leads — the upgrade must not reorder the user's list",
                "g1",
                cursor.getString(0),
            )
            assertEquals("an un-dragged goal sorts at zero", 0, cursor.getInt(1))
            assertEquals("MNY-001: the target survives byte for byte", 50000000L, cursor.getLong(2))
            assertEquals(10000000L, cursor.getLong(3))
            assertTrue("both goals must survive", cursor.moveToNext())
            assertEquals("New laptop", "g2", cursor.getString(0))
            assertEquals("and it is un-dragged too", 0, cursor.getInt(1))
        }

        migrated.execSQL("UPDATE goal SET sort_order = 1 WHERE id = 'g1'")
        migrated.query(
            "SELECT id FROM goal WHERE profile_id = 'p1' ORDER BY sort_order, target_date_iso, name",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(
                "once dragged, the user's order wins over the target date — that is the column's " +
                    "whole job (FR-GOAL-005)",
                "g2",
                cursor.getString(0),
            )
        }
    }

    /**
     * 21 -> 22: the two link tables arrive, and nothing a user typed moves (issue 7.4; §15,
     * FR-GOAL-002, FR-GOAL-004).
     *
     * Why:    this is the migration that turns goal progress from a number the user typed into a
     *         sum over their own ledger, and the failure that would matter is a *silent* one — a
     *         profile upgrading and finding its goals suddenly reading zero, or reading double.
     *         Neither table has an amount column and nothing is backfilled, so the correct outcome
     *         is that `saved_minor` survives byte for byte and the new tables start empty.
     * What:   inserts a goal and a transaction at version 21, migrates, and asserts the old rows are
     *         untouched, the new tables accept a row, the **unique** indices refuse a duplicate
     *         link, and all eight index names match what Room would create.
     * Result: an upgraded database is indistinguishable from a fresh one.
     * Input:  none (the harness supplies the database). Output: none; it asserts.
     *
     * **The index-name assertion is the load-bearing part**, for the reason `migrate19To20_...`
     * records: `runMigrationsAndValidate` does not compare index names, so without this an upgraded
     * installation could carry differently-named indices for ever with every test still green.
     * The unique ones matter twice over — the repository's revive-an-unlinked-row logic is only
     * correct because a duplicate insert is impossible.
     */
    @Test
    fun migrate21To22_addsTheLinkTablesAndLeavesEveryTypedFigureAlone() {
        helper.createDatabase(TEST_DB, 21).use { db ->
            db.execSQL(
                "INSERT INTO goal (id, profile_id, name, target_minor, target_date_iso, " +
                    "saved_minor, planned_monthly_minor, sort_order, created_at_utc_millis, " +
                    "updated_at_utc_millis) " +
                    "VALUES ('g1','p1','Kerala trip',50000000,'2028-04-30',10000000,1500000,0," +
                    "1767312000000,1767312000000)",
            )
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, " +
                    "currency_code, occurred_at_utc_millis, booked_on_iso_date, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t1','p1','a5',-500000,'INR',1767312000000,'2026-09-01','manual'," +
                    "'expense',1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 22, true, Migrations.MIGRATION_21_22)

        migrated.query("SELECT saved_minor, planned_monthly_minor FROM goal WHERE id = 'g1'").use { cursor ->
            assertTrue("the pre-migration goal must still be there", cursor.moveToFirst())
            assertEquals(
                "MNY-001: the hand-typed figure survives byte for byte — it is now *declared* " +
                    "progress, and nothing about this migration may change it",
                10000000L,
                cursor.getLong(0),
            )
            assertEquals(1500000L, cursor.getLong(1))
        }

        migrated.query("SELECT COUNT(*) FROM goal_contribution").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("an upgraded profile starts with no evidence, not with guessed evidence", 0, cursor.getInt(0))
        }

        migrated.execSQL(
            "INSERT INTO goal_contribution (id, profile_id, goal_id, transaction_id, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('gc1','p1','g1','t1',1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT goal_id, transaction_id, deleted_at_utc_millis FROM goal_contribution WHERE id = 'gc1'",
        ).use { cursor ->
            assertTrue("the new table must accept a link", cursor.moveToFirst())
            assertEquals("g1", cursor.getString(0))
            assertEquals("t1", cursor.getString(1))
            assertTrue("a live link is not soft-deleted", cursor.isNull(2))
        }

        migrated.execSQL(
            "INSERT INTO goal_funding_account (id, profile_id, goal_id, account_id, " +
                "linked_from_iso_date, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('fa1','p1','g1','a5','2026-09-01',1767312000000,1767312000000)",
        )
        migrated.query(
            "SELECT account_id, linked_from_iso_date FROM goal_funding_account WHERE id = 'fa1'",
        ).use { cursor ->
            assertTrue("the second table must accept a dedication", cursor.moveToFirst())
            assertEquals("a5", cursor.getString(0))
            assertEquals("TIM-002: a date, never a timestamp", "2026-09-01", cursor.getString(1))
        }

        var duplicateRefused = false
        try {
            migrated.execSQL(
                "INSERT INTO goal_contribution (id, profile_id, goal_id, transaction_id, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('gc2','p1','g1','t1',1767312000000,1767312000000)",
            )
        } catch (expected: SQLiteConstraintException) {
            duplicateRefused = true
        }
        assertTrue(
            "the unique index must refuse a second link of the same pair — the repository revives " +
                "the soft-deleted row precisely because it cannot insert a duplicate",
            duplicateRefused,
        )

        val indices = mutableSetOf<String>()
        migrated.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' " +
                "AND tbl_name IN ('goal_contribution', 'goal_funding_account')",
        ).use { cursor ->
            while (cursor.moveToNext()) indices += cursor.getString(0)
        }
        assertTrue(
            "the migration must create the indices Room names, or an upgraded database diverges " +
                "from a fresh one for ever. Room does not check this: $indices",
            indices.containsAll(
                listOf(
                    "index_goal_contribution_goal_id",
                    "index_goal_contribution_transaction_id",
                    "index_goal_contribution_profile_id",
                    "index_goal_contribution_goal_id_transaction_id",
                    "index_goal_funding_account_goal_id",
                    "index_goal_funding_account_account_id",
                    "index_goal_funding_account_profile_id",
                    "index_goal_funding_account_goal_id_account_id",
                ),
            ),
        )
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }

    /**
     * 22 → 23 — `insight`, the persisted feed (issue 9.5; §7.2, §20.2, AI-ARC-005).
     *
     * Why:    the table exists so a dismissal survives a recomputation and a screen never waits for
     *         a pipeline. The failure that would matter is the quiet one: a unique index that is not
     *         unique, which would let the same fingerprint accumulate a row per recomputation until
     *         the feed became a wall of identical cards — exactly what RULE-INS-DEDUP forbids.
     * What:   inserts a profile row at 22, migrates, asserts the table starts empty, accepts a card,
     *         **refuses a second row with the same fingerprint for the same profile**, allows the
     *         same fingerprint under another profile, and carries Room's own index names.
     * Result: an upgraded database is indistinguishable from a fresh one.
     * Input:  none (the harness supplies the database). Output: none; it asserts.
     */
    @Test
    fun migrate22To23_addsTheInsightFeedAndKeepsOneRowPerFingerprint() {
        helper.createDatabase(TEST_DB, 22).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, " +
                    "currency_code, occurred_at_utc_millis, booked_on_iso_date, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('t9','p1','a5',-250000,'INR',1767312000000,'2026-09-01','manual'," +
                    "'expense',1767312000000,1767312000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 23, true, Migrations.MIGRATION_22_23)

        migrated.query("SELECT COUNT(*) FROM insight").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("an upgraded profile starts with no insights, not with invented ones", 0, cursor.getInt(0))
        }
        migrated.query("SELECT amount_minor FROM transactions WHERE id = 't9'").use { cursor ->
            assertTrue("the pre-migration ledger must still be there", cursor.moveToFirst())
            assertEquals("MNY-001: nothing about this migration touches an amount", -250000L, cursor.getLong(0))
        }

        migrated.execSQL(insightInsert(id = "i1", profile = "p1"))
        migrated.query("SELECT amount_minor, status, suppressed_until_iso_date FROM insight WHERE id = 'i1'").use {
                cursor ->
            assertTrue("the new table must accept a card", cursor.moveToFirst())
            assertEquals(125000L, cursor.getLong(0))
            assertEquals("active", cursor.getString(1))
            assertTrue("a live card is not suppressed", cursor.isNull(2))
        }

        var refused = false
        try {
            migrated.execSQL(insightInsert(id = "i2", profile = "p1"))
        } catch (expected: SQLiteConstraintException) {
            refused = true
        }
        assertTrue("RULE-INS-DEDUP: one row per fingerprint per profile, or a dismissal means nothing", refused)

        migrated.execSQL(insightInsert(id = "i3", profile = "p2"))
        migrated.query("SELECT COUNT(*) FROM insight").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("the same fingerprint under another profile is another card", 2, cursor.getInt(0))
        }

        val indices = mutableSetOf<String>()
        migrated.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'insight'").use { cursor ->
            while (cursor.moveToNext()) cursor.getString(0)?.let(indices::add)
        }
        assertTrue(
            "Room's own index names must survive the upgrade, or a fresh install and an upgraded " +
                "one differ for ever: $indices",
            indices.containsAll(listOf("index_insight_profile_id", "index_insight_profile_id_fingerprint")),
        )
    }

    /** One insight row's SQL, so the duplicate-fingerprint case differs only by id and profile. */
    private fun insightInsert(
        id: String,
        profile: String,
    ): String =
        "INSERT INTO insight (id, profile_id, fingerprint, type, severity, subject, subject_label, " +
            "period, amount_minor, secondary_minor, date_iso, quantity, confidence_bps, citations, " +
            "source_engine_id, source_engine_version, status, suppressed_until_iso_date, " +
            "created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('$id','$profile','BUDGET_OVERSPENT|dining|2026-09','BUDGET_OVERSPENT','WARNING'," +
            "'dining','Dining','2026-09',125000,NULL,NULL,NULL,10000,'RULE-BUD-ALERT v1.0'," +
            "'budget-planner','1.0','active',NULL,1767312000000,1767312000000)"

    /**
     * 23 → 24 — `notification_log` (issue 9.6; §17.2, §20.1).
     *
     * Why:    the table is the policy's memory: NTF-001's caps count its sends, and the rule that a
     *         message is never sent twice reads its keys. The failure that matters is a unique index
     *         that is not unique — the same alert logged twice would be counted twice against the day.
     * What:   migrates from 23, asserts the table starts empty, accepts a send, refuses a second row
     *         for the same key under the same profile, and carries Room's own index names.
     * Result: an upgraded database is indistinguishable from a fresh one.
     * Input:  none. Output: none; it asserts.
     */
    @Test
    fun migrate23To24_addsTheNotificationLogAndKeepsOneRowPerKey() {
        helper.createDatabase(TEST_DB, 23).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 24, true, Migrations.MIGRATION_23_24)

        migrated.query("SELECT COUNT(*) FROM notification_log").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("an upgraded profile has sent nothing yet, by this table's account", 0, cursor.getInt(0))
        }
        migrated.execSQL(notificationInsert(id = "n1"))
        var refused = false
        try {
            migrated.execSQL(notificationInsert(id = "n2"))
        } catch (expected: SQLiteConstraintException) {
            refused = true
        }
        assertTrue("one row per key per profile, or a send is counted twice against NTF-001's cap", refused)

        val indices = mutableSetOf<String>()
        migrated.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'notification_log'").use {
                cursor ->
            while (cursor.moveToNext()) cursor.getString(0)?.let(indices::add)
        }
        assertTrue(
            "Room's own index names must survive the upgrade: $indices",
            indices.containsAll(listOf("index_notification_log_profile_id", "index_notification_log_profile_id_key")),
        )
    }

    /**
     * 24 → 25: the Purchase Advisor's kept verdicts (issue 10.1; §13.2, AI-ARC-006).
     *
     * Why:  a card is only worth keeping if it comes back whole, so this upgrades, writes a verdict
     *       with one gate row, and reads both back — including the engine version, which is what
     *       lets a card decided under AI-PA 1.0 still say so after the gates change.
     * Result: both tables exist, hold their rows, and keep Room's index names.
     */
    @Test
    fun migrate24To25_keepsAVerdictAndItsGateTable() {
        helper.createDatabase(TEST_DB, 24).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 25, true, Migrations.MIGRATION_24_25)

        migrated.execSQL(purchaseTraceInsert())
        migrated.execSQL(purchaseGateInsert())
        migrated.query(
            "SELECT verdict, engine_version, citations FROM purchase_trace WHERE id = 'purchase:1'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("STRETCH", cursor.getString(0))
            assertEquals("the version the card was decided under survives (AI-ARC-006)", "1.0", cursor.getString(1))
            assertEquals("RULE-PA-GATES v1.0", cursor.getString(2))
        }
        migrated.query(
            "SELECT gate, outcome, amount_minor FROM purchase_trace_gate WHERE trace_id = 'purchase:1'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("AFFORDABILITY", cursor.getString(0))
            assertEquals("PASS", cursor.getString(1))
            assertEquals(7_000_000L, cursor.getLong(2))
        }

        val indices = mutableSetOf<String>()
        migrated.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' " +
                "AND tbl_name IN ('purchase_trace', 'purchase_trace_gate')",
        ).use { cursor ->
            while (cursor.moveToNext()) cursor.getString(0)?.let(indices::add)
        }
        assertTrue(
            "Room's own index names must survive the upgrade: $indices",
            indices.containsAll(
                listOf(
                    "index_purchase_trace_profile_id",
                    "index_purchase_trace_profile_id_decided_at_utc_millis",
                    "index_purchase_trace_gate_trace_id",
                ),
            ),
        )
    }

    /**
     * 25 → 26: the buy list and its answers (issue 10.2; §13.3).
     *
     * Why:  the promise §13.3 makes is that answers are kept — and that changing your mind replaces
     *       an answer rather than adding a second. Both are storage promises, so both are checked
     *       here: the row survives the upgrade, and a duplicate `(profile, item, question)` is
     *       refused by the index rather than by the code that happens to write it.
     * Result: both tables exist, hold their rows, and refuse a second answer to one question.
     */
    @Test
    fun migrate25To26_keepsAWishAndRefusesTwoAnswersToOneQuestion() {
        helper.createDatabase(TEST_DB, 25).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 26, true, Migrations.MIGRATION_25_26)

        migrated.execSQL(wishlistInsert())
        migrated.execSQL(answerInsert(id = "answer:1"))
        var refused = false
        try {
            migrated.execSQL(answerInsert(id = "answer:2"))
        } catch (expected: SQLiteConstraintException) {
            refused = true
        }
        assertTrue("one answer per question, or changing your mind counts twice", refused)

        migrated.query("SELECT name, want_score, status FROM wishlist_item WHERE id = 'wish:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Standing desk", cursor.getString(0))
            assertEquals(65, cursor.getInt(1))
            assertEquals("parked", cursor.getString(2))
        }
        migrated.query("SELECT answer_key, points FROM interview_answer WHERE item_id = 'wish:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("need", cursor.getString(0))
            assertEquals("the points the answer was worth at the time survive (AI-ARC-006)", 15, cursor.getInt(1))
        }
    }

    /**
     * 26 → 27: the vehicles and their history (issue 10.4; §12).
     *
     * Why:  two promises in this migration are storage promises rather than code ones, and both
     *       would be easy to leave to whichever function happens to write a row: one odometer
     *       reading per vehicle per day, and one renewal row per item per vehicle. Correcting a
     *       figure must replace it, never add a second — a duplicated reading would quietly weight
     *       the median slope towards that day.
     * Result: all four tables exist, keep their rows across the upgrade, and the two unique indices
     *         refuse the duplicates.
     */
    @Test
    fun migrate26To27_keepsAVehicleAndRefusesDuplicateReadingsAndRenewals() {
        helper.createDatabase(TEST_DB, 26).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 27, true, Migrations.MIGRATION_26_27)

        migrated.execSQL(vehicleInsert())
        migrated.execSQL(odometerInsert(id = "odo:1"))
        migrated.execSQL(serviceInsert())
        migrated.execSQL(renewalInsert(id = "renewal:1"))
        assertTrue(
            "two readings for one day would weight the median towards that day",
            refuses(migrated, odometerInsert(id = "odo:2")),
        )
        assertTrue(
            "a second insurance row for one vehicle is a contradiction, not a correction",
            refuses(migrated, renewalInsert(id = "renewal:2")),
        )

        migrated.query("SELECT label, vehicle_class FROM vehicle WHERE id = 'vehicle:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Swift", cursor.getString(0))
            assertEquals("hatch", cursor.getString(1))
        }
        migrated.query("SELECT km FROM vehicle_odometer WHERE vehicle_id = 'vehicle:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(44_000L, cursor.getLong(0))
        }
        migrated.query("SELECT cost_minor FROM vehicle_service WHERE vehicle_id = 'vehicle:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("what the household actually paid, in paise", 500_000L, cursor.getLong(0))
        }
        migrated.query("SELECT last_cost_minor FROM vehicle_renewal WHERE vehicle_id = 'vehicle:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1_200_000L, cursor.getLong(0))
        }
    }

    /**
     * 27 → 28: the assistant's conversation (issue 10.5; §19, CHT-004).
     *
     * Why:  two promises are storage promises here. The table carries **no tombstone column**,
     *       because a conversation the user asked to forget is hard deleted — so this asserts the
     *       delete actually removes the row rather than hiding it. And the words survive an
     *       upgrade, because a conversation that silently emptied itself on a version bump would
     *       be a broken promise nobody would notice until they went looking for an old answer.
     * Result: the table exists, keeps its row across the upgrade, and a delete leaves nothing.
     */
    @Test
    fun migrate27To28_keepsAConversationAndForgetsItCompletely() {
        helper.createDatabase(TEST_DB, 27).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 28, true, Migrations.MIGRATION_27_28)

        migrated.execSQL(chatInsert())
        migrated.query("SELECT question, answer, model_id FROM chat_message WHERE id = 'chat:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("what is my balance?", cursor.getString(0))
            assertEquals("You have ₹9,823.00 available.", cursor.getString(1))
            assertEquals("the model that wrote it is kept (P-02)", "template", cursor.getString(2))
        }

        migrated.execSQL("DELETE FROM chat_message WHERE profile_id = 'local'")

        migrated.query("SELECT COUNT(*) FROM chat_message").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("a tombstone is not forgetting (CHT-004)", 0, cursor.getInt(0))
        }
    }

    /**
     * 28 → 29: the cached daily closes AI-MKT scores (issue 10.7; §30).
     *
     * Why:  one promise here is a storage promise: **one close per instrument per day**. Two points
     *       for one day would weight that day twice in every average the engine takes, and nothing
     *       in the engine could tell. The other is that the series survives an upgrade — it takes
     *       months to rebuild, so losing it would send the screen back to "not enough history".
     * Result: the table exists, keeps its row, and refuses a second close for the same day.
     */
    @Test
    fun migrate28To29_keepsASeriesAndRefusesTwoClosesForOneDay() {
        helper.createDatabase(TEST_DB, 28).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 29, true, Migrations.MIGRATION_28_29)

        migrated.execSQL(closeInsert(id = "close:1"))
        assertTrue(
            "two closes for one day would weight that day twice in every average",
            refuses(migrated, closeInsert(id = "close:2")),
        )

        migrated.query("SELECT close_minor, source FROM market_close WHERE id = 'close:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(28_450L, cursor.getLong(0))
            assertEquals("quote", cursor.getString(1))
        }
    }

    /**
     * 29 → 30: the household every existing profile joins (issue 13.1; §27, §33, ADR-0069).
     *
     * Why:  this is the first migration that **backfills a value into an existing row**, and the
     *       failure mode is quiet. If `household_id` landed empty, nothing would crash — the app
     *       would run exactly as before, and the day household mode shipped, the user's entire
     *       financial history would belong to no household and vanish from the member list. A
     *       column default is also the kind of thing that is easy to write in the entity and
     *       forget in the migration, which `MigrationSafetyTest` cannot catch: both halves would
     *       be internally consistent and only a migrated database would disagree.
     *
     *       The household's date is asserted too, because "now" was the tempting value and a
     *       migration has no clock to read (TIM-001). ADR-0069 §1 dates the household as its
     *       oldest profile, which makes the migration deterministic: the same database upgrades to
     *       the same bytes every time.
     * Result: the pre-existing profile keeps its data, joins the default household, and the
     *       household is dated as that profile.
     */
    @Test
    fun migrate29To30_putsTheExistingProfileInADefaultHouseholdDatedAsItself() {
        val profileCreatedAt = 1_700_000_000_000L
        helper.createDatabase(TEST_DB, 29).use { old ->
            old.execSQL(
                "INSERT INTO profile (id, display_name, time_zone_id, currency_code, " +
                    "created_at_utc_millis, updated_at_utc_millis, deleted_at_utc_millis) " +
                    "VALUES ('local', 'Harish', 'Asia/Kolkata', 'INR', " +
                    "$profileCreatedAt, $profileCreatedAt, NULL)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 30, true, Migrations.MIGRATION_29_30)

        migrated.query("SELECT household_id, time_zone_id FROM profile WHERE id = 'local'").use { cursor ->
            assertTrue("the profile must survive the upgrade", cursor.moveToFirst())
            assertEquals("household-default", cursor.getString(0))
            assertEquals("Asia/Kolkata", cursor.getString(1))
        }

        migrated.query("SELECT display_name, created_at_utc_millis FROM household").use { cursor ->
            assertTrue("the migration must create the default household", cursor.moveToFirst())
            assertEquals("My household", cursor.getString(0))
            assertEquals(
                "the household is dated as its oldest profile, not as migration time",
                profileCreatedAt,
                cursor.getLong(1),
            )
            assertFalse("exactly one household, not one per run", cursor.moveToNext())
        }
    }

    /**
     * 30 → 31: appliances, their services and their consumables (issue 13.2; §12, ADR-0070).
     *
     * Why:  three tables arriving at once is the shape of migration that quietly half-lands — two
     *       created, the third's `execSQL` left out of the block, and nothing notices until someone
     *       inserts into the missing one months later. `runMigrationsAndValidate` compares the
     *       result against the exported schema and so catches a missing *table*; it does not catch
     *       a missing *index*, nor prove a row survives, which is what the inserts below are for.
     *
     *       The nullable `cost_minor` is asserted specifically. A user who remembers the service
     *       but not the bill records the visit with no figure, and a column that silently became
     *       `0` would turn "I don't know" into "it was free" — a number the engine would then
     *       average into something (P-03).
     * Result: all three tables exist, keep their rows, and keep a null cost null.
     */
    @Test
    fun migrate30To31_createsTheApplianceTablesAndKeepsANullCostNull() {
        helper.createDatabase(TEST_DB, 30).close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 31, true, Migrations.MIGRATION_30_31)

        migrated.execSQL(
            "INSERT INTO appliance (id, profile_id, label, appliance_class, purchased_on_iso_date, " +
                "rated_watts, minutes_per_day, tariff_paise_per_kwh, deleted_at_utc_millis, " +
                "created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('appliance:1', 'local', 'Living room AC', 'AC', '2025-04-18', " +
                "1500, 300, 850, NULL, 1790000000000, 1790000000000)",
        )
        migrated.execSQL(
            "INSERT INTO appliance_service (id, profile_id, appliance_id, serviced_iso_date, " +
                "cost_minor, note, deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('appliance_service:1', 'local', 'appliance:1', '2026-03-01', " +
                "NULL, 'visit remembered, bill not', NULL, 1790000000000, 1790000000000)",
        )
        migrated.execSQL(
            "INSERT INTO appliance_consumable (id, profile_id, appliance_id, item, replaced_iso_date, " +
                "cost_minor, deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('appliance_consumable:1', 'local', 'appliance:1', 'air_filter', '2026-09-01', " +
                "120000, NULL, 1790000000000, 1790000000000)",
        )

        migrated.query(
            "SELECT appliance_class, rated_watts, tariff_paise_per_kwh FROM appliance WHERE id = 'appliance:1'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("AC", cursor.getString(0))
            assertEquals(1_500L, cursor.getLong(1))
            assertEquals(850L, cursor.getLong(2))
        }
        migrated.query("SELECT cost_minor FROM appliance_service WHERE id = 'appliance_service:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue("a forgotten bill must stay null, never become 0 (P-03)", cursor.isNull(0))
        }
        migrated.query("SELECT item, cost_minor FROM appliance_consumable").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("air_filter", cursor.getString(0))
            assertEquals(1_20_000L, cursor.getLong(1))
        }
    }

    /**
     * 31 → 32: the tax figure the OCR used to discard (ADR-0077; §33).
     *
     * Why:  the failure mode of a nullable column added by `ALTER TABLE` is quiet. If the migration
     *       gave it a `DEFAULT 0`, every transaction in the user's history would silently claim the
     *       bill stated zero tax — a false and unrecoverable assertion about rows nobody ever
     *       recorded a figure for. So the existing row must come back with **null**, and a new row
     *       must be able to carry a real figure.
     * Result: history keeps its null, and a freshly written figure survives.
     */
    @Test
    fun migrate31To32_leavesHistoryNullAndCarriesANewTaxFigure() {
        helper.createDatabase(TEST_DB, 31).use { old ->
            old.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, created_at_utc_millis, " +
                    "updated_at_utc_millis) VALUES ('txn:old', 'local', 'acc:1', -25000, 'INR', " +
                    "1790000000000, '2026-10-01', 'manual', 'expense', 1790000000000, 1790000000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 32, true, Migrations.MIGRATION_31_32)

        migrated.query("SELECT tax_minor, amount_minor FROM transactions WHERE id = 'txn:old'").use { cursor ->
            assertTrue("the existing transaction must survive", cursor.moveToFirst())
            assertTrue(
                "history must stay NULL — a DEFAULT 0 would claim every past bill stated zero tax",
                cursor.isNull(0),
            )
            assertEquals(-25_000L, cursor.getLong(1))
        }

        migrated.execSQL(
            "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                "occurred_at_utc_millis, booked_on_iso_date, source, type, tax_minor, " +
                "created_at_utc_millis, updated_at_utc_millis) VALUES ('txn:new', 'local', 'acc:1', " +
                "-118000, 'INR', 1790000000000, '2026-10-02', 'ocr', 'expense', 18000, " +
                "1790000000000, 1790000000000)",
        )
        migrated.query("SELECT tax_minor FROM transactions WHERE id = 'txn:new'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("₹180.00 of GST on an ₹1,180.00 bill", 18_000L, cursor.getLong(0))
        }
    }

    /**
     * Input:  a schema-32 database holding one hand-typed transaction.
     * Output: asserts history comes back with a **null** batch, and that a new row can name one.
     *
     * `null` is the assertion that matters. A `DEFAULT ''` on the new column would have given every
     * row in the user's existing history a batch id naming nothing — a dangling pointer in every
     * transaction, written by a migration, which the repository's existence check would then refuse
     * for ever. The same trap `tax_minor` avoided one version earlier (ADR-0077).
     */
    @Test
    fun migrate32To33_leavesHistoryUnimportedAndCarriesABatch() {
        helper.createDatabase(TEST_DB, 32).use { old ->
            old.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, source, type, created_at_utc_millis, " +
                    "updated_at_utc_millis) VALUES ('txn:typed', 'local', 'acc:1', -25000, 'INR', " +
                    "1790000000000, '2026-10-01', 'manual', 'expense', 1790000000000, 1790000000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 33, true, Migrations.MIGRATION_32_33)

        migrated.query("SELECT import_batch_id FROM transactions WHERE id = 'txn:typed'").use { cursor ->
            assertTrue("the existing transaction must survive", cursor.moveToFirst())
            assertTrue(
                "history must stay NULL — a default would point every past row at a batch that " +
                    "does not exist",
                cursor.isNull(0),
            )
        }

        migrated.execSQL(
            "INSERT INTO import_batches (id, profile_id, source, started_at_utc_millis, " +
                "fetched_at_utc_millis, window_start_iso_date, window_end_iso_date, complete, " +
                "line_count, accepted_count, created_at_utc_millis, updated_at_utc_millis) VALUES " +
                "('imp:1', 'local', 'aa', 1790000000000, 1789900000000, '2026-09-01', '2026-09-30', " +
                "1, 47, 42, 1790000000000, 1790000000000)",
        )
        migrated.execSQL(
            "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                "occurred_at_utc_millis, booked_on_iso_date, source, type, import_batch_id, " +
                "created_at_utc_millis, updated_at_utc_millis) VALUES ('txn:imported', 'local', " +
                "'acc:1', -250000, 'INR', 1790000000000, '2026-09-15', 'aa', 'expense', 'imp:1', " +
                "1790000000000, 1790000000000)",
        )
        migrated.query(
            "SELECT b.line_count, b.accepted_count, b.complete FROM import_batches b " +
                "INNER JOIN transactions t ON t.import_batch_id = b.id WHERE t.id = 'txn:imported'",
        ).use { cursor ->
            assertTrue("the imported row must trace back to its batch", cursor.moveToFirst())
            assertEquals(47L, cursor.getLong(0))
            assertEquals(42L, cursor.getLong(1))
            assertEquals("a complete fetch must not read as truncated", 1L, cursor.getLong(2))
        }
    }

    /**
     * Input:  a schema-33 database holding one SMS transaction named as the bank spells it.
     * Output: asserts the row survives with a **null** `merchant_raw`, and that a rename can then
     *         keep the original spelling beside the new name (FR-TXN-005).
     *
     * `null` is the assertion that matters: no row was edited before schema 34, and a default would
     * claim every past payee had been renamed from itself.
     */
    @Test
    fun migrate33To34_leavesHistoryUneditedAndKeepsTheOriginalSpelling() {
        helper.createDatabase(TEST_DB, 33).use { old ->
            old.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, merchant, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) VALUES ('txn:sms', 'local', 'acc:1', " +
                    "-19900, 'INR', 1790000000000, '2026-11-25', 'playstore@ybl', 'sms', 'expense', " +
                    "1790000000000, 1790000000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 34, true, Migrations.MIGRATION_33_34)

        migrated.query("SELECT merchant, merchant_raw FROM transactions WHERE id = 'txn:sms'").use { cursor ->
            assertTrue("the existing transaction must survive", cursor.moveToFirst())
            assertEquals("playstore@ybl", cursor.getString(0))
            assertTrue("no row was edited before schema 34", cursor.isNull(1))
        }

        migrated.execSQL(
            "UPDATE transactions SET merchant_raw = COALESCE(merchant_raw, merchant), merchant = 'Claude' " +
                "WHERE id = 'txn:sms'",
        )
        migrated.query("SELECT merchant, merchant_raw FROM transactions WHERE id = 'txn:sms'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Claude", cursor.getString(0))
            assertEquals("the spelling the next SMS will carry", "playstore@ybl", cursor.getString(1))
        }
    }

    /**
     * Input:  a schema-34 database holding one ₹299 recharge.
     * Output: asserts the row survives untagged, and that it can then carry a recharge plan
     *         (FR-TXN-006). `null` is the claim: no row was tagged before schema 35.
     */
    @Test
    fun migrate34To35_leavesHistoryUntaggedAndCarriesAPlan() {
        helper.createDatabase(TEST_DB, 34).use { old ->
            old.execSQL(
                "INSERT INTO transactions (id, profile_id, account_id, amount_minor, currency_code, " +
                    "occurred_at_utc_millis, booked_on_iso_date, merchant, source, type, " +
                    "created_at_utc_millis, updated_at_utc_millis) VALUES ('txn:jio', 'local', 'acc:1', " +
                    "-29900, 'INR', 1790000000000, '2026-11-25', 'Jio', 'sms', 'expense', " +
                    "1790000000000, 1790000000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 35, true, Migrations.MIGRATION_34_35)

        migrated.query("SELECT recurring_plan FROM transactions WHERE id = 'txn:jio'").use { cursor ->
            assertTrue("the existing transaction must survive", cursor.moveToFirst())
            assertTrue("no row was tagged before schema 35", cursor.isNull(0))
        }
        migrated.execSQL("UPDATE transactions SET recurring_plan = 'Unlimited 28d' WHERE id = 'txn:jio'")
        migrated.query("SELECT recurring_plan FROM transactions WHERE id = 'txn:jio'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Unlimited 28d", cursor.getString(0))
        }
    }

    /**
     * Input:  a schema-35 database holding one appliance and one visit to it.
     * Output: asserts both survive, the visit is a `SERVICE`, the unknowns are null rather than zero,
     *         and that a domain renewal can then be stored (ADR-0090).
     */
    @Test
    fun migrate35To36_keepsAppliancesAndCarriesARenewal() {
        helper.createDatabase(TEST_DB, 35).use { old ->
            old.execSQL(
                "INSERT INTO appliance (id, profile_id, label, appliance_class, purchased_on_iso_date, " +
                    "created_at_utc_millis, updated_at_utc_millis) VALUES ('a:1', 'local', 'AC', 'AC', " +
                    "'2025-04-18', 1790000000000, 1790000000000)",
            )
            old.execSQL(
                "INSERT INTO appliance_service (id, profile_id, appliance_id, serviced_iso_date, cost_minor, " +
                    "created_at_utc_millis, updated_at_utc_millis) VALUES ('s:1', 'local', 'a:1', " +
                    "'2026-03-01', 95000, 1790000000000, 1790000000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 36, true, Migrations.MIGRATION_35_36)

        migrated.query(
            "SELECT purchase_price_minor, life_months, warranty_months FROM appliance WHERE id = 'a:1'",
        ).use { cursor ->
            assertTrue("the existing appliance must survive", cursor.moveToFirst())
            assertTrue("an unknown figure is null, never zero", (0..2).all(cursor::isNull))
        }
        migrated.query("SELECT care_type, cost_minor FROM appliance_service WHERE id = 's:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("SERVICE", cursor.getString(0))
            assertEquals(95_000L, cursor.getLong(1))
        }
        migrated.execSQL(
            "INSERT INTO yearly_renewal (id, profile_id, label, kind, due_iso_date, cost_minor, " +
                "created_at_utc_millis, updated_at_utc_millis) VALUES ('r:1', 'local', 'example.in', " +
                "'DOMAIN', '2027-01-13', 119900, 1790000000000, 1790000000000)",
        )
        migrated.query("SELECT label FROM yearly_renewal").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("example.in", cursor.getString(0))
        }
    }

    /**
     * Input:  a schema-36 database holding one account.
     * Output: asserts its balance survives with no stated day, so no existing balance moves (ADR-0092).
     */
    @Test
    fun migrate36To37_keepsEveryBalanceAndStatesNoDay() {
        helper.createDatabase(TEST_DB, 36).use { old ->
            old.execSQL(
                "INSERT INTO account (id, profile_id, name, type, opening_balance_minor, " +
                    "current_balance_minor, currency_code, created_at_utc_millis, updated_at_utc_millis) " +
                    "VALUES ('acc:1', 'local', 'HDFC', 'bank', 5000000, 4500000, 'INR', " +
                    "1790000000000, 1790000000000)",
            )
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 37, true, Migrations.MIGRATION_36_37)

        migrated.query(
            "SELECT opening_balance_minor, balance_stated_on_iso_date FROM account WHERE id = 'acc:1'",
        ).use { cursor ->
            assertTrue("the existing account must survive", cursor.moveToFirst())
            assertEquals(5_000_000L, cursor.getLong(0))
            assertTrue("no account stated a day before schema 37", cursor.isNull(1))
        }
    }

    /**
     * Result: true when [sql] was refused by a constraint. Input: [db]; [sql]. Output: [Boolean].
     */
    private fun refuses(
        db: SupportSQLiteDatabase,
        sql: String,
    ): Boolean =
        try {
            db.execSQL(sql)
            false
        } catch (expected: SQLiteConstraintException) {
            true
        }

    /** One day's close, so the duplicate case differs only by id. */
    private fun closeInsert(id: String): String =
        "INSERT INTO market_close (id, profile_id, price_key, close_iso_date, close_minor, source, " +
            "deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('$id', 'local', 'NSE:NIFTYBEES', '2026-09-26', 28450, 'quote', NULL, " +
            "1790000000000, 1790000000000)"

    /** One exchange's SQL. */
    private fun chatInsert(): String =
        "INSERT INTO chat_message (id, profile_id, question, answer, intent, refusal, model_id, " +
            "citations, asked_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('chat:1', 'local', 'what is my balance?', 'You have ₹9,823.00 available.', " +
            "'BALANCE', NULL, 'template', 'RULE-STS', 1790000000000, 1790000000000, 1790000000000)"

    /** One vehicle's SQL. */
    private fun vehicleInsert(): String =
        "INSERT INTO vehicle (id, profile_id, label, vehicle_class, account_id, " +
            "deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('vehicle:1', 'local', 'Swift', 'hatch', NULL, NULL, 1790000000000, 1790000000000)"

    /** One odometer reading, so the duplicate case differs only by id. */
    private fun odometerInsert(id: String): String =
        "INSERT INTO vehicle_odometer (id, profile_id, vehicle_id, read_iso_date, km, " +
            "deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('$id', 'local', 'vehicle:1', '2026-08-02', 44000, NULL, 1790000000000, 1790000000000)"

    /** One service's SQL. */
    private fun serviceInsert(): String =
        "INSERT INTO vehicle_service (id, profile_id, vehicle_id, serviced_iso_date, odometer_km, " +
            "cost_minor, note, deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('service:1', 'local', 'vehicle:1', '2026-06-01', 40000, 500000, NULL, NULL, " +
            "1790000000000, 1790000000000)"

    /** One renewal row, so the duplicate case differs only by id. */
    private fun renewalInsert(id: String): String =
        "INSERT INTO vehicle_renewal (id, profile_id, vehicle_id, item, last_done_iso_date, " +
            "last_cost_minor, deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('$id', 'local', 'vehicle:1', 'insurance', '2025-09-01', 1200000, NULL, " +
            "1790000000000, 1790000000000)"

    /** One wish's SQL. */
    private fun wishlistInsert(): String =
        "INSERT INTO wishlist_item (id, profile_id, name, est_price_minor, category_id, method, " +
            "monthly_emi_minor, urgency, want_score, status, target_price_minor, " +
            "last_interviewed_at_utc_millis, last_trace_id, deleted_at_utc_millis, " +
            "created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('wish:1', 'local', 'Standing desk', 800000, NULL, 'CASH', NULL, 'ROUTINE', 65, " +
            "'parked', NULL, 1790000000000, NULL, NULL, 1790000000000, 1790000000000)"

    /** One answer's SQL, so the duplicate case differs only by id. */
    private fun answerInsert(id: String): String =
        "INSERT INTO interview_answer (id, profile_id, item_id, question, answer_key, points, " +
            "amount_minor, answered_at_utc_millis, deleted_at_utc_millis, created_at_utc_millis, " +
            "updated_at_utc_millis) " +
            "VALUES ('$id', 'local', 'wish:1', 'NEED_OR_WANT', 'need', 15, NULL, 1790000000000, NULL, " +
            "1790000000000, 1790000000000)"

    /** One kept verdict's SQL — a ₹30,000 purchase that came back a stretch. */
    private fun purchaseTraceInsert(): String =
        "INSERT INTO purchase_trace (id, profile_id, item, price_minor, method, urgency, monthly_emi_minor, " +
            "category_id, verdict, hard_fail, liquid_before_minor, liquid_after_minor, runway_before_tenths, " +
            "runway_after_tenths, goal_delay_days, comfortable_price_minor, comfortable_from_iso_date, " +
            "cool_off_suggested, engine_id, engine_version, citations, decided_on_iso_date, " +
            "decided_at_utc_millis, deleted_at_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('purchase:1', 'local', 'Headphones', 3000000, 'CASH', 'ROUTINE', NULL, NULL, 'STRETCH', 0, " +
            "10000000, 7000000, 24, 17, 60, 500000, '2026-11-25', 1, 'AI-PA', '1.0', 'RULE-PA-GATES v1.0', " +
            "'2026-09-25', 1790000000000, NULL, 1790000000000, 1790000000000)"

    /** One gate row's SQL: the affordability gate and the money left afterwards. */
    private fun purchaseGateInsert(): String =
        "INSERT INTO purchase_trace_gate (id, profile_id, trace_id, gate, outcome, ordinal, citations, " +
            "figure_key, amount_minor, count_value, bps_value, text_value, deleted_at_utc_millis, " +
            "created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('purchase:1:AFFORDABILITY:0', 'local', 'purchase:1', 'AFFORDABILITY', 'PASS', 0, " +
            "'RULE-PA-GATES v1.0', 'liquidAfter', 7000000, NULL, NULL, NULL, NULL, 1790000000000, 1790000000000)"

    /** One notification-log row's SQL, so the duplicate case differs only by id. */
    private fun notificationInsert(id: String): String =
        "INSERT INTO notification_log (id, profile_id, `key`, kind, outcome, decided_at_utc_millis, " +
            "sent_at_utc_millis, deliver_after_utc_millis, created_at_utc_millis, updated_at_utc_millis) " +
            "VALUES ('$id','p1','budget:b1:warn','BUDGET_DISCIPLINE','deliver',1767312000000," +
            "1767312000000,NULL,1767312000000,1767312000000)"
}
