package com.aicfo.data.repository

import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.CoverState
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/**
 * What the emergency fund counts beside needs, over a real ledger (ADR-0094).
 *
 * Why:  the engine's tests start from a finished [com.aicfo.domain.engines.emergencyfund.EmergencyCover].
 *       Whether a payment is a bill's, and whose choice is being read, is decided on this side.
 * Changelog: 2026-12-29 — Moved out of `EmergencyFundRepositoryTest`; the demo's own choice added.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EmergencyCoverRepositoryTest : EmergencyFundRepositoryFixture() {
    /**
     * Input:  three months of groceries, Claude every month and one 84-day recharge, all paid from the
     *         ledger; both confirmed as recurring; and a monthly SIP confirmed too.
     * Output: a month of cover that holds the bills at their spread-out cost **once**, and no SIP.
     */
    @Test
    fun `confirmed bills are counted once, spread to a month, and a SIP is not a bill`() =
        runTest(dispatcher) {
            val bank = seedThreeMonths()
            listOf("2026-06-12", "2026-07-12", "2026-08-12").map(LocalDate::parse).forEach { day ->
                paid(bank.id, "Claude", 1_999_00L, day, "Subscriptions")
                paid(bank.id, "Groww SIP", 5_000_00L, day, "Investment")
            }
            paid(bank.id, "Jio", 720_00L, LocalDate.parse("2026-07-20"), "Groceries")
            confirmed("Claude", 1_999_00L, "monthly")
            confirmed("Groww SIP", 5_000_00L, "monthly")
            confirmed("Jio · 84 days", 720_00L, "every_84_days")

            val plan = plan()

            assertEquals(listOf("Claude", "Jio · 84 days"), plan.bills.map { it.name })
            // Needs were 30,000 / 40,720 / 1,00,000; without the recharge the middle month is 40,000.
            assertEquals(Money(40_720_00L), plan.needs)
            assertEquals(Money(40_000_00L), plan.lines.first().monthly)
            assertEquals(Money(1_999_00L + 260_71L), plan.lines[1].monthly)
            assertEquals(Money(42_259_71L), plan.monthlyEssentials)
        }

    /** Output: the saved choice moves the fund, and rent paid under last year's price is still rent. */
    @Test
    fun `the saved choice reaches the fund and an older, lower price still matches its bill`() =
        runTest(dispatcher) {
            val bank = seedThreeMonths()
            listOf("2026-06-01" to 10_000_00L, "2026-07-01" to 12_000_00L, "2026-08-01" to 12_000_00L)
                .forEach { (day, rent) -> paid(bank.id, "Landlord", rent, LocalDate.parse(day), "Groceries") }
            confirmed("Landlord", 12_000_00L, "monthly")

            assertEquals(Money(52_000_00L), plan().monthlyEssentials)

            emergencyFund.saveChoice(EmergencyCoverChoice(subscriptions = false)).expectOk()

            assertEquals("the whole needs median, rent included", Money(52_000_00L), plan().monthlyEssentials)
            assertEquals(EmergencyCoverChoice(subscriptions = false), plan().choice)
        }

    /** Output: ordinary shopping at a payee that also bills a subscription stays in the month. */
    @Test
    fun `a subscription does not swallow the shopping at the same payee`() =
        runTest(dispatcher) {
            val bank = newBank()
            listOf("2026-06-05", "2026-07-05", "2026-08-05").map(LocalDate::parse).forEach { day ->
                paid(bank.id, "Amazon", 299_00L, day, "Groceries")
                paid(bank.id, "Amazon", 8_000_00L, day.plusDays(3), "Groceries")
            }
            confirmed("Amazon", 299_00L, "monthly")

            val plan = plan()

            assertEquals(Money(8_000_00L), plan.lines.first().monthly)
            assertEquals(Money(8_299_00L), plan.monthlyEssentials)
        }

    /** Output: a what-if answers from the plan and saves nothing. */
    @Test
    fun `trying a change saves nothing`() =
        runTest(dispatcher) {
            seedThreeMonths()
            val plan = plan()

            val tried = emergencyFund.tryOut(plan, EmergencyCoverChoice(wants = true), 9, 0).expectOk()

            assertEquals(Money(40_000_00L * 9), tried.target)
            assertEquals(EmergencyCoverChoice(), plan().choice)
        }

    /** Output: a switch flipped in the demo moves the demo's fund only, and is gone when it ends (ADR-0006). */
    @Test
    fun `a choice made in the demo never reaches the real fund`() =
        runTest(dispatcher) {
            seedThreeMonths()
            val own = EmergencyCoverChoice(subscriptions = false)
            emergencyFund.saveChoice(own).expectOk()

            settings.setDemoModeActive(true).expectOk()
            assertEquals("the demo opens on the rule's defaults", EmergencyCoverChoice(), plan().choice)
            emergencyFund.saveChoice(EmergencyCoverChoice(wants = true)).expectOk()
            assertEquals(EmergencyCoverChoice(wants = true), plan().choice)
            settings.setDemoModeActive(false).expectOk()

            assertEquals(own, plan().choice)
        }

    /** Output: each switch changes its own part of what is stored, even when two move at once. */
    @Test
    fun `counting one part keeps the others`() =
        runTest(dispatcher) {
            seedThreeMonths()
            listOf(CoverPart.WANTS to true, CoverPart.INVESTMENTS to true, CoverPart.SUBSCRIPTIONS to false)
                .map { (part, counted) -> async { emergencyFund.countPart(part, counted).expectOk() } }
                .awaitAll()
            assertEquals(EmergencyCoverChoice(subscriptions = false, wants = true, investments = true), plan().choice)

            emergencyFund.countPart(CoverPart.WANTS, counted = false).expectOk()
            emergencyFund.countPart(CoverPart.NEEDS, counted = false).expectOk()
            assertEquals(EmergencyCoverChoice(subscriptions = false, investments = true), plan().choice)
        }

    /** Output: bills beside an estimate from income are listed, and not added on top of it. */
    @Test
    fun `an estimate from income lists the bills without adding them`() =
        runTest(dispatcher) {
            newBank()
            seedEnvelopes()
            confirmed("Claude", 1_999_00L, "monthly")

            val plan = plan()

            assertEquals(EssentialsBasis.DECLARED_ENVELOPE, plan.essentialsBasis)
            assertEquals(listOf("Claude"), plan.bills.map { it.name })
            assertEquals(CoverState.INSIDE_NEEDS, plan.lines[1].state)
            assertEquals(plan.needs, plan.monthlyEssentials)
        }
}
