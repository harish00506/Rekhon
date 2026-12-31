package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoCategoryGlyph
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoSectionHeader
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.CfoTourTarget
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.cfoTourTarget
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.CategoryBudgetAlert
import kotlinx.coroutines.launch

/**
 * The dashboard (ARC-004) — the app's home screen.
 *
 * Why:  the reference for every screen that follows. Two rules are visible in its shape: the
 *       composable is a **function of state** with no logic of its own, and navigation arrives as
 *       a lambda rather than a `NavController`, so `:feature:dashboard` never learns that
 *       `:feature:transactions` exists (ARC-001).
 * What: a stateful entry point that collects the ViewModel, and a stateless body that renders a
 *       [DashboardUiState].
 * Result: a screen that can be previewed, screenshot-tested and reasoned about without Hilt or
 *       navigation.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-11-29 — Pull-to-refresh replaces the Refresh button; the archive left (ADR-0085).
 *            2026-12-27 — The pull indicator goes away again ([RefreshBox]).
 *
 * The figures are placeholders until issues 5.1/5.2; the structure is not.
 *
 * Input:  [actions] — where each navigation action goes; [modifier]; [viewModel] — supplied by
 *         Hilt, overridable in tests.
 * Output: the rendered screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    actions: DashboardActions,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    // collectAsStateWithLifecycle, not collectAsState: the screen must stop collecting when it is
    // not visible, or a backgrounded app keeps doing work the user cannot see.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Laws-of-UX review (Jakob's law): pull down to refresh, as every other app does, instead of a
    // Refresh button at the foot of the screen. The archive moved to the You tab (BackupScreen).
    RefreshBox(
        isRefreshing = uiState.isLoading,
        onRefresh = { viewModel.onEvent(DashboardEvent.Refresh) },
        modifier = modifier,
    ) {
        DashboardContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            actions = actions,
            rentCard = { RentCardRoute() },
        )
    }
}

/**
 * Pull-to-refresh for a refresh that finishes at once.
 * Why:    Material hides its indicator when `isRefreshing` goes from true to false. Every figure here
 *         is already live, so a refresh only clears an error and the flag never turns true: after a
 *         full pull the indicator stayed over the screen's title.
 * Result: the content; the indicator retracts as soon as [onRefresh] has run.
 * Input:  [isRefreshing]; [onRefresh]; [modifier]; [state] — passed in by a test; [content].
 * Output: none. Changelog: 2026-12-27 — Created (design-skill pass).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            onRefresh()
            scope.launch { state.animateToHidden() }
        },
        modifier = modifier,
        state = state,
    ) { content() }
}

/**
 * The dashboard's body, with no dependencies of its own.
 * Why:    stateless, so a preview or a screenshot test can render any state — including loading and
 *         error — without constructing a ViewModel.
 * Result: the rendered content.
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [actions] — where each button goes;
 *         [modifier]; [rentCard] — a slot, because it has its own ViewModel.
 * Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-08-11 — Issue 4.4: the three navigation lambdas became [DashboardActions].
 *            2026-11-25 — Rekhon redesign (ADR-0083): safe-to-spend hero, section headers, the
 *            budgets button moved to the Plan tab.
 *            2026-11-29 — Laws-of-UX review (ADR-0085): five blocks — setup checklist, hero, needs
 *            you, this month, explore. Analysis to the Reports tab, archive to the You tab, Refresh
 *            became pull-to-refresh.
 *            2026-12-19 — Fourth Home review: the needs-you block under one heading.
 *            2026-12-27 — The error line is announced ([ErrorLine]).
 *            2026-12-30 — The rent question (ADR-0097).
 */
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    onEvent: (DashboardEvent) -> Unit,
    actions: DashboardActions,
    modifier: Modifier = Modifier,
    rentCard: @Composable () -> Unit = {},
) {
    Column(
        // Issue 5.1: the reference implementation (1.10) never scrolled — it had four rows. This
        // issue's three added sections are what first pushed the bottom of the screen, including
        // every navigation button, past the fold; without this the buttons render but are
        // unreachable on any device shorter than the content, found by running the app, not by a
        // test (no Compose UI test measures a real screen height against real content).
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoScreenHeader(title = stringResource(R.string.dashboard_title))

        if (uiState.isLoading) {
            // Doherty threshold (ADR-0085): visible motion at once, so a wait reads as work.
            LoadingLines(stringResource(R.string.dashboard_loading))
            return@Column
        }

        if (uiState.errorCode != null) {
            ErrorLine(stringResource(R.string.dashboard_error))
        }

        // Laws-of-UX review (2026-11-29): at most five blocks, in the order a person needs them.
        // Zeigarnik + goal-gradient: an unfinished setup is listed, with progress, until it is done.
        SetupChecklist(SetupProgress.of(uiState), actions)
        // One number, its working one tap away (Miller's law, P-02).
        MoneySummary(uiState, actions)
        // Right under the figure it would change (ADR-0097); gone once it is answered.
        rentCard()
        // "Needs you", under one heading (rule C, 2026-12-19): the next best rupee, then the few
        // insights that need a decision.
        NeedsYouSection(uiState = uiState, onEvent = onEvent, actions = actions)
        // "This month": the two things checked daily. The analysis moved to the Reports tab.
        BudgetStatusSection(uiState, actions)
        RecentActivitySection(uiState, actions)
        DestinationButtons(actions = actions)
    }
}

/**
 * The budget summary card, or the empty state when nothing is planned yet (issue 5.1; FR-DASH-*).
 * Why:    the totals come from [DashboardUiState.budgetTotals], already folded (P-03) — this only
 *         renders them. Unlike [CashFlowSection] this always shows its label, matching
 *         [SpendSplitSection]'s choice: the empty case here has an action ("set one from Your
 *         budgets"), so it is worth a line rather than silence.
 * Result: the card, or the empty-state line. Input: [uiState]. Output: none.
 * Changelog: 2026-08-15 — Created for issue 5.1.
 *            2026-11-29 — Laws-of-UX review: the empty state carries a button to the Plan tab.
 *            2026-12-09 — Third pass (Hick's law): no empty state at all — with no budget the setup
 *            checklist's "Set your first budget" row is already on screen, so this was a second
 *            button for one job. "See all" in the header, as Recent activity has (consistency).
 *            2026-12-19 — Fourth pass: in a card with a bar (rule F), whole rupees (rule G), and
 *            only the alerts the insight feed has not raised (rule E).
 */
@Composable
private fun BudgetStatusSection(
    uiState: DashboardUiState,
    actions: DashboardActions,
) {
    // Null exactly when SetupProgress lists BUDGET as open, so the checklist carries the action.
    val totals = uiState.budgetTotals ?: return
    CfoSectionHeader(
        title = stringResource(R.string.dashboard_budget_status_label),
        actionLabel = stringResource(R.string.dashboard_see_all),
        onAction = actions.onNavigateToBudgets,
    )
    // Rule F (2026-12-19): a card, and the total drawn as a bar, as the Plan tab draws each budget.
    CfoCard(modifier = Modifier.fillMaxWidth()) {
        val alerts = uiState.budgetAlertsNotInFeed
        val values =
            stringResource(
                R.string.dashboard_budget_status_values,
                maskedWholeAmount(totals.spent),
                maskedWholeAmount(totals.budgeted),
            )
        Text(text = values, style = MaterialTheme.typography.bodyMedium)
        CfoProgressBar(
            fraction = totals.fillFraction(),
            contentDescription = values,
            tone =
                when {
                    totals.isOver -> CfoTone.NEGATIVE
                    alerts.isNotEmpty() -> CfoTone.WARNING
                    else -> CfoTone.ACCENT
                },
        )
        // Rule E: an alert the insight feed above already raised is not said again here.
        BudgetAlertsLine(alerts)
    }
}

/**
 * The "needs attention" line, with the rule that fired (issue 5.1; FR-BUD-004, P-02).
 * Why:    split out of [BudgetStatusSection] to stay within the 40-line limit (§21.6), and because
 *         it is the one figure on this card that a rule decided rather than a plain sum — the same
 *         citation `:feature:budgets`' own banner shows for the identical alert (`BudgetReviewCard`
 *         and `BudgetAlertBanner` set the precedent this copies).
 * Result: the count and its citation, or nothing when there is nothing to warn about.
 * Input:  [alerts]. Output: none.
 * Changelog: 2026-08-15 — Created for issue 5.1.
 *            2026-12-09 — The rule citation folds behind "How is this worked out?".
 */
@Composable
private fun BudgetAlertsLine(alerts: List<CategoryBudgetAlert>) {
    if (alerts.isEmpty()) return
    Text(
        text = pluralStringResource(R.plurals.dashboard_budget_alerts, alerts.size, alerts.size),
        style = MaterialTheme.typography.bodySmall,
        color = CfoTheme.extendedColors.warning,
    )
    val citation = alerts.first().alert.provenance.evidence.firstOrNull() ?: return
    // 2026-12-09: behind "How is this worked out?", as every other card on Home folds its rule
    // (consistency); still one tap away (P-02).
    CfoWorking {
        Text(
            text = stringResource(R.string.dashboard_reason_rule, citation.ruleId, citation.ruleVersion),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The recent-activity preview, or the empty state (issue 5.1; FR-DASH-*).
 * Why:    a preview only — [TransactionRepository.observeRecent]'s own doc comment is why this does
 *         not reintroduce the fixed-window mistake issue 3.6 fixed. "See all" is
 *         `DashboardActions.onNavigateToTransactions`, already on screen below this section.
 * Result: up to a handful of rows, newest first, or the empty-state line. Input: [uiState].
 * Output: none.
 * Changelog: 2026-08-15 — Created for issue 5.1.
 *            2026-11-29 — Laws-of-UX review: "See all" in the header; the empty state adds one.
 *            2026-12-09 — Third pass: no empty state; the setup checklist carries the action.
 *            2026-12-12 — Header tagged [TAG_RECENT_ACTIVITY] for the device smoke test.
 *            2026-12-19 — Rows in a card with category icons (fourth pass, rule F).
 *            2026-12-27 — TalkBack reads a row as one item, as the Reports rows are.
 *            2026-12-31 — The header is the Home tour's search stop.
 */
@Composable
private fun RecentActivitySection(
    uiState: DashboardUiState,
    actions: DashboardActions,
) {
    // Empty exactly when SetupProgress lists FIRST_TRANSACTION as open: the checklist's "Record your
    // first spend" row is the one way in (Hick's law, 2026-12-09), so nothing is drawn here.
    val recent = uiState.recentActivity?.takeIf { it.isNotEmpty() } ?: return
    CfoSectionHeader(
        title = stringResource(R.string.dashboard_recent_activity_label),
        actionLabel = stringResource(R.string.dashboard_see_all),
        onAction = actions.onNavigateToTransactions,
        // Home has two "See all" links (budgets, this one); the tag lets :app's smoke test pick
        // the one that opens the ledger without depending on their order on screen.
        modifier = Modifier.testTag(TAG_RECENT_ACTIVITY).cfoTourTarget(CfoTourTarget.SEARCH),
    )
    // Rule F (2026-12-19): rows in a card, each with its category's icon (rekhon rule 4).
    CfoCard(modifier = Modifier.fillMaxWidth()) {
        recent.forEach { row ->
            val transaction = row.transaction
            CfoListRow(
                title = transaction.merchant ?: stringResource(R.string.dashboard_recent_activity_unnamed),
                // DateFormatter, not the raw field: `bookedOn` is a stored ISO string (TIM-002), and
                // this rendered a literal "2026-08-15" to users until a 2026-08-16 review caught it.
                supporting = DateFormatter.day(transaction.bookedOn),
                leadingIcon = recentRowIcon(transaction.categoryId),
                modifier = Modifier.semantics(mergeDescendants = true) {},
                trailing = {
                    // A ledger row keeps the paise (rule G covers sentences, not rows).
                    CfoAmountText(
                        amount = transaction.amount,
                        contentDescription = maskedAmount(transaction.amount),
                    )
                },
            )
        }
    }
}

/**
 * The icon for a recent-activity row.
 * Why:    the row carries only the category id, not its name, so the seeded key is what can be
 *         matched ([CfoCategoryGlyph.bySeedKey]); a category the user made, or none yet, gets the
 *         plain receipt glyph rather than a guess (a wrong picture misleads).
 * Result: an icon, never `null`, so every row lines up. Input: [categoryId] — may be `null`.
 * Output: [ImageVector].
 * Changelog: 2026-12-19 — Created for the fourth Home review (rule F).
 */
private fun recentRowIcon(categoryId: String?): ImageVector =
    categoryId?.let { CfoCategoryGlyph.bySeedKey(it)?.icon } ?: CfoIcons.Receipt

/**
 * Where the dashboard's buttons go (ARC-001).
 *
 * Why:  three navigation lambdas as three parameters took [DashboardContent] to detekt's
 *       `LongParameterList` ceiling, and the ceiling was pointing at something real — a call site
 *       passing three same-shaped `() -> Unit` arguments positionally is one transposition away from
 *       sending a user to the wrong screen, and the compiler cannot help. Named fields on a value
 *       make the mistake unrepresentable.
 *
 *       **Still lambdas, not a `NavController`.** ARC-001 keeps routing in `:app`'s nav graph; this
 *       type only groups the callbacks, so the module still does not know another feature exists.
 * What: one callback per destination reachable from the dashboard.
 * Result: adding a fourth destination is a field here rather than a fourth parameter there.
 * Changelog: 2026-08-11 — Created for issue 4.4, when budgets became the third destination.
 *
 * Input:  [onNavigateToTransactions] — the full list; [onNavigateToAddTransaction] — the empty
 *         states' and setup checklist's way to record income or spending; [onNavigateToBudgets] —
 *         the Plan tab; [onNavigateToGoals]; [onNavigateToEmergencyFund];
 *         [onNavigateToOrderOfOperations] — issue 7.5's full ranking, behind the next-best-rupee card;
 *         [onNavigateToPurchaseAdvisor] — issue 10.1's §13 advisor; [onNavigateToChat] — issue
 *         10.5's assistant; [onNavigateToDebts] — the debt overview; [onNavigateToTax] — the regime
 *         comparison, `null` while `TaxMode` is off so the row is not offered.
 * Output: an immutable value.
 * Changelog: 2026-11-29 — Laws-of-UX review: accounts, settings, vehicles, opportunity and
 *            simulators left (each has a tab or a parent screen now); add-transaction, debts and
 *            tax arrived.
 */
@Immutable
data class DashboardActions(
    val onNavigateToTransactions: () -> Unit,
    val onNavigateToAddTransaction: () -> Unit,
    val onNavigateToBudgets: () -> Unit,
    val onNavigateToGoals: () -> Unit,
    val onNavigateToEmergencyFund: () -> Unit,
    val onNavigateToOrderOfOperations: () -> Unit,
    val onNavigateToPurchaseAdvisor: () -> Unit,
    val onNavigateToChat: () -> Unit,
    val onNavigateToDebts: () -> Unit,
    val onNavigateToTax: (() -> Unit)? = null,
)

/**
 * Test tag on the recent-activity header, whose "See all" opens the transaction list.
 * Why: `:app`'s `CfoSmokeTest` and `OfflineEndToEndTest` copy this literal (they cannot name
 * another module's `internal` symbols); change both together.
 */
internal const val TAG_RECENT_ACTIVITY = "dashboard_recent_activity"
