package com.aicfo.app.navigation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aicfo.app.BottomSystemInset
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoTourTarget
import com.aicfo.core.designsystem.component.cfoTourTarget
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The Rekhon bottom bar: two tabs, the add button, two tabs (ADR-0083; FR-TXN-002).
 *
 * Why:  the design's five-part bar. The centre button keeps FR-TXN-002 — "add-transaction MUST be
 *       one tap away" — so a **tap** opens capture directly; the design's quick-actions sheet
 *       (scan, new account, goal, assistant) opens on **long-press**, and TalkBack users get it as
 *       a named custom action because a long-press is not discoverable by ear.
 *            2026-12-03 — UI audit: fills the gesture area itself and keeps a side margin; four
 *            tabs, the label under the selected one only, and a round accent add button.
 * What: a white `NavigationBar` whose selected tab takes the accent tint.
 * Result: every tab root is one tap from every other.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * Input:  [selected] — the current tab; [onTabSelected]; [onAdd] — the one-tap capture;
 *         [onMoreActions] — the sheet; [modifier].
 * Output: the rendered bar.
 */
@Composable
fun CfoBottomBar(
    selected: TopLevelTab,
    onTabSelected: (TopLevelTab) -> Unit,
    onAdd: () -> Unit,
    onMoreActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier.testTag(TAG_BOTTOM_BAR),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        // The bar fills the gesture area with its own surface (the activity leaves that edge to
        // it), and keeps a margin at each side so the first and last tabs' selected pill does not
        // touch the screen edge (UI audit 2026-12-03).
        windowInsets = BottomSystemInset.add(WindowInsets(left = BarEdgeMargin, right = BarEdgeMargin)),
    ) {
        val tabs = TopLevelTab.entries
        tabs.take(2).forEach { TabItem(it, it == selected, onTabSelected) }
        AddItem(onAdd = onAdd, onMoreActions = onMoreActions)
        tabs.drop(2).forEach { TabItem(it, it == selected, onTabSelected) }
    }
}

/**
 * One tab.
 * Result: an icon and label; the indicator is the accent's soft tint (`secondaryContainer`).
 * Input:  [tab], [isSelected], [onSelect]. Output: the item.
 * Changelog: 2026-12-24 — The icon carries the tab's name for a screen reader (screen review).
 *            2026-12-31 — Reports is a stop on the Home tour.
 */
@Composable
private fun RowScope.TabItem(
    tab: TopLevelTab,
    isSelected: Boolean,
    onSelect: (TopLevelTab) -> Unit,
) {
    NavigationBarItem(
        selected = isSelected,
        onClick = { onSelect(tab) },
        // Named here, because an unselected label is drawn at zero alpha and Android leaves that out
        // of the accessibility tree. Material clears the icon's name on the tab whose label is
        // showing, so nothing is read twice (screen review 2026-12-24).
        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
        label = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        // Only the selected tab shows its name: four words across the bar were more text than the
        // icons need (UI audit 2026-12-03).
        alwaysShowLabel = false,
        colors =
            NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        modifier =
            Modifier
                .testTag("$TAG_TAB_PREFIX${tab.name}")
                .cfoTourTarget(CfoTourTarget.REPORTS.takeIf { tab == TopLevelTab.REPORTS }),
    )
}

/**
 * The centre add button.
 * Why:    an ink rounded square, as the design draws it, so it reads as the strongest control in
 *         the bar whatever the accent.
 * Result: tap → capture; long-press or the accessibility action → the sheet.
 * Input:  [onAdd], [onMoreActions]. Output: the button.
 * Changelog: 2026-12-31 — A stop on the Home tour.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.AddItem(
    onAdd: () -> Unit,
    onMoreActions: () -> Unit,
) {
    val description = stringResource(R.string.quick_add_description)
    val moreLabel = stringResource(R.string.quick_more_actions)
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        // A round accent button, slightly raised, instead of a dark square with no label: it reads as
        // the one action on a bar of places (UI audit 2026-12-03).
        Box(
            modifier =
                Modifier
                    .cfoTourTarget(CfoTourTarget.CREATE)
                    .size(AddButtonSize)
                    .shadow(elevation = AddButtonElevation, shape = CircleShape)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .combinedClickable(role = Role.Button, onClick = onAdd, onLongClick = onMoreActions)
                    .semantics {
                        contentDescription = description
                        customActions =
                            listOf(
                                CustomAccessibilityAction(moreLabel) {
                                    onMoreActions()
                                    true
                                },
                            )
                    }
                    .testTag(TAG_ADD),
            contentAlignment = Alignment.Center,
        ) {
            Icon(CfoIcons.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/** Test tags. */
private val BarEdgeMargin = CfoDimens.spaceSm
private val AddButtonSize = 52.dp
private val AddButtonElevation = 4.dp

internal const val TAG_BOTTOM_BAR = "cfo_bottom_bar"
internal const val TAG_ADD = "cfo_bottom_bar_add"
internal const val TAG_TAB_PREFIX = "cfo_tab_"

/**
 * Switches to a tab the way a bottom bar should (ADR-0083).
 * Why:    tapping a tab must not pile copies of it on the back stack, and returning to a tab
 *         should find it where it was left. Popping to the dashboard — the root every onboarded
 *         session starts from (onboarding pops itself inclusively) — with state saved does both.
 * Result: the tab's root is shown; Back from any tab returns to Home, then exits.
 * Input:  the receiver; [tab]. Output: none.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 */
fun androidx.navigation.NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo<CfoRoute.Dashboard> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
