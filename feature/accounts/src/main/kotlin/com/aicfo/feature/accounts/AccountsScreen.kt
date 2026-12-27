package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoHeadlineAmountText
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.networth.NetWorthResult

/**
 * The accounts list (issue 2.5; FR-ACC-001, FR-ACC-007, ARC-004).
 *
 * Why:  the screen that finally makes the `account` table the user's rather than the demo's. It
 *       follows the dashboard's shape exactly: a stateful entry point that collects the ViewModel,
 *       a stateless body that renders a state, and navigation as lambdas rather than a
 *       `NavController` — so this module never learns another feature exists (ARC-001).
 * What: the list, the archived toggle, per-row actions, and the empty state.
 * Result: create, read, archive and delete are reachable in one screen.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *
 * Input:  [onAddAccount], [onEditAccount] — where the editor lives; [onOpenHoldings] — the
 *         holdings screen for one account (issue 6.3); [modifier]; [viewModel].
 * Output: the rendered screen.
 */
@Composable
fun AccountsScreen(
    actions: AccountsActions,
    modifier: Modifier = Modifier,
    viewModel: AccountsViewModel = hiltViewModel(),
) {
    // collectAsStateWithLifecycle, not collectAsState: a backgrounded screen must stop collecting.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AccountsContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        actions = actions,
        modifier = modifier,
    )
}

/**
 * The accounts list's body, with no dependencies of its own.
 * Why:    stateless, so a preview or a test can render any state — loading, empty, populated,
 *         error — without constructing a ViewModel.
 * Result: the rendered content.
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [onAddAccount]; [onEditAccount];
 *         [onOpenHoldings]; [modifier].
 * Output: the composition.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-03 — UI audit: the whole tab scrolls as one column.
 */
@Composable
fun AccountsContent(
    uiState: AccountsUiState,
    onEvent: (AccountsEvent) -> Unit,
    actions: AccountsActions,
    modifier: Modifier = Modifier,
) {
    // One scroll for the whole tab (UI audit 2026-12-03). The list used to be a LazyColumn of its
    // own under a fixed block of hero, buttons and links, so on a phone it got a sliver of the
    // screen, and an account's buttons sat under the tab bar where nothing could scroll them out.
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                // Before verticalScroll: the app is edge-to-edge, so the keyboard covers a field otherwise.
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoScreenHeader(title = stringResource(R.string.accounts_title))
        uiState.netWorth?.let { NetWorthHero(it) }

        uiState.errorCode?.let { code ->
            ErrorBanner(code = code, onDismiss = { onEvent(AccountsEvent.DismissError) })
        }

        CfoButton(text = stringResource(R.string.accounts_add), onClick = actions.onAddAccount)
        // ADR-0085: the Money tab is where people look for what they owe and what they own.
        MoneyLinks(actions)

        // Only once something investable exists. Offering "see allocation" to a user whose only
        // account is a savings account is offering a screen that can only say "nothing invested
        // yet" — the button would be the question and the screen the shrug.
        if (uiState.accounts.any { it.type in INVESTABLE_TYPES }) {
            CfoSecondaryButton(
                text = stringResource(R.string.allocation_open),
                onClick = actions.onOpenAllocation,
            )
        }

        ArchivedToggle(
            checked = uiState.showArchived,
            onCheckedChange = { onEvent(AccountsEvent.ToggleArchived(it)) },
        )

        AccountsList(uiState = uiState, actions = actions, onEvent = onEvent)
    }
}

/**
 * The accounts themselves, or the invitation when there are none.
 * Why:    split from [AccountsContent] when issue 6.3's holdings lookup took that function past the
 *         40-line limit (§21.6). The seam is the one the screen already had: everything above is
 *         chrome, this is the list.
 * Result: the list. Input: [uiState]; [actions]; [onEvent]. Output: none.
 * Changelog: 2026-08-24 — Created for issue 6.3.
 *            2026-12-03 — UI audit: a Column scrolled by the tab, not a LazyColumn of its own.
 *            2026-12-24 — UX review: the balance panel opens under its account.
 */
@Composable
private fun AccountsList(
    uiState: AccountsUiState,
    actions: AccountsActions,
    onEvent: (AccountsEvent) -> Unit,
) {
    val reconciling = uiState.reconciling
    // Hiding closed accounts can remove the row the panel belongs to, and even the last row on the
    // list; the panel stays reachable.
    if (reconciling != null && uiState.accounts.none { it.id == reconciling.account.id }) {
        ReconcilePanel(state = reconciling, onEvent = onEvent)
    }
    if (uiState.isEmpty) {
        EmptyState()
        return
    }
    // A plain Column: it scrolls with the tab, and a household has a handful of accounts, not
    // thousands, so laziness bought nothing.
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        uiState.accounts.forEach { account ->
            AccountRow(
                account = account,
                figures =
                    AccountFigures(
                        card = uiState.cards[account.id],
                        instalment = uiState.loans[account.id],
                        holdings = uiState.investments[account.id],
                    ),
                actions = actions,
                onEvent = onEvent,
            )
            // Directly under its own account, and scrolled to: above the list it could open off screen
            // (UX review 2026-12-24).
            if (reconciling?.account?.id == account.id) {
                ScrollHereWhen(trigger = account.id) { ReconcilePanel(state = reconciling, onEvent = onEvent) }
            }
        }
    }
}

/**
 * FR-ACC-007's toggle.
 *
 * Why:    `toggleable` sits on the **Row**, not the `Switch`, so the label is part of the control.
 *         A 20dp switch beside an inert piece of text is both under the 48dp minimum and announced
 *         to a screen reader as two unrelated things — the same reasoning the onboarding flow's
 *         consent row already uses. The `Switch` therefore takes `onCheckedChange = null` and the
 *         row owns the interaction, so it is announced once with its label and state.
 * Result: the composition. Input: [checked], [onCheckedChange]. Output: none.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-03 — UI audit: switch moved after its label, as in Settings.
 */
@Composable
private fun ArchivedToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .defaultMinSize(minHeight = CfoDimens.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
    ) {
        // Label first, switch trailing: the order Settings uses, so every switch in the app sits in
        // the same place (UI audit 2026-12-03).
        Text(
            text = stringResource(R.string.accounts_show_archived),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
    }
}

/**
 * What a user with no accounts sees.
 * Why:    an empty list and a failed read must look different — one invites an action, the other
 *         reports a problem. Rendering a blank screen for both is how a storage failure gets
 *         mistaken for "I have no accounts".
 * Result: the composition. Input: none.
 * Changelog: 2026-12-27 — Its title is a heading.
 */
@Composable
private fun EmptyState() {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.accounts_empty_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.accounts_empty_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * The error banner.
 * Why:    `liveRegion` so a screen reader announces a failure the user did not look for — the same
 *         reasoning `CfoDemoBanner` uses (issue 2.4).
 * Result: the composition. Input: [code] — an `AppError.code`; [onDismiss].
 * Changelog: 2026-07-28 — Created for issue 2.5.
 */
@Composable
internal fun ErrorBanner(
    code: String,
    onDismiss: () -> Unit,
) {
    CfoCard {
        Column(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            Text(
                text = stringResource(AccountLabels.errorMessage(code)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            CfoSecondaryButton(text = stringResource(R.string.accounts_error_dismiss), onClick = onDismiss)
        }
    }
}

/**
 * The Money tab's ink hero: net worth, and what is owned and owed (Rekhon design, 05 Money).
 * Why:    the design leads the tab with the one figure that sums every account. All three amounts
 *         are the net-worth engine's (P-03) and go through `CfoAmountText`, so the privacy blur
 *         hides them like every other figure.
 * Result: the hero. Input: [netWorth]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-27 — What is owned and owed wraps instead of being cut.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetWorthHero(netWorth: NetWorthResult) {
    val onInk = CfoTheme.extendedColors.onHeroInk
    CfoHeroCard(
        label = stringResource(R.string.accounts_net_worth_label),
        watermark = CfoIcons.Money,
        tone = CfoHeroTone.INK,
    ) {
        // ADR-0085: no "+" on a balance; a negative net worth keeps its minus from the formatter.
        CfoHeadlineAmountText(
            amount = netWorth.netWorth,
            style = CfoHeroAmountTextStyle,
            color = onInk,
        )
        // Wraps: side by side at 200% font, crores owned left the debt one letter wide.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceXl),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            HeroFigure(stringResource(R.string.accounts_own), netWorth.assets)
            HeroFigure(stringResource(R.string.accounts_owe), netWorth.liabilities)
        }
    }
}

/**
 * One small labelled figure inside the ink hero.
 * Result: the label over its amount, read out together. Input: [label], [amount]. Output: the column.
 * Changelog: 2026-12-27 — One stop for TalkBack, not a bare "Own" and then a bare amount.
 */
@Composable
private fun HeroFigure(
    label: String,
    amount: Money,
) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        // Sentence case, untracked (UI audit 2026-12-03).
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        CfoAmountText(amount = amount, showSign = false, color = CfoTheme.extendedColors.onHeroInk)
    }
}

/**
 * The Money tab's links to the debt overview and the vehicles screen (ADR-0085).
 * Why:    the laws-of-UX review moved both off the home screen to where a person looks for them —
 *         debts beside the accounts they are owed on, vehicles beside the other things owned.
 * Result: nothing when neither is offered; otherwise one card of rows. Input: [actions].
 * Changelog: 2026-11-29 — Created (ADR-0085).
 *            2026-12-23 — The things you own (ADR-0090).
 */
@Composable
private fun MoneyLinks(actions: AccountsActions) {
    if (listOfNotNull(actions.onOpenDebts, actions.onOpenVehicles, actions.onOpenOwned).isEmpty()) return
    CfoCard {
        actions.onOpenDebts?.let {
            CfoNavRow(title = stringResource(R.string.accounts_debts_link), icon = CfoIcons.Card, onClick = it)
        }
        actions.onOpenVehicles?.let {
            CfoNavRow(title = stringResource(R.string.accounts_vehicles_link), icon = CfoIcons.Vehicle, onClick = it)
        }
        actions.onOpenOwned?.let {
            CfoNavRow(title = stringResource(R.string.accounts_owned_link), icon = CfoIcons.Category, onClick = it)
        }
    }
}
