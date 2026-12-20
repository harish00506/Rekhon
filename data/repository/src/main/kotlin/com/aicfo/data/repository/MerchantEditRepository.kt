package com.aicfo.data.repository

import androidx.room.withTransaction
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.Result
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.database.entity.TransactionEntity
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.recurring.PLAN_SEPARATOR
import com.aicfo.domain.engines.recurring.sameTierAs
import kotlinx.coroutines.withContext

/**
 * Edits a payee's name, category and type once, for every transaction that carries it (FR-TXN-005).
 *
 * Why:    a bank SMS names a payee the way the bank spells it ("playstore@ybl"), and the user wants
 *         to see "Claude". Renaming one row would leave every other charge, the recurring series
 *         and the next SMS under the old spelling. This repository makes the edit mean the payee:
 *         every live row with the same name changes, the recurring rules named after it follow,
 *         and the original spelling is kept on each row so the next import can be renamed too.
 * What:   [countSameName] says how many rows an edit will reach, before the user saves; [apply]
 *         makes the edit in one database transaction.
 * Result: the ledger, the recurring rules and future imports agree on what the payee is called.
 * Changelog: 2026-12-20 — Created (merchant edit, schema 34).
 */
interface MerchantEditRepository {
    /**
     * How many live transactions share this transaction's payee name.
     * Why:    the edit sheet tells the user "this changes 6 transactions" before they save, so a
     *         rename across the ledger is never a surprise.
     * Result: `Ok(count)`, at least 1 (the row itself); `Err(NotFound)` when the row is gone.
     * Input:  [transactionId]. Output: `Result<Int, AppError>`.
     */
    suspend fun countSameName(transactionId: String): Result<Int, AppError>

    /**
     * Applies [edit] to every live transaction with the same payee name as the edited row.
     * Why:    one database transaction, so a crash half-way can never leave the ledger with two
     *         names for one payee, or a recurring rule under a name no transaction carries.
     * Result: `Ok(rows renamed)`; `Err(Validation("name"))` for a blank name; `Err(NotFound)` when
     *         the row is gone; `Err(Storage)` with nothing written when the database refuses.
     * Input:  [edit]. Output: `Result<Int, AppError>`.
     */
    suspend fun apply(edit: MerchantEdit): Result<Int, AppError>
}

/**
 * One edit, as the user made it in the sheet (FR-TXN-005).
 *
 * Why:    `null` means "unchanged" for [categoryId] and [type], so an edit that only renames does
 *         not also flatten every row of that payee into the tapped row's category. The name is
 *         always written, because it is the field the sheet always shows.
 * Result: the argument to [MerchantEditRepository.apply].
 * Changelog: 2026-12-20 — Created.
 *
 * Input:  [transactionId] — the tapped row, whose current name decides which rows match;
 *         [name] — the name to show, trimmed by the repository; [categoryId] — a new category, or
 *         `null` to leave each row's own; [type] — [TransactionType.EXPENSE] or
 *         [TransactionType.INCOME], or `null` to leave it. A transfer type is refused;
 *         [plan] — a recharge plan to tag this row and every row of the payee at the same amount
 *         with, `""` to clear the tag, or `null` to leave it (schema 35).
 * Output: an immutable value.
 * Changelog: 2026-12-20 — [plan].
 */
data class MerchantEdit(
    val transactionId: String,
    val name: String,
    val categoryId: String? = null,
    val type: TransactionType? = null,
    val plan: String? = null,
)

/**
 * The Room implementation (ARC-003, ARC-005).
 * Why:    the whole [database], because one edit spans `transactions` and `recurring_rule` and must
 *         commit as one (`withTransaction`).
 * Result: a working [MerchantEditRepository].
 * Input:  [database]; [clock] — the edit instant (TIM-001); [dispatchers] — the IO dispatcher.
 * Output: the repository.
 * Changelog: 2026-12-20 — Created.
 */
internal class RoomMerchantEditRepository(
    private val database: CfoDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : MerchantEditRepository {
    override suspend fun countSameName(transactionId: String): Result<Int, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult {
                val row = database.transactionDao().findById(transactionId) ?: return@runCatchingToResult null
                val key = merchantKey(row.merchant) ?: return@runCatchingToResult 1
                database.merchantEditDao().countByMerchant(row.profileId, key)
            }.flatMapPresent()
        }

    override suspend fun apply(edit: MerchantEdit): Result<Int, AppError> {
        val name = edit.name.trim()
        invalidField(name, edit.type)?.let { field -> return Err(AppError.Validation(field)) }
        return withContext(dispatchers.io) {
            runCatchingToResult {
                database.withTransaction {
                    val row = database.transactionDao().findById(edit.transactionId) ?: return@withTransaction null
                    applyTo(row, edit.copy(name = name), clock.nowUtcMillis())
                }
            }.flatMapPresent()
        }
    }

    /**
     * Names the field an edit gets wrong, checked before any thread switch or write.
     * Result: `"name"` for a blank name, `"type"` for a type other than expense or income, else
     *         `null`. Input: [name] — already trimmed; [type]. Output: [String]?.
     */
    private fun invalidField(
        name: String,
        type: TransactionType?,
    ): String? =
        when {
            name.isEmpty() -> "name"
            type != null && type !in EDITABLE_TYPES -> "type"
            else -> null
        }

    /**
     * Writes the edit for one payee, inside the caller's transaction.
     * Why:    a row with no payee name has nothing to match, so it is given the name first; from
     *         then on it matches by that name like any other row, and only rows that already
     *         carried that name join it.
     * Result: the number of rows renamed.
     * Input:  [row] — the edited row; [edit] — its name already trimmed; [now] — the instant.
     * Output: [Int].
     */
    private suspend fun applyTo(
        row: TransactionEntity,
        edit: MerchantEdit,
        now: Long,
    ): Int {
        val dao = database.merchantEditDao()
        val oldKey = merchantKey(row.merchant)
        val newKey = checkNotNull(merchantKey(edit.name)) { "apply() refuses a blank name" }
        if (oldKey == null) {
            // No payee yet: name this one row; the statements below then match it by its new name.
            database.transactionDao().upsert(row.copy(merchant = edit.name, updatedAtUtcMillis = now))
        }
        val renamed = dao.renameMerchant(row.profileId, oldKey ?: newKey, edit.name, now)
        // From here every matched row carries the new name, so category and type match on it.
        edit.categoryId?.let { dao.recategoriseMerchant(row.profileId, newKey, it, now) }
        edit.type?.let { dao.retypeMerchant(row.profileId, newKey, it.storedValue, now) }
        if (oldKey != null) renameRecurringRules(row.profileId, oldKey, edit, now)
        edit.plan?.let { plan -> tagPlan(row.id, edit.name, plan.trim().ifEmpty { null }, now) }
        return renamed
    }

    /**
     * Tags every row of the payee at the edited row's amount with a recharge plan, or clears it.
     * Why:    the amount is re-read after the type change, which may have flipped its sign. A rule
     *         the user already confirmed for that price tier moves to the plan's name, or the tier
     *         rule and the new plan's proposal would both count in the forecast.
     * Result: none. Input: [rowId]; [name] — the payee as stored; [plan] — the tag, or `null` to
     *         clear; [now]. Output: none.
     */
    private suspend fun tagPlan(
        rowId: String,
        name: String,
        plan: String?,
        now: Long,
    ) {
        val row = database.transactionDao().findById(rowId) ?: return
        val key = merchantKey(name) ?: return
        val dao = database.merchantEditDao()
        dao.tagPlan(row.profileId, key, row.amountMinor, plan, now)
        if (plan == null) return
        val tierRules =
            dao.recurringRulesNamed(row.profileId, key).filter { rule ->
                merchantKey(rule.name) == key && Money(row.amountMinor).sameTierAs(Money(rule.amountMinor))
            }
        if (tierRules.isEmpty()) return
        tierRules.forEach { dao.deleteRecurringRule(it.id) }
        dao.upsertRecurringRules(tierRules.map { it.taggedAs("$name$PLAN_SEPARATOR$plan", now) })
    }

    /**
     * Moves the recurring rules named after the old payee name onto the new one.
     * Why:    a rule's id is derived from its name (`recurringRuleId`), so a renamed rule is a new
     *         row and the old one is deleted. Dismissed rules move too, or the detector would
     *         propose the series again under its new name.
     * Result: none. Input: [profileId]; [oldKey]; [edit]; [now]. Output: none.
     */
    private suspend fun renameRecurringRules(
        profileId: String,
        oldKey: String,
        edit: MerchantEdit,
        now: Long,
    ) {
        val dao = database.merchantEditDao()
        val rules = dao.recurringRulesNamed(profileId, oldKey)
        if (rules.isEmpty()) return
        val moved = rules.map { it.renamedTo(edit, now) }
        rules.forEach { dao.deleteRecurringRule(it.id) }
        dao.upsertRecurringRules(moved)
    }

    private companion object {
        /** The two types a user may give a payee; a transfer needs a second account. */
        val EDITABLE_TYPES = setOf(TransactionType.EXPENSE, TransactionType.INCOME)
    }
}

/**
 * A recurring rule under its new name, with the new category if the edit set one.
 * Why:    the id is re-derived from the new name so a later confirm of the same series updates
 *         this row instead of adding a second one.
 * Result: the rule to write. Input: the receiver; [edit]; [now]. Output: [RecurringRuleEntity].
 * Changelog: 2026-12-20 — Created.
 */
internal fun RecurringRuleEntity.renamedTo(
    edit: MerchantEdit,
    now: Long,
): RecurringRuleEntity {
    // A tagged plan's rule is "payee · plan": the payee changes, the plan stays.
    val current = name.orEmpty()
    val planSuffix = current.indexOf(PLAN_SEPARATOR).takeIf { it >= 0 }?.let { current.substring(it) }.orEmpty()
    val newName = edit.name + planSuffix
    return copy(
        id = recurringRuleId(profileId, newName, Money(amountMinor).takeIf { planSuffix.isEmpty() }),
        name = newName,
        categoryId = edit.categoryId ?: categoryId,
        updatedAtUtcMillis = now,
    )
}

/**
 * This price-tier rule as a tagged plan's rule.
 * Why:    keyed by the plan's name alone, as a tagged series is, so the detector's proposal for the
 *         plan is already answered.
 * Result: the rule to write. Input: the receiver; [label] — "payee · plan"; [now].
 * Output: [RecurringRuleEntity].
 * Changelog: 2026-12-20 — Created.
 */
internal fun RecurringRuleEntity.taggedAs(
    label: String,
    now: Long,
): RecurringRuleEntity = copy(id = recurringRuleId(profileId, label), name = label, updatedAtUtcMillis = now)

/**
 * The key a payee name is matched on everywhere: trimmed and lower-cased.
 * Why:    the same normalisation the recurring detector, `recurringRuleId` and the nature
 *         overrides use, so the whole app agrees on which rows are one payee.
 * Result: the key, or `null` for a missing or blank name. Input: [merchant]. Output: [String]?.
 * Changelog: 2026-12-20 — Created.
 */
internal fun merchantKey(merchant: String?): String? = merchant?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
