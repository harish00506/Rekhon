package com.aicfo.feature.dashboard

import com.aicfo.core.common.Ok
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.BudgetRepository
import com.aicfo.data.repository.CashFlowSummary
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.data.repository.CategoryBudgetAlert
import com.aicfo.data.repository.FilteredTransaction
import com.aicfo.domain.engines.budget.BudgetAlert
import com.aicfo.domain.engines.budget.BudgetAlertBand
import com.aicfo.domain.engines.budget.BudgetStatus
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent
import com.aicfo.domain.engines.safetospend.SafeToSpendEngineFactory
import com.aicfo.domain.engines.safetospend.SafeToSpendInput
import com.aicfo.domain.engines.safetospend.SafeToSpendLine

/**
 * The one fully populated dashboard both UI tests render (issues 5.1, 5.2, 5.3).
 *
 * Why:  extracted from `DashboardScreenshotTest` by issue 5.3, which needed the same screen for its
 *       Compose UI test. Two copies would be worse than the duplication looks: the screenshot test
 *       proves the layout survives dark mode and 200% font, and the blur test proves no amount
 *       escapes it — and those two claims are only about the same screen while the fixture is
 *       literally the same object. A second copy that quietly lost a section would leave the blur
 *       test passing over a screen the app never draws.
 * What: every section populated, including a full six-line Safe-to-Spend breakdown.
 * Result: one definition of "a full dashboard".
 * Changelog: 2026-08-16 — Extracted for issue 5.3.
 *
 * Result: a fully populated state — every issue-5.1 section has a real row to render, including a
 *         budget alert with its rule citation (P-02), and a full six-line Safe-to-Spend breakdown.
 * Input:  none. Output: [DashboardUiState].
 */
internal fun populatedDashboardState(): DashboardUiState =
    DashboardUiState(
        isLoading = false,
        safeToSpend = safeToSpendFigure(),
        netWorth = Money(2_92_000_00L),
        spendSplit = SpendSplit(needsMinor = 42_500_00L, wantsMinor = 25_500_00L, savingsMinor = 17_000_00L),
        cashFlow =
            CashFlowSummary(income = Money(85_000_00L), expense = Money(32_450_00L), net = Money(52_550_00L)),
        budgets = listOf(budgetRow()),
        budgetAlerts = listOf(alertRow()),
        recentActivity = listOf(transactionRow()),
        // Issue 7.5: a real ranking with amounts on the card, so the privacy-blur test proves the
        // next-best-rupee card hides them too, and the screenshots show it populated.
        orderOfOperations = rank(cardDebtInput()),
        // Issue 9.1: the fixed/semi-fixed/flexible line, with an estimate in it, so the blur test
        // proves its three amounts are masked and the screenshots show the note.
        streamProfile = classify(fixtureStreams()),
        // Issue 9.2: a forecast with a crunch in it, so the blur test proves its amounts are masked
        // and the screenshots show the negative line.
        forecast = fixtureForecast(opening = 4_000_00L),
        // Issue 9.4: a full score, so the screenshots show the card populated.
        health = fixtureHealth(),
        // Issue 9.5: three cards with amounts on them, so the blur test proves the feed hides them
        // too and the screenshots show it populated.
        insights = fixtureFeed().take(3),
    )

/**
 * Result: a Safe-to-Spend figure with a full six-line breakdown (issue 5.2).
 *
 * Why:    **every** deduction is present, unlike the ordinary month a user would see. The
 *         breakdown is the part of this card that can regress silently — a label that clips at
 *         200% font or a row that loses its contrast in dark mode is invisible to a unit test —
 *         and a fixture with two lines would only ever prove that two lines fit. The lines sum
 *         to the headline because `SafeToSpend`'s constructor requires it: a fixture that did
 *         not add up could not be built at all.
 */
private fun safeToSpendFigure(): SafeToSpend =
    SafeToSpend(
        // 80 000 − 4 000 − 12 400 − 18 000 − 2 000 − 9 000 = 34 600
        amount = Money(34_600_00L),
        lines =
            listOf(
                SafeToSpendLine(SafeToSpendComponent.INCOME, Money(80_000_00L)),
                SafeToSpendLine(SafeToSpendComponent.BUFFER, Money(4_000_00L)),
                SafeToSpendLine(SafeToSpendComponent.SPENT, Money(12_400_00L)),
                SafeToSpendLine(SafeToSpendComponent.SCHEDULED, Money(18_000_00L)),
                SafeToSpendLine(SafeToSpendComponent.RECURRING, Money(2_000_00L)),
                SafeToSpendLine(SafeToSpendComponent.GOALS, Money(9_000_00L)),
            ),
        provenance =
            EngineProvenance(
                engineId = "safe-to-spend",
                engineVersion = "1.0",
                computedAtUtcMillis = 1_786_000_000_000L,
                evidence = listOf(RuleCitation("RULE-STS", "1.0")),
                inputWindow = "2026-08-01..2026-08-31",
            ),
    )

/**
 * A month ₹4,000 past its plan: 80,000 in, 80,000 spent, and the 5% buffer of 4,000 gone.
 * Why:    made by the real engine under the rules that ship. A hand-written figure here had a zero and a
 *         shortfall line the shipped rules never produce, so the test passed and the app was wrong.
 * Result: a [SafeToSpend] past its plan. Input: none.
 * Changelog: 2026-12-24 — Created. 2026-12-30 — From the engine.
 */
internal fun overspentFigure(): SafeToSpend {
    val input =
        SafeToSpendInput(
            income = Money(80_000_00L),
            spentToDate = Money(80_000_00L),
            scheduled = Money.ZERO,
            recurringDue = Money.ZERO,
            loanPayments = Money.ZERO,
            goalContributionsRemaining = Money.ZERO,
            inputWindow = "2026-08-01..2026-08-31",
            nowUtcMillis = 1_786_000_000_000L,
        )
    return (SafeToSpendEngineFactory.create().compute(input) as Ok).value
}

/** Result: a month with ₹12,34,56,789 left, the longest headline drawn. Changelog: 2026-12-27 — Created. */
internal fun longFigure(): SafeToSpend =
    safeToSpendFigure().copy(
        amount = Money(12_34_56_789_00L),
        lines = listOf(SafeToSpendLine(SafeToSpendComponent.INCOME, Money(12_34_56_789_00L))),
    )

private fun budgetRow(): CategoryBudget =
    CategoryBudget(
        id = "budget:1",
        category = Category(id = "p1:category:groceries", name = "Groceries", nature = CategoryNature.NEED),
        status =
            BudgetStatus(
                budgeted = Money(10_000_00L),
                carriedOver = Money.ZERO,
                spent = Money(8_000_00L),
                remaining = Money(2_000_00L),
                safePaceToDate = Money(8_000_00L),
                projectedEndOfMonth = null,
                provenance = provenance(),
            ),
        rolloverEnabled = false,
        source = BudgetRepository.SOURCE_MANUAL,
    )

private fun alertRow(): CategoryBudgetAlert =
    CategoryBudgetAlert(
        budgetId = "budget:1",
        category = Category(id = "p1:category:groceries", name = "Groceries", nature = CategoryNature.NEED),
        alert =
            BudgetAlert(
                band = BudgetAlertBand.WARN,
                usedBps = 8_000,
                budgeted = Money(10_000_00L),
                spent = Money(8_000_00L),
                overspentBy = null,
                provenance = provenance(),
            ),
    )

private fun transactionRow(): FilteredTransaction =
    FilteredTransaction(
        transaction =
            Transaction(
                id = "txn:1",
                accountId = "account:1",
                amount = Money(-2_450_00L),
                occurredAtUtcMillis = 1_755_500_000_000L,
                // A **real** stored value, ISO `yyyy-MM-dd` (TIM-002) — not the pre-formatted
                // "2 Jan" this fixture used to carry. That shortcut is exactly why the baselines
                // could not reveal that the screen was rendering raw ISO dates to users: the
                // fixture had already done the formatting the screen was failing to do. A
                // fixture the repository could never produce proves nothing about the screen.
                bookedOn = "2026-08-15",
                categoryId = "p1:category:groceries",
                merchant = "Big Bazaar",
                note = null,
                source = TransactionSource.MANUAL,
                type = TransactionType.EXPENSE,
            ),
    )

private fun provenance(): EngineProvenance =
    EngineProvenance(
        engineId = "budget-planner",
        engineVersion = "1.0",
        computedAtUtcMillis = 1_786_000_000_000L,
        evidence = listOf(RuleCitation("RULE-BUD-ALERT", "1.0")),
    )
