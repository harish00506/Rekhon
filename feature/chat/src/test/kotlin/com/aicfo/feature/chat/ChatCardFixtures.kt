package com.aicfo.feature.chat

import com.aicfo.core.common.Ok
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.core.model.RuleCitation
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardSaved
import com.aicfo.data.repository.PaydayStatus
import com.aicfo.domain.engines.budget.BudgetStatus
import com.aicfo.domain.engines.calculator.CalculatorEngineFactory
import com.aicfo.domain.engines.calculator.CalculatorInput
import com.aicfo.domain.engines.calculator.CalculatorTerms
import com.aicfo.domain.engines.emergencyfund.BillCycle
import com.aicfo.domain.engines.emergencyfund.CoverBill
import com.aicfo.domain.engines.emergencyfund.EmergencyCover
import com.aicfo.domain.engines.emergencyfund.EmergencyFundEngineFactory
import com.aicfo.domain.engines.emergencyfund.EmergencyFundInput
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
import java.time.LocalDate

/**
 * One card of each kind for the chat's tests (ADR-0094).
 * Why:    the emergency fund and the bills come from the real engine, so a picture of a card is a picture
 *         of figures the app would really show (P-03).
 * Changelog: 2026-12-28 — Created.
 */
internal object ChatCardFixtures {
    private val TODAY = LocalDate.parse("2026-12-28")
    private val engine = EmergencyFundEngineFactory.create()
    private val plan =
        (
            engine.assess(
                EmergencyFundInput(
                    monthlyEssentials = Money(41_999_00L),
                    essentialsBasis = EssentialsBasis.OBSERVED_MEDIAN,
                    liquidFunds = Money(1_00_000_00L),
                    cover =
                        EmergencyCover(
                            needsBesidesBills = Money(40_000_00L),
                            bills =
                                listOf(
                                    CoverBill("Claude", Money(1_999_00L), BillCycle.Months(1)),
                                    CoverBill("Jio · 84 days", Money(719_00L), BillCycle.Days(84)),
                                ),
                            wants = Money(9_000_00L),
                            wantsBesidesBills = Money(9_000_00L),
                            investments = Money(10_000_00L),
                        ),
                    today = TODAY,
                ),
            ) as Ok
        ).value

    /** Input: [choice]; [steps] — along the set-aside slider. Output: the emergency-fund card. */
    fun fund(
        choice: EmergencyCoverChoice = EmergencyCoverChoice(),
        steps: Int = 5,
    ): ChatCard.EmergencyFund {
        val answer = engine.tryOut(EmergencyWhatIfInput(plan, choice, plan.multiplierMonths, steps, TODAY)) as Ok
        return ChatCard.EmergencyFund(plan, choice, plan.multiplierMonths, steps, answer.value)
    }

    /** Input: [choice]. Output: the same household's fund as it would be stored with [choice]. */
    fun savedFund(choice: EmergencyCoverChoice) = ChatCardSaved.Fund(plan.copy(choice = choice), unconfirmed = 0)

    /** Input: [stopped] — bill ids; [unconfirmed]; [bills]. Output: the bills card. */
    fun bills(
        stopped: Set<String> = emptySet(),
        unconfirmed: Int = 0,
        bills: List<MonthlyBill> = plan.bills,
    ) = ChatCard.Bills(bills, stopped, bills.totals(), bills.filter { it.id in stopped }.totals(), unconfirmed)

    /** Input: [left] — cash after paying, in paise. Output: the purchase card. */
    fun purchase(left: Long) =
        ChatCard.Purchase(
            typed = Money(45_000_00L),
            step = 10,
            price = Money(45_000_00L),
            verdict =
                PurchaseVerdictCard(
                    request = PurchaseRequest("phone", Money(45_000_00L)),
                    verdict = if (left < 0L) Verdict.NOT_NOW else Verdict.STRETCH,
                    gates = emptyList(),
                    impact = ImpactStrip(Money(1_00_000_00L), Money(left), 0, 0, 0),
                    alternatives = Alternatives(comfortablePrice = Money(18_000_00L)),
                    hardFail = false,
                    provenance = provenance(),
                ),
        )

    /** Input: [chosen]. Output: the payday card, saved as the 1st. */
    fun payday(chosen: Payday?) = ChatCard.PaydayPick(PaydayStatus(true, Payday.DayOfMonth(1), "2027-01-01"), chosen)

    /** Output: one budget with room and one overspent. */
    fun budgets() =
        ChatCard.Budgets(
            listOf(budget("Dining", 5_000_00L, 6_200_00L), budget("Fuel", 4_000_00L, 1_000_00L)),
        )

    /** Output: a budget of 5,000 that carried 1,000 over; the engine's `budgeted` is the 6,000. */
    fun carriedBudget() = ChatCard.Budgets(listOf(budget("Dining", 6_000_00L, 3_000_00L, carriedOver = 1_000_00L)))

    /** Output: income less what was spent. */
    fun safeToSpend() =
        ChatCard.SafeToSpendWorking(
            SafeToSpend(
                amount = Money(70_000_00L),
                lines =
                    listOf(
                        SafeToSpendLine(SafeToSpendComponent.INCOME, Money(1_00_000_00L)),
                        SafeToSpendLine(SafeToSpendComponent.SPENT, Money(30_000_00L)),
                    ),
                provenance = provenance(),
            ),
        )

    /** Output: a 5% bond of 1,00,000 for 5 years while new bonds pay 7%. */
    fun bond() = calculator(CalculatorTerms.startOf(CalculatorKind.BOND).copy(marketRateBps = 700))

    /** Input: [kind]. Output: its calculator as it opens. */
    fun calculator(kind: CalculatorKind) = calculator(CalculatorTerms.startOf(kind))

    private fun calculator(terms: CalculatorTerms): ChatCard.Calculator {
        val answer = CalculatorEngineFactory.create().compute(CalculatorInput(terms)) as Ok
        return ChatCard.Calculator.opening(terms, answer.value)
    }

    private fun budget(
        name: String,
        budgeted: Long,
        spent: Long,
        carriedOver: Long = 0L,
    ) = CategoryBudget(
        id = name,
        category = Category(id = name, name = name, nature = CategoryNature.WANT),
        status =
            BudgetStatus(
                budgeted = Money(budgeted),
                carriedOver = Money(carriedOver),
                spent = Money(spent),
                remaining = Money(budgeted - spent),
                safePaceToDate = Money.ZERO,
                projectedEndOfMonth = null,
                provenance = provenance(),
            ),
        rolloverEnabled = false,
        source = "manual",
    )

    private fun provenance() = EngineProvenance("T", "1.0", 0L, listOf(RuleCitation("RULE-T", "1.0")))
}
