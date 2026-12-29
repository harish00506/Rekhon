package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.budget.BudgetStatus
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.emergencyfund.BillCycle
import com.aicfo.domain.engines.emergencyfund.BillTotals
import com.aicfo.domain.engines.emergencyfund.CoverBill
import com.aicfo.domain.engines.emergencyfund.EmergencyCover
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngineFactory
import com.aicfo.domain.engines.emergencyfund.EmergencyFundInput
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EmergencyWhatIf
import com.aicfo.domain.engines.emergencyfund.EmergencyWhatIfInput
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import com.aicfo.domain.engines.emergencyfund.MonthlyBill
import com.aicfo.domain.engines.emergencyfund.totals
import com.aicfo.domain.engines.purchase.Alternatives
import com.aicfo.domain.engines.purchase.ImpactStrip
import com.aicfo.domain.engines.purchase.PurchaseRequest
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Verdict
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent
import com.aicfo.domain.engines.safetospend.SafeToSpendLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.LocalDate

/**
 * The interactive cards under a chat answer (ADR-0094; P-03, P-07).
 *
 * Why:  three promises are worth breaking the build over: a card's figures are the engine's, moving a
 *       control saves nothing, and only the save button writes. The emergency fund runs on the real
 *       engine, so the figures below are claims about the app and not about a fake.
 * Changelog: 2026-12-28 — Created.
 */
class ChatCardRepositoryTest {
    private val fund = FakeFund()
    private val advisor = FakeAdvisor()
    private val payday = FakePayday()
    private val bills = FakeBills()
    private var budgetRows: List<CategoryBudget> = emptyList()
    private var safeToSpend: Flow<SafeToSpend?> = flowOf(null)

    @Test
    fun `the fund card opens on the saved fund`() =
        runTest {
            val card = cardFor(ToolName.GET_EMERGENCY_FUND) as ChatCard.EmergencyFund

            assertEquals(fund.plan().target, card.answer.target)
            assertEquals(fund.plan().multiplierMonths, card.months)
            assertFalse(card.hasChanges)
        }

    @Test
    fun `a moved control is answered by the engine and saves nothing`() =
        runTest {
            val opened = cardFor(ToolName.GET_EMERGENCY_FUND)
            val moved =
                opened
                    .moved(ChatCardChange.CoverMonths(3))
                    .moved(ChatCardChange.CoverParts(EmergencyCoverChoice(wants = true)))
                    .moved(ChatCardChange.SetAside(20))

            val card = repository().answered(moved).expectOk() as ChatCard.EmergencyFund

            // 40,000 of needs + 1,999 + 5,000 of wants, for three months.
            assertEquals(Money(46_999_00L * 3), card.answer.target)
            assertTrue(card.answer.setAside > Money.ZERO)
            assertTrue(card.hasChanges)
            assertEquals(EmergencyCoverChoice(), fund.choice)
        }

    @Test
    fun `saving the fund card stores the parts and measures against the new fund`() =
        runTest {
            val choice = EmergencyCoverChoice(subscriptions = false)
            val moved = cardFor(ToolName.GET_EMERGENCY_FUND).moved(ChatCardChange.CoverParts(choice))

            val saved = repository().save(moved).expectOk() as ChatCard.EmergencyFund

            assertEquals(choice, fund.choice)
            assertEquals(choice, saved.plan.choice)
            assertFalse(saved.hasChanges)
        }

    @Test
    fun `a save changes only the switch this card moved, not a choice made on another screen`() =
        runTest {
            val opened = cardFor(ToolName.GET_EMERGENCY_FUND)
            fund.choice = EmergencyCoverChoice(investments = true)

            repository().save(opened.moved(ChatCardChange.CoverParts(EmergencyCoverChoice(wants = true)))).expectOk()

            assertEquals(EmergencyCoverChoice(wants = true, investments = true), fund.choice)
        }

    @Test
    fun `an open fund card follows the stored fund and keeps what was moved`() =
        runTest {
            val opened =
                cardFor(ToolName.GET_EMERGENCY_FUND)
                    .moved(ChatCardChange.CoverMonths(3))
                    .moved(ChatCardChange.CoverParts(EmergencyCoverChoice(wants = true)))
            fund.choice = EmergencyCoverChoice(subscriptions = false)

            val card = opened.withSaved(ChatCardSaved.Fund(fund.plan(), 0)) as ChatCard.EmergencyFund

            assertEquals(fund.plan(), card.plan)
            assertEquals(EmergencyCoverChoice(subscriptions = false, wants = true), card.choice)
            assertEquals(3, card.months)
        }

    @Test
    fun `the same fund worked out a second later is no change`() =
        runTest {
            val opened = cardFor(ToolName.GET_EMERGENCY_FUND)
            val plan = fund.plan()
            val later = plan.copy(provenance = plan.provenance.copy(computedAtUtcMillis = 1_000L))

            assertSame(opened, opened.withSaved(ChatCardSaved.Fund(later, 0)))
            assertSame(opened, opened.withSaved(ChatCardSaved.Salary(PaydayStatus())))
        }

    @Test
    fun `a fund that can no longer be sized leaves the open card alone`() =
        runTest {
            val opened = cardFor(ToolName.GET_EMERGENCY_FUND)
            fund.needs = null
            fund.cover = EmergencyCover()

            assertSame(opened, opened.withSaved(ChatCardSaved.Fund(fund.plan(), 0)))
        }

    @Test
    fun `an open payday card follows a payday set elsewhere, unless one was picked here`() =
        runTest {
            val opened = cardFor(ToolName.GET_PAYDAY) as ChatCard.PaydayPick
            val stored = PaydayStatus(hasSalary = true, payday = Payday.DayOfMonth(5), nextIsoDate = "2027-01-05")

            val followed = opened.withSaved(ChatCardSaved.Salary(stored)) as ChatCard.PaydayPick
            val picked = opened.moved(ChatCardChange.PickPayday(Payday.LastWorkingDay))
            val kept = picked.withSaved(ChatCardSaved.Salary(stored)) as ChatCard.PaydayPick

            assertEquals(Payday.DayOfMonth(5), followed.chosen)
            assertFalse(followed.hasChanges)
            assertEquals(Payday.LastWorkingDay, kept.chosen)
            assertEquals(stored, kept.status)
        }

    @Test
    fun `an open bills card drops a bill that is gone and counts the ones still waiting`() =
        runTest {
            val opened = cardFor(ToolName.GET_SUBSCRIPTIONS).moved(ChatCardChange.StopBill("Claude", true))
            fund.cover = fund.cover.copy(bills = listOf(CoverBill("Gym", Money(500_00L), BillCycle.Months(1))))

            val card = opened.withSaved(ChatCardSaved.Fund(fund.plan(), 2)) as ChatCard.Bills

            assertEquals(listOf("Gym"), card.bills.map { it.name })
            assertTrue(card.stopped.isEmpty())
            assertEquals(Money(500_00L), card.total.monthly)
            assertEquals(2, card.unconfirmed)
        }

    @Test
    fun `what is stored is told as the fund with its waiting bills, and the payday`() =
        runTest {
            bills.unconfirmed.value = 4

            val stored = repository().observeSaved().take(2).toList()

            assertTrue(ChatCardSaved.Fund(fund.plan(), 4) in stored)
            assertTrue(ChatCardSaved.Salary(payday.status) in stored)
        }

    @Test
    fun `two bills with one name are stopped one at a time`() =
        runTest {
            val month = MonthlyBill("Jio", Money(299_00L), Money(3_588_00L), id = "a")
            val quarter = MonthlyBill("Jio", Money(100_00L), Money(1_200_00L), id = "b")
            val both = listOf(month, quarter)
            val card = ChatCard.Bills(both, emptySet(), both.totals(), emptyList<MonthlyBill>().totals())

            val stopped = repository().answered(card.moved(ChatCardChange.StopBill("b", true))).expectOk()

            assertEquals(Money(100_00L), (stopped as ChatCard.Bills).saved.monthly)
        }

    @Test
    fun `the bills card says how many payments it leaves out`() =
        runTest {
            bills.unconfirmed.value = 2

            assertEquals(2, (cardFor(ToolName.GET_SUBSCRIPTIONS) as ChatCard.Bills).unconfirmed)
        }

    @Test
    fun `a failed save is an error, not a saved card`() =
        runTest {
            fund.failure = AppError.Storage("disk full")

            assertTrue(repository().save(cardFor(ToolName.GET_EMERGENCY_FUND)) is Err)
        }

    @Test
    fun `stopping bills adds up what they cost, and putting one back takes it off`() =
        runTest {
            val opened = cardFor(ToolName.GET_SUBSCRIPTIONS)
            assertEquals(BillTotals(Money(1_999_00L), Money(23_988_00L)), (opened as ChatCard.Bills).total)
            assertEquals(BillTotals(Money.ZERO, Money.ZERO), opened.saved)

            val stopped = repository().answered(opened.moved(ChatCardChange.StopBill("Claude", true))).expectOk()
            assertEquals(Money(23_988_00L), (stopped as ChatCard.Bills).saved.yearly)

            val back = repository().answered(stopped.moved(ChatCardChange.StopBill("Claude", false))).expectOk()
            assertEquals(Money.ZERO, (back as ChatCard.Bills).saved.yearly)
        }

    @Test
    fun `a fund that cannot be sized, and no bills, give no card`() =
        runTest {
            fund.needs = null
            fund.cover = EmergencyCover()

            assertTrue(cards(ToolName.GET_EMERGENCY_FUND).isEmpty())
            assertTrue(cards(ToolName.GET_SUBSCRIPTIONS).isEmpty())
        }

    @Test
    fun `another price is judged again without being kept`() =
        runTest {
            val opened = repository().cardsFor(listOf(purchase("4500000"))).single()

            val cheaper =
                repository().answered(
                    opened.moved(ChatCardChange.PriceStep(5)),
                ).expectOk() as ChatCard.Purchase

            assertEquals(Money(22_500_00L), cheaper.price)
            assertTrue(cheaper.isJudged)
            assertFalse(
                "a moved price has no verdict yet",
                (opened.moved(ChatCardChange.PriceStep(5)) as ChatCard.Purchase).isJudged,
            )
            assertEquals(listOf(Money(45_000_00L), Money(22_500_00L)), advisor.previewed.map { it.price })
            assertEquals("phone", advisor.previewed.last().item)
            assertEquals("a slider must not fill the history", 0, advisor.advised)
        }

    @Test
    fun `a purchase with no price, or one the advisor cannot judge, has no card`() =
        runTest {
            assertTrue(cards(ToolName.PURCHASE_CHECK).isEmpty())
            advisor.reply = Err(AppError.Storage("x"))
            assertTrue(repository().cardsFor(listOf(purchase("100"))).isEmpty())
        }

    @Test
    fun `a payday is picked, then saved by its own tap`() =
        runTest {
            val picked = cardFor(ToolName.GET_PAYDAY).moved(ChatCardChange.PickPayday(Payday.LastWorkingDay))
            assertTrue((picked as ChatCard.PaydayPick).hasChanges)
            assertEquals(null, payday.saved)

            val saved = repository().save(picked).expectOk() as ChatCard.PaydayPick

            assertEquals(Payday.LastWorkingDay, payday.saved)
            assertFalse(saved.hasChanges)
        }

    @Test
    fun `with no salary there is no payday card, and nothing picked is nothing to save`() =
        runTest {
            val unpicked = cardFor(ToolName.GET_PAYDAY)
            assertEquals(Err(AppError.Validation(ChatCardRepository.NOTHING_TO_SAVE)), repository().save(unpicked))

            payday.status = PaydayStatus()
            assertTrue(cards(ToolName.GET_PAYDAY).isEmpty())
        }

    @Test
    fun `budgets come tightest first, without the categories that have none`() =
        runTest {
            budgetRows = listOf(row("roomy", 9_000_00L), row(null, -5L), row("over", -200_00L))

            val card = cardFor(ToolName.GET_BUDGET_STATUS) as ChatCard.Budgets

            assertEquals(listOf("over", "roomy"), card.rows.map { it.id })
            assertEquals(card, repository().answered(card).expectOk())
            assertTrue(repository().save(card) is Err)
        }

    @Test
    fun `the safe-to-spend card is the engine's own breakdown`() =
        runTest {
            val figure =
                SafeToSpend(
                    Money(5_00L),
                    listOf(SafeToSpendLine(SafeToSpendComponent.INCOME, Money(5_00L))),
                    provenance(),
                )
            safeToSpend = flowOf(figure)

            assertEquals(ChatCard.SafeToSpendWorking(figure), cardFor(ToolName.GET_BALANCE))
        }

    @Test
    fun `a failed read loses its own card and no other`() =
        runTest {
            safeToSpend = flow { throw java.io.IOException("closed") }

            val cards =
                repository().cardsFor(listOf(ToolCall(ToolName.GET_BALANCE), ToolCall(ToolName.GET_SUBSCRIPTIONS)))

            assertTrue(cards.single() is ChatCard.Bills)
        }

    @Test
    fun `a change meant for another card leaves this one alone`() =
        runTest {
            val stop = ChatCardChange.StopBill("Claude", true)
            listOf(ToolName.GET_EMERGENCY_FUND, ToolName.GET_PAYDAY).forEach { tool ->
                val card = cardFor(tool)
                assertEquals(card, card.moved(stop))
            }
            val bills = cardFor(ToolName.GET_SUBSCRIPTIONS)
            assertEquals(bills, bills.moved(ChatCardChange.CoverMonths(4)))
        }

    @Test
    fun `a tool with nothing to interact with has no card`() =
        runTest { assertTrue(cards(ToolName.GET_GOALS).isEmpty()) }

    // --- fixtures ---------------------------------------------------------------------------------

    private suspend fun cards(tool: ToolName) = repository().cardsFor(listOf(ToolCall(tool)))

    private suspend fun cardFor(tool: ToolName) = cards(tool).single()

    private fun purchase(paise: String) =
        ToolCall(ToolName.PURCHASE_CHECK, mapOf(ToolCall.ITEM to "phone", ToolCall.PRICE to paise))

    private fun repository() =
        ChatCardFactory.create(
            emergencyFund = fund,
            safeToSpend = answering { safeToSpend },
            budgets = answering { flowOf(budgetRows) },
            advisor = advisor,
            payday = payday,
            bills = bills,
        )

    /** Result: a repository whose every read gives [answer]. */
    private inline fun <reified T> answering(crossinline answer: () -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, _, _ -> answer() } as T

    private fun row(
        id: String?,
        remaining: Long,
    ) = CategoryBudget(
        id = id,
        category = Category(id = "c-$id", name = "Food", nature = CategoryNature.NEED),
        status =
            BudgetStatus(
                budgeted = Money(10_000_00L),
                carriedOver = Money.ZERO,
                spent = Money(10_000_00L - remaining),
                remaining = Money(remaining),
                safePaceToDate = Money.ZERO,
                projectedEndOfMonth = null,
                provenance = provenance(),
            ),
        rolloverEnabled = false,
        source = "manual",
    )

    /** The real engine over a household the test can change. */
    private class FakeFund : EmergencyFundRepository {
        var needs: Money? = Money(41_999_00L)
        var cover =
            EmergencyCover(
                needsBesidesBills = Money(40_000_00L),
                bills = listOf(CoverBill("Claude", Money(1_999_00L), BillCycle.Months(1))),
                wants = Money(5_000_00L),
                wantsBesidesBills = Money(5_000_00L),
            )
        var choice = EmergencyCoverChoice()
        var failure: AppError? = null
        private val engine = EmergencyFundEngineFactory.create()
        private val today = LocalDate.parse("2026-12-28")

        fun plan(): EmergencyFundPlan =
            engine.assess(
                EmergencyFundInput(
                    monthlyEssentials = needs,
                    essentialsBasis = if (needs == null) EssentialsBasis.NONE else EssentialsBasis.OBSERVED_MEDIAN,
                    liquidFunds = Money(50_000_00L),
                    cover = cover,
                    choice = choice,
                    today = today,
                ),
            ).expectOk()

        override fun observeEmergencyFund(): Flow<EmergencyFundPlan> = flowOf(plan())

        override suspend fun saveChoice(choice: EmergencyCoverChoice): Result<Unit, AppError> =
            failure?.let { Err(it) } ?: Ok(Unit).also { this.choice = choice }

        override fun tryOut(
            plan: EmergencyFundPlan,
            choice: EmergencyCoverChoice,
            months: Int,
            setAsideSteps: Int,
        ): Result<EmergencyWhatIf, AppError> =
            engine.tryOut(EmergencyWhatIfInput(plan, choice, months, setAsideSteps, today))
    }

    private class FakePayday : PaydayRepository {
        var status = PaydayStatus(hasSalary = true)
        var saved: Payday? = null

        override fun observePayday(): Flow<PaydayStatus> = flowOf(status)

        override suspend fun setPayday(payday: Payday): Result<Unit, AppError> {
            saved = payday
            status = PaydayStatus(hasSalary = true, payday = payday, nextIsoDate = "2026-12-31")
            return Ok(Unit)
        }
    }

    private class FakeAdvisor : PurchaseAdvisorRepository {
        var reply: Result<Unit, AppError> = Ok(Unit)
        val previewed = mutableListOf<PurchaseRequest>()
        var advised = 0

        override suspend fun advise(request: PurchaseRequest): Result<PurchaseVerdictCard, AppError> {
            advised++
            return preview(request)
        }

        override suspend fun preview(request: PurchaseRequest): Result<PurchaseVerdictCard, AppError> {
            previewed += request
            return when (val outcome = reply) {
                is Err -> outcome
                is Ok ->
                    Ok(
                        PurchaseVerdictCard(
                            request,
                            Verdict.STRETCH,
                            emptyList(),
                            ImpactStrip(Money.ZERO, Money.ZERO, 0, 0, 0),
                            Alternatives(),
                            hardFail = false,
                            provenance(),
                        ),
                    )
            }
        }

        override fun observeRecent(limit: Int): Flow<List<KeptVerdict>> = emptyFlow()

        override suspend fun find(id: String): Result<PurchaseVerdictCard?, AppError> = Ok(null)
    }

    private companion object {
        fun provenance() = EngineProvenance("T", "1.0", 0L, listOf(RuleCitation("RULE-T", "1.0")))
    }
}

/** Result: the value, or a failed test naming the error. Input: the receiver. Output: the value. */
private fun <T> Result<T, AppError>.expectOk(): T =
    when (this) {
        is Ok -> value
        is Err -> throw AssertionError("expected Ok, was $error")
    }
