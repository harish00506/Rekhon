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
import com.aicfo.core.model.Payday
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * When the user's salary arrives, and changing it (ADR-0094; ARC-005).
 *
 * Why:  quick setup could only guess the 1st, and nothing let the user correct it. The payday is kept
 *       on the salary's own recurring rule, so the forecast and `RULE-PAY-FIRST` read one fact.
 * Result: Settings and the chat's payday card share this. Changelog: 2026-12-28 — Created.
 */
interface PaydayRepository {
    /**
     * Watches the payday. Result: re-emitted when the rules or the profile change. Input: none.
     * Output: `Flow<PaydayStatus>`.
     */
    fun observePayday(): Flow<PaydayStatus>

    /**
     * Stores when the salary arrives.
     * Why:    the user has now said it, so the declared salary counts as confirmed and enters the
     *         forecast. The same salary confirmed from transactions is moved too; other income is not.
     * Result: `Ok`; `Err(NotFound)` when no salary is recorded; `Err(Storage)` when the write failed.
     * Input:  [payday]. Output: `Result<Unit, AppError>`.
     */
    suspend fun setPayday(payday: Payday): Result<Unit, AppError>
}

/**
 * What the app knows about the payday.
 * Input:  [hasSalary] — whether there is a salary to attach a payday to; [payday] — `null` until the
 *         user, or their own transactions, have said it; [nextIsoDate] — the next one (TIM-002);
 *         [salaryFrom] — who pays the confirmed credit taken as the salary, `null` for the one typed at
 *         setup, so a screen can say which credit it means (P-02).
 * Output: an immutable value. Changelog: 2026-12-28 — Created for ADR-0094. 2026-12-29 — [salaryFrom].
 */
data class PaydayStatus(
    val hasSalary: Boolean = false,
    val payday: Payday? = null,
    val nextIsoDate: String? = null,
    val salaryFrom: String? = null,
)

/**
 * [PaydayRepository] over `recurring_rule`.
 * Input:  [database]; [clock] — the profile's today (TIM-001); [dispatchers]; [activeProfileId].
 * Output: the repository. Changelog: 2026-12-28 — Created for ADR-0094.
 *            2026-12-29 — [salary] picks the rule; a second monthly income is left alone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomPaydayRepository(
    private val database: CfoDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
) : PaydayRepository {
    override fun observePayday(): Flow<PaydayStatus> =
        activeProfileId
            .flatMapLatest { database.recurringRuleDao().observeForProfile(it) }
            .map { rules -> statusOf(rules) }
            .flowOn(dispatchers.io)

    override suspend fun setPayday(payday: Payday): Result<Unit, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult {
                val rules = database.recurringRuleDao().observeForProfile(activeProfileId.first()).first()
                val salary = rules.salary()
                val salaries = listOfNotNull(salary.declared?.copy(isConfirmed = true), salary.detected)
                val moved = salaries.map { it.movedTo(payday, clock.today(), clock.nowUtcMillis()) }
                if (moved.isNotEmpty()) database.recurringRuleDao().upsertAll(moved)
                moved.isNotEmpty()
            }.flatMap { found -> if (found) Ok(Unit) else Err(AppError.NotFound) }
        }

    /**
     * Reads the payday off the rules.
     * Why:    a salary confirmed from transactions was measured, so it answers first. Quick setup's
     *         unconfirmed "the 1st" is a placeholder and is reported as not known.
     * Result: the status. Input: [rules]. Output: [PaydayStatus].
     */
    private fun statusOf(rules: List<RecurringRuleEntity>): PaydayStatus {
        val salary = rules.salary()
        val payday = salary.payday
        return PaydayStatus(
            hasSalary = salary.rule != null,
            payday = payday,
            nextIsoDate = payday?.nextOnOrAfter(clock.today())?.toString(),
            salaryFrom = salary.detected?.name?.trim(),
        )
    }
}

/**
 * Builds the repository for the DI graph (ARC-003); `RepositoryFactory` is at detekt's size limit.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 */
object PaydayRepositoryFactory {
    /** Input: the database, the clock, the dispatchers, the active profile. Output: the repository. */
    fun create(
        database: CfoDatabase,
        clock: Clock,
        dispatchers: DispatcherProvider,
        activeProfileId: Flow<String>,
    ): PaydayRepository = RoomPaydayRepository(database, clock, dispatchers, activeProfileId)
}
