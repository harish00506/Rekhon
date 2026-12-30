package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate

/**
 * What this month has already claimed besides the spending so far (ADR-0097; RULE-STS 1.1).
 * Input:  [scheduled] — future-dated needs and wants; [billsDue] — needs and wants still due;
 *         [investments] — SIPs, paid or due; [loans] — the month's EMIs. Output: an immutable value.
 * Changelog: 2026-12-30 — Created for ADR-0097.
 */
internal data class MonthCommitments(
    val scheduled: Money = Money.ZERO,
    val billsDue: Money = Money.ZERO,
    val investments: Money = Money.ZERO,
    val loans: Money = Money.ZERO,
)

/**
 * Reads the month's commitments from the ledger, the confirmed bills and the loans.
 *
 * Why:  each payment belongs in one term and only one. A SIP is part of the planned savings, an EMI is a
 *       loan payment, and only the rest is a bill; deciding that in one place is what stops a payment
 *       from being taken off twice, or from vanishing the moment it is paid.
 * Result: a [MonthCommitments], re-emitted on every change. It sums rows and decides where they belong;
 *       the subtraction is `SafeToSpendEngine`'s (P-03).
 * Changelog: 2026-12-30 — Created for ADR-0097.
 *
 * Input:  [database]; [natures] — what a payment became; [loans] — this month's instalments;
 *         [clock] — TIM-001; [dispatchers]. Output: a working source.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class MonthCommitmentsSource(
    private val database: CfoDatabase,
    private val natures: LedgerNature,
    private val loans: LoanRepository,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) {
    /** Result: the active profile's commitments. Input: [activeProfileId]. Output: a flow of them. */
    fun observe(activeProfileId: Flow<String>): Flow<MonthCommitments> =
        activeProfileId.flatMapLatest { profileId ->
            val today = clock.today()
            val month = MonthWindow.current(today)
            val from = LocalDate.parse(month.startIsoDate).minusMonths(HISTORY_MONTHS)
            combine(
                database.transactionDao().observeNatureCandidates(profileId, from.toString(), month.endIsoDate),
                database.recurringRuleDao().observeForProfile(profileId),
                database.categoryDao().observeForProfile(profileId),
                observeLoanWithoutTerms(profileId),
                loans.observeInstalmentsThisMonth(),
            ) { rows, rules, categories, hasLoanWithoutTerms, instalments ->
                val outgoings = outgoingsOf(profileId, rows)
                val natureById = categories.associate { it.id to CategoryNature.fromStored(it.nature) }
                val bills =
                    MonthBills(outgoings, month, today, natureById::get)
                        .of(rules.withOneRent().withoutReplaced(rows))
                MonthClaims(outgoings.filter { it.lines.first().bookedOnIsoDate >= month.startIsoDate }, bills, today)
                    .commitments(instalments.values.map { it.amount }, hasLoanWithoutTerms)
            }
        }.flowOn(dispatchers.io)

    /** Result: whether a live loan account has no terms. Input: [profileId]. Output: a flow of it. */
    private fun observeLoanWithoutTerms(profileId: String): Flow<Boolean> =
        combine(
            database.accountDao().observeForProfile(profileId),
            database.loanDao().observeForProfile(profileId),
        ) { accounts, terms ->
            val known = terms.mapTo(HashSet()) { it.accountId }
            accounts.any { it.type == AccountType.LOAN.storedValue && it.id !in known }
        }

    /** Result: the money going out, one per transaction. Input: [profileId]; [rows]. */
    private suspend fun outgoingsOf(
        profileId: String,
        rows: List<NatureCandidateRow>,
    ): List<Outgoing> {
        val overrides = natures.overridesFor(profileId)
        return rows.filter { it.type in PAYING_OUT }.groupBy { it.transactionId }.values
            .filter { lines -> lines.sumOf { it.amountMinor } < 0L }
            .map { lines -> Outgoing(lines, natures.natureOf(lines.minBy { it.amountMinor }, overrides)) }
    }

    private companion object {
        /** Enough to see the last payment of a monthly bill and which month it was for. */
        const val HISTORY_MONTHS = 2L

        val PAYING_OUT = setOf(TransactionType.EXPENSE.storedValue, TransactionType.TRANSFER_OUT.storedValue)
    }
}

/**
 * Sorts one month's payments and bills into the terms of `RULE-STS`. Pure (P-08).
 * Changelog: 2026-12-30 — Created for ADR-0097.
 * Input:  [outgoings] — this month's, scheduled ones too; [bills] — each bill's month; [today].
 */
private class MonthClaims(
    private val outgoings: List<Outgoing>,
    private val bills: List<BillMonth>,
    private val today: LocalDate,
) {
    /** Result: the terms. Input: [instalments] — from the loans' terms; [hasLoanWithoutTerms]. */
    fun commitments(
        instalments: List<Money>,
        hasLoanWithoutTerms: Boolean,
    ): MonthCommitments {
        val everyday = outgoings.filter { it.isExpense && it.nature !in SET_ASIDE }
        val billsDue = due { it !in SET_ASIDE }
        return MonthCommitments(
            scheduled = everyday.filter { it.bookedOn > today }.map { it.total }.sum(),
            billsDue = billsDue.sum(),
            investments = investments(),
            loans =
                LoanMonth(
                    instalments = instalments,
                    toLoanAccounts = outgoings.filter { it.isToLoanAccount }.map { it.total }.sum(),
                    hasLoanWithoutTerms = hasLoanWithoutTerms,
                    otherDebt = debtPayments() + due { it == CategoryNature.LIABILITY },
                    everydayPayments = everyday.map { it.total } + billsDue,
                ).total,
        )
    }

    /** Result: SIPs paid, scheduled and due. A one-off investment is the user's own choice, not a claim. */
    private fun investments(): Money {
        val committed = bills.flatMap { it.paid } + outgoings.filter { it.bookedOn > today }
        val paid = committed.filter { it.nature in INVESTED_NATURES }.distinct().map { it.total }
        return (paid + due { it in INVESTED_NATURES }).sum()
    }

    /** Result: debt payments that did not go through a loan account. */
    private fun debtPayments(): List<Money> =
        outgoings
            .filter { it.isExpense && !it.isFromLoanAccount && it.nature == CategoryNature.LIABILITY }
            .map { it.total }

    private fun due(matches: (CategoryNature?) -> Boolean): List<Money> =
        bills.filter { matches(it.nature) }.flatMap { it.due }

    private companion object {
        val INVESTED_NATURES = setOf(CategoryNature.INVEST, CategoryNature.ASSET)

        /** Not everyday money: planned savings or a loan payment, each with its own term. */
        val SET_ASIDE = INVESTED_NATURES + CategoryNature.LIABILITY
    }
}
