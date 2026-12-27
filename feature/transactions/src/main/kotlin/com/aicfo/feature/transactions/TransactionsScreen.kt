package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoTileButton
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Transaction

/**
 * The recent transactions, grouped by the day they were booked on (issue 3.1; ARC-004).
 *
 * Why:  a capture path whose result the user cannot see is one they cannot trust — FR-TXN-002 puts
 *       the transaction in the database, and this is what shows it landed. It replaces the
 *       placeholder issue 1.10 left here, whose own doc comment said the triad arrives "when there
 *       is something to hold".
 * What: a stateful entry point and a stateless body.
 * Result: a saved transaction appears under its day, with the day's net total beside the header.
 * Changelog: 2026-07-25 — Created for issue 1.10 as a placeholder destination.
 *            2026-08-02 — Issue 3.1: became a real list over `TransactionRepository.observeRecent`.
 *            2026-08-04 — Issue 3.6: FR-TXN-007 and FR-TXN-008 in full — search, the filter sheet,
 *            a paged list with day separators, multi-select and an undo snackbar. The 30-day window
 *            is gone; the rows arrive as `PagingData` rather than on the state.
 *            2026-12-20 — FR-TXN-005: hosts the edit sheet, driven by [EditTransactionViewModel].
 *
 * **The screen is split across four files** (`TransactionsFilterUi`, `TransactionsBulkUi`,
 * `TransactionsScheduledUi`), each at the seam detekt's function-per-file ceiling forced and the
 * feature already drew: narrowing what the user sees, changing what they have, and the scheduled
 * rows that are not theirs yet.
 *
 * Input:  [modifier]; [viewModel]; [editViewModel] — the edit sheet's state. Output: the rendered screen.
 */
@Composable
fun TransactionsScreen(
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = hiltViewModel(),
    editViewModel: EditTransactionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editState by editViewModel.uiState.collectAsStateWithLifecycle()
    // Two collections, because the paged rows are a stream and everything else is a value — see
    // `TransactionsViewModel.items`. `collectAsLazyPagingItems` is what drives page loading off the
    // list's scroll position (issue 3.6, FR-TXN-007).
    val items = viewModel.items.collectAsLazyPagingItems()
    TransactionsContent(
        uiState = uiState,
        items = items,
        onEvent = viewModel::onEvent,
        onManageCategories = onManageCategories,
        modifier = modifier,
        // FR-TXN-005: the detail sheet hands its row to the edit sheet and closes behind it.
        onEdit = { transaction ->
            viewModel.onEvent(TransactionsEvent.DetailDismissed)
            editViewModel.onEvent(EditTransactionEvent.Opened(transaction))
        },
    )
    EditTransactionSheet(uiState = editState, onEvent = editViewModel::onEvent)
}

/**
 * The list's body, with no dependencies of its own.
 * Why:    stateless so a test can render every state — loading, empty, populated, failed — without
 *         Hilt or a database.
 * Result: the rendered content.
 * Input:  [uiState]; [modifier]; [onEdit] — the detail sheet's Edit, with its row. Output: the composition.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-12-20 — [onEdit] (FR-TXN-005).
 */
@Suppress("LongParameterList") // Three of the six are the screen's exits: events, categories, edit.
@Composable
fun TransactionsContent(
    uiState: TransactionsUiState,
    items: LazyPagingItems<TransactionListItem>,
    // `modifier` first among the optional parameters, as Compose's API guidelines require and
    // Android Lint's ModifierParameter enforces: a caller that passes one positional optional
    // argument should be passing the modifier. Both call sites here use named arguments, so the
    // reorder is source-compatible.
    modifier: Modifier = Modifier,
    onEvent: (TransactionsEvent) -> Unit = {},
    onManageCategories: () -> Unit = {},
    onEdit: (Transaction) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    UndoSnackbar(uiState = uiState, hostState = snackbarHostState, onEvent = onEvent)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CfoDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            ListHeader(
                uiState = uiState,
                items = items,
                onEvent = onEvent,
                onManageCategories = onManageCategories,
            )

            LazyColumn(
                // The global add button floats over the bottom corner: without room under it, the
                // last row's ⋮ could never be scrolled clear of it (2026-12-27).
                contentPadding = PaddingValues(bottom = FloatingAddClearance),
                verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            ) {
                // Issue 3.7, above the scheduled rows: a question the app is asking is the one thing
                // on this screen a user cannot find by scrolling. It renders nothing when there is
                // nothing to propose, which is the common case.
                recurringSection(uiState = uiState, onEvent = onEvent)
                scheduledSection(uiState = uiState, onEvent = onEvent)

                // `itemKey` off the sealed item's own key, so a page arriving does not re-render or
                // re-order what is above it and does not lose scroll position.
                items(count = items.itemCount, key = items.itemKey { it.key }) { index ->
                    when (val item = items[index]) {
                        // Null while a placeholder-free page is still resolving: Paging can hand back
                        // an index before its row. Rendering nothing is correct — the row arrives.
                        null -> Unit
                        is TransactionListItem.DayHeader -> DayHeader(item = item)
                        is TransactionListItem.Row ->
                            SelectableRow(item = item, uiState = uiState, onEvent = onEvent)
                    }
                }
            }
        }

        // Issue 3.6: the app's first snackbar host, scoped to this screen rather than plumbed
        // through the nav scaffold — undo is the only thing in the app that needs one so far.
        //
        // **Lifted clear of the global FAB**, which lives in `:app`'s scaffold and cannot be moved
        // from here. Flush to the bottom the snackbar rendered *underneath* it and its Undo action
        // was unreachable — the emulator run caught that: "2 deleted" was visible and the only
        // control that could take it back was not.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = FloatingAddClearance),
        )

        // Issue 3.5: renders nothing until a row is tapped.
        TransactionDetailSheet(uiState = uiState, onEvent = onEvent, onEdit = onEdit)

        // Issue 3.6: renders nothing until the filter button is tapped (FR-TXN-007).
        TransactionFilterSheet(uiState = uiState, onEvent = onEvent)
    }
}

/** The height the app's floating add button takes from the bottom of this screen, with a gap. */
private val FloatingAddClearance = CfoDimens.minTouchTarget + CfoDimens.spaceXl

/**
 * Everything above the list: the title or the action bar, the error, search, chips, empty state.
 *
 * Why:    extracted from [TransactionsContent] at detekt's 40-line ceiling (§21.6), and the seam is
 *         real — everything here is fixed-height chrome, while what follows scrolls.
 *
 *         **In selection mode the bar replaces the title.** The screen is in a different mode, and
 *         saying so is more useful than repeating a heading the user is already looking at.
 * Result: the composition. Input: [uiState], [items], [onEvent]. Output: none.
 * Changelog: 2026-08-04 — Created for issue 3.6.
 */
@Composable
private fun ListHeader(
    uiState: TransactionsUiState,
    items: LazyPagingItems<TransactionListItem>,
    onEvent: (TransactionsEvent) -> Unit,
    onManageCategories: () -> Unit,
) {
    if (uiState.isSelecting) {
        BulkActionBar(uiState = uiState, onEvent = onEvent)
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CfoScreenHeader(title = stringResource(R.string.transactions_title))
            // Issue 4.1: the way into FR-SET-001's taxonomy editor. It belongs in Settings, which
            // does not exist yet — this is where categories are actually used, so this is where the
            // entry point goes until the settings shell lands (see `CfoRoute.Categories`).
            // Rekhon redesign (ADR-0083): the design's square tile button in the header corner.
            CfoTileButton(
                icon = CfoIcons.Category,
                label = stringResource(R.string.transactions_manage_categories),
                onClick = onManageCategories,
            )
        }
    }

    uiState.errorCode?.let { code ->
        Text(
            text = stringResource(TransactionLabels.errorMessage(code)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }

    // Issue 3.6: FR-TXN-007's search half.
    SearchField(uiState = uiState, onEvent = onEvent)

    // Rekhon redesign (ADR-0083): the design's All · Expenses · Income pills — the same
    // FR-TXN-007 type filter the filter sheet sets, one tap away.
    TypeTabs(uiState = uiState, onEvent = onEvent)

    // Issue 3.5: renders nothing unless the ledger holds two or more distinct sources, which a real
    // profile today does not (FR-TXN-009).
    SourceFilterRow(uiState = uiState, onEvent = onEvent)

    EmptyState(uiState = uiState, items = items)
}

/**
 * The search field and the filter button (issue 3.6; FR-TXN-007).
 *
 * Why:    FR-TXN-007's search covers "payee, note, amount, tag" — four things behind one field,
 *         because a user looking for a transaction knows *something* about it and should not have to
 *         say which kind of something. The filter button sits beside it rather than in a menu: the
 *         two are the same job at different precisions, and burying one makes it undiscoverable.
 *
 *         **No debounce.** The query is local SQLite behind `flatMapLatest`, so each keystroke
 *         cancels the previous query rather than queueing behind it. A debounce would add latency to
 *         the common case to save work in a case that costs nothing.
 * Result: the composition. Input: [uiState], [onEvent]. Output: none.
 * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007).
 *            2026-12-27 — The keyboard's search key puts the keyboard away, so the results show; the
 *            filter button moved to [FilterButton].
 */
@Composable
private fun SearchField(
    uiState: TransactionsUiState,
    onEvent: (TransactionsEvent) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { onEvent(TransactionsEvent.SearchChanged(it)) },
            label = { Text(stringResource(R.string.transactions_search)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            modifier = Modifier.weight(1f),
        )
        FilterButton(isActive = uiState.filter.isActive, onClick = { onEvent(FilterEvent.Opened) })
    }
}

/**
 * The way into the filter sheet, marked while a filter is on.
 *
 * Why:    an active filter was shown by the icon's colour alone, which greyscale and TalkBack both
 *         lose (P-02), and it is the only thing that explains missing rows. A dot joins the colour,
 *         and the button is announced as selected.
 * Result: the button. Input: [isActive] — something narrows the list; [onClick]. Output: none.
 * Changelog: 2026-12-27 — Extracted from [SearchField]; the dot and the selected state.
 */
@Composable
private fun FilterButton(
    isActive: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.defaultMinSize(CfoDimens.minTouchTarget).semantics { selected = isActive },
    ) {
        BadgedBox(badge = { if (isActive) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                // Icon-only, so this is the whole of what a screen reader announces (§21.6).
                contentDescription = stringResource(R.string.transactions_filter),
                // Tinted when something is narrowing the list, so an active filter is visible
                // without opening the sheet — otherwise a user wonders where their rows went.
                tint =
                    if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}

/**
 * The "nothing here" line, whichever kind of nothing it is (issue 3.5).
 *
 * Why:    extracted from [TransactionsContent] at detekt's 40-line limit (§21.6), and the seam is a
 *         real one: this is the whole of the screen's four-way distinction in one place.
 *
 *         **Four kinds of nothing, and only two of them say "nothing".** Still loading is not empty.
 *         A failed read is not empty — rendering a database that would not open as a cheerful "add
 *         your first one" hides the failure from the user who most needs to see it, which is why the
 *         error banner above handles it. A profile with no transactions gets the invitation. A
 *         **filter matching nothing** gets its own line, because telling a user who has plenty and
 *         has merely narrowed the view that they have none reads as the app having lost them.
 * Result: the composition, or nothing. Input: [uiState]. Output: none.
 * Changelog: 2026-08-03 — Created for issue 3.5.
 *            2026-12-27 — Announced when it appears.
 */
@Composable
private fun EmptyState(
    uiState: TransactionsUiState,
    items: LazyPagingItems<TransactionListItem>,
) {
    // Issue 3.6: emptiness is now the pager's to report, not a list's `isEmpty`. `refresh` being
    // `NotLoading` is what separates "there is nothing" from "the first page has not arrived", which
    // is the same distinction `isLoading` made before paging — and getting it wrong would flash the
    // "add your first one" invitation at a user who has hundreds.
    val hasLoaded = items.loadState.refresh is LoadState.NotLoading
    val message =
        when {
            !hasLoaded || uiState.errorCode != null || items.itemCount > 0 -> return
            // A profile with only scheduled rows is not empty (issue 3.4): the user has entered
            // something, and telling them they have not would read as the app having lost it.
            uiState.hasUpcoming -> return
            // A filtered-to-nothing list is not empty either (issue 3.5) — "no transactions yet, tap
            // + to add your first one" is a lie told to a user who has plenty and has merely
            // narrowed the view.
            uiState.filter.isActive -> R.string.transactions_filter_empty
            else -> R.string.transactions_empty
        }
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        // A search that empties the list is otherwise silent for someone who cannot see it empty.
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/**
 * One day's header and net total (FR-TXN-007's grouping half).
 * Why:    the total is read from [TransactionDay.total], which computes it from the rows underneath
 *         it with `Money`'s overflow-checked arithmetic (MNY-001) — the screen never adds money.
 *         It is a **net** figure, not a spend figure: an income booked on the same day offsets the
 *         outflows, which is what makes it consistent with the account balance the user will check
 *         it against.
 * Result: the composition. Input: [item]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-12-27 — A heading TalkBack can jump between, read as one item. The total says its
 *            figure: the description replaced it, so only "Total for the day" was spoken.
 */
@Composable
private fun DayHeader(item: TransactionListItem.DayHeader) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = CfoDimens.spaceSm)
                .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = TransactionLabels.dayHeader(item.isoDate),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        CfoAmountText(
            amount = item.total,
            contentDescription = stringResource(R.string.transactions_day_total) + ", " + maskedAmount(item.total),
        )
    }
}
