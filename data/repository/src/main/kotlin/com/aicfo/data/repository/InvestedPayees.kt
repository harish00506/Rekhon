package com.aicfo.data.repository

import com.aicfo.core.database.dao.MerchantNatureOverrideRow
import com.aicfo.core.database.dao.NatureCandidateRow
import com.aicfo.core.model.CategoryNature

/** Natures that are money kept rather than spent. */
private val INVESTED = setOf(CategoryNature.INVEST, CategoryNature.ASSET)

/**
 * The payees most of whose money became an investment or an asset (ADR-0094).
 * Why:    a confirmed monthly SIP is a recurring rule too, but it is an investment, which has its own
 *         part of the emergency fund and starts switched off. It is not a bill, and not one waiting for
 *         an answer either.
 * Result: payee keys. Input: the receiver — the ledger's classifier; [rows] — up to two years;
 *         [overrides] — the user's natures by merchant. Output: `Set<String>`.
 * Changelog: 2026-12-29 — Moved from `CoverLedgerSource`, so the bill count uses it too.
 */
internal fun LedgerNature.investedPayees(
    rows: List<NatureCandidateRow>,
    overrides: Map<String, List<MerchantNatureOverrideRow>>,
): Set<String> =
    rows.filter { it.amountMinor < 0L && merchantKey(it.merchant) != null }
        .groupBy { merchantKey(it.merchant).orEmpty() }
        .filterValues { paid ->
            val byNature =
                paid.groupBy { natureOf(it, overrides) }.mapValues { (_, same) -> same.sumOf { -it.amountMinor } }
            byNature.maxByOrNull { it.value }?.key in INVESTED
        }.keys
