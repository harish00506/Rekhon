package com.aicfo.feature.budgets

import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.budget.BudgetAlertBand
import com.aicfo.domain.engines.budget.BudgetStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The budget card's progress track (Rekhon redesign; ADR-0083).
 *
 * Why:  the track is drawn from engine figures; these pin the proportion at its boundaries — empty,
 *       half, exactly full, overspent, a carried-over balance, and a zero budget — and the tone for
 *       each alert band, so a regression shows here rather than as a bar that lies.
 * What: [fillFraction] and [tone].
 * Result: every branch of both helpers is exercised.
 * Changelog: 2026-11-25 — Created.
 */
class BudgetProgressTest {
    /** Input: [budgeted], [spent], [carried] in paise. Output: a status with those figures. */
    private fun status(
        budgeted: Long,
        spent: Long,
        carried: Long = 0L,
    ) = BudgetStatus(
        budgeted = Money(budgeted),
        carriedOver = Money(carried),
        spent = Money(spent),
        remaining = Money(budgeted - spent),
        safePaceToDate = Money.ZERO,
        projectedEndOfMonth = null,
        provenance =
            EngineProvenance(
                engineId = "t",
                engineVersion = "1",
                computedAtUtcMillis = 0L,
                evidence = listOf(RuleCitation("RULE-BUD-PACE", "1.0")),
            ),
    )

    /** Input: nothing spent. Output: an empty track. */
    @Test
    fun `nothing spent is empty`() = assertEquals(0f, status(10_000_00, 0).fillFraction(), 0f)

    /** Input: half spent. Output: half full. */
    @Test
    fun `half spent is half full`() = assertEquals(0.5f, status(10_000_00, 5_000_00).fillFraction(), 1e-6f)

    /** Input: exactly the budget. Output: full. */
    @Test
    fun `exactly spent is full`() = assertEquals(1f, status(10_000_00, 10_000_00).fillFraction(), 0f)

    /** Input: overspent. Output: clamped at full — the label says by how much. */
    @Test
    fun `overspent is clamped full`() = assertEquals(1f, status(10_000_00, 15_000_00).fillFraction(), 0f)

    /** Input: 10,000 of which 5,000 was carried over. Output: counted once, not as 15,000. */
    @Test
    fun `carry over counts as available`() =
        assertEquals(0.5f, status(10_000_00, 5_000_00, carried = 5_000_00).fillFraction(), 1e-6f)

    /** Input: a zero budget with and without spending. Output: full and empty. */
    @Test
    fun `zero budget`() {
        assertEquals(1f, status(0, 1_00).fillFraction(), 0f)
        assertEquals(0f, status(0, 0).fillFraction(), 0f)
    }

    /** Input: each band. Output: its tone. */
    @Test
    fun `band tones`() {
        assertEquals(CfoTone.NEGATIVE, BudgetAlertBand.EXCEEDED.tone())
        assertEquals(CfoTone.WARNING, BudgetAlertBand.WARN.tone())
        assertEquals(CfoTone.ACCENT, (null as BudgetAlertBand?).tone())
    }
}
