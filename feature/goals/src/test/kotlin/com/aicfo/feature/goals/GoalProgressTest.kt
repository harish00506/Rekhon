package com.aicfo.feature.goals

import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.goals.GoalProjection
import com.aicfo.domain.engines.goals.GoalStatus
import com.aicfo.domain.engines.goals.Horizon
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The goal progress track (Rekhon redesign; ADR-0083).
 *
 * Why:  the bar is drawn from engine figures; these pin it at empty, part, full, over-funded and a
 *       zero target, and the tone for each pace.
 * What: [fillFraction] and [tone] on [GoalProjection].
 * Result: every branch of both helpers is exercised.
 * Changelog: 2026-11-25 — Created.
 */
class GoalProgressTest {
    /** Input: [target], [saved] in paise, [onTrack]. Output: a projection with those figures. */
    private fun goal(
        target: Long,
        saved: Long,
        onTrack: Boolean = true,
    ) = GoalProjection(
        goalId = "g",
        name = "Trip",
        target = Money(target),
        targetDateIso = "2027-01-01",
        saved = Money(saved),
        remaining = Money(maxOf(0L, target - saved)),
        monthsRemaining = 12,
        requiredMonthly = Money.ZERO,
        plannedMonthly = Money.ZERO,
        shortfallMonthly = Money.ZERO,
        etaIsoDate = null,
        onTrack = onTrack,
        horizon = Horizon.SHORT,
        status = GoalStatus.entries.first(),
    )

    /** Input: nothing saved. Output: empty. */
    @Test
    fun `nothing saved is empty`() = assertEquals(0f, goal(1_00_000_00, 0).fillFraction(), 0f)

    /** Input: a quarter saved. Output: a quarter full. */
    @Test
    fun `a quarter saved`() = assertEquals(0.25f, goal(4_00_000_00, 1_00_000_00).fillFraction(), 1e-6f)

    /** Input: exactly the target. Output: full. */
    @Test
    fun `fully saved is full`() = assertEquals(1f, goal(1_00_000_00, 1_00_000_00).fillFraction(), 0f)

    /** Input: more than the target. Output: clamped full. */
    @Test
    fun `over funded is clamped`() = assertEquals(1f, goal(1_00_000_00, 2_00_000_00).fillFraction(), 0f)

    /** Input: a zero target. Output: drawn full rather than dividing by zero. */
    @Test
    fun `zero target is full`() = assertEquals(1f, goal(0, 0).fillFraction(), 0f)

    /** Input: each pace. Output: its tone. */
    @Test
    fun `pace tones`() {
        assertEquals(CfoTone.ACCENT, goal(100, 10, onTrack = true).tone())
        assertEquals(CfoTone.WARNING, goal(100, 10, onTrack = false).tone())
    }
}
