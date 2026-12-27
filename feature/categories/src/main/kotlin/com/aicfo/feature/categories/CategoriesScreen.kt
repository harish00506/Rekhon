package com.aicfo.feature.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Category

/**
 * The categories editor (issue 4.1; FR-SET-001, ARC-004).
 *
 * Why:  the screen that finally makes the `category` table the user's rather than the demo's. It
 *       follows the accounts list's shape exactly: a stateful entry point that collects the
 *       ViewModel, a stateless body that renders a state, and navigation as lambdas rather than a
 *       `NavController` — so this module never learns another feature exists (ARC-001).
 * What: the taxonomy grouped by parent, the add/edit sheet, the delete confirmation, the empty
 *       state and the error banner.
 * Result: FR-SET-001's "categories editor" is reachable, and every transaction screen has real
 *       categories to offer.
 * Changelog: 2026-08-08 — Created for issue 4.1.
 *
 * Input:  [modifier]; [onDone] — back, `null` when the screen is a root; [viewModel].
 * Output: the rendered screen.
 * Changelog: 2026-11-29 — onDone, now that Reports opens it (ADR-0085).
 */
@Composable
fun CategoriesScreen(
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    // collectAsStateWithLifecycle, not collectAsState: a backgrounded screen must stop collecting.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CategoriesContent(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier, onDone = onDone)
}

/**
 * The editor's body, with no dependencies of its own.
 * Why:    stateless, so a preview or a test can render any state — loading, empty, populated,
 *         error, sheet open, dialog open — without constructing a ViewModel.
 * Result: the rendered content.
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [modifier]. Output: the composition.
 * Changelog: 2026-08-08 — Created for issue 4.1.
 *            2026-12-27 — One main action at a time; `imePadding` keeps Save above the keyboard; an
 *            error scrolls into view.
 */
@Composable
fun CategoriesContent(
    uiState: CategoriesUiState,
    onEvent: (CategoriesEvent) -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    // One scrolling Column, not a LazyColumn with a fixed header. Two reasons, and the first was
    // found by a test rather than by reading: with the list lazy and the sheet above it, **the sheet
    // itself could not scroll** — at 200% font the name field, five nature chips, the parent chips
    // and Save do not fit a phone screen, and Save was simply unreachable. The second is that
    // laziness buys nothing here: a taxonomy is tens of rows, not the thousands `:feature:transactions`
    // pages through, so composing them all costs less than the machinery to avoid it.
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        // ADR-0085: reached from the Reports tab now, so it has a back arrow when it has a parent.
        if (onDone == null) {
            CfoScreenHeader(title = stringResource(R.string.categories_title))
        } else {
            CfoTopBar(title = stringResource(R.string.categories_title), onBack = onDone)
        }

        uiState.errorCode?.let { code ->
            ScrollHereWhen(trigger = code) {
                ErrorBanner(code = code, onDismiss = { onEvent(CategoriesEvent.DismissError) })
            }
        }

        AddOrOpenSheet(uiState = uiState, onEvent = onEvent)

        if (uiState.isEmpty) {
            EmptyState()
        } else {
            // One card for the list, a divider between groups (UI audit 2026-12-03): a card per
            // group gave most categories a card of their own for a single line, so five filled the
            // screen. The parent/child indentation still says which belong together.
            CfoCard {
                uiState.grouped.forEachIndexed { index, group ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CategoryGroupRows(group = group, onEvent = onEvent)
                }
            }
        }
    }
}

/**
 * "Add category", or the sheet it (or a row) opened.
 * Why:    one or the other, never both: "Add category" above "Save" was two main actions at once.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-27 — Split out of [CategoriesContent] for the 40-line limit.
 */
@Composable
private fun AddOrOpenSheet(
    uiState: CategoriesUiState,
    onEvent: (CategoriesEvent) -> Unit,
) {
    if (uiState.editing == null && uiState.confirmingDelete == null) {
        CfoButton(
            text = stringResource(R.string.categories_add),
            onClick = { onEvent(CategoriesEvent.AddClicked) },
        )
    }
    // Above the list rather than over it, for the reason `ReconcilePanel` states: the rows the
    // parent picker refers to stay visible and stay live underneath.
    uiState.editing?.let { editing ->
        CategoryEditorSheet(state = editing, uiState = uiState, onEvent = onEvent)
    }
    uiState.confirmingDelete?.let { confirming ->
        DeleteConfirmationCard(confirmation = confirming, onEvent = onEvent)
    }
}

/**
 * One top-level category and the categories nested under it.
 * Why:    a child is drawn inside its parent's card rather than as a sibling row, because the
 *         parent/child relationship is the only thing the indentation could mean and a flat list
 *         would make "Cabs" and "Transport" look unrelated.
 * Result: the group's rows, children indented. Input: [group]; [onEvent]. Output: the composition.
 * Changelog: 2026-08-08 — Created for issue 4.1.
 *            2026-12-03 — UI audit: rows only; the list's single card is drawn by the caller.
 */
@Composable
private fun CategoryGroupRows(
    group: CategoryGroup,
    onEvent: (CategoriesEvent) -> Unit,
) {
    CategoryRow(category = group.parent, onEvent = onEvent)
    group.children.forEach { child ->
        CategoryRow(
            category = child,
            onEvent = onEvent,
            modifier = Modifier.padding(start = CfoDimens.spaceMd),
        )
    }
}

/**
 * One category, with its actions.
 * Why:    the nature is on the supporting line rather than shown as a colour — §8.3's five values
 *         drive the 50/30/20 bands, and a distinction carried only by hue is unreadable in
 *         greyscale and to a colour-blind user.
 * Result: a tappable row that edits, with Edit and Delete in its overflow menu. Input: [category];
 *         [onEvent]; [modifier]. Output: the composition.
 * Changelog: 2026-08-08 — Created for issue 4.1.
 *            2026-11-29 — Buttons replaced by row tap + ⋮ menu (ADR-0085).
 */
@Composable
private fun CategoryRow(
    category: Category,
    onEvent: (CategoriesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Laws-of-UX review (ADR-0085, Von Restorff + proximity): Edit and Delete as buttons on every row
    // made ten identical pairs drown "Add category", and each pair sat as close to the next row as
    // to its own. Tapping the row edits it (what people expect of a list); Delete is in the ⋮ menu.
    var menuOpen by remember { mutableStateOf(false) }
    CfoListRow(
        title = category.name,
        supporting = category.rowSupporting(),
        modifier = modifier.clickable(role = Role.Button) { onEvent(CategoriesEvent.EditClicked(category.id)) },
        menu = {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = CfoIcons.More,
                        contentDescription = stringResource(R.string.categories_more, category.name),
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.categories_edit)) },
                        onClick = {
                            menuOpen = false
                            onEvent(CategoriesEvent.EditClicked(category.id))
                        },
                    )
                    // Offered on a seeded category too: `is_system` records where the row came from
                    // and grants it no protection — it is the user's taxonomy, not the app's (P-07).
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.categories_delete)) },
                        onClick = {
                            menuOpen = false
                            onEvent(CategoriesEvent.DeleteClicked(category.id))
                        },
                    )
                }
            }
        },
    )
}

/**
 * Result: the row's second line — the nature, and whether the row came from the defaults.
 *         Output: a [String].
 */
@Composable
private fun Category.rowSupporting(): String {
    val nature = stringResource(CategoryLabels.natureLabel(nature))
    return if (isSystem) "$nature (${stringResource(R.string.categories_default_label)})" else nature
}

/**
 * What a user with no categories sees.
 * Why:    an empty list and a failed read must look different — one invites an action, the other
 *         reports a problem. See [CategoriesUiState.isEmpty] for why that distinction keeps growing.
 * Result: the composition. Input: none.
 * Changelog: 2026-08-08 — Created for issue 4.1.
 *            2026-12-27 — Out of its card, the same as the budgets screen.
 */
@Composable
private fun EmptyState() {
    // On the page, not in a card, as the budgets empty state is: a card is for an item.
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        Text(
            text = stringResource(R.string.categories_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.categories_empty_body),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * The error banner.
 * Why:    a polite live region, so a screen reader announces a rejected save without the user having
 *         to go looking for why nothing happened.
 * Result: the composition. Input: [code] — a code from `CategoriesViewModel`; [onDismiss].
 * Changelog: 2026-08-08 — Created for issue 4.1.
 */
@Composable
private fun ErrorBanner(
    code: String,
    onDismiss: () -> Unit,
) {
    CfoCard {
        Column(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            Text(
                text = stringResource(CategoryLabels.errorMessage(code)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            CfoSecondaryButton(text = stringResource(R.string.categories_error_dismiss), onClick = onDismiss)
        }
    }
}
