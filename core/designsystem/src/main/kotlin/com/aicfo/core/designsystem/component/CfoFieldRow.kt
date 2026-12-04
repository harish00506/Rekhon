package com.aicfo.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A form field drawn as a card row — "CATEGORY · Select category ›" (Rekhon design).
 *
 * Why:  the design's capture screens do not show a stack of outlined text fields; each field is
 *       a white card with an icon, a small uppercase label and its value, and the input itself
 *       sits inside it. Wrapping the existing input in this keeps every validation rule and test
 *       tag the field already had.
 * What: a bordered card row: icon tile, label above [content], optional chevron.
 * Result: `CfoFieldRow(CfoIcons.Category, "Category") { CategoryChips(...) }`.
 * Changelog: 2026-11-25 — Created.
 *
 * Input:  [icon]; [label]; [modifier]; [onClick] — makes the row a button and shows a chevron;
 *         [content] — the value or the input.
 * Output: the row.
 */
@Composable
fun CfoFieldRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(CfoDimens.radiusLg)
    val border = BorderStroke(CfoDimens.hairline, MaterialTheme.colorScheme.outlineVariant)
    val color = MaterialTheme.colorScheme.surface
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, border = border, color = color, modifier = modifier) {
            FieldRowBody(icon, label, showChevron = true, content)
        }
    } else {
        Surface(shape = shape, border = border, color = color, modifier = modifier) {
            FieldRowBody(icon, label, showChevron = false, content)
        }
    }
}

/**
 * The inside of a [CfoFieldRow]: tile, label over content, optional chevron.
 * Result: the row. Input: [icon], [label], [showChevron], [content]. Output: the composition.
 * Changelog: 2026-11-25 — Split out of [CfoFieldRow] for the 40-line limit.
 */
@Composable
private fun FieldRowBody(
    icon: ImageVector,
    label: String,
    showChevron: Boolean,
    content: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth().defaultMinSize(
                minHeight = CfoDimens.minTouchTarget,
            ).padding(CfoDimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CfoIconTile(icon = icon)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
        if (showChevron) {
            Icon(CfoIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
