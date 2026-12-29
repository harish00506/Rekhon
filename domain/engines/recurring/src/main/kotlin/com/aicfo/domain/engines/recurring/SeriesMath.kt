package com.aicfo.domain.engines.recurring

import com.aicfo.core.model.Money
import kotlin.math.abs

/**
 * The lower of the two middle values, for an odd or even count alike.
 * Why:    a true median of an even-sized list averages the middle pair, and averaging introduces a
 *         division and therefore a rounding decision for no benefit here — the gap is a *classifier*
 *         input, not a total that has to reconcile. Picking one observed value keeps the detector
 *         free of rounding entirely.
 * Result: an element of the list. Input: the receiver — never empty. Output: [Long].
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — Moved here from `DefaultRecurringEngine`, shared with `CadenceClassifier`.
 */
internal fun List<Long>.lowerMedian(): Long = sorted()[(size - 1) / 2]

/**
 * The series' representative amount: the lower median **by magnitude**.
 *
 * Why:    the figure is one the user is asked to confirm, so it should be an amount they actually
 *         paid rather than an average nobody was charged (MNY-001). Ordered by magnitude so income
 *         and spending are held to the same tolerance band.
 * Result: an element of the list. Input: the receiver — never empty. Output: [Money].
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — Moved here from `DefaultRecurringEngine`.
 */
internal fun List<Money>.representativeAmount(): Money = sortedBy { abs(it.minor) }[(size - 1) / 2]

/**
 * Whether one amount is close enough to another.
 * Why:    cross-multiplication rather than a ratio, so there is no rounding and no floating point on
 *         a money path (MNY-001); `multiplyExact` fails loudly instead of wrapping into a false match.
 *         A zero reference means the amount must be exactly zero.
 * Result: `true` when `|this − reference| × 100 ≤ |reference| × tolerancePct`.
 * Input:  the receiver; [reference]; [tolerancePct] — a whole percent. Output: [Boolean].
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-20 — Moved here; also decides which price tier a recharge belongs to.
 */
internal fun Money.within(
    reference: Money,
    tolerancePct: Int,
): Boolean {
    val deviation = Math.multiplyExact(abs(minor - reference.minor), PCT_TOTAL)
    return deviation <= Math.multiplyExact(abs(reference.minor), tolerancePct.toLong())
}

/**
 * Whether the receiver reaches a share of another amount.
 * Why:    multiplied in `Long` rather than divided, so nothing is rounded (MNY-001).
 * Result: `true` from [pct] percent of [reference] upwards. Input: the receiver; [pct]; [reference].
 * Output: [Boolean]. Changelog: 2026-12-29 — Created for the salary match (ADR-0094).
 */
internal fun Money.isAtLeast(
    pct: Int,
    reference: Money,
): Boolean = Math.multiplyExact(minor, PCT_TOTAL) >= Math.multiplyExact(reference.minor, pct.toLong())

/** The whole of an amount, as the multiplier that turns a percent band into a comparison. */
private const val PCT_TOTAL = 100L
