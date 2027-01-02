package com.aicfo.core.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aicfo.core.database.entity.RecurringRuleEntity

/**
 * The queries behind editing a payee once and having every matching row follow (FR-TXN-005).
 *
 * Why:    a user who renames "playstore@ybl" to "Claude" means the payee, not the one row they
 *         tapped. Renaming row by row would leave last month's charges under the old name, split
 *         the recurring detector's series in two, and let the next SMS arrive under the old
 *         spelling again. These queries make the edit one statement per column instead.
 * What:   counts the rows an edit will reach, renames, recategorises and retypes them, finds the
 *         recurring rules named after the payee, and reads back the user's last edit for a raw
 *         bank spelling so a new import can take it.
 * Result: a separate DAO rather than more methods on `TransactionDao`, whose file is already
 *         several thousand lines; the tables it touches are unchanged.
 *
 * **Matching is `LOWER(TRIM(merchant))`**, the key `natureOverridesByMerchant` and the recurring
 * detector already use, so "PLAYSTORE" and "playstore " are one payee everywhere in the app.
 *
 * Changelog: 2026-12-20 — Created (merchant edit, schema 34).
 */
@Dao
interface MerchantEditDao {
    /**
     * How many live rows carry this payee name.
     * Why:    the edit sheet says how many transactions an edit will change before the user saves.
     * Result: the count, including the row being edited. Input: [profileId]; [merchantKey] — the
     *         name already trimmed and lower-cased. Output: [Int].
     */
    @Query(
        "SELECT COUNT(*) FROM transactions WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL AND merchant IS NOT NULL " +
            "AND LOWER(TRIM(merchant)) = :merchantKey",
    )
    suspend fun countByMerchant(
        profileId: String,
        merchantKey: String,
    ): Int

    /**
     * Renames every live row with this payee name, keeping the name each row arrived with.
     * Why:    `COALESCE(merchant_raw, merchant)` stamps the original spelling once and never again,
     *         so a second rename keeps the bank's spelling that a future SMS will carry. SQLite
     *         evaluates every `SET` expression against the row as it was, so `merchant` on the
     *         right-hand side is still the old name.
     * Result: the number of rows renamed. Input: [profileId]; [merchantKey] — trimmed, lower-cased;
     *         [newName] — the name to show; [nowUtcMillis] — the edit instant (TIM-001).
     * Output: [Int].
     */
    @Query(
        "UPDATE transactions SET merchant_raw = COALESCE(merchant_raw, merchant), " +
            "merchant = :newName, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :merchantKey",
    )
    suspend fun renameMerchant(
        profileId: String,
        merchantKey: String,
        newName: String,
        nowUtcMillis: Long,
    ): Int

    /**
     * Gives every plain row with this payee name one category, or none.
     * Why:    transfers and split parents are left alone. A transfer has no category by design
     *         (issue 3.2), and a split parent's categories live on its lines (issue 3.3), so
     *         writing one there would show the money under two categories.
     * Result: the number of rows changed. Input: [profileId]; [merchantKey]; [categoryId];
     *         [nowUtcMillis]. Output: [Int].
     * Changelog: 2027-01-02 — [categoryId] may be `null`, which removes the category.
     */
    @Query(
        "UPDATE transactions SET category_id = :categoryId, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :merchantKey " +
            "AND transfer_id IS NULL AND id NOT IN " +
            "(SELECT transaction_id FROM transaction_splits WHERE deleted_at_utc_millis IS NULL)",
    )
    suspend fun recategoriseMerchant(
        profileId: String,
        merchantKey: String,
        categoryId: String?,
        nowUtcMillis: Long,
    ): Int

    /**
     * Makes every plain row with this payee name an expense or an income.
     * Why:    the type and the sign of the amount must agree (`TransactionType.matches`), so a row
     *         that changes type flips its sign in the same statement, and a row already of that
     *         type keeps its amount. Only `expense` and `income` rows are touched: a transfer leg
     *         has a sibling it must stay equal and opposite to, and a split parent's lines would
     *         stop summing to it.
     * Result: the number of rows changed. Input: [profileId]; [merchantKey]; [type] — `expense`
     *         or `income`; [nowUtcMillis]. Output: [Int].
     */
    @Query(
        "UPDATE transactions SET amount_minor = CASE WHEN type = :type THEN amount_minor " +
            "ELSE -amount_minor END, type = :type, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :merchantKey " +
            "AND type IN ('expense', 'income') AND transfer_id IS NULL " +
            "AND id NOT IN (SELECT transaction_id FROM transaction_splits WHERE deleted_at_utc_millis IS NULL)",
    )
    suspend fun retypeMerchant(
        profileId: String,
        merchantKey: String,
        type: String,
        nowUtcMillis: Long,
    ): Int

    /**
     * What the user last made of a raw bank spelling, if they ever edited it.
     * Why:    a new SMS from "playstore@ybl" should arrive as "Claude" with the category and type
     *         the user chose. The most recently edited row is the user's latest word on it.
     * Result: the name, category and type of that row, or `null` when the spelling was never
     *         edited. Input: [profileId]; [rawKey] — the incoming name, trimmed and lower-cased.
     * Output: [LearnedMerchantEditRow]?.
     */
    @Query(
        "SELECT merchant AS merchant, category_id AS categoryId, type AS type FROM transactions " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND merchant_raw IS NOT NULL AND merchant IS NOT NULL " +
            "AND LOWER(TRIM(merchant_raw)) = :rawKey " +
            "ORDER BY updated_at_utc_millis DESC, booked_on_iso_date DESC, id LIMIT 1",
    )
    suspend fun learnedEditFor(
        profileId: String,
        rawKey: String,
    ): LearnedMerchantEditRow?

    /**
     * The recurring rules named after this payee, confirmed or dismissed.
     * Why:    a confirmed "playstore@ybl, monthly" rule must become "Claude, monthly", and a
     *         dismissed one must stay dismissed under the new name, or the detector would propose
     *         it again the moment the transactions were renamed.
     *         A rule for a tagged plan is named "payee · plan" (schema 35), so it matches too.
     * Result: the rules, in id order. Input: [profileId]; [merchantKey]. Output: the rows.
     */
    @Query(
        "SELECT * FROM recurring_rule WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL AND name IS NOT NULL " +
            "AND (LOWER(TRIM(name)) = :merchantKey OR LOWER(TRIM(name)) LIKE :merchantKey || ' · %') " +
            "ORDER BY id",
    )
    suspend fun recurringRulesNamed(
        profileId: String,
        merchantKey: String,
    ): List<RecurringRuleEntity>

    /**
     * Tags, or untags, every live row of a payee at one exact amount with a recharge plan.
     * Why:    the user tags one ₹299 Jio recharge and means the ₹299 plan, so every ₹299 Jio row gets
     *         it; the ₹719 rows and the ₹19 add-ons do not. Transfers are left alone.
     * Result: rows changed. Input: [profileId]; [merchantKey]; [amountMinor] — signed paise, exact;
     *         [plan] — the tag, or null to clear it; [nowUtcMillis]. Output: [Int].
     */
    @Query(
        "UPDATE transactions SET recurring_plan = :plan, updated_at_utc_millis = :nowUtcMillis " +
            "WHERE profile_id = :profileId AND deleted_at_utc_millis IS NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :merchantKey " +
            "AND amount_minor = :amountMinor AND transfer_id IS NULL",
    )
    suspend fun tagPlan(
        profileId: String,
        merchantKey: String,
        amountMinor: Long,
        plan: String?,
        nowUtcMillis: Long,
    ): Int

    /**
     * The plan the user last gave this payee at this exact amount, for a new import.
     * Why:    the next ₹299 SMS from Jio should arrive already tagged with the ₹299 plan.
     * Result: the plan, or null. Input: [profileId]; [merchantKey] — the payee's name as it will be
     *         stored, trimmed and lower-cased; [amountMinor] — signed paise. Output: [String]?.
     */
    @Query(
        "SELECT recurring_plan FROM transactions WHERE profile_id = :profileId " +
            "AND deleted_at_utc_millis IS NULL AND recurring_plan IS NOT NULL " +
            "AND merchant IS NOT NULL AND LOWER(TRIM(merchant)) = :merchantKey " +
            "AND amount_minor = :amountMinor ORDER BY updated_at_utc_millis DESC, id LIMIT 1",
    )
    suspend fun planFor(
        profileId: String,
        merchantKey: String,
        amountMinor: Long,
    ): String?

    /**
     * Removes a recurring rule whose id was derived from the old name.
     * Why:    a rule's id is derived from its name (`recurringRuleId`), so a renamed rule is a new
     *         row; the old one goes so the two never both count in a forecast.
     * Result: rows removed. Input: [id]. Output: [Int].
     */
    @Query("DELETE FROM recurring_rule WHERE id = :id")
    suspend fun deleteRecurringRule(id: String): Int

    /**
     * Writes the renamed recurring rules.
     * Why:    `REPLACE`, so a rule that already exists under the new name absorbs the renamed one
     *         rather than leaving two rules for one payee.
     * Result: none. Input: [rules]. Output: none.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRules(rules: List<RecurringRuleEntity>)
}

/**
 * One row of [MerchantEditDao.learnedEditFor]: what the user called a payee, and how they filed it.
 * Why:    a projection rather than the whole entity; a new import needs three columns, not twenty.
 * Result: the learned name, category and type. Input: [merchant]; [categoryId] — may be null when
 *         the user never chose one; [type] — `TransactionType.storedValue`. Output: a value.
 * Changelog: 2026-12-20 — Created (merchant edit).
 */
data class LearnedMerchantEditRow(
    @ColumnInfo(name = "merchant") val merchant: String,
    @ColumnInfo(name = "categoryId") val categoryId: String?,
    @ColumnInfo(name = "type") val type: String,
)
