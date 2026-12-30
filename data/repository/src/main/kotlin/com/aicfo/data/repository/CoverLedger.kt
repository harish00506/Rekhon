package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.dao.MerchantNatureOverrideRow
import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.domain.engines.emergencyfund.CoverBill
import com.aicfo.domain.engines.emergencyfund.EmergencyFundRules
import com.aicfo.domain.engines.nature.NatureBreakdown
import com.aicfo.domain.engines.nature.natureBreakdown
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.time.YearMonth

/**
 * The recurring bills, and each closed month with those bills taken out (ADR-0094).
 * Input:  [bills] — confirmed, live outflows that are not investments; [besidesBills] — ISO month to
 *         what the rest of that month became; [withoutEnded] — ISO month to the whole month without the
 *         bills the user stopped, empty when none was. Output: immutable.
 * Changelog: 2026-12-28 — Created. 2026-12-29 — [withoutEnded].
 */
internal data class CoverLedger(
    val bills: List<CoverBill> = emptyList(),
    val besidesBills: Map<String, NatureBreakdown> = emptyMap(),
    val withoutEnded: Map<String, NatureBreakdown> = emptyMap(),
)

/**
 * Reads what `RULE-EMF-COVER` needs from the ledger (ADR-0094; ARC-005).
 *
 * Why:  the median month misses a bill that does not land every month: an 84-day recharge reads as
 *       nothing, and so does a yearly plan. Such bills are counted at their spread-out cost, so the
 *       payments behind them have to come out of the month, or they would be counted twice.
 * What: the bills from the confirmed recurring rules, and the closed months without their payments.
 * Result: a [CoverLedger] per change to the ledger or the rules.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *            2026-12-29 — Only payments that really paid a bill are taken out; stopped bills leave.
 *
 * Input:  [database]; [natures] — the ledger's one classifier; [clock] — the profile's today (TIM-001);
 *         [dispatchers]; [activeProfileId]; [rules] — how many months the medians look at.
 * Output: the source.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // the database, the classifier, the rules and three seams
internal class CoverLedgerSource(
    private val database: CfoDatabase,
    private val natures: LedgerNature,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
    private val rules: EmergencyFundRules,
) {
    /**
     * Watches the bills and the months without them.
     * Why:    reads a whole year although the medians use six months, because a yearly plan's only
     *         payment is what says whether it is a bill or an investment.
     * Result: re-emitted on every change. Input: none. Output: `Flow<CoverLedger>`.
     */
    fun observe(): Flow<CoverLedger> =
        activeProfileId.flatMapLatest { profileId ->
            val lastClosed = LocalDate.parse(MonthWindow.current(clock.today()).startIsoDate).minusMonths(1)
            val from = lastClosed.minusMonths(rules.monthsPerYear - 1L)
            val firstMedianMonth = lastClosed.minusMonths(rules.essentialsLookbackMonths - 1L).toString()
            combine(
                database.recurringRuleDao().observeForProfile(profileId),
                database.transactionDao().observeNatureCandidates(
                    profileId,
                    from.toString(),
                    MonthWindow.closed(lastClosed).endIsoDate,
                ),
                database.recurringRuleDao().observeStopped(profileId),
            ) { recurring, rows, stopped ->
                val overrides = natures.overridesFor(profileId)
                val invested = natures.investedPayees(rows, overrides)
                val bills = recurring.mapNotNull(::payeeBillOf).filterNot { it.charge.price.payee in invested }
                val inForce = recurring.withoutReplaced(rows).mapTo(HashSet()) { it.id }
                val ended = stopped.mapNotNull { it.endedBill(clock) }
                val months =
                    rows.filter { it.bookedOnIsoDate >= firstMedianMonth }
                        .groupBy { it.bookedOnIsoDate.take(MonthWindow.ISO_MONTH_LENGTH) }
                        .mapValues { (_, month) -> month.withoutStopped(ended) }
                CoverLedger(
                    // ADR-0097: only the newest price is a cost now; the old one still explains old months.
                    bills = bills.map { it.bill }.filter { it.id in inForce },
                    besidesBills = besides(months, bills.map { it.charge }.seenIn(months), overrides),
                    withoutEnded = if (ended.isEmpty()) emptyMap() else besides(months, emptyList(), overrides),
                )
            }
        }.flowOn(dispatchers.io)

    /**
     * What each closed month spent besides its bills.
     * Result: ISO month to its breakdown, also for a month that held nothing but bills.
     * Input:  [months] — ISO month to its rows, ended bills already gone; [bills]; [overrides].
     * Output: the map.
     */
    private fun besides(
        months: Map<String, List<NatureCandidateRow>>,
        bills: List<BillCharge>,
        overrides: Map<String, List<MerchantNatureOverrideRow>>,
    ): Map<String, NatureBreakdown> =
        months.mapValues { (isoMonth, month) ->
            val rest = month.withoutBills(bills, YearMonth.parse(isoMonth))
            natureBreakdown(natures.contributionsOf(rest, overrides))
        }

    /**
     * A recurring rule as a bill, or `null` when it is not one.
     * Result: `null` for anything [billCharge] refuses. Input: [rule]. Output: [PayeeBill]?.
     */
    private fun payeeBillOf(rule: RecurringRuleEntity): PayeeBill? =
        rule.billCharge(rules.monthsPerYear)?.let { charge ->
            PayeeBill(charge, CoverBill(rule.name.orEmpty().trim(), charge.price.amount, charge.cycle, id = rule.id))
        }

    /** A bill for the engine, and the charge that finds its payments. */
    private data class PayeeBill(val charge: BillCharge, val bill: CoverBill)
}
