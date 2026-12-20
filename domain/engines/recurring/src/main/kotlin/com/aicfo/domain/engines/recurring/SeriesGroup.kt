package com.aicfo.domain.engines.recurring

import kotlin.math.abs

/**
 * One payee's candidates, split into the groups a series is looked for in (2026-12-20).
 *
 * Why:    a single payee can carry several recurring costs. Jio sells a ₹299 plan for 28 days and a
 *         ₹719 plan for 84, and sells ₹19 data add-ons between them. One group per payee demanded
 *         every amount sit within 5% of one median, so a single add-on rejected the whole payee and
 *         nothing was proposed. Groups are now:
 *         - **one per plan the user tagged** — the user's word beats a price, so a plan whose price
 *           went up (₹239 → ₹299) stays one series;
 *         - **one per price tier** among untagged rows — sorted by size and broken wherever the next
 *           amount is outside [RecurringRules.amountTolerancePct] of the tier's first, and never
 *           mixing money in with money out.
 *         An add-on then forms a tier of its own, too irregular to be a series, and drops out.
 * Result: the groups, in a stable order (P-08): tagged plans by name, then tiers by size.
 * Input:  [candidates] — one payee's rows; [rules]. Output: the groups and whether each is tagged.
 * Changelog: 2026-12-20 — Created.
 */
internal fun seriesGroups(
    candidates: List<RecurringCandidate>,
    rules: RecurringRules,
): List<SeriesGroup> {
    val (tagged, untagged) = candidates.partition { !it.plan.isNullOrBlank() }
    val plans =
        tagged.groupBy { it.plan!!.trim().lowercase() }
            .toSortedMap()
            .values
            // The latest spelling of the plan, as the payee's latest spelling is shown (P-08: by date, then id).
            .map { rows -> SeriesGroup(rows, plan = rows.maxWith(LATEST).plan!!.trim()) }
    return plans + untagged.priceTiers(rules.amountTolerancePct).map { SeriesGroup(it, plan = null) }
}

/**
 * Rows a series is looked for in, and the plan they share.
 * Input: [rows]; [plan] — the tagged plan, or `null` for a price tier. Output: a value.
 * Changelog: 2026-12-20 — Created.
 */
internal data class SeriesGroup(
    val rows: List<RecurringCandidate>,
    val plan: String?,
)

/**
 * Splits rows into price tiers.
 * Why:    sorted by sign then magnitude (then id, for P-08), and cut wherever the next amount is not
 *         within the tolerance of the current tier's first, smallest amount. Anchoring on the first
 *         keeps a tier from creeping upward one 5% step at a time.
 * Result: the tiers, smallest first within each sign. Input: the receiver; [tolerancePct].
 * Output: the tiers.
 */
private fun List<RecurringCandidate>.priceTiers(tolerancePct: Int): List<List<RecurringCandidate>> {
    val sorted = sortedWith(compareBy({ it.amount.minor > 0 }, { abs(it.amount.minor) }, { it.transactionId }))
    val tiers = mutableListOf<MutableList<RecurringCandidate>>()
    sorted.forEach { row ->
        val tier = tiers.lastOrNull()
        if (tier != null && row.joins(tier.first(), tolerancePct)) tier += row else tiers += mutableListOf(row)
    }
    return tiers
}

/** Orders rows by booked day, then id, so "the latest" never depends on input order (P-08). */
private val LATEST = compareBy<RecurringCandidate>({ it.bookedOn }, { it.transactionId })

/**
 * Whether this row belongs to the tier anchored on [anchor].
 * Result: `true` for the same sign and an amount within the tolerance of the anchor's.
 * Input:  the receiver; [anchor] — the tier's first, smallest row; [tolerancePct]. Output: [Boolean].
 * Changelog: 2026-12-20 — Created.
 */
private fun RecurringCandidate.joins(
    anchor: RecurringCandidate,
    tolerancePct: Int,
): Boolean = (anchor.amount.minor > 0) == (amount.minor > 0) && amount.within(anchor.amount, tolerancePct)
