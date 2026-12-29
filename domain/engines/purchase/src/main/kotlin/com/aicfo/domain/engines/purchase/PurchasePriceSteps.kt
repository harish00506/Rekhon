package com.aicfo.domain.engines.purchase

import com.aicfo.core.model.Money

/**
 * The prices a "what if it cost…" slider can stop at (ADR-0094, §13).
 *
 * Why:  the slider hands back a step number, and turning a step into rupees is arithmetic, which
 *       belongs beside the engine that will judge the price and not in a screen (P-03). The steps are
 *       tenths of the price the user typed: the range of a control, not a financial threshold.
 * Result: `priceAt(₹45,000, 8)` is ₹36,000.00, and step 10 is the typed price to the paisa.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 */
object PurchasePriceSteps {
    /** The step that is the typed price itself. */
    const val TYPED = 10

    /** From a tenth of the typed price to twice it. */
    val RANGE = 1..2 * TYPED

    /** One step, in basis points of the typed price (MNY-002). */
    private const val STEP_BPS = 1_000

    /** Input: [typed] — the user's own price; [step] — held to [RANGE]. Output: the price, half-even. */
    fun priceAt(
        typed: Money,
        step: Int,
    ): Money = typed.percentOf(step.coerceIn(RANGE) * STEP_BPS)
}
