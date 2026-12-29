package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.Ok
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.dao.MerchantNatureOverrideRow
import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.classification.normaliseMerchant
import com.aicfo.domain.engines.nature.NatureContribution
import com.aicfo.domain.engines.nature.NatureEngine
import com.aicfo.domain.engines.nature.NatureHistoryRow
import com.aicfo.domain.engines.nature.NatureInput

/**
 * Says what each ledger row's money became: a need, a want, an investment (§8.3).
 *
 * Why:  moved whole out of `RoomTransactionRepository` for ADR-0094. The emergency fund has to fold the
 *       same rows with the recurring bills taken out, and a second copy of this classification would be
 *       a second answer to "is this rupee a need?".
 * Result: contributions a `NatureBreakdown` is folded from.
 * Changelog: 2026-12-28 — Extracted from `RoomTransactionRepository`; no body changed.
 *
 * Input:  [database]; [natureEngine] — decides (P-03); [clock] — stamps the engine's input (TIM-001).
 * Output: the classifier.
 */
internal class LedgerNature(
    private val database: CfoDatabase,
    private val natureEngine: NatureEngine,
    private val clock: Clock,
) {
    /**
     * The profile's merchant overrides, keyed by normalised merchant (issue 4.3).
     * Why:    extracted from `breakdownOf` for issue 7.2, which folds several months at once. Left
     *         inline it would be one override query per month on every emission, to produce the same
     *         map each time.
     * Result: the map. Input: [profileId]. Output: overrides by merchant.
     * Changelog: 2026-09-02 — Extracted for issue 7.2.
     */
    suspend fun overridesFor(profileId: String): Map<String, List<MerchantNatureOverrideRow>> =
        database.transactionDao().natureOverridesByMerchant(profileId)
            .groupBy({ it.merchant.orEmpty() }) { it }

    /**
     * Classifies rows against already-fetched overrides (issue 4.3).
     * Result: one contribution per row whose type and nature both resolve; others are dropped rather
     *         than guessed at, the rule every mapper in this module follows.
     * Input:  [rows]; [overrides]. Output: the contributions.
     * Changelog: 2026-09-02 — Extracted for issue 7.2.
     */
    fun contributionsOf(
        rows: List<NatureCandidateRow>,
        overrides: Map<String, List<MerchantNatureOverrideRow>>,
    ): List<NatureContribution> =
        rows.mapNotNull { row ->
            val type = TransactionType.fromStored(row.type) ?: return@mapNotNull null
            val nature = row.resolvedNature(overrides) ?: return@mapNotNull null
            NatureContribution(type = type, amount = Money(row.amountMinor), nature = nature)
        }

    /**
     * What one row's money became. Result: the nature, or `null` for a type this build does not know.
     * Input:  [row]; [overrides]. Output: `CategoryNature?`. Changelog: 2026-12-28 — ADR-0094.
     */
    fun natureOf(
        row: NatureCandidateRow,
        overrides: Map<String, List<MerchantNatureOverrideRow>>,
    ): CategoryNature? = row.resolvedNature(overrides)

    /**
     * The nature of one row inside the monthly fold.
     * Why:    the same precedence [natureOf] applies — a stored override first, the decision order
     *         otherwise — expressed once so the dashboard's totals and the detail sheet's label can
     *         never disagree about a transaction.
     * Result: the nature, or `null` when the row's type is one this build does not recognise, which
     *         is dropped rather than guessed at (the rule every mapper in this module follows).
     * Input:  the receiver; [overrides] — the profile's merchant overrides, by normalised merchant.
     * Output: `CategoryNature?`.
     * Changelog: 2026-08-10 — Created for issue 4.3.
     */
    private fun NatureCandidateRow.resolvedNature(
        overrides: Map<String, List<MerchantNatureOverrideRow>>,
    ): CategoryNature? {
        val stored = overrideNature?.let { CategoryNature.fromStored(it) }
        val input =
            if (stored != null) {
                null
            } else {
                natureInputOf(
                    row = this,
                    history = overrides[normaliseMerchant(merchant.orEmpty())].orEmpty().toHistory(),
                    median = null,
                )
            }
        return stored ?: input?.let { (natureEngine.classify(it) as? Ok)?.value?.nature }
    }

    /**
     * Builds a [NatureInput] from a row and the two things a query had to supply.
     * Why:    the one place the stored strings become typed values, so an unrecognised account type
     *         or transaction type is dropped in a single place rather than defaulting differently in
     *         two — an old build reading a newer database classifies fewer rows, never wrong ones.
     * Result: the input, or `null` when the row cannot be typed.
     * Input:  [row]; [history]; [median]. Output: `NatureInput?`.
     * Changelog: 2026-08-10 — Created for issue 4.3.
     */
    fun natureInputOf(
        row: NatureCandidateRow,
        history: List<NatureHistoryRow>,
        median: Money?,
    ): NatureInput? {
        val accountType = AccountType.fromStored(row.accountType) ?: return null
        val type = TransactionType.fromStored(row.type) ?: return null
        return NatureInput(
            accountType = accountType,
            type = type,
            amount = Money(row.amountMinor),
            nowUtcMillis = clock.nowUtcMillis(),
            counterpartAccountType = row.counterpartAccountType?.let { AccountType.fromStored(it) },
            merchantHistory = history,
            categoryNature = row.categoryNature?.let { CategoryNature.fromStored(it) },
            categoryMedian = median,
        )
    }
}
