package com.aicfo.domain.engines.emergencyfund

import com.aicfo.core.common.Ok
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * What one month of cover is made of, and trying a different one (`RULE-EMF-COVER`, ADR-0094).
 *
 * Why:  the failure to fear is a rupee counted twice: a rent that is both a bill and a need makes a
 *       target that is too large and looks reasonable. Each case fixes one way that could happen.
 * Changelog: 2026-12-28 — Created.
 */
class EmergencyCoverTest {
    private val engine = EmergencyFundEngineFactory.create()

    @Test
    fun `by default a month is needs plus bills, and wants and investments wait`() {
        val plan = assess()

        // 28,000 of other needs + 12,000 rent + 1,999 Claude + 259.96 Jio + 125 of a yearly plan.
        assertEquals(Money(42_383_96L), plan.monthlyEssentials)
        assertEquals(Money(42_383_96L * 6), plan.target)
        assertEquals(
            listOf(CoverState.COUNTED, CoverState.COUNTED, CoverState.LEFT_OUT, CoverState.LEFT_OUT),
            plan.lines.map { it.state },
        )
        assertTrue(EmergencyFundRules.COVER in plan.provenance.evidence)
    }

    @Test
    fun `a bill that is not monthly is spread over the year`() {
        val bills = assess().bills.associateBy { it.name }

        // ₹717.92 × 365 ÷ 84 = ₹3,119.53, and each figure is rounded once, from the charge.
        assertEquals(Money(1_500_00L), bills.getValue("Domain").yearly)
        assertEquals(Money(125_00L), bills.getValue("Domain").monthly)
        assertEquals(Money(3_119_53L), bills.getValue("Jio").yearly)
        assertEquals(Money(259_96L), bills.getValue("Jio").monthly)
        assertEquals("dearest first", "Rent", assess().bills.first().name)
    }

    @Test
    fun `leaving bills out puts their payments back into needs, so the rent never vanishes`() {
        val plan = assess(EmergencyCoverChoice(subscriptions = false))

        assertEquals(Money(40_500_00L), plan.monthlyEssentials)
        assertEquals(CoverState.LEFT_OUT, plan.line(CoverPart.SUBSCRIPTIONS).state)
        assertFalse("needs hold the bills again", plan.lines.countsBillsApart())
        assertTrue(assess().lines.countsBillsApart())
    }

    @Test
    fun `everything on counts each part once`() {
        val plan = assess(EmergencyCoverChoice(subscriptions = true, wants = true, investments = true))

        assertEquals(Money(42_383_96L + 6_000_00L + 10_000_00L), plan.monthlyEssentials)
        // With bills left out, wants include the Claude payment again.
        assertEquals(
            Money(40_500_00L + 7_999_00L),
            assess(EmergencyCoverChoice(subscriptions = false, wants = true)).monthlyEssentials,
        )
    }

    @Test
    fun `a needs figure estimated at setup takes no bills on top`() {
        val plan = assess(cover = COVER.copy(needsBesidesBills = null), basis = EssentialsBasis.DECLARED_ENVELOPE)

        assertEquals(Money(40_500_00L), plan.monthlyEssentials)
        assertEquals(CoverState.INSIDE_NEEDS, plan.line(CoverPart.SUBSCRIPTIONS).state)
    }

    @Test
    fun `wants not measured yet are unknown rather than nothing, and never added`() {
        val cover = COVER.copy(wants = null, wantsBesidesBills = null, investments = null)
        val plan = assess(EmergencyCoverChoice(wants = true, investments = true), cover = cover)

        listOf(CoverPart.WANTS, CoverPart.INVESTMENTS).forEach { part ->
            assertNull(plan.line(part).monthly)
            assertEquals(CoverState.NOT_MEASURED, plan.line(part).state)
        }
        assertEquals("the rest is still known", assess().monthlyEssentials, plan.monthlyEssentials)
    }

    @Test
    fun `with needs unknown the fund is unknown, however many bills there are`() {
        val plan = assess(needs = null, cover = COVER.copy(needsBesidesBills = null), basis = EssentialsBasis.NONE)

        assertNull(plan.monthlyEssentials)
        assertEquals(EmergencyStatus.UNKNOWN, plan.status)
        val tried = tryOut(plan)
        assertNull(tried.monthlyCover)
        assertNull("no date for a target nobody can size", tried.monthsToTarget)
    }

    @Test
    fun `without measurements the month is the needs figure, as before`() {
        val plan = assess(cover = null)

        assertEquals(Money(40_500_00L), plan.monthlyEssentials)
        assertEquals(listOf(CoverPart.NEEDS), plan.lines.map { it.part })
        assertFalse(EmergencyFundRules.COVER in plan.provenance.evidence)
    }

    @Test
    fun `trying the saved choice and months gives the saved target`() {
        val plan = assess()
        val tried = tryOut(plan, months = plan.multiplierMonths)

        assertEquals(plan.lines, tried.lines)
        assertEquals(plan.target, tried.target)
        assertEquals(plan.shortfall, tried.shortfall)
    }

    @Test
    fun `the set-aside slider moves in round steps and dates the finish`() {
        val plan = assess()
        val tried = tryOut(plan, months = 6, steps = 5)

        // Target ₹2,54,303.76 ÷ 60 is just over ₹4,238, so a step is ₹4,300.
        assertEquals(Money(21_500_00L), tried.setAside)
        // ₹1,54,303.76 short at ₹21,500 a month: seven full months are not enough.
        assertEquals(8, tried.monthsToTarget)
        assertEquals("2027-08-28", tried.fullOnIsoDate)
        val longer = tryOut(plan, months = 12, steps = 5)
        assertEquals("the step belongs to the saved fund", tried.setAside, longer.setAside)
    }

    @Test
    fun `nothing set aside never arrives, and a full fund is there already`() {
        assertNull(tryOut(assess(), steps = 0).monthsToTarget)
        assertNull(tryOut(assess(), steps = 0).fullOnIsoDate)

        val full = tryOut(assess(liquid = Money(9_00_000_00L)), steps = 0)
        assertEquals(0, full.monthsToTarget)
        assertEquals(Money.ZERO, full.shortfall)
    }

    @Test
    fun `months and steps outside the sliders are held to their ends`() {
        val plan = assess()
        val month = plan.monthlyEssentials!!

        assertEquals(month * 3, tryOut(plan, months = 1).target)
        assertEquals(month * 12, tryOut(plan, months = 40).target)
        assertEquals(tryOut(plan, steps = 20).setAside, tryOut(plan, steps = 99).setAside)
        assertEquals(Money.ZERO, tryOut(plan, steps = -1).setAside)
    }

    @Test
    fun `exact halves round to even`() {
        // 6 paise a year is half a paisa a month and rounds to 0; 18 paise is one and a half and rounds to 2.
        val bills = listOf(6L, 18L).map { CoverBill("b$it", Money(it), BillCycle.Months(12)) }
        val monthly = assess(cover = COVER.copy(bills = bills)).bills.associate { it.name to it.monthly.minor }

        assertEquals(mapOf("b6" to 0L, "b18" to 2L), monthly)
    }

    @Test
    fun `nonsense is refused`() {
        assertThrows(IllegalArgumentException::class.java) { BillCycle.Days(0) }
        assertThrows(IllegalArgumentException::class.java) { BillCycle.Months(0) }
        assertThrows(IllegalArgumentException::class.java) { CoverBill("x", Money(-1L), BillCycle.Months(1)) }
        assertThrows(IllegalArgumentException::class.java) { EmergencyFundRules(whatIfSteps = 0) }
        assertThrows(IllegalArgumentException::class.java) { EmergencyFundRules(daysPerYear = 0) }
    }

    private fun EmergencyFundPlan.line(part: CoverPart): CoverLine = lines.single { it.part == part }

    /** Runs the engine on the household below. Output: the plan. */
    private fun assess(
        choice: EmergencyCoverChoice = EmergencyCoverChoice(),
        needs: Money? = Money(40_500_00L),
        cover: EmergencyCover? = COVER,
        basis: EssentialsBasis = EssentialsBasis.OBSERVED_MEDIAN,
        liquid: Money = Money(1_00_000_00L),
    ): EmergencyFundPlan {
        val input =
            EmergencyFundInput(
                monthlyEssentials = needs,
                essentialsBasis = basis,
                liquidFunds = liquid,
                cover = cover,
                choice = choice,
                today = TODAY,
            )
        return (engine.assess(input) as Ok).value
    }

    /** Tries a change with the default parts. Output: the answer. */
    private fun tryOut(
        plan: EmergencyFundPlan,
        months: Int = 6,
        steps: Int = 0,
    ): EmergencyWhatIf =
        (engine.tryOut(EmergencyWhatIfInput(plan, EmergencyCoverChoice(), months, steps, TODAY)) as Ok).value

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 28)

        /** Rent, Claude, an 84-day recharge and a yearly domain; ₹10,000 a month invested. */
        val COVER =
            EmergencyCover(
                needsBesidesBills = Money(28_000_00L),
                bills =
                    listOf(
                        CoverBill("Claude", Money(1_999_00L), BillCycle.Months(1)),
                        CoverBill("Jio", Money(717_92L), BillCycle.Days(84)),
                        CoverBill("Rent", Money(12_000_00L), BillCycle.Months(1)),
                        CoverBill("Domain", Money(1_500_00L), BillCycle.Months(12)),
                    ),
                wants = Money(7_999_00L),
                wantsBesidesBills = Money(6_000_00L),
                investments = Money(10_000_00L),
            )
    }
}
