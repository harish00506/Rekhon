package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
 * Why:  the design filters a list with a row of pills, the chosen one in ink. Scrolls sideways
 *       when the labels outgrow the screen (200% font, Tamil) rather than wrapping into two rows.
 * What: a horizontally scrolling row of selectable pills.
 * Result: `CfoSegmentedTabs(labels, selectedIndex, onSelect)`.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-08 — [isEnabled]: Add transaction's Transfer pill is off with one account.
 *
 * Input:  [labels]; [selectedIndex]; [onSelect] — called with the tapped index; [modifier];
 *         [isEnabled] — whether the pill at an index accepts a tap; all do by default.
 * Output: the tabs; each is announced as a tab with its selected and enabled state.
 */
@Composable
fun CfoSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: (Int) -> Boolean = { true },
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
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
                        .padding(horizontal = TabPaddingH, vertical = TabPaddingV),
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
