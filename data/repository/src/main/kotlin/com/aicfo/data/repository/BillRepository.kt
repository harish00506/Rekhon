package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.nature.NatureEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The user's recurring bills: which still wait for an answer, and ending one (ADR-0094).
 *
 * Why:  a bill is counted only once it is confirmed, so a screen has to say how many are waiting; and a
 *       bill that was cancelled or changed price would otherwise be counted for ever.
 * Changelog: 2026-12-28 — Created after the ADR-0094 review.
 */
interface BillRepository {
    /**
     * Watches how many payments look recurring and are not confirmed.
     * Result: outgoing payments only, investments left out; 0 when none wait. Input: none. Output: `Flow<Int>`.
     */
    fun observeUnconfirmedCount(): Flow<Int>

    /**
     * The user no longer pays this bill (P-07: only by their tap).
     * Result: the bill leaves the fund, the forecast and chat, with its payments up to and including
     *         today. A payment after today counts as ordinary spending, and enough of them make the bill a
     *         proposal again. `Err(NotFound)` when there is no such live bill.
     * Input:  [billId] — `MonthlyBill.id`. Changelog: 2026-12-29 — Later payments are no longer hidden.
     */
    suspend fun stop(billId: String): Result<Unit, AppError>

    /**
     * Undoes [stop], at any later time.
     * Result: the bill exactly as it was; `Err(NotFound)` when [observeStopped] does not list it.
     * Input:  [billId]. Output: `Result<Unit, AppError>`.
     */
    suspend fun resume(billId: String): Result<Unit, AppError>

    /**
     * Watches the bills the user stopped, so a stop can be undone after the screen is gone.
     * Result: newest stop first; one that a newer confirmed bill at the same payee and price has replaced
     *         is left out. Input: none — the active profile. Output: `Flow<List<StoppedBill>>`.
     */
    fun observeStopped(): Flow<List<StoppedBill>>
}

/**
 * [BillRepository] over `recurring_rule`.
 * Input:  [database]; [recurring] — the proposals, so the count is the list the user will see;
 *         [natures] — says which payees are investments; [clock]; [dispatchers]; [activeProfileId].
 * Output: the repository. Changelog: 2026-12-29 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // the database, two readers and three seams
internal class RoomBillRepository(
    private val database: CfoDatabase,
    private val recurring: RecurringRepository,
    private val natures: LedgerNature,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
) : BillRepository {
    override fun observeUnconfirmedCount(): Flow<Int> =
        activeProfileId.flatMapLatest { profileId ->
            val today = clock.today()
            combine(
                recurring.observeSuggestions(),
                database.transactionDao().observeNatureCandidates(
                    profileId,
                    today.minusDays(RecurringRepository.LOOKBACK_DAYS).toString(),
                    today.toString(),
                ),
            ) { suggestions, rows ->
                val invested = natures.investedPayees(rows, natures.overridesFor(profileId))
                suggestions.count { it.medianAmount < Money.ZERO && merchantKey(it.merchant) !in invested }
            }
        }.flowOn(dispatchers.io)

    override suspend fun stop(billId: String): Result<Unit, AppError> =
        change { profileId ->
            val live = database.recurringRuleDao().observeForProfile(profileId).first()
            if (live.any { it.id == billId && it.isConfirmed && it.billPrice() != null }) {
                database.recurringRuleDao().softDelete(billId, clock.nowUtcMillis())
            } else {
                0
            }
        }

    override suspend fun resume(billId: String): Result<Unit, AppError> =
        change { profileId ->
            val isListed = stoppedRules(profileId).first().any { it.id == billId }
            if (isListed) database.recurringRuleDao().restore(profileId, billId) else 0
        }

    override fun observeStopped(): Flow<List<StoppedBill>> =
        activeProfileId.flatMapLatest(::stoppedRules).map { rules ->
            rules.mapNotNull { rule ->
                rule.endedBill(clock)?.let { ended ->
                    StoppedBill(rule.id, rule.name.orEmpty().trim(), ended.price.amount, ended.lastIsoDate)
                }
            }
        }.flowOn(dispatchers.io)

    /**
     * The stopped rules that still stand for a bill of their own.
     * Why:    once the same bill is confirmed again, putting the old rule back would count it twice.
     * Result: newest stop first. Input: [profileId]. Output: `Flow<List<RecurringRuleEntity>>`.
     */
    private fun stoppedRules(profileId: String): Flow<List<RecurringRuleEntity>> =
        combine(
            database.recurringRuleDao().observeStopped(profileId),
            database.recurringRuleDao().observeForProfile(profileId),
        ) { stopped, live ->
            stopped
                .filterNot { old -> live.any { it.isConfirmed && it.replaces(old) } }
                .sortedWith(compareByDescending<RecurringRuleEntity> { it.deletedAtUtcMillis }.thenBy { it.id })
        }

    /** Whether this rule is the same bill as [old], confirmed after [old] was stopped. Output: [Boolean]. */
    private fun RecurringRuleEntity.replaces(old: RecurringRuleEntity): Boolean {
        val stoppedAt = old.deletedAtUtcMillis ?: return false
        val oldPrice = old.billPrice() ?: return false
        return createdAtUtcMillis >= stoppedAt && billPrice()?.isSameBillAs(oldPrice) == true
    }

    /**
     * Runs one write for the active profile.
     * Result: `Ok`; `Err(NotFound)` when no row changed; `Err(Storage)` when it failed.
     * Input:  [write] — returns the rows it changed. Output: `Result<Unit, AppError>`.
     */
    private suspend fun change(write: suspend (profileId: String) -> Int): Result<Unit, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult { write(activeProfileId.first()) }
                .flatMap { changed -> if (changed > 0) Ok(Unit) else Err(AppError.NotFound) }
        }
}

/**
 * Builds the repository for the DI graph (ARC-003); `RepositoryFactory` is at detekt's size limit.
 * Changelog: 2026-12-29 — Created.
 */
object BillRepositoryFactory {
    /** Input: the database, the proposals, the nature engine and the seams. Output: the repository. */
    @Suppress("LongParameterList") // one argument per binding
    fun create(
        database: CfoDatabase,
        recurring: RecurringRepository,
        natureEngine: NatureEngine,
        clock: Clock,
        dispatchers: DispatcherProvider,
        activeProfileId: Flow<String>,
    ): BillRepository =
        RoomBillRepository(
            database,
            recurring,
            LedgerNature(database, natureEngine, clock),
            clock,
            dispatchers,
            activeProfileId,
        )
}
