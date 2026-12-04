package com.aicfo.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A small figure tile — "MONTHLY NEED ₹1,00,000", "LAST BACKUP 2h ago" (Rekhon design).
 *
 * Why:  the design puts a screen's secondary figures in a pair of small tiles under the hero, so
 *       they are scannable without competing with it. The value is any composable, so an amount
 *       still goes through `CfoAmountText` and the privacy blur.
 * What: a white bordered tile with an uppercase muted label above a value.
 * Result: use two in a [CfoStatRow].
 * Changelog: 2026-11-25 — Created.
 *            2026-12-03 — UI audit: the label is sentence case, not uppercase.
 *
 * Input:  [label]; [modifier]; [value] — the figure.
 * Output: the tile.
 */
@Composable
fun CfoStatTile(
    label: String,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CfoDimens.radiusLg),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CfoDimens.hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(CfoDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        ) {
            // Sentence case, untracked (UI audit 2026-12-03).
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            value()
        }
    }
}

/**
 * Two stat tiles side by side, equal width.
 * Result: the row. Input: [modifier]; [first], [second] — each a [CfoStatTile]. Output: the row.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
fun CfoStatRow(
    modifier: Modifier = Modifier,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd)) {
        first(Modifier.weight(1f))
        second(Modifier.weight(1f))
    }
}

/**
 * A plain text value for a stat tile.
 * Result: the value in title weight. Input: [text]; [color] — `Unspecified` for ink. Output: text.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
fun CfoStatValue(
    text: String,
    color: Color = Color.Unspecified,
) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = color)
}
