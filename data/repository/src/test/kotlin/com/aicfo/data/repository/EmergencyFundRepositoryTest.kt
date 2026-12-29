package com.aicfo.data.repository

import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.CoverState
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/**
 * The data half of the emergency fund — issue 7.2 (SRS §10.1, ARC-005).
 *
 * Why:  `EmergencyFundEngineTest`, the property test and the golden file already prove the
 *       arithmetic against fixtures, so repeating it here would assert nothing new. **What is
 *       unproven above SQLite is what this class owns** — the three judgements the repository makes
 *       before the engine sees anything, each of which fails while still returning a plausible
 *       number:
 *
 *       - **which months count.** Include the live month and every essentials figure is dragged down
 *         by however far into it the user happens to be; the target shrinks a little every day of
 *         the month and jumps back on the 1st.
 *       - **the median rather than the mean.** One annual insurance premium in six months lifts a
 *         mean by a sixth of the premium and a median by nothing. Both look like money.
 *       - **the fallback.** A day-one user must get the envelope, not a zero — a zero would size a
 *         ₹0 target and report a fully funded emergency fund to somebody with nothing saved.
 *       - **what counts as liquid.** A ₹10,00,000 mutual-fund holding is not an emergency fund, and
 *         counting it would tell a user with no savings at all that they are in surplus.
 * What: the median across months, the envelope fallback, the unknown case, the liquid filter, and
 *       the exclusion of the live month.
 * Result: the first runway figure in the app is proven against a real SQL engine.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *            2026-12-29 — The setup moved to [EmergencyFundRepositoryFixture]; the parts beside needs are
 *            tested in `EmergencyCoverRepositoryTest`.
 *
 * Unencrypted in-memory Room and the **real** engines rather than stubs, the reasoning
 * `GoalRepositoryTest` gives: the claim is that a runway reaches the screen, and a stub could not
 * make it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EmergencyFundRepositoryTest : EmergencyFundRepositoryFixture() {
    /**
     * Input:  three closed months of groceries — ₹30,000, ₹40,000 and one outlier month of
     *         ₹1,00,000 — with a steady ₹50,000 salary each month.
     * Output: essentials of **₹40,000, the median**, not ₹56,666.67, the mean.
     *
     * The assertion this class exists for. A mean would be defensible, would look like money, and
     * would size the target 42% too high off one month somebody replaced a fridge in.
     */
    @Test
    fun `essentials are the median of the closed months, so one unusual month does not size the target`() =
        runTest(dispatcher) {
            val bank = seedThreeMonths()

            val plan = plan()

            assertEquals(EssentialsBasis.OBSERVED_MEDIAN, plan.essentialsBasis)
            assertEquals("the median, not the ₹56,666.67 mean", Money(40_000_00L), plan.monthlyEssentials)
            // Steady salary: a cv of zero, so no volatility bump and M is the base six months.
            assertEquals(0, plan.incomeCvBps)
            assertEquals(6, plan.multiplierMonths)
            assertEquals(Money(2_40_000_00L), plan.target)
            // ₹2,00,000 opening − ₹1,70,000 of groceries + ₹1,50,000 of salary.
            assertEquals(Money(1_80_000_00L), plan.liquidFunds)
            assertEquals(listOf(bank.name), plan.liquidAccountNames)
            // 4.5 months of cover: above the urgent band, below the target.
            assertEquals(45_000, plan.runwayMonthsBps)
            assertEquals(EmergencyStatus.BUILDING, plan.status)
            assertEquals(Money(60_000_00L), plan.shortfall)
            assertEquals(Money(10_000_00L), plan.topUpMonthly)
        }

    /**
     * Input:  the same three months, plus a fourth month of groceries inside the **live** month.
     * Output: the same essentials as above — the live month changed nothing.
     *
     * A live month is partly unspent by definition. Counting it would make the target drift down
     * through every month and jump back on the 1st, which is the kind of wrong nobody reports as a
     * bug because each individual reading looks reasonable.
     */
    @Test
    fun `the live month is excluded from the history`() =
        runTest(dispatcher) {
            seedThreeMonths()
            // Two days into the app's "today" of 2026-09-14, and far larger than any closed month.
            expense(bankId(), Money(-3_00_000_00L), LocalDate.parse("2026-09-02"))

            val plan = plan()

            assertEquals(Money(40_000_00L), plan.monthlyEssentials)
            assertEquals(EssentialsBasis.OBSERVED_MEDIAN, plan.essentialsBasis)
        }

    /**
     * Input:  a declared needs envelope and only **two** months of history.
     * Output: the envelope, labelled `DECLARED_ENVELOPE`.
     *
     * `min_months_observed` is three. Two months is not a habit, and taking a median of two would
     * hand a target the same confidence as one built from six.
     */
    @Test
    fun `too little history falls back to the envelope the user declared at onboarding`() =
        runTest(dispatcher) {
            val bank = newBank()
            expense(bank.id, Money(-30_000_00L), LocalDate.parse("2026-07-10"))
            expense(bank.id, Money(-40_000_00L), LocalDate.parse("2026-08-10"))
            seedEnvelopes()

            val plan = plan()

            assertEquals(EssentialsBasis.DECLARED_ENVELOPE, plan.essentialsBasis)
            assertEquals(Money(50_000_00L), plan.monthlyEssentials)
            assertEquals(Money(3_00_000_00L), plan.target)
            assertEquals(
                "two months cannot say what is usual, and ₹0 would be a claim (ADR-0094)",
                listOf(CoverState.NOT_MEASURED, CoverState.NOT_MEASURED),
                plan.lines.takeLast(2).map { it.state },
            )
        }

    /**
     * Input:  no history and no envelope.
     * Output: `UNKNOWN`, a null essentials and a null runway — **not a zero target**.
     *
     * A zero target is the dangerous answer: `liquidFunds >= target` would be true for a user with
     * nothing saved at all, and the screen would congratulate them.
     */
    @Test
    fun `a fresh profile reports unknown rather than a zero target`() =
        runTest(dispatcher) {
            newBank()

            val plan = plan()

            assertEquals(EmergencyStatus.UNKNOWN, plan.status)
            assertNull(plan.monthlyEssentials)
            assertNull(plan.runwayMonthsBps)
            assertEquals(EssentialsBasis.NONE, plan.essentialsBasis)
            assertEquals(Money.ZERO, plan.target)
            assertTrue("an unanswered question must not read as a funded fund", !plan.isFunded)
        }

    /**
     * Input:  a bank account, a cash wallet, a large investment account and an empty second bank.
     * Output: only the bank and the cash count, and only they are named as evidence.
     *
     * §10.1 would also count a breakable FD and a liquid mutual fund, through a per-account
     * liquidity tier this schema does not have. Rather than guess one from `AccountType` — which
     * would decide for every user at once that every FD is breakable, or that none is — the
     * investment account is left out and the omission is visible in the names (ADR-0034).
     */
    @Test
    fun `only bank and cash accounts with a positive balance count as liquid`() =
        runTest(dispatcher) {
            val bank = newBank()
            val wallet = newAccount(AccountType.CASH, "Cash Wallet", Money(5_000_00L))
            newAccount(AccountType.INVESTMENT, "Groww portfolio", Money(10_00_000_00L))
            newAccount(AccountType.BANK, "Dormant savings", Money.ZERO)
            seedEnvelopes()

            val plan = plan()

            // In `observeAccounts`' own order, not this test's — the evidence list is rendered as
            // given, so its order has to be the repository's and stay stable (P-08).
            assertEquals(
                "a mutual-fund holding is not an emergency fund, and an empty account is not liquidity",
                listOf(wallet.name, bank.name),
                plan.liquidAccountNames,
            )
            assertEquals(Money(2_05_000_00L), plan.liquidFunds)
        }

    /**
     * Input:  a lumpy salary across the same three months.
     * Output: a non-zero cv and a **larger** multiplier than the steady case above.
     *
     * The one term that makes M personal, proven end to end rather than only against fixtures: the
     * income series has to survive the ledger, the `INCOME` filter and the month grouping to get
     * here at all.
     */
    @Test
    fun `a lumpy income raises the multiplier through the real ledger`() =
        runTest(dispatcher) {
            val bank = newBank()
            listOf("2026-06", "2026-07", "2026-08").forEachIndexed { index, month ->
                expense(bank.id, Money(-40_000_00L), LocalDate.parse("$month-10"))
                income(bank.id, LUMPY_SALARIES[index], LocalDate.parse("$month-01"))
            }

            val plan = plan()

            assertTrue("a lumpy income read as steady: cv was ${plan.incomeCvBps}", (plan.incomeCvBps ?: 0) > 0)
            assertTrue("the volatility bump never reached M: ${plan.multiplierMonths}", plan.multiplierMonths > 6)
        }

    private companion object {
        /** ₹20,000 / ₹50,000 / ₹80,000 — the same mean as the steady case, a far wider spread. */
        val LUMPY_SALARIES = listOf(Money(20_000_00L), Money(50_000_00L), Money(80_000_00L))
    }
}
