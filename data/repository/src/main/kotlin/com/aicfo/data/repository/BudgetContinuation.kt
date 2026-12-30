package com.aicfo.data.repository

import androidx.room.withTransaction
import com.aicfo.core.common.Clock
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.BudgetEntity
import java.time.LocalDate

/**
 * Carries category budgets into a new month (ADR-0095; FR-BUD-001).
 *
 * Why:  a budget is stored per month, and only the current month is read. On the 1st every budget the
 *       user had set was gone from the screen, and its alerts stopped, without a word.
 * What: copies each category's newest budget into every month since, up to this one. The months between
 *       are filled too, so the review and the rollover of a month nobody opened still have a plan.
 * Result: a budget lasts until the user changes or removes it. Running it again changes nothing.
 * Changelog: 2026-12-29 — Created for ADR-0095.
 *
 * Input:  [database]; [clock] — stamps the copies (TIM-001). Output: rows in `budget`.
 */
internal class BudgetContinuation(
    private val database: CfoDatabase,
    private val clock: Clock,
) {
    /**
     * Result: this month has every budget that was still in force. Input: [profileId]; [month] — the
     * current month. Output: none (suspends).
     */
    suspend fun into(
        profileId: String,
        month: MonthWindow,
    ) = database.withTransaction {
        val categories = database.categoryDao().liveForProfile(profileId).mapTo(HashSet()) { it.id }
        val copies =
            database.budgetDao().newestCategoryBudgets(profileId, month.startIsoDate)
                .filter { it.deletedAtUtcMillis == null && it.categoryId in categories }
                .flatMap { it.copiesUpTo(month.startIsoDate) }
        if (copies.isNotEmpty()) database.budgetDao().insertMissing(copies)
    }

    /**
     * Result: one copy per month after the receiver's, up to [lastIsoDate]; none when it is already there.
     * Input:  [lastIsoDate] — the first day of the current month. Output: `List<BudgetEntity>`.
     */
    private fun BudgetEntity.copiesUpTo(lastIsoDate: String): List<BudgetEntity> {
        val last = LocalDate.parse(lastIsoDate)
        val now = clock.nowUtcMillis()
        return generateSequence(LocalDate.parse(periodStartIsoDate).plusMonths(1)) { it.plusMonths(1) }
            .takeWhile { it <= last }
            .map { start ->
                copy(
                    id = categoryBudgetId(profileId, requireNotNull(categoryId), start.toString()),
                    periodStartIsoDate = start.toString(),
                    createdAtUtcMillis = now,
                    updatedAtUtcMillis = now,
                )
            }.toList()
    }
}
