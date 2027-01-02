package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.SystemClock
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.budget.BudgetStatus
import com.aicfo.domain.engines.calculator.CalculatorEngineFactory
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.ToolVerdict
import com.aicfo.domain.engines.emergencyfund.BillCycle
import com.aicfo.domain.engines.emergencyfund.CoverBill
import com.aicfo.domain.engines.emergencyfund.EmergencyCover
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngineFactory
import com.aicfo.domain.engines.emergencyfund.EmergencyFundInput
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import com.aicfo.domain.engines.purchase.Alternatives
import com.aicfo.domain.engines.purchase.GateId
import com.aicfo.domain.engines.purchase.GateOutcome
import com.aicfo.domain.engines.purchase.GateResult
import com.aicfo.domain.engines.purchase.ImpactStrip
import com.aicfo.domain.engines.purchase.PaymentMethod
import com.aicfo.domain.engines.purchase.PurchaseRequest
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Verdict
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent
import com.aicfo.domain.engines.safetospend.SafeToSpendLine
import com.aicfo.domain.engines.simulator.PayoffPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.LocalDate

/**
 * The three tools the registry routed and nothing answered (ADR-0089; §19.2, CHT-001).
 *
 * Why:  since issue 10.5 "can I afford…", "am I on budget?" and "prepay or invest?" always ended in
 *       "not enough recorded", because the executor had no branch for their tools. Each is pinned
 *       here to the figure its own engine published, and to an honest failure when there is none.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
class ChatToolExecutorTest {
    private val advisor = FakeAdvisor()
    private var budgetRows: List<CategoryBudget> = emptyList()
    private var debts: DebtOverview = DebtOverview.EMPTY
    private var safeToSpend: SafeToSpend? = null
    private var fund: EmergencyFundPlan = fundOf(needs = null)
    private var payday = PaydayStatus()
    private val bills = FakeBills()

    @Test
    fun `an affordable purchase returns the verdict, the price and what is left`() =
        runTest {
            advisor.reply = Ok(card(Verdict.COMFORTABLE, left = 3_36_600_00L, GateOutcome.PASS, GateOutcome.PASS))

            val result = run(purchase("4500000"))

            assertEquals(ToolVerdict.COMFORTABLE, result.verdict)
            assertEquals(listOf("price" to 45_000_00L, "leftAfter" to 3_36_600_00L), result.amounts())
            assertEquals("phone", advisor.asked?.item)
            assertEquals(Money(45_000_00L), advisor.asked?.price)
            assertEquals(PaymentMethod.CASH, advisor.asked?.method)
        }

    @Test
    fun `a purchase that breaks something says how far short, and cites the gate that objected`() =
        runTest {
            advisor.reply = Ok(card(Verdict.NOT_NOW, left = -1_08_400_00L, GateOutcome.PASS, GateOutcome.FAIL))

            val result = run(purchase("45000000"))

            assertEquals(ToolVerdict.NOT_NOW, result.verdict)
            assertEquals("shortBy" to 1_08_400_00L, result.amounts().last())
            assertEquals(listOf("RULE-1"), result.citations)
        }

    @Test
    fun `exactly nothing left is left, not short`() =
        runTest {
            advisor.reply = Ok(card(Verdict.STRETCH, left = 0L, GateOutcome.WARN))

            assertEquals("leftAfter" to 0L, run(purchase("100")).amounts().last())
        }

    @Test
    fun `no price, or an advisor that failed, is an honest failure`() =
        runTest {
            assertTrue(run(ToolCall(ToolName.PURCHASE_CHECK)).failed)
            assertEquals("nothing may be judged without a price", null, advisor.asked)

            advisor.reply = Err(AppError.Storage("x"))
            assertTrue(run(purchase("100")).failed)
        }

    @Test
    fun `chat's verdicts are the advisor's, one for one`() {
        assertEquals(Verdict.entries.map { it.name }, ToolVerdict.entries.map { it.name })
        Verdict.entries.forEach { assertEquals(it.name, verdictOf(it).name) }
    }

    @Test
    fun `the budget answer sums only categories that have a budget`() =
        runTest {
            budgetRows =
                listOf(
                    row(id = "b1", budgeted = 10_000_00L, spent = 4_000_00L),
                    row(id = "b2", budgeted = 5_000_00L, spent = 6_000_00L),
                    row(id = null, budgeted = 0L, spent = 9_999_00L),
                )

            val result = run(ToolCall(ToolName.GET_BUDGET_STATUS))

            assertEquals(listOf("spent" to 10_000_00L, "budgeted" to 15_000_00L), result.amounts())
            assertEquals(listOf("RULE-B"), result.citations)
        }

    @Test
    fun `with no budget set there is nothing to report`() =
        runTest {
            budgetRows = listOf(row(id = null, budgeted = 0L, spent = 500_00L))

            assertTrue(run(ToolCall(ToolName.GET_BUDGET_STATUS)).failed)
        }

    @Test
    fun `the debt answer is what is owed and what the minimums cost`() =
        runTest {
            debts = overview(PayoffPlan(order = listOf("Card"), months = 14, totalInterest = Money(9_000_00L)))

            val result = run(ToolCall(ToolName.SIMULATE))

            assertFalse(result.failed)
            assertEquals(listOf("totalOwed" to 50_000_00L, "interestIfOnlyMinimumsPaid" to 9_000_00L), result.amounts())
            assertEquals(14, result.figures.last().number)
        }

    @Test
    fun `no debt, or a plan that never ends, is an honest failure`() =
        runTest {
            assertTrue(run(ToolCall(ToolName.SIMULATE)).failed)

            debts = overview(plan = null)
            assertTrue(run(ToolCall(ToolName.SIMULATE)).failed)
        }

    @Test
    fun `the spending answer is the breakdown's own spent line, under the key its sentence reads`() =
        runTest {
            safeToSpend =
                SafeToSpend(
                    amount = Money(70_000_00L),
                    lines =
                        listOf(
                            SafeToSpendLine(SafeToSpendComponent.INCOME, Money(1_00_000_00L)),
                            SafeToSpendLine(SafeToSpendComponent.SPENT, Money(30_000_00L)),
                        ),
                    provenance = provenance("RULE-STS"),
                )

            assertEquals(listOf("total" to 30_000_00L), run(ToolCall(ToolName.QUERY_SPEND)).amounts())
            assertEquals(listOf("liquid" to 70_000_00L), run(ToolCall(ToolName.GET_BALANCE)).amounts())
        }

    @Test
    fun `before there is a safe-to-spend figure, spending fails honestly`() =
        runTest { assertTrue(run(ToolCall(ToolName.QUERY_SPEND)).failed) }

    @Test
    fun `the emergency fund answer is the engine's month, months, target and ready cash`() =
        runTest {
            assertTrue("an unknown month is a failure, not a zero", run(ToolCall(ToolName.GET_EMERGENCY_FUND)).failed)

            fund = fundOf(needs = Money(40_000_00L))
            val result = run(ToolCall(ToolName.GET_EMERGENCY_FUND))

            assertEquals(
                listOf("monthlyCover" to 41_999_00L, "target" to 2_51_994_00L, "ready" to 1_00_000_00L),
                result.amounts(),
            )
            assertEquals(6, result.figures.single { it.key == "months" }.number)
            assertTrue("RULE-EMF-COVER" in result.citations)
        }

    @Test
    fun `the subscriptions answer counts the bills and adds them up`() =
        runTest {
            fund = fundOf(needs = Money(40_000_00L))
            val result = run(ToolCall(ToolName.GET_SUBSCRIPTIONS))

            assertEquals(1, result.figures.first().number)
            assertEquals(listOf("monthly" to 1_999_00L, "yearly" to 23_988_00L), result.amounts())

            fund = fundOf(needs = Money(40_000_00L), bills = emptyList())
            assertTrue(run(ToolCall(ToolName.GET_SUBSCRIPTIONS)).failed)
        }

    @Test
    fun `bills nobody confirmed are counted out loud, not reported as nothing recorded`() =
        runTest {
            fund = fundOf(needs = Money(40_000_00L), bills = emptyList())
            bills.unconfirmed.value = 3

            val waiting = run(ToolCall(ToolName.GET_SUBSCRIPTIONS))

            assertFalse(waiting.failed)
            assertEquals(listOf("unconfirmed" to 3), waiting.figures.map { it.key to it.number })
            assertEquals(listOf("RULE-RECUR-DETECT"), waiting.citations)
        }

    @Test
    fun `a salary with no payday yet is an answer with no figure, and no salary is a failure`() =
        runTest {
            assertTrue(run(ToolCall(ToolName.GET_PAYDAY)).failed)

            payday = PaydayStatus(hasSalary = true)
            assertFalse(run(ToolCall(ToolName.GET_PAYDAY)).failed)
            assertTrue(run(ToolCall(ToolName.GET_PAYDAY)).figures.isEmpty())

            payday = PaydayStatus(hasSalary = true, payday = Payday.LastWorkingDay, nextIsoDate = "2026-12-31")
            assertEquals("2026-12-31", run(ToolCall(ToolName.GET_PAYDAY)).figures.single().isoDate)
        }

    // --- fixtures ---------------------------------------------------------------------------------

    private suspend fun run(call: ToolCall): ToolResult =
        ChatToolsFactory.create(
            safeToSpend = answering("observeSafeToSpend") { flowOf(safeToSpend) },
            forecast = unused(),
            goals = unused(),
            health = unused(),
            buyList = unused(),
            vehicles = unused(),
            advisor = advisor,
            budgets = answering("observeBudgets") { flowOf(budgetRows) },
            simulators = answering("observeOverview") { flowOf(debts) },
            emergencyFund = answering("observeEmergencyFund") { flowOf(fund) },
            payday = answering("observePayday") { flowOf(payday) },
            bills = bills,
            calculators = CalculatorEngineFactory.create(),
            clock = SystemClock(),
        ).run(call)

    /** Result: a fund from the real engine. Input: [needs] — besides the bills; [bills]. */
    private fun fundOf(
        needs: Money?,
        bills: List<CoverBill> = listOf(CoverBill("Claude", Money(1_999_00L), BillCycle.Months(1))),
    ): EmergencyFundPlan =
        EmergencyFundEngineFactory.create().assess(
            EmergencyFundInput(
                monthlyEssentials = needs,
                essentialsBasis = if (needs == null) EssentialsBasis.NONE else EssentialsBasis.OBSERVED_MEDIAN,
                liquidFunds = Money(1_00_000_00L),
                cover = EmergencyCover(needsBesidesBills = needs, bills = bills),
                today = LocalDate.parse("2026-12-28"),
            ),
        ).expectOk()

    private fun purchase(paise: String) =
        ToolCall(ToolName.PURCHASE_CHECK, mapOf(ToolCall.ITEM to "phone", ToolCall.PRICE to paise))

    private fun ToolResult.amounts() = figures.mapNotNull { figure -> figure.amount?.let { figure.key to it.minor } }

    private fun card(
        verdict: Verdict,
        left: Long,
        vararg outcomes: GateOutcome,
    ) = PurchaseVerdictCard(
        request = PurchaseRequest("phone", Money(1L)),
        verdict = verdict,
        gates =
            outcomes.mapIndexed { index, outcome ->
                GateResult(GateId.entries[index], outcome, citations = listOf(RuleCitation("RULE-$index", "1.0")))
            },
        impact = ImpactStrip(Money.ZERO, Money(left), 0, 0, 0),
        alternatives = Alternatives(),
        hardFail = false,
        provenance = provenance("RULE-PA"),
    )

    private fun row(
        id: String?,
        budgeted: Long,
        spent: Long,
    ) = CategoryBudget(
        id = id,
        category = Category(id ?: "none", "Food", CategoryNature.NEED),
        status =
            BudgetStatus(
                budgeted = Money(budgeted),
                carriedOver = Money.ZERO,
                spent = Money(spent),
                remaining = Money(budgeted - spent),
                safePaceToDate = Money.ZERO,
                projectedEndOfMonth = null,
                provenance = provenance("RULE-B"),
            ),
        rolloverEnabled = false,
        source = "manual",
    )

    private fun overview(plan: PayoffPlan?) =
        DebtOverview.of(
            listOf(SimulatableDebt("a", "Card", Money(50_000_00L), 3_600, Money(2_500_00L), isLoan = false)),
            plan,
            provenance("RULE-PAYOFF-ORDER"),
        )

    private fun provenance(rule: String) = EngineProvenance("T", "1.0", 0L, listOf(RuleCitation(rule, "1.0")))

    /** Result: a repository whose every call fails the test, for tools that must not read it. */
    private inline fun <reified T> unused(): T = answering("") { error("unreachable") }

    /** Result: a repository answering only [method]. Input: [method]; [answer]. */
    private inline fun <reified T> answering(
        method: String,
        crossinline answer: () -> Any,
    ): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, called, _ ->
            check(called.name == method) { "${T::class.java.simpleName}.${called.name} must not be read here" }
            answer()
        } as T

    private class FakeAdvisor : PurchaseAdvisorRepository {
        var reply: Result<PurchaseVerdictCard, AppError> = Err(AppError.Storage("unset"))
        var asked: PurchaseRequest? = null

        override suspend fun advise(request: PurchaseRequest): Result<PurchaseVerdictCard, AppError> {
            asked = request
            return reply
        }

        override suspend fun preview(request: PurchaseRequest): Result<PurchaseVerdictCard, AppError> = advise(request)

        override fun observeRecent(limit: Int): Flow<List<KeptVerdict>> = emptyFlow()

        override suspend fun find(id: String): Result<PurchaseVerdictCard?, AppError> = Ok(null)
    }
}

/** Result: the value, or a failed test naming the error. Input: the receiver. Output: the value. */
private fun <T> Result<T, AppError>.expectOk(): T =
    when (this) {
        is Ok -> value
        is Err -> throw AssertionError("expected Ok, was $error")
    }
