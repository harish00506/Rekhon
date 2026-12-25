package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The design's pill tabs — "ALL · EXPENSES · INCOME", "Accounts · Assets · Liabilities".
 *
 * Why:  the design filters a list with a row of pills, the chosen one in ink. Wraps onto a
 *       second row when the labels outgrow the screen (200% font, Tamil): a row that scrolled
 *       sideways cut the last pill to "In" with nothing to say there was more.
 * What: a wrapping row of selectable pills.
 * Result: `CfoSegmentedTabs(labels, selectedIndex, onSelect)`.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-08 — [isEnabled]: Add transaction's Transfer pill is off with one account.
 *            2026-12-24 — The label is centred in the pill.
 *            2026-12-25 — Wraps instead of scrolling.
 *
 * Input:  [labels]; [selectedIndex]; [onSelect] — called with the tapped index; [modifier];
 *         [isEnabled] — whether the pill at an index accepts a tap; all do by default.
 * Output: the tabs; each is announced as a tab with its selected and enabled state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CfoSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: (Int) -> Boolean = { true },
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val enabled = isEnabled(index)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) tabText(selected) else tabText(selected).copy(alpha = DISABLED_ALPHA),
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(CfoDimens.radiusXl))
                        .background(tabFill(selected))
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        )
                        .defaultMinSize(minHeight = CfoDimens.minTouchTarget)
                        .padding(horizontal = TabPaddingH, vertical = TabPaddingV)
                        // The 48dp floor is taller than one line; without this the label sits at the top.
                        .wrapContentHeight(Alignment.CenterVertically),
            )
        }
    }
}

/** Input: [selected]. Output: ink for the chosen tab, the card colour for the rest. */
@Composable
private fun tabFill(selected: Boolean) =
    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface

/** Input: [selected]. Output: the text colour readable on [tabFill]. */
@Composable
private fun tabText(selected: Boolean) =
    if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant

/** Material's disabled-content opacity, so an unavailable pill reads as off, not as faint text. */
private const val DISABLED_ALPHA = 0.38f

/** The pill's inner padding — the design's `px-5 py-3`. */
private val TabPaddingH = CfoDimens.spaceMd + CfoDimens.spaceXs
private val TabPaddingV = CfoDimens.spaceMd - CfoDimens.spaceXs
