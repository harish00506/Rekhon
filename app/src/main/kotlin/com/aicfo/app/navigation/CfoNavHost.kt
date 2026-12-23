package com.aicfo.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aicfo.domain.engines.tax.TaxMode
import com.aicfo.feature.accounts.AccountEditorScreen
import com.aicfo.feature.accounts.AccountsActions
import com.aicfo.feature.accounts.AccountsScreen
import com.aicfo.feature.accounts.AllocationScreen
import com.aicfo.feature.accounts.HoldingsScreen
import com.aicfo.feature.advisor.AdvisorScreen
import com.aicfo.feature.advisor.DebtOverviewScreen
import com.aicfo.feature.advisor.SimulatorsScreen
import com.aicfo.feature.budgets.BudgetsScreen
import com.aicfo.feature.budgets.PlanLinks
import com.aicfo.feature.categories.CategoriesScreen
import com.aicfo.feature.chat.ChatScreen
import com.aicfo.feature.dashboard.DashboardActions
import com.aicfo.feature.dashboard.DashboardScreen
import com.aicfo.feature.dashboard.DataExportScreen
import com.aicfo.feature.dashboard.OrderOfOperationsActions
import com.aicfo.feature.dashboard.OrderOfOperationsScreen
import com.aicfo.feature.dashboard.ReportsScreen
import com.aicfo.feature.emergencyfund.EmergencyFundScreen
import com.aicfo.feature.goals.GoalDetailScreen
import com.aicfo.feature.goals.GoalsScreen
import com.aicfo.feature.market.OpportunityScreen
import com.aicfo.feature.onboarding.OnboardingScreen
import com.aicfo.feature.owned.OwnedScreen
import com.aicfo.feature.settings.ConsentsScreen
import com.aicfo.feature.settings.EraseScreen
import com.aicfo.feature.settings.SettingsActions
import com.aicfo.feature.settings.SettingsScreen
import com.aicfo.feature.tax.TaxScreen
import com.aicfo.feature.transactions.AddTransactionScreen
import com.aicfo.feature.transactions.ReceiptReviewScreen
import com.aicfo.feature.transactions.SmsDraftsScreen
import com.aicfo.feature.transactions.TransactionsScreen
import com.aicfo.feature.vehicle.VehiclesScreen

/**
 * The app's single navigation graph (ARC-001).
 *
 * Why:  §21.2 puts cross-feature routing here and nowhere else. This is the only file in the
 *       codebase that imports two feature modules, which is what keeps the features independent
 *       of each other — each exposes a plain composable and receives its navigation actions as
 *       lambdas, so no feature holds a `NavController` or knows a sibling exists.
 * What: builds the `NavHost` and connects each destination's actions to [CfoRoute] targets.
 * Result: adding a screen means adding a route and one line here — and forgetting to register a
 *       route is a compile error, not a crash at runtime.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-07-25 — Issue 2.1: the start destination is now decided at launch, because a new
 *            install must land on onboarding rather than an empty dashboard.
 *            2026-07-28 — Issue 2.4: onboarding gained a second exit — into the demo.
 *            2026-07-28 — Issue 2.5: accounts, and the first destination that takes an argument.
 *            2026-08-02 — Issue 3.1: the add-transaction destination the global FAB opens.
 *            2026-08-06 — Issue 3.8: the receipt review destination, reached from the add screen.
 *            2026-08-11 — Issue 4.4: the budgets destination, reached from the dashboard.
 *
 * Input:  [startDestination] — decided by `MainViewModel` from the stored onboarding flag;
 *         [modifier]; [navController] — hoisted so a test or a preview can supply its own;
 *         [onEraseComplete] — what to do once an erase has destroyed this installation's keys
 *         (issue 11.4). It is a parameter rather than a call into the platform from here because
 *         ending a process is the host's business, and because a test must be able to observe that
 *         it was asked for without the test process exiting. The default does nothing, which is the
 *         right default for a preview and wrong for the real app — `MainActivity` supplies the one
 *         that matters.
 * Output: the navigation host.
 */
@Composable
fun CfoNavHost(
    startDestination: CfoRoute,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    onEraseComplete: () -> Unit = {},
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        onboardingDestination(navController)
        composable<CfoRoute.Dashboard> {
            DashboardScreen(
                actions =
                    DashboardActions(
                        onNavigateToTransactions = { navController.navigate(CfoRoute.Transactions) },
                        onNavigateToAddTransaction = { navController.navigate(CfoRoute.AddTransaction) },
                        onNavigateToBudgets = { navController.navigate(CfoRoute.Budgets) },
                        onNavigateToGoals = { navController.navigate(CfoRoute.Goals) },
                        onNavigateToEmergencyFund = { navController.navigate(CfoRoute.EmergencyFund) },
                        onNavigateToOrderOfOperations = { navController.navigate(CfoRoute.OrderOfOperations) },
                        onNavigateToPurchaseAdvisor = { navController.navigate(CfoRoute.PurchaseAdvisor) },
                        onNavigateToChat = { navController.navigate(CfoRoute.Chat) },
                        onNavigateToDebts = { navController.navigate(CfoRoute.Debts) },
                        // ADR-0084: offered only while the tax surface is on.
                        onNavigateToTax = { navController.navigate(CfoRoute.Tax) }.takeIf { TaxMode.IS_ENABLED },
                    ),
            )
        }
        composable<CfoRoute.Transactions> {
            TransactionsScreen(
                onManageCategories = { navController.navigate(CfoRoute.Categories) },
            )
        }
        planningDestinations(navController)
        planAndReportsTabs(navController)
        adviceDestinations(navController)
        captureDestinations(navController)
        accountsDestinations(navController)
        ownedDestination(navController)
        settingsDestinations(navController, onEraseComplete)
    }
}

/**
 * The two screens where the user edits the plan rather than the ledger (issues 4.1, 4.4).
 *
 * Why:  extracted from [CfoNavHost] because issue 4.4's route took that function past detekt's
 *       40-line limit — the same pressure that produced [captureDestinations] and
 *       [onboardingDestination], and the same kind of seam rather than an arbitrary cut. These two
 *       belong together: the taxonomy decides what a payment *is*, budgets decide what each of those
 *       categories *should cost*, and the second is meaningless without the first.
 * What: registers `Categories` (its tab moved to Reports, ADR-0085) and the planning screens.
 * Result: [CfoNavHost] reads as a list of destinations again.
 * Changelog: 2026-08-11 — Extracted for issue 4.4.
 *
 * **Neither takes a [NavHostController]**, unlike the groups above, and that is what makes them a
 * pair rather than a bag: both are leaves. Each was pushed on top of the screen that sent the user
 * here, and the system Back is the only way out either needs.
 *
 * Input:  none. Output: none (registers destinations).
 */

private fun NavGraphBuilder.planningDestinations(navController: NavHostController) {
    composable<CfoRoute.Categories> { CategoriesScreen(onDone = { navController.popBackStack() }) }
    // Issue 7.1: a goal is the plan for the years after this month, so it sits with the budget
    // rather than with the accounts it will eventually be funded from.
    composable<CfoRoute.Goals> {
        GoalsScreen(
            onDone = { navController.popBackStack() },
            onOpenGoal = { goalId -> navController.navigate(CfoRoute.GoalDetail(goalId)) },
        )
    }

    // Issue 7.4: a leaf of the goals screen. It is a route rather than a section of the goal card
    // because that card already carries three different "monthly" figures, and the 7.3 session
    // recorded what adding a fourth measurement to a crowded card did to the sentences on it.
    composable<CfoRoute.GoalDetail> { GoalDetailScreen(onDone = { navController.popBackStack() }) }

    // Issue 7.2: beside the goals destination. §10.1 suggests pausing goals when the runway is
    // thin, so the screen that says so belongs within a tap of the screen it is about.
    composable<CfoRoute.Chat> {
        ChatScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Vehicles> {
        VehiclesScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Simulators> {
        SimulatorsScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.PurchaseAdvisor> {
        AdvisorScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.EmergencyFund> {
        EmergencyFundScreen(onDone = { navController.popBackStack() })
    }

    // Issue 7.5: with the plan, because it ranks the plan — the fund and the goals it links to are
    // this group's own screens.
    composable<CfoRoute.OrderOfOperations> {
        OrderOfOperationsScreen(
            actions =
                OrderOfOperationsActions(
                    onDone = { navController.popBackStack() },
                    onOpenGoals = { navController.navigate(CfoRoute.Goals) },
                    onOpenEmergencyFund = { navController.navigate(CfoRoute.EmergencyFund) },
                    onOpenAccounts = { navController.navigate(CfoRoute.Accounts) },
                ),
        )
    }
}

/**
 * The things you own (ADR-0090), reached from the Money tab.
 * Result: registers `Owned`; its buy-list link opens the Purchase Advisor. Input: [navController].
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
private fun NavGraphBuilder.ownedDestination(navController: NavHostController) {
    composable<CfoRoute.Owned> {
        OwnedScreen(
            onDone = { navController.popBackStack() },
            onOpenBuyList = { navController.navigate(CfoRoute.PurchaseAdvisor) },
        )
    }
}

/**
 * The accounts destinations (issue 6.3; §11).
 *
 * Why:  extracted from [CfoNavHost] because issue 6.3's holdings route took that function past
 *       detekt's 40-line limit — the same pressure that produced [captureDestinations], and the
 *       same kind of seam rather than an arbitrary cut. These three are reached from each other:
 *       the list opens the editor and the holdings, and both pop back to it.
 * What: registers `Accounts`, `Holdings` and `AccountEditor`.
 * Result: [CfoNavHost] reads as a list of destinations again.
 * Changelog: 2026-08-24 — Extracted for issue 6.3.
 *
 * Input:  [navController] — passed rather than captured so this stays a plain extension on the
 *         builder. Output: none (registers destinations).
 */
private fun NavGraphBuilder.accountsDestinations(navController: NavHostController) {
    composable<CfoRoute.Accounts> {
        AccountsScreen(
            actions =
                AccountsActions(
                    onAddAccount = { navController.navigate(CfoRoute.AccountEditor()) },
                    onEditAccount = { id -> navController.navigate(CfoRoute.AccountEditor(id)) },
                    onOpenHoldings = { id -> navController.navigate(CfoRoute.Holdings(id)) },
                    onOpenAllocation = { navController.navigate(CfoRoute.Allocation) },
                    onOpenDebts = { navController.navigate(CfoRoute.Debts) },
                    onOpenVehicles = { navController.navigate(CfoRoute.Vehicles) },
                    onOpenOwned = { navController.navigate(CfoRoute.Owned) },
                ),
        )
    }
    composable<CfoRoute.Allocation> {
        // popBackStack for the reason holdings gives: allocation was pushed on top of the list.
        AllocationScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Holdings> {
        // popBackStack for the reason the editor gives one destination up: holdings were pushed
        // on top of the list, so returning is a pop.
        HoldingsScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.AccountEditor> {
        // popBackStack, not navigate: the editor was pushed on top of the list, so returning is
        // a pop. Navigating would push a *second* list above the first, and Back would then walk
        // the user through every account they had edited.
        AccountEditorScreen(onDone = { navController.popBackStack() })
    }
}

/**
 * The three ways a transaction gets captured (issues 3.1, 3.8, 3.9).
 *
 * Why:  extracted from [CfoNavHost] because issue 3.9's route took that function past detekt's
 *       40-line limit — the same pressure that produced [onboardingDestination] below, and the same
 *       kind of seam rather than an arbitrary cut. These are the typed path and its two automated
 *       alternatives: they are reached from each other rather than from the nav bar, and all three
 *       pop back to whatever was underneath.
 * What: registers `AddTransaction`, `ReceiptReview` and `SmsDrafts`.
 * Result: [CfoNavHost] reads as a list of destinations again.
 * Changelog: 2026-08-07 — Extracted for issue 3.9.
 *
 * Input:  [navController] — passed rather than captured so this stays a plain extension on the
 *         builder. Output: none (registers destinations).
 */
private fun NavGraphBuilder.captureDestinations(navController: NavHostController) {
    composable<CfoRoute.AddTransaction> {
        // popBackStack for the same reason the account editor does: the capture screen was pushed on
        // top of whatever the user was looking at, and saving must return them there — the FAB is
        // global, so "wherever they were" is genuinely any destination.
        AddTransactionScreen(
            onDone = { navController.popBackStack() },
            onScanReceipt = { navController.navigate(CfoRoute.ReceiptReview) },
            onReviewSms = { navController.navigate(CfoRoute.SmsDrafts) },
        )
    }
    composable<CfoRoute.ReceiptReview> {
        // popBackStack, not a pop back to the dashboard: the add screen is still underneath, so a
        // user who scanned a receipt and changed their mind lands back on the form they had already
        // started filling in (issue 3.8).
        ReceiptReviewScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.SmsDrafts> {
        // popBackStack, like the receipt screen above and for the same reason (issue 3.9).
        SmsDraftsScreen(
            onDone = { navController.popBackStack() },
            // ADR-0085: consent off is a doorway, not a dead end.
            onOpenConsents = { navController.navigate(CfoRoute.Consents) },
        )
    }
}

/**
 * The onboarding destination and its two exits (issues 2.1, 2.4).
 *
 * Why:  extracted from [CfoNavHost] when issue 2.5's two destinations pushed that function past
 *       detekt's 40-line limit. The seam is a real one: this is the only destination with more than
 *       one way out, and both of its `popUpTo` decisions need explaining, while every other
 *       destination is a single line.
 * What: registers `CfoRoute.Onboarding` with its finished and demo exits.
 * Result: [CfoNavHost] reads as a list of destinations again.
 * Changelog: 2026-07-28 — Extracted for issue 2.5.
 *
 * Input:  [navController] — the graph's controller, passed rather than captured so this stays a
 *         plain extension on the builder. Output: none (registers a destination).
 */
private fun NavGraphBuilder.onboardingDestination(navController: NavHostController) {
    composable<CfoRoute.Onboarding> {
        OnboardingScreen(
            onFinished = {
                // inclusive: onboarding is finished, so Back must not return to it — a user
                // stepping back into a completed first-run flow would be able to overwrite the
                // profile they just made.
                navController.navigate(CfoRoute.Dashboard) {
                    popUpTo<CfoRoute.Onboarding> { inclusive = true }
                }
            },
            // Issue 2.4: also inclusive, and for a different reason. Onboarding was *not*
            // completed — no profile exists — so a Back into it would show a half-answered flow
            // behind the demo banner. The way back is the banner's Exit action, which returns
            // here from the top.
            onDemoStarted = {
                navController.navigate(CfoRoute.Dashboard) {
                    popUpTo<CfoRoute.Onboarding> { inclusive = true }
                }
            },
        )
    }
}

/**
 * The two §30/§19 screens that score rather than list (issues 10.5, 10.7).
 * Why:    split from [planningDestinations] when it reached detekt's length limit — and they do
 *         belong together: both answer a question about today rather than showing a ledger.
 * Result: the destinations are registered. Input: [navController]. Output: none.
 * Changelog: 2026-09-27 — Split out for issue 10.7.
 */
private fun NavGraphBuilder.adviceDestinations(navController: NavHostController) {
    composable<CfoRoute.Opportunity> {
        OpportunityScreen(onDone = { navController.popBackStack() })
    }
}

/**
 * Settings and the two pages reached from it (issues 11.3, 11.4; ARC-001).
 *
 * Why:    settings, the consents dashboard and the erase page used to sit inside
 *         `accountsDestinations`, which was never where they belonged — they were there because
 *         settings was once one screen and the group had room. Issue 11.4 added the third and pushed
 *         that function past detekt's length limit, which is the honest moment to split by subject
 *         rather than trim a line.
 * What:   the three privacy-and-preferences destinations.
 * Result: a group whose name says what is in it.
 * Input:  [navController]; [onEraseComplete] — issue 11.4, see [CfoNavHost]. Output: none
 *         (registers destinations).
 * Changelog: 2026-10-01 — Created for issue 11.4.
 */
private fun NavGraphBuilder.settingsDestinations(
    navController: NavHostController,
    onEraseComplete: () -> Unit,
) {
    composable<CfoRoute.Settings> {
        // popBackStack for the reason every pushed screen here gives: settings went on top.
        SettingsScreen(
            onDone = { navController.popBackStack() },
            actions =
                SettingsActions(
                    onNavigateToConsents = { navController.navigate(CfoRoute.Consents) },
                    onNavigateToErase = { navController.navigate(CfoRoute.Erase) },
                    onNavigateToDataExport = { navController.navigate(CfoRoute.DataExport) },
                ),
        )
    }
    composable<CfoRoute.DataExport> {
        DataExportScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Consents> {
        ConsentsScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Erase> {
        // Issue 11.4: `onErased` ends the process rather than navigating. Every handle this process
        // holds points at a database whose key no longer exists, so going back to a dashboard would
        // be a sequence of crashes dressed up as navigation. The app starts clean next launch, which
        // is exactly what the user asked for.
        EraseScreen(
            onDone = { navController.popBackStack() },
            onErased = onEraseComplete,
        )
    }
}

/**
 * The Plan and Reports tab roots (ADR-0085).
 * Why:    split out of [planningDestinations] when the Plan tab gained its links and the Reports tab
 *         its own screen, which took that function past detekt's forty-line ceiling (§21.6).
 * What: registers `Budgets` with its planning links, `Reports` with its way to the categories, and
 *       the debt and tax screens those tabs (and the home screen) lead to.
 * Result: two composable destinations. Input: [navController]. Output: none.
 * Changelog: 2026-11-29 — Created (ADR-0085).
 */
private fun NavGraphBuilder.planAndReportsTabs(navController: NavHostController) {
    composable<CfoRoute.Debts> {
        DebtOverviewScreen(
            onDone = { navController.popBackStack() },
            onOpenSimulators = { navController.navigate(CfoRoute.Simulators) },
        )
    }
    composable<CfoRoute.Tax> {
        TaxScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Budgets> {
        // ADR-0085: the Plan tab is the planning hub — budgets, then everything else that plans.
        BudgetsScreen(
            planLinks =
                PlanLinks(
                    onOpenGoals = { navController.navigate(CfoRoute.Goals) },
                    onOpenEmergencyFund = { navController.navigate(CfoRoute.EmergencyFund) },
                    onOpenTax = { navController.navigate(CfoRoute.Tax) }.takeIf { TaxMode.IS_ENABLED },
                    onOpenCalculator = { navController.navigate(CfoRoute.Simulators) },
                    onOpenOpportunity = { navController.navigate(CfoRoute.Opportunity) },
                ),
            // A budget is set on a category being spent in; with none yet, recording a spend is
            // the way forward (onboarding walk, 2026-12-04).
            onRecordSpend = { navController.navigate(CfoRoute.AddTransaction) },
        )
    }
    composable<CfoRoute.Reports> {
        ReportsScreen(onManageCategories = { navController.navigate(CfoRoute.Categories) })
    }
}
