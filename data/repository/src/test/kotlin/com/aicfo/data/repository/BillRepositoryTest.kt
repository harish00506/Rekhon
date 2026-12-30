package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus
import com.aicfo.domain.engines.nature.NatureEngineFactory
import com.aicfo.domain.engines.recurring.RecurringEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

/**
 * Bills over a real ledger: what comes out of a month, how many wait, and ending one (ADR-0094).
 * Why:  a bill taken out of a month it was not charged in shrinks the fund silently, and a stopped bill
 *       that lingers anywhere makes two screens disagree. Changelog: 2026-12-29 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BillRepositoryTest : EmergencyFundRepositoryFixture() {
    /** Output: Airtel's 84-day recharge and its broadband leave the roaming pack alone. */
    @Test
    fun `two bills at one payee do not swallow its other payments`() =
        runTest(dispatcher) {
            val bank = newBank()
            CLOSED_MONTHS.forEach { month ->
                paid(bank.id, "Airtel", 999_00L, LocalDate.parse("$month-05"), "Groceries")
                paid(bank.id, "Airtel", 500_00L, LocalDate.parse("$month-09"), "Groceries")
            }
            paid(bank.id, "Airtel", 859_00L, LocalDate.parse("2026-07-20"), "Groceries")
            confirmed("Airtel · Broadband", 999_00L, "monthly")
            confirmed("Airtel · 84 days", 859_00L, "every_84_days")

            val plan = plan()

            assertEquals(Money(500_00L), plan.lines.first().monthly)
            assertEquals(setOf("rule:Airtel · Broadband", "rule:Airtel · 84 days"), plan.bills.map { it.id }.toSet())
        }

    /** Output: Prime's yearly fee comes out of July only, so the groceries stay whole. */
    @Test
    fun `a yearly plan does not shrink the shopping at the same payee`() =
        runTest(dispatcher) {
            val bank = newBank()
            CLOSED_MONTHS.forEach { paid(bank.id, "Amazon", 8_000_00L, LocalDate.parse("$it-08"), "Groceries") }
            paid(bank.id, "Amazon", 1_499_00L, LocalDate.parse("2026-07-10"), "Groceries")
            confirmed("Amazon", 1_499_00L, "yearly")

            assertEquals(Money(8_000_00L), plan().lines.first().monthly)
        }

    /** Output: a weekly bill leaves with four payments or five, and the festival order stays. */
    @Test
    fun `a weekly bill takes out what was really charged`() =
        runTest(dispatcher) {
            val bank = newBank()
            generateSequence(LocalDate.parse("2026-06-01")) { it.plusWeeks(1) }
                .takeWhile { it <= LocalDate.parse("2026-08-31") }
                .forEach { paid(bank.id, "Dairy", 300_00L, it, "Groceries") }
            CLOSED_MONTHS.forEach { paid(bank.id, "Dairy", 1_000_00L, LocalDate.parse("$it-15"), "Groceries") }
            confirmed("Dairy", 300_00L, "weekly")

            assertEquals(Money(1_000_00L), plan().lines.first().monthly)
        }

    /** Output: only outgoing payments wait for an answer; a salary and a SIP do not. */
    @Test
    fun `the count is of unconfirmed bills only`() =
        runTest(dispatcher) {
            val bank = newBank()
            CLOSED_MONTHS.map { LocalDate.parse("$it-12") }.forEach { day ->
                paid(bank.id, "Netflix", 649_00L, day, "Subscriptions")
                paid(bank.id, "Groww SIP", 5_000_00L, day, "Investment")
                transactions.create(
                    TransactionDraft(
                        accountId = bank.id,
                        amount = Money(80_000_00L),
                        merchant = "Acme",
                        bookedOn = day,
                    ),
                ).expectOk()
            }
            assertEquals(3, recurring().observeSuggestions().first().size)
            assertEquals(1, bills().observeUnconfirmedCount().first())

            recurring().confirm(recurring().observeSuggestions().first().single { it.merchant == "Netflix" })

            assertEquals(0, bills().observeUnconfirmedCount().first())
        }

    /**
     * Output: after a price rise only the new rent is counted, before and after the user ends the old one
     *         (ADR-0097; both were counted until then).
     */
    @Test
    fun `a price rise, then stopping the old bill`() =
        runTest(dispatcher) {
            val bank = newBank()
            listOf("2026-03", "2026-04", "2026-05").forEach {
                paid(bank.id, "Landlord", 10_000_00L, LocalDate.parse("$it-05"), "Groceries")
            }
            CLOSED_MONTHS.forEach { paid(bank.id, "Landlord", 12_000_00L, LocalDate.parse("$it-05"), "Groceries") }
            recurring().observeSuggestions().first().forEach { recurring().confirm(it).expectOk() }
            assertEquals(listOf(Money(12_000_00L)), plan().bills.map { it.monthly })

            bills().stop(rules().single { it.amountMinor == -10_000_00L }.id).expectOk()

            assertEquals(listOf(Money(12_000_00L)), plan().bills.map { it.monthly })
            assertEquals(0, recurring().observeSuggestions().first().size)
            assertEquals(0, bills().observeUnconfirmedCount().first())
        }

    /** Output: a stopped bill leaves the fund, and undoing it gives back the same row and plan. */
    @Test
    fun `resume brings a stopped bill back exactly`() =
        runTest(dispatcher) {
            val bank = seedThreeMonths()
            CLOSED_MONTHS.forEach { paid(bank.id, "Gym", 2_000_00L, LocalDate.parse("$it-05"), "Groceries") }
            confirmed("Gym", 2_000_00L, "monthly")
            val rule = rules().single()
            val before = plan()

            bills().stop(rule.id).expectOk()
            assertEquals(emptyList<String>(), plan().bills.map { it.id })
            assertEquals("its payments are over too", Money(40_000_00L), plan().lines.first().monthly)

            bills().resume(rule.id).expectOk()
            assertEquals(rule, rules().single())
            assertEquals(before, plan())
        }

    /** Output: a stopped bill paid again is proposed again once, and then replaces the old one. */
    @Test
    fun `a bill paid again after the stop is proposed again`() =
        runTest(dispatcher) {
            val bank = newBank()
            CLOSED_MONTHS.forEach { paid(bank.id, "Netflix", 649_00L, LocalDate.parse("$it-12"), "Subscriptions") }
            recurring().confirm(recurring().observeSuggestions().first().single()).expectOk()
            val old = rules().single().id
            bills().stop(old).expectOk()
            assertEquals(
                listOf(StoppedBill(old, "Netflix", Money(649_00L), "2026-09-14")),
                bills().observeStopped().first(),
            )

            clock.setTo(Instant.parse("2027-01-20T06:00:00Z").toEpochMilli())
            paid(bank.id, "Netflix", 655_00L, LocalDate.parse("2026-12-12"), "Subscriptions")
            assertEquals("one payment is not a pattern", 0, bills().observeUnconfirmedCount().first())
            paid(bank.id, "Netflix", 655_00L, LocalDate.parse("2027-01-12"), "Subscriptions")

            val again = recurring().observeSuggestions().first().single()
            assertEquals(Money(-655_00L), again.medianAmount)
            recurring().confirm(again).expectOk()

            assertEquals("replaced by the new one", emptyList<StoppedBill>(), bills().observeStopped().first())
            assertEquals(Err(AppError.NotFound), bills().resume(old))
        }

    /** Output: rent that is still paid after the stop is a need again. */
    @Test
    fun `payments after the stop count in the fund`() =
        runTest(dispatcher) {
            val bank = newBank()
            listOf("2026-07", "2026-08").forEach {
                paid(bank.id, "Shop", 20_000_00L, LocalDate.parse("$it-08"), "Groceries")
                paid(bank.id, "Landlord", 12_000_00L, LocalDate.parse("$it-05"), "Groceries")
            }
            confirmed("Landlord", 12_000_00L, "monthly")
            bills().stop("rule:Landlord").expectOk()

            clock.setTo(Instant.parse("2026-12-14T06:00:00Z").toEpochMilli())
            listOf("2026-09", "2026-10", "2026-11").forEach {
                paid(bank.id, "Shop", 20_000_00L, LocalDate.parse("$it-08"), "Groceries")
                paid(bank.id, "Landlord", 12_000_00L, LocalDate.parse("$it-20"), "Groceries")
            }

            // 20,000 twice, then 32,000 three times.
            assertEquals(Money(32_000_00L), plan().needs)
        }

    /** Output: with bills switched off, a stopped bill leaves needs just the same (review F3). */
    @Test
    fun `a stopped bill leaves needs with bills switched off too`() =
        runTest(dispatcher) {
            val bank = seedThreeMonths()
            CLOSED_MONTHS.forEach { paid(bank.id, "Gym", 2_000_00L, LocalDate.parse("$it-05"), "Groceries") }
            confirmed("Gym", 2_000_00L, "monthly")
            emergencyFund.saveChoice(EmergencyCoverChoice(subscriptions = false)).expectOk()
            assertEquals(Money(42_000_00L), plan().monthlyEssentials)

            bills().stop("rule:Gym").expectOk()

            assertEquals(Money(40_000_00L), plan().monthlyEssentials)
            assertEquals(Money(40_000_00L), plan().needs)
        }

    /** Output: when the ended bill was the only need on record, the fund is unknown, not ₹0. */
    @Test
    fun `stopping the only need never sizes a fund of zero`() =
        runTest(dispatcher) {
            val bank = newBank()
            CLOSED_MONTHS.forEach { paid(bank.id, "Landlord", 12_000_00L, LocalDate.parse("$it-05"), "Groceries") }
            confirmed("Landlord", 12_000_00L, "monthly")

            bills().stop("rule:Landlord").expectOk()

            assertEquals(EmergencyStatus.UNKNOWN, plan().status)
        }

    /** Output: a recharge paid beside the broadband is not the broadband's older price (review C-D5). */
    @Test
    fun `a smaller payment beside the bill is not its older price`() =
        runTest(dispatcher) {
            val bank = newBank()
            listOf("2026-03", "2026-04", "2026-05", "2026-06", "2026-07", "2026-08").forEach {
                paid(bank.id, "Shop", 10_000_00L, LocalDate.parse("$it-08"), "Groceries")
                paid(bank.id, "Airtel", 500_00L, LocalDate.parse("$it-10"), "Groceries")
            }
            listOf("2026-07", "2026-08").forEach {
                paid(bank.id, "Airtel", 999_00L, LocalDate.parse("$it-15"), "Groceries")
            }
            confirmed("Airtel", 999_00L, "monthly")

            assertEquals(Money(10_500_00L), plan().lines.first().monthly)
        }

    /** Output: newest stop first, this profile only. */
    @Test
    fun `stopped bills are listed newest first`() =
        runTest(dispatcher) {
            confirmed("Gym", 2_000_00L, "monthly")
            confirmed("Spa", 3_000_00L, "monthly")
            bills().stop("rule:Gym").expectOk()
            clock.setTo(Instant.parse("2026-09-16T06:00:00Z").toEpochMilli())
            bills().stop("rule:Spa").expectOk()

            assertEquals(listOf("Spa", "Gym"), bills().observeStopped().first().map { it.name })
            activeProfileId.value = "demo"
            assertEquals(emptyList<StoppedBill>(), bills().observeStopped().first())
        }

    /** Output: nothing but a live, confirmed bill of this profile can be stopped. */
    @Test
    fun `what is not a bill cannot be stopped or resumed`() =
        runTest(dispatcher) {
            seedEnvelopes()
            confirmed("Gym", 2_000_00L, "monthly")
            val gym = rules().single { it.name == "Gym" }
            val others =
                listOf(
                    gym.copy(id = "theirs", profileId = "demo"),
                    gym.copy(id = "guess", isConfirmed = false),
                    gym.copy(id = "salary", amountMinor = 50_000_00L),
                )
            database.recurringRuleDao().upsertAll(others)
            val quickSetupRules = rules().filter { it.seedKind != null }
            assertEquals("quick setup's own rows are not bills", listOf("Gym"), plan().bills.map { it.name })

            (others + quickSetupRules).map { it.id }.plus("nothing").forEach { id ->
                assertEquals(id, Err(AppError.NotFound), bills().stop(id))
            }
            assertEquals(Err(AppError.NotFound), bills().resume(gym.id))
            bills().stop(gym.id).expectOk()
            assertEquals("already stopped", Err(AppError.NotFound), bills().stop(gym.id))
        }

    /** Result: the repository under test. Output: [BillRepository]. */
    private fun bills(): BillRepository =
        BillRepositoryFactory.create(
            database,
            recurring(),
            NatureEngineFactory.create(),
            clock,
            TestDispatchers(dispatcher),
            activeProfileId,
        )

    /** Result: the proposals over the same database. Output: [RecurringRepository]. */
    private fun recurring(): RecurringRepository =
        RepositoryFactory.recurring(
            database,
            RecurringEngineFactory.create(),
            clock,
            TestDispatchers(dispatcher),
            activeProfileId,
        )

    /** Result: the live rules. Output: the rows. */
    private suspend fun rules(): List<RecurringRuleEntity> =
        database.recurringRuleDao().observeForProfile(REAL_PROFILE).first()

    private companion object {
        /** The three months before the fixture's September. */
        val CLOSED_MONTHS = listOf("2026-06", "2026-07", "2026-08")
    }
}
