package com.aicfo.data.repository

import androidx.room.withTransaction
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Result
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * One thing that was just deleted and can still be put back (ADR-0091).
 * Input:  [kind] — what it was; [id] — the row's id, as its own repository's delete took it.
 * Output: an immutable value.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
data class DeletedItem(
    val kind: DeletedItemKind,
    val id: String,
)

/**
 * Puts back what the user has just deleted (ADR-0091; DB-002, P-07).
 *
 * Why:  accounts, goals, holdings and budgets went on one tap with no way back, although every one of
 *       those deletes is a tombstone. One repository for the reverse, rather than a `restore` on each
 *       of four interfaces, because its only caller is the app-level snackbar and that caller has a
 *       [DeletedItem], not a type.
 * What: a single [restore].
 * Result: a mistaken tap costs one more tap.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
fun interface DeletedItemRepository {
    /**
     * Restores one deleted item.
     * Result: `Ok` once it is back in every read; `Err(NotFound)` when it is not deleted in the
     *         active profile; `Err(Storage)` when the store refused.
     * Input:  [item]. Output: `Result<Unit, AppError>`.
     */
    suspend fun restore(item: DeletedItem): Result<Unit, AppError>
}

/**
 * [DeletedItemRepository] over Room.
 * Why:    no figure is written: balances, net worth and budget progress are derived from live rows
 *         (DB-001), so they follow the restored row by themselves.
 * Input:  [database]; [clock] — stamps the restore (TIM-001); [dispatchers]; [activeProfileId] — the
 *         demo or real profile, so an undo cannot cross between them (ADR-0006).
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
internal class RoomDeletedItemRepository(
    private val database: CfoDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
) : DeletedItemRepository {
    override suspend fun restore(item: DeletedItem): Result<Unit, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult {
                val profileId = activeProfileId.first()
                val now = clock.nowUtcMillis()
                val dao = database.tombstoneDao()
                when (item.kind) {
                    DeletedItemKind.ACCOUNT -> dao.restoreAccount(profileId, item.id, now)
                    DeletedItemKind.GOAL -> dao.restoreGoal(profileId, item.id, now)
                    DeletedItemKind.BUDGET -> dao.restoreBudget(profileId, item.id, now)
                    DeletedItemKind.HOLDING -> restoreHolding(profileId, item.id, now)
                    DeletedItemKind.SMS_DRAFT -> dao.reopenSmsDraft(profileId, item.id, now)
                    DeletedItemKind.RECURRING_SUGGESTION -> dao.forgetDismissedRule(profileId, item.id)
                }
            }.requireRowTouched()
        }

    /**
     * Restores a holding and the lots that went with it, together or not at all (DB-004).
     * Result: holdings touched, `0` or `1`. Input: [profileId]; [id]; [now]. Output: [Int].
     */
    private suspend fun restoreHolding(
        profileId: String,
        id: String,
        now: Long,
    ): Int =
        database.withTransaction {
            // Lots first: the holding's tombstone is what says which lots went with it.
            database.tombstoneDao().restoreLotsDeletedWith(profileId, id, now)
            database.tombstoneDao().restoreHolding(profileId, id, now)
        }
}
