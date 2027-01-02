package com.aicfo.data.repository

import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.getOrNull
import com.aicfo.core.model.Money
import com.aicfo.core.model.sum
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.ToolVerdict
import com.aicfo.domain.engines.emergencyfund.EmergencyFundRules
import com.aicfo.domain.engines.emergencyfund.totals
import com.aicfo.domain.engines.forecast.ForecastRules
import com.aicfo.domain.engines.healthscore.HealthRules
import com.aicfo.domain.engines.purchase.GateOutcome
import com.aicfo.domain.engines.purchase.PurchaseRequest
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Verdict
import com.aicfo.domain.engines.recurring.RecurringRules
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * The complete list of what chat may read (issue 10.5; §19.2).
 *
 * Why:  a separate type from the repository, because this is the surface that decides what the
 *       assistant can ever see — and a reviewer should be able to read it in one screen and say
 *       "yes, that and nothing else".
 * What: one function, over the repositories the app already has.
 * Result: a [ToolResult] with the figures a reply may contain, or a failed one.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
fun interface ChatToolExecutor {
    /**
     * Runs one registered tool.
     * Result: its figures and citations; `failed = true` when it has nothing to say, which the
     *         engine turns into an honest refusal rather than a zero.
     * Input:  [call]. Output: [ToolResult].
     */
    suspend fun run(call: ToolCall): ToolResult
}

/**
 * The executor over this app's repositories (issue 10.5).
 *
 * Why:  every figure the assistant can state is produced here, by an engine that already published
 *       it elsewhere in the app — which is what makes "the chat never computes" true rather than
 *       aspirational (P-03). Where a tool has no source yet, it fails honestly instead of
 *       approximating.
 * Input:  the repositories it reads. Output: the executor.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-22 — ADR-0089: serves purchase_check, get_budget_status and simulate, which the
 *            registry had routed since 10.5 and nothing here answered.
 *            2026-12-28 — ADR-0094: the emergency fund, the subscriptions and the payday.
 *            2026-12-29 — Says how many bills wait to be confirmed when none is (ADR-0094 review).
 *            2027-01-02 — ADR-0099: the calculators, which read no repository.
 */
@Suppress("LongParameterList", "TooManyFunctions")
internal class RepositoryChatToolExecutor(
    private val safeToSpend: SafeToSpendRepository,
    private val forecast: ForecastRepository,
    private val goals: GoalRepository,
    private val health: HealthScoreRepository,
    private val buyList: BuyListRepository,
    private val vehicles: VehicleRepository,
    private val advisor: PurchaseAdvisorRepository,
    private val budgets: BudgetRepository,
    private val simulators: SimulatorRepository,
    private val emergencyFund: EmergencyFundRepository,
    private val payday: PaydayRepository,
    private val bills: BillRepository,
    private val calculator: ChatCalculator,
) : ChatToolExecutor {
    @Suppress("CyclomaticComplexMethod") // a flat table: one line per tool, and no branch inside any
    override suspend fun run(call: ToolCall): ToolResult =
        when (call.tool) {
            ToolName.GET_BALANCE -> balance()
            ToolName.GET_FORECAST -> forecast()
            ToolName.GET_GOALS -> goals()
            ToolName.GET_HEALTH_SCORE -> health()
            ToolName.REVIEW_BUYLIST -> buyList()
            ToolName.QUERY_SPEND -> spend()
            ToolName.GET_VEHICLE_STATUS -> vehicle()
            ToolName.PURCHASE_CHECK -> purchase(call)
            ToolName.GET_BUDGET_STATUS -> budget()
            ToolName.SIMULATE -> debt()
            ToolName.GET_EMERGENCY_FUND -> fund()
            ToolName.GET_SUBSCRIPTIONS -> subscriptions()
            ToolName.GET_PAYDAY -> payday()
            ToolName.CALCULATE -> calculator.result(call)
            else -> ToolResult(call.tool, failed = true)
        }

    /** Result: what is safe to spend now, from AI-STS. Input: none. Output: [ToolResult]. */
    private suspend fun balance(): ToolResult {
        val figure = safeToSpend.observeSafeToSpend().first()
        return if (figure == null) {
            ToolResult(ToolName.GET_BALANCE, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_BALANCE,
                figures = listOf(ToolFigure("liquid", FigureKind.AMOUNT, amount = figure.amount)),
                citations = figure.provenance.evidence.map { it.ruleId },
            )
        }
    }

    /**
     * The horizon's worst day, from AI-FCT.
     * Why:    it publishes **the length of the horizon as well as the day**. "In the next 90 days"
     *         is a claim about a number, and the frozen eval set caught the template asserting it
     *         with nothing behind it — the same shape of bug a device run found in the health
     *         sentence's "/ 1000". If a sentence says a number, an engine has to have produced it.
     * Result: the lowest day, its date and the window, or a failed result.
     * Input:  none. Output: [ToolResult].
     */
    private suspend fun forecast(): ToolResult {
        val result = forecast.observeForecast().first()
        val lowest = (result as? Ok)?.value?.lowest
        return if (lowest == null) {
            ToolResult(ToolName.GET_FORECAST, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_FORECAST,
                figures =
                    listOf(
                        ToolFigure("horizonDays", FigureKind.COUNT, number = ForecastRules().horizonDays),
                        ToolFigure("lowest", FigureKind.AMOUNT, amount = lowest.p50),
                        ToolFigure("lowestOn", FigureKind.DATE, isoDate = lowest.date.toString()),
                    ),
                citations = listOf("RULE-FCT-METHOD"),
            )
        }
    }

    /** Result: what the goals need each month, from AI-GOAL. Input: none. Output: [ToolResult]. */
    private suspend fun goals(): ToolResult =
        when (val required = goals.requiredMonthlyTotal()) {
            is Err -> ToolResult(ToolName.GET_GOALS, failed = true)
            is Ok ->
                ToolResult(
                    tool = ToolName.GET_GOALS,
                    figures = listOf(ToolFigure("required", FigureKind.AMOUNT, amount = required.value)),
                    citations = listOf("RULE-HORIZON"),
                )
        }

    /**
     * The health score, from AI-FHS.
     * Why:    it publishes **the top of the scale as well as the score**. "988 out of 1000" contains
     *         two claims, and the second one is as much an engine's figure as the first — the
     *         guardrail blocked the sentence on a device until the tool started returning it, which
     *         is the gate doing exactly what it exists for (AI-ARC-004).
     * Result: the score and the scale, or a failed result before there is one.
     * Input:  none. Output: [ToolResult].
     */
    private suspend fun health(): ToolResult {
        val score = (health.observeHealthScore().first() as? Ok)?.value?.score
        return if (score == null) {
            ToolResult(ToolName.GET_HEALTH_SCORE, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_HEALTH_SCORE,
                figures =
                    listOf(
                        ToolFigure("score", FigureKind.COUNT, number = score),
                        ToolFigure("scoreMax", FigureKind.COUNT, number = HealthRules().scoreMax),
                    ),
                citations = listOf("RULE-FHS-PILLARS"),
            )
        }
    }

    /** Result: how many things are on the buy list, from AI-PA-INT. Input: none. Output: result. */
    private suspend fun buyList(): ToolResult {
        val items = buyList.observeList().first()
        return ToolResult(
            tool = ToolName.REVIEW_BUYLIST,
            figures = listOf(ToolFigure("count", FigureKind.COUNT, number = items.size)),
            citations = listOf("RULE-PAI-SCORE"),
        )
    }

    /**
     * What has gone out so far this month.
     * Why:    it reads **AI-STS's own `SPENT` line**, not the ledger. §19.2 is explicit that chat
     *         gets aggregates from a tool, never a transaction list — and the figure the assistant
     *         states is then the same one the dashboard shows, because it is literally the same
     *         figure. The transaction count is deliberately absent: nothing publishes it as an
     *         engine result, and rows are not counted here (P-03, ADR-0053). The template's sentence
     *         needs only the total since ADR-0089; it used to demand the count, so it never spoke.
     * Result: the month's spend, or a failed result before there is a figure.
     * Input:  none. Output: [ToolResult].
     */
    private suspend fun spend(): ToolResult {
        val figure = safeToSpend.observeSafeToSpend().first()
        val spent = figure?.lines?.firstOrNull { it.component == SafeToSpendComponent.SPENT }
        return if (spent == null) {
            ToolResult(ToolName.QUERY_SPEND, failed = true)
        } else {
            ToolResult(
                tool = ToolName.QUERY_SPEND,
                figures = listOf(ToolFigure("total", FigureKind.AMOUNT, amount = spent.amount)),
                citations = figure.provenance.evidence.map { it.ruleId },
            )
        }
    }

    /**
     * What the vehicles will cost before their next service (AI-VEH).
     * Result: the total and how many items make it up, or a failed result when nothing is recorded.
     * Input:  none. Output: [ToolResult].
     */
    private suspend fun vehicle(): ToolResult {
        val outflows = vehicles.observePredictedOutflows().first()
        return if (outflows.isEmpty()) {
            ToolResult(ToolName.GET_VEHICLE_STATUS, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_VEHICLE_STATUS,
                figures =
                    listOf(
                        ToolFigure(
                            "cost",
                            FigureKind.AMOUNT,
                            amount = Money(outflows.sumOf { it.outflow.amount.minor }),
                        ),
                        ToolFigure("dueOn", FigureKind.DATE, isoDate = outflows.first().outflow.isoDate),
                    ),
                citations = listOf("VEH-KB.service"),
            )
        }
    }

    /**
     * Whether a purchase is affordable, from AI-PA (§13.1; ADR-0089).
     * Why:    chat says how the price would be paid because AI-PA judges a method, and a typed
     *         question names none: cash is assumed and the sentence says so. The card is kept in the
     *         advisor's history like any other, so the user can open its full working (§13.2, P-02).
     * Result: the verdict, the price, and what is left (or how far short it falls).
     * Input:  [call] — with the item and the price in paise. Output: [ToolResult].
     * Changelog: 2026-12-22 — Created.
     */
    private suspend fun purchase(call: ToolCall): ToolResult {
        val price = call.arguments[ToolCall.PRICE]?.toLongOrNull()?.let(::Money)
        val request = price?.let { PurchaseRequest(call.arguments[ToolCall.ITEM].orEmpty(), it) }
        val card = request?.let { advisor.advise(it).getOrNull() }
        return if (card == null) {
            ToolResult(ToolName.PURCHASE_CHECK, failed = true)
        } else {
            ToolResult(
                tool = ToolName.PURCHASE_CHECK,
                figures = listOf(ToolFigure("price", FigureKind.AMOUNT, amount = price), remainder(card)),
                citations = decidingRules(card),
                verdict = verdictOf(card.verdict),
            )
        }
    }

    /**
     * Result: `leftAfter`, or `shortBy` as a positive amount when the money does not cover it.
     * Input:  [card]. Output: [ToolFigure]. Changelog: 2026-12-22 — Created.
     */
    private fun remainder(card: PurchaseVerdictCard): ToolFigure {
        val left = card.impact.liquidAfter
        return if (left < Money.ZERO) {
            ToolFigure("shortBy", FigureKind.AMOUNT, amount = Money(-left.minor))
        } else {
            ToolFigure("leftAfter", FigureKind.AMOUNT, amount = left)
        }
    }

    /**
     * Result: the rules behind the gates that objected, or behind the first gate when none did.
     * Input:  [card]. Output: rule ids. Changelog: 2026-12-22 — Created.
     */
    private fun decidingRules(card: PurchaseVerdictCard): List<String> =
        card.gates
            .filter { it.outcome != GateOutcome.PASS }
            .ifEmpty { card.gates.take(1) }
            .flatMap { it.citations }
            .map { it.ruleId }
            .distinct()

    /**
     * How much of this month's budgets is spent, from the budget engine's own statuses.
     * Why:    spending in a category with no budget is left out: it is not spent *from* a budget.
     * Result: spent and budgeted, or a failed result when no budget is set. Input: none.
     * Output: [ToolResult]. Changelog: 2026-12-22 — Created for ADR-0089.
     */
    private suspend fun budget(): ToolResult {
        val set = budgets.observeBudgets().first().filterNot { it.isUnbudgeted }
        return if (set.isEmpty()) {
            ToolResult(ToolName.GET_BUDGET_STATUS, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_BUDGET_STATUS,
                figures =
                    listOf(
                        ToolFigure("spent", FigureKind.AMOUNT, amount = set.map { it.status.spent }.sum()),
                        ToolFigure("budgeted", FigureKind.AMOUNT, amount = set.map { it.status.budgeted }.sum()),
                    ),
                citations = set.flatMap { it.status.provenance.evidence }.map { it.ruleId }.distinct(),
            )
        }
    }

    /**
     * What is owed and what paying only the minimums costs, from AI-SIM.
     * Why:    prepay-or-invest needs an amount and a return the question does not give, and choosing
     *         either would be inventing it (P-03). This is the part every debt question shares.
     * Result: owed, interest and months, or a failed result when nothing is owed or no plan ends.
     * Input:  none. Output: [ToolResult]. Changelog: 2026-12-22 — Created for ADR-0089.
     */
    private suspend fun debt(): ToolResult {
        val overview = simulators.observeOverview().first()
        val plan = overview.minimumsOnly
        return if (overview.isDebtFree || plan == null) {
            ToolResult(ToolName.SIMULATE, failed = true)
        } else {
            ToolResult(
                tool = ToolName.SIMULATE,
                figures =
                    listOf(
                        ToolFigure("totalOwed", FigureKind.AMOUNT, amount = overview.totalOwed),
                        ToolFigure("interestIfOnlyMinimumsPaid", FigureKind.AMOUNT, amount = plan.totalInterest),
                        ToolFigure("monthsIfOnlyMinimumsPaid", FigureKind.COUNT, number = plan.months),
                    ),
                citations = overview.provenance?.evidence.orEmpty().map { it.ruleId }.distinct(),
            )
        }
    }

    /**
     * What a month of cover is and how far along the fund is, from AI-EMF (§10.1).
     * Result: the month, the months held, the target and what is ready; a failed result while the
     *         fund cannot be sized. Input: none. Output: [ToolResult].
     * Changelog: 2026-12-28 — Created for ADR-0094.
     */
    private suspend fun fund(): ToolResult {
        val plan = emergencyFund.observeEmergencyFund().first()
        val month = plan.monthlyEssentials
        return if (month == null) {
            ToolResult(ToolName.GET_EMERGENCY_FUND, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_EMERGENCY_FUND,
                figures =
                    listOf(
                        ToolFigure("monthlyCover", FigureKind.AMOUNT, amount = month),
                        ToolFigure("months", FigureKind.COUNT, number = plan.multiplierMonths),
                        ToolFigure("target", FigureKind.AMOUNT, amount = plan.target),
                        ToolFigure("ready", FigureKind.AMOUNT, amount = plan.liquidFunds),
                    ),
                citations = plan.provenance.evidence.map { it.ruleId }.distinct(),
            )
        }
    }

    /**
     * The confirmed recurring bills and what they cost, spread evenly (`RULE-EMF-COVER`).
     * Result: how many, per month and per year; how many wait to be confirmed when none is.
     * Input:  none. Output: [ToolResult]. Changelog: 2026-12-28 — Created for ADR-0094.
     */
    private suspend fun subscriptions(): ToolResult {
        val confirmed = emergencyFund.observeEmergencyFund().first().bills
        val totals = confirmed.totals()
        return if (confirmed.isEmpty()) {
            unconfirmedBills()
        } else {
            ToolResult(
                tool = ToolName.GET_SUBSCRIPTIONS,
                figures =
                    listOf(
                        ToolFigure("count", FigureKind.COUNT, number = confirmed.size),
                        ToolFigure("monthly", FigureKind.AMOUNT, amount = totals.monthly),
                        ToolFigure("yearly", FigureKind.AMOUNT, amount = totals.yearly),
                    ),
                citations = listOf(EmergencyFundRules.COVER.ruleId),
            )
        }
    }

    /**
     * The answer while no bill is confirmed.
     * Why:    "not enough recorded" was untrue when the app had found bills and only waits for a yes.
     * Result: how many look recurring; a failed result when none does.
     * Input:  none. Output: [ToolResult]. Changelog: 2026-12-29 — Created after the ADR-0094 review.
     */
    private suspend fun unconfirmedBills(): ToolResult {
        val found = bills.observeUnconfirmedCount().first()
        return if (found == 0) {
            ToolResult(ToolName.GET_SUBSCRIPTIONS, failed = true)
        } else {
            ToolResult(
                tool = ToolName.GET_SUBSCRIPTIONS,
                figures = listOf(ToolFigure("unconfirmed", FigureKind.COUNT, number = found)),
                citations = listOf(RecurringRules.SERIES_MATCH.ruleId),
            )
        }
    }

    /**
     * When the salary is next expected.
     * Why:    a salary with no payday yet is an answer, not a failure: the reply asks, and the card
     *         under it takes the reply.
     * Result: the date, or no figure while the user has not said; failed with no salary at all.
     * Input:  none. Output: [ToolResult]. Changelog: 2026-12-28 — Created for ADR-0094.
     */
    private suspend fun payday(): ToolResult {
        val status = payday.observePayday().first()
        return ToolResult(
            tool = ToolName.GET_PAYDAY,
            figures = listOfNotNull(status.nextIsoDate?.let { ToolFigure("payday", FigureKind.DATE, isoDate = it) }),
            failed = !status.hasSalary,
        )
    }
}

/**
 * Result: AI-PA's verdict as chat carries it. Input: [verdict]. Output: [ToolVerdict].
 * Why:    a `when`, so a new verdict will not compile until chat can say it.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
internal fun verdictOf(verdict: Verdict): ToolVerdict =
    when (verdict) {
        Verdict.COMFORTABLE -> ToolVerdict.COMFORTABLE
        Verdict.STRETCH -> ToolVerdict.STRETCH
        Verdict.NOT_NOW -> ToolVerdict.NOT_NOW
    }
