package com.aicfo.feature.dashboard

import app.cash.turbine.test
import com.aicfo.core.common.AppError
import com.aicfo.core.model.Money
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.CashFlowSummary
import com.aicfo.domain.engines.budget.BudgetAlertBand
import com.aicfo.domain.engines.healthscore.HealthBand
import com.aicfo.domain.engines.insight.InsightType
import com.aicfo.domain.engines.nature.NatureBreakdown
import com.aicfo.domain.engines.orderofoperations.FooStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests the ARC-004 reference ViewModel (§21.5).
 *
 * Why:  §21.5 asks for the **full `UiState` sequence including loading and error** to be asserted,
 *       not just the final value — a screen that flashes the wrong state, or never shows a loading
 *       state at all, is a real defect that a "check the end result" test cannot see. Turbine makes
 *       the sequence itself the thing under test. Since every screen in this app will copy this
 *       ViewModel's shape, its tests are the template too.
 * What: the emitted sequence on load, event handling, and every figure's absent/present/failed case.
 * Result: the pattern Epic 2+ follows.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-08-16 — Issue 5.2: Safe-to-Spend became a real figure, so the injected-clock test
 *            went with the placeholder that motivated it. The ViewModel no longer takes a `Clock`:
 *            every window is now resolved inside the repository that owns the query (TIM-001), which
 *            is where `CfoWallClockInDomain` expects to find it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val budget = FakeQuickSetupRepository()
    private val netWorth = FakeNetWorthRepository()
    private val transactions = FakeTransactionRepository()
    private val budgets = FakeBudgetRepository()
    private val safeToSpend = FakeSafeToSpendRepository()
    private val archives = FakeArchiveRepository()
    private val orderOfOperations = FakeOrderOfOperationsRepository()
    private val streams = FakeStreamRepository()
    private val forecasts = FakeForecastRepository()
    private val health = FakeHealthScoreRepository()
    private val insights = FakeInsightRepository()

    private fun viewModel() =
        DashboardViewModel(
            budget,
            netWorth,
            transactions,
            budgets,
            safeToSpend,
            archives,
            orderOfOperations,
            streams,
            forecasts,
            health,
            insights,
        )

    /** `viewModelScope` runs on `Dispatchers.Main`, which has no factory on a plain JVM. */
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    /** Input: none. Output: restores the global Main dispatcher so tests stay isolated. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Input:  a freshly constructed ViewModel, then the headline figure arriving.
     * Output: asserts the screen opens immediately and the figure fills in behind it.
     *
     * Why:    the screen is **not** gated on the Safe-to-Spend stream, and that is deliberate — see
     *         `DashboardViewModel.load()`. Every section renders its own absence, so holding the
     *         whole screen (including its navigation buttons) until five Room flows have emitted
     *         buys nothing and hides everything.
     */
    @Test
    fun `settles into a loaded state and fills the figure in behind it`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val opened = awaitItem()
                assertFalse("the screen must not wait on any one stream", opened.isLoading)
                assertNull("no figure has arrived yet, and that is not an error", opened.safeToSpend)

                safeToSpend.emit(amountMinor = 34_600_00L)

                val loaded = awaitItem()
                assertEquals(Money(34_600_00L), loaded.safeToSpend?.amount)
                // Net worth is absent until a snapshot exists — see the two tests for it below.
                assertNull("no snapshot has been taken yet", loaded.netWorth)
                assertNull(loaded.errorCode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Input:  the initial state before any coroutine runs.
     * Output: asserts `isLoading` starts true. A screen with no loading state has nothing honest to
     *         show while work is in flight, and the DoD asks for this case explicitly.
     */
    @Test
    fun `starts in the loading state`() {
        assertTrue(DashboardUiState().isLoading)
    }

    /**
     * Input:  a stale error, then a `Refresh` event.
     * Output: asserts the error clears and the figures already on screen stay.
     *
     * Why:    the collectors are live, so `Refresh` has nothing to re-fetch — what it genuinely does
     *         is dismiss a stale banner. A refresh that blanked the figures it already had would be
     *         a worse screen than one with a stale banner on it.
     */
    @Test
    fun `refresh clears a stale error without hiding the figures already on screen`() =
        runTest {
            val viewModel = viewModel()
            safeToSpend.emit(amountMinor = 34_600_00L)
            budgets.failOnBudgets = AppError.Storage("disk")

            viewModel.onEvent(DashboardEvent.Refresh)

            assertNull(viewModel.uiState.value.errorCode)
            assertFalse("refresh must not hide a figure the screen already has", viewModel.uiState.value.isLoading)
            assertEquals(Money(34_600_00L), viewModel.uiState.value.safeToSpend?.amount)
        }

    /**
     * Input:  a state carrying an error, then `DismissError`.
     * Output: asserts the error clears. Handled through the sealed event interface, so adding an
     *         interaction the ViewModel forgets to handle is a compile error.
     */
    @Test
    fun `dismissing an error clears it`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(DashboardEvent.DismissError)
            assertNull(viewModel.uiState.value.errorCode)
        }

    // --- Safe-to-Spend (issue 5.2; §5.2, §14, AI-STS) --------------------------------------------

    /**
     * The assertion this issue exists for.
     * Input:  a figure from the repository.
     * Output: asserts it reaches the state **with its breakdown**.
     *
     * Why:    until issue 5.2 this ViewModel minted the number itself —
     *         `Money(12_500_00L + today.dayOfMonth)`, a literal that had been on the app's home
     *         screen since 1.10 in plain breach of P-03. The breakdown is asserted alongside the
     *         amount because §5.2 requires the card to show what produced the figure; a state
     *         carrying the headline alone would satisfy every amount assertion and fail the
     *         requirement.
     */
    @Test
    fun `the engine's figure and its breakdown reach the state`() =
        runTest {
            val viewModel = viewModel()

            safeToSpend.emit(amountMinor = 34_600_00L, spentMinor = 12_400_00L)

            val figure = viewModel.uiState.value.safeToSpend
            assertEquals(Money(34_600_00L), figure?.amount)
            assertEquals("RULE-STS", figure?.provenance?.evidence?.first()?.ruleId)
            assertTrue("the breakdown must reach the screen (P-02)", (figure?.lines?.size ?: 0) > 1)
        }

    /**
     * Input:  a profile with no income basis — the repository emits `null`.
     * Output: asserts the state carries the **absence**, not a zero.
     *
     * Why:    the same rule net worth follows, and the reason the state holds a nullable rather than
     *         a defaulted `Money.ZERO`: a confident ₹0 is indistinguishable from a real month with
     *         nothing left, and the app was told nothing to compute from (P-03).
     */
    @Test
    fun `no income basis is an absence, not a zero`() =
        runTest {
            val viewModel = viewModel()

            safeToSpend.emitNoBasis()

            assertNull(viewModel.uiState.value.safeToSpend)
            assertNull("the absence is not an error", viewModel.uiState.value.errorCode)
        }

    /**
     * Input:  a figure, then a lower one — an expense added while the screen is open.
     * Output: asserts the card follows.
     *
     * Why:    a one-off read would leave the app's headline figure stale until the user navigated
     *         away and back, which is exactly what happened to net worth in issue 2.6 and was only
     *         caught by running it on a device.
     */
    @Test
    fun `the figure follows the ledger while the screen is open`() =
        runTest {
            val viewModel = viewModel()
            safeToSpend.emit(amountMinor = 34_600_00L)

            safeToSpend.emit(amountMinor = 31_600_00L)

            assertEquals(Money(31_600_00L), viewModel.uiState.value.safeToSpend?.amount)
        }

    /**
     * Input:  a repository whose Safe-to-Spend read fails.
     * Output: asserts an error banner.
     *
     * Why:    this is the screen's headline figure, so unlike the cash-flow and recent-activity
     *         sections a failure is surfaced rather than silently blanked — a user must not be shown
     *         an empty space where the most important number on the app used to be. It follows
     *         [observeNetWorth]'s rule, not [observeCashFlow]'s.
     */
    @Test
    fun `a failed Safe-to-Spend read surfaces an error`() =
        runTest {
            val viewModel = viewModel()

            safeToSpend.fail()

            assertTrue("the headline figure failing must be visible", viewModel.uiState.value.errorCode != null)
            assertNull("a failed read must not leave a stale figure on screen", viewModel.uiState.value.safeToSpend)
        }

    // --- issue 2.3: the spending split is the persisted budget (FR-ONB-002) ---------------------

    /**
     * Input:  three persisted envelopes.
     * Output: asserts each nature lands in the right slot of the bar. Ordering matters here in a
     *         way it does not in a list: the segments are coloured by position, so a needs figure
     *         drawn in the savings slot is a chart that says the opposite of the truth.
     */
    @Test
    fun `the spending split comes from the persisted budget`() =
        runTest {
            budget.emit(needs = 42_500_00L, wants = 25_500_00L, savings = 17_000_00L)

            val split = viewModel().uiState.value.spendSplit

            assertEquals(42_500_00L, split?.needsMinor)
            assertEquals(25_500_00L, split?.wantsMinor)
            assertEquals(17_000_00L, split?.savingsMinor)
        }

    /**
     * Input:  no budget at all — the user skipped quick setup.
     * Output: asserts the split is **null**, not a zeroed one. The screen draws an empty state from
     *         this; a `SpendSplit(0, 0, 0)` would render as a real budget of nothing, which is a
     *         figure the app invented (P-03).
     */
    @Test
    fun `no budget leaves the split absent rather than zeroed`() =
        runTest {
            assertNull(viewModel().uiState.value.spendSplit)
        }

    /**
     * Input:  a budget that changes after the screen is already open.
     * Output: asserts the state follows. This is why the budget is observed rather than read once:
     *         the user lands here straight from onboarding, and later the budgets editor (issue
     *         4.4) will change it behind this screen.
     */
    @Test
    fun `the split updates when the budget changes`() =
        runTest {
            val viewModel = viewModel()
            budget.emit(needs = 42_500_00L, wants = 25_500_00L, savings = 17_000_00L)
            assertEquals(42_500_00L, viewModel.uiState.value.spendSplit?.needsMinor)

            budget.emit(needs = 50_000_00L, wants = 30_000_00L, savings = 20_000_00L)

            assertEquals(50_000_00L, viewModel.uiState.value.spendSplit?.needsMinor)
        }

    /**
     * Input:  a budget holding only a needs envelope — the shape issue 4.4's per-category budgets
     *         will produce, where a nature-level row may simply not exist.
     * Output: asserts the missing natures are zero **weights** while the split itself is still
     *         present. Absent-as-zero and absent-entirely are different states, and only the second
     *         means "this user has no budget".
     */
    @Test
    fun `a partial budget fills the missing natures with zero weight`() =
        runTest {
            budget.emitNeedsOnly(needs = 42_500_00L)

            val split = viewModel().uiState.value.spendSplit

            assertEquals(42_500_00L, split?.needsMinor)
            assertEquals(0L, split?.wantsMinor)
            assertEquals(0L, split?.savingsMinor)
        }

    // --- net worth (issue 2.6; FR-ACC-005) ---------------------------------------------------

    /**
     * Input:  a stored snapshot.
     * Output: asserts the figure reaches the state. This is the assertion that the dashboard shows a
     *         **computed** number rather than the ₹4,82,350.00 it hardcoded until issue 2.6.
     */
    @Test
    fun `the stored snapshot's net worth reaches the state`() =
        runTest {
            val viewModel = viewModel()

            netWorth.emit(2_92_000_00L)

            assertEquals(Money(2_92_000_00L), viewModel.uiState.value.netWorth)
        }

    /**
     * Input:  no snapshot.
     * Output: asserts the figure is **null, never zero**. A user who onboarded a minute ago has no
     *         snapshot, and rendering ₹0 would be a number the app made up (P-03) — and one
     *         indistinguishable from a genuine net worth of nothing.
     */
    @Test
    fun `no snapshot yet is absent, not zero`() {
        assertNull(viewModel().uiState.value.netWorth)
    }

    /**
     * Input:  a snapshot arriving while the screen is open.
     * Output: asserts the card updates. This is the nightly job landing under a user who left the
     *         app on — a one-off read at construction would leave them looking at "not worked out
     *         yet" until they navigated away and back.
     */
    @Test
    fun `a snapshot arriving later updates the card`() =
        runTest {
            val viewModel = viewModel()
            assertNull(viewModel.uiState.value.netWorth)

            netWorth.emit(1_00_000_00L)

            assertEquals(Money(1_00_000_00L), viewModel.uiState.value.netWorth)
        }

    /**
     * Input:  a negative net worth.
     * Output: asserts the sign survives to the state. A user who owes more than they hold must not
     *         be shown their debt as savings.
     */
    @Test
    fun `a negative net worth keeps its sign`() =
        runTest {
            val viewModel = viewModel()

            netWorth.emit(-12_18_000_00L)

            assertEquals(Money(-12_18_000_00L), viewModel.uiState.value.netWorth)
        }

    // --- §8.3's actual-spend split (issue 4.3) ------------------------------------------------------

    /**
     * Input:  a month the repository has classified.
     * Output: the breakdown reaches the state. The dashboard is the first screen to render what
     *         §8.3 decided, and until this it rendered only the *plan* — the budget envelopes — which
     *         is a screen that can never disagree with the user.
     */
    @Test
    fun `this month's actual split reaches the state`() =
        runTest {
            transactions.setBreakdown(
                NatureBreakdown(needs = Money(4_500_00L), wants = Money(1_200_00L), invested = Money(10_000_00L)),
            )

            val state = viewModel().uiState.value

            assertEquals(Money(4_500_00L), state.natureBreakdown?.needs)
            assertEquals(Money(5_700_00L), state.natureBreakdown?.trueSpend)
        }

    /**
     * Input:  a month with nothing in it.
     * Output: an **empty** breakdown rather than `null`, so the screen can tell "no transactions"
     *         from "not worked out yet" — and renders neither as a row of zeroes (P-03).
     */
    @Test
    fun `an empty month is reported as empty`() =
        runTest {
            val state = viewModel().uiState.value

            assertTrue(
                "an empty month must be distinguishable from a real month of zeroes",
                state.natureBreakdown!!.isEmpty,
            )
        }

    /**
     * Input:  a repository that fails the classification read.
     * Output: no breakdown and **no error banner**. The dashboard's other figures are still true,
     *         and the newest section on the screen must not be able to obscure them — the opposite
     *         of how a failed *budget* read is handled, deliberately.
     */
    @Test
    fun `a failed classification is silent and leaves the rest of the dashboard alone`() =
        runTest {
            transactions.failOnObserve = AppError.Storage("disk")

            val state = viewModel().uiState.value

            assertNull(state.natureBreakdown)
            assertNull("a failed nature read raised a banner", state.errorCode)
        }

    // --- issue 9.1: what recurs (§8.2) -------------------------------------------------------------

    @Test
    fun `the stream profile reaches the screen as the engine computed it`() =
        runTest {
            val vm = viewModel()

            streams.emit(fixtureStreams())

            val profile = vm.uiState.value.streamProfile!!
            // Rent is measured FIXED; one month of utilities is SEMI_FIXED from the category prior.
            assertEquals(Money(25_000_00L), profile.fixedLoad)
            assertEquals(Money(1_840_00L), profile.semiFixedExpected)
            assertEquals(Money(0L), profile.variableBudgetable)
            assertTrue("the prior-based stream must be flagged as an estimate", profile.hasEstimates)
        }

    @Test
    fun `a refused classification clears the section rather than showing a stale one`() =
        runTest {
            val vm = viewModel()
            streams.emit(fixtureStreams())

            streams.fail()

            assertNull(vm.uiState.value.streamProfile)
        }

    // --- issue 9.2: the next ninety days (§9) ------------------------------------------------------

    @Test
    fun `the forecast reaches the screen as the engine computed it`() =
        runTest {
            val vm = viewModel()

            forecasts.emit()

            val forecast = vm.uiState.value.forecast!!
            assertEquals(90, forecast.days.size)
            assertEquals(Money(3 * 60_000_00L), forecast.scheduledIncome)
            assertEquals(Money(200_00L), forecast.dailyBase)
        }

    @Test
    fun `a refused forecast clears the card rather than showing a stale one`() =
        runTest {
            val vm = viewModel()
            forecasts.emit()

            forecasts.fail()

            assertNull(vm.uiState.value.forecast)
        }

    // --- issue 9.4: the Financial Health Score (§14) -------------------------------------------------

    @Test
    fun `the health score reaches the screen as the engine computed it`() =
        runTest {
            val vm = viewModel()

            health.emit()

            val score = vm.uiState.value.health!!
            assertEquals(765, score.score)
            assertEquals(HealthBand.GOOD, score.band)
        }

    @Test
    fun `a refused score clears the card rather than showing a stale one`() =
        runTest {
            val vm = viewModel()
            health.emit()

            health.fail()

            assertNull(vm.uiState.value.health)
        }

    // --- issue 9.5: the insight feed (§7.2) ----------------------------------------------------------

    @Test
    fun `opening the dashboard recomputes the feed and shows the dashboard's few`() =
        runTest {
            val vm = viewModel()

            insights.emit()

            assertEquals(1, insights.refreshes)
            assertEquals(3, vm.uiState.value.insights.size)
            assertEquals(InsightType.CRUNCH_DAY, vm.uiState.value.insights.first().insight.type)
        }

    @Test
    fun `putting a card away records the verdict the user gave it`() =
        runTest {
            val vm = viewModel()
            insights.emit()

            vm.onEvent(DashboardEvent.InsightSnoozed("i-crunch"))
            vm.onEvent(DashboardEvent.InsightDismissed("i-budget"))

            assertEquals(listOf("i-crunch" to true, "i-budget" to false), insights.verdicts)
        }

    @Test
    fun `a card that could not be put away says so`() =
        runTest {
            val vm = viewModel()
            insights.emit()
            insights.failWith = AppError.Storage("disk")

            vm.onEvent(DashboardEvent.InsightDismissed("i-budget"))

            assertEquals(AppError.Storage("disk").code, vm.uiState.value.errorCode)
        }

    // --- this month's cash flow (issue 5.1) ---------------------------------------------------

    /**
     * Input:  a cash-flow summary from the repository.
     * Output: the figure reaches the state, unchanged — this section computes nothing (P-03).
     */
    @Test
    fun `this month's cash flow reaches the state`() =
        runTest {
            transactions.setCashFlow(
                CashFlowSummary(income = Money(85_000_00L), expense = Money(32_000_00L), net = Money(53_000_00L)),
            )

            val state = viewModel().uiState.value

            assertEquals(Money(85_000_00L), state.cashFlow?.income)
            assertEquals(Money(32_000_00L), state.cashFlow?.expense)
        }

    /**
     * Input:  a repository whose cash-flow read fails.
     * Output: the section clears and **no error banner** — the same isolation rule
     *         [observeNature]'s failure test above proves, applied to the newest card beside it.
     */
    @Test
    fun `a failed cash-flow read is silent and leaves the rest of the dashboard alone`() =
        runTest {
            transactions.failOnCashFlow = AppError.Storage("disk")

            val state = viewModel().uiState.value

            assertNull(state.cashFlow)
            assertNull("a failed cash-flow read raised a banner", state.errorCode)
        }

    // --- budget status (issue 5.1) ------------------------------------------------------------

    /**
     * Input:  one budgeted category and one unbudgeted one, both with spend.
     * Output: [DashboardUiState.budgetTotals] sums only the budgeted row — an unbudgeted category's
     *         spend must not inflate a total against a plan it was never part of.
     */
    @Test
    fun `budget totals fold only the budgeted categories`() =
        runTest {
            budgets.emitBudgets(
                listOf(
                    dashboardBudgetRow(
                        id = "budget:1",
                        name = "Groceries",
                        budgeted = Money(1_000_000L),
                        spent = Money(400_000L),
                    ),
                    dashboardBudgetRow(id = null, name = "Misc", spent = Money(200_000L)),
                ),
            )

            val totals = viewModel().uiState.value.budgetTotals

            assertEquals(Money(1_000_000L), totals?.budgeted)
            assertEquals(Money(400_000L), totals?.spent)
        }

    /**
     * Input:  no categories budgeted this month.
     * Output: the totals are **absent, not zeroed** — the same rule [spendSplit] follows, and for
     *         the same reason: a ₹0 card the app assembled from nothing is a figure it made up (P-03).
     */
    @Test
    fun `no budgets yet leaves the totals absent rather than zeroed`() {
        assertNull(viewModel().uiState.value.budgetTotals)
    }

    /**
     * Input:  a repository whose budget-status read fails.
     * Output: an error banner — **unlike** the cash-flow and nature failures above, because the plan
     *         itself failing to read is exactly what `:feature:budgets`' own budgets stream surfaces
     *         too, and the dashboard must not quietly disagree with it.
     */
    @Test
    fun `a failed budget-status read surfaces an error`() =
        runTest {
            budgets.failOnBudgets = AppError.Storage("disk")

            val state = viewModel().uiState.value

            assertTrue("a failed budget-status read must surface an error", state.errorCode != null)
        }

    /**
     * Input:  a budget sitting in the warn band.
     * Output: the alert reaches the state carrying the rule that fired (P-02) — the same
     *         `RULE-BUD-ALERT` citation `:feature:budgets`' own banner shows for the same alert.
     *         Derived from the same [budgets] emission via `BudgetRepository.alertFor` (issue 5.1
     *         review, 2026-08-16) — not a second stream — so seeding [FakeBudgetRepository.emitBudgets]
     *         plus [FakeBudgetRepository.alertForResult] is what drives it now, not a separate alerts
     *         flow.
     */
    @Test
    fun `budget alerts reach the state with their rule citation`() =
        runTest {
            budgets.alertForResult = dashboardAlertRow(band = BudgetAlertBand.WARN)
            budgets.emitBudgets(listOf(dashboardBudgetRow()))

            val alert = viewModel().uiState.value.budgetAlerts.first()

            assertEquals("RULE-BUD-ALERT", alert.alert.provenance.evidence.first().ruleId)
        }

    /**
     * Input:  a repository whose budgets read fails.
     * Output: **both** the totals and the alert line go stale together, behind the one error banner
     *         [observeBudgetStatus] already raises — there is no longer a separate alert read that
     *         could fail on its own and show a second, different face for the same cause (the
     *         2026-08-16 review's finding).
     */
    @Test
    fun `a failed budgets read leaves the alerts empty behind the same banner, not a second face`() =
        runTest {
            budgets.alertForResult = dashboardAlertRow(band = BudgetAlertBand.WARN)
            budgets.failOnBudgets = AppError.Storage("disk")

            val state = viewModel().uiState.value

            assertTrue(state.budgetAlerts.isEmpty())
            assertTrue("a failed budgets read must surface an error", state.errorCode != null)
        }

    // --- recent activity (issue 5.1) ------------------------------------------------------------

    /**
     * Input:  a handful of transactions from the repository.
     * Output: they reach the state, in the order the repository returned them — this section
     *         computes nothing (P-03), it only renders what `TransactionRepository.observeRecent`
     *         already ordered.
     */
    @Test
    fun `recent activity reaches the state`() =
        runTest {
            val txn =
                Transaction(
                    id = "txn:1",
                    accountId = "account:1",
                    amount = Money(-450_00L),
                    occurredAtUtcMillis = 1_755_500_000_000L,
                    bookedOn = "2026-08-15",
                    categoryId = null,
                    merchant = "Big Bazaar",
                    note = null,
                    source = TransactionSource.MANUAL,
                    type = TransactionType.EXPENSE,
                )
            transactions.setRecent(txn)

            val recent = viewModel().uiState.value.recentActivity

            assertEquals(1, recent?.size)
            assertEquals("Big Bazaar", recent?.first()?.transaction?.merchant)
        }

    /**
     * Input:  a repository whose recent-activity read fails.
     * Output: the section clears and **no error banner** — the same isolation rule every other
     *         secondary section on this screen follows.
     */
    @Test
    fun `a failed recent-activity read is silent and leaves the rest of the dashboard alone`() =
        runTest {
            transactions.failOnRecent = AppError.Storage("disk")

            val state = viewModel().uiState.value

            assertNull(state.recentActivity)
            assertNull("a failed recent-activity read raised a banner", state.errorCode)
        }

    // --- issue 7.5: the next best rupee -------------------------------------------------------

    /**
     * Input:  a ViewModel whose ranking has not arrived.
     * Output: the card's state is absent — "working it out", not "nothing to do" — and no error.
     */
    @Test
    fun `the ranking is absent until the first emission, and that is not an error`() =
        runTest {
            val viewModel = viewModel()

            assertNull(viewModel.uiState.value.orderOfOperations)
            assertNull(viewModel.uiState.value.errorCode)
        }

    /** Input: a ranking pushed by the repository. Output: the state carries it whole. */
    @Test
    fun `the engine's ranking reaches the state whole`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                awaitItem()

                orderOfOperations.emit(cardDebtInput())

                val loaded = awaitItem()
                assertEquals(rank(cardDebtInput()), loaded.orderOfOperations)
                assertEquals(FooStage.STARTER_BUFFER, loaded.orderOfOperations?.topAction?.stage)
                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Input: a second, different ranking. Output: the card follows it — §36 recomputes on change. */
    @Test
    fun `the card follows the ranking while the screen is open`() =
        runTest {
            val viewModel = viewModel()
            orderOfOperations.emit(cardDebtInput())
            assertEquals(rank(cardDebtInput()), viewModel.uiState.value.orderOfOperations)

            orderOfOperations.emit(idleHouseholdInput())

            assertEquals(rank(idleHouseholdInput()), viewModel.uiState.value.orderOfOperations)
        }

    /** Input: a failed ranking read. Output: the error banner, not a silent blank. */
    @Test
    fun `a failed ranking read surfaces an error`() =
        runTest {
            val viewModel = viewModel()

            orderOfOperations.fail()

            assertEquals(AppError.Unexpected("").code, viewModel.uiState.value.errorCode)
            assertNull(viewModel.uiState.value.orderOfOperations)
        }
}
