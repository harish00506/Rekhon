package com.aicfo.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.unit.Constraints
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
 * Two stat tiles side by side, or one above the other when a figure would not fit.
 * Why:    an amount never wraps, so in a half too narrow for it the last digits were cut off and a
 *         different number was on screen. The test is whether the content fits, not the font scale:
 *         a crore-sized amount is too wide for half a phone at normal size too.
 * Result: equal halves when both tiles fit in one, otherwise two full-width tiles.
 * Input:  [modifier]; [first], [second] — each a [CfoStatTile]. Output: the pair.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-24 — Stacks when a figure would be cut off (screen review).
 */
@Composable
fun CfoStatRow(
    modifier: Modifier = Modifier,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            // One box per tile, so there are always exactly two things to measure.
            Box(propagateMinConstraints = true) { first(Modifier) }
            Box(propagateMinConstraints = true) { second(Modifier) }
        },
        measurePolicy = StatRowMeasurePolicy,
    )
}

/**
 * Measures the pair of tiles for [CfoStatRow].
 * Why:    a tile's minimum intrinsic width is its widest unbreakable piece, which for an amount is
 *         the whole amount. Comparing that with half the row is the "would it be cut off?" question.
 * Result: both tiles at half width in a row, or both at full width in a column.
 * Changelog: 2026-12-24 — Created for the screen review.
 *            2026-12-25 — A lambda (Sonar S6516).
 *            2026-12-27 — Tiles side by side are the same height.
 */
private val StatRowMeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val gap = CfoDimens.spaceMd.roundToPx()
        val half = (constraints.maxWidth - gap) / 2
        val stacked = measurables.any { it.minIntrinsicWidth(Constraints.Infinity) > half }
        val tileWidth = if (stacked) constraints.maxWidth else half
        // Side by side, the shorter tile grows to match: two boxes of different heights read as a mistake.
        val minHeight = if (stacked) 0 else measurables.maxOf { it.maxIntrinsicHeight(tileWidth) }
        val tileConstraints = Constraints(minWidth = tileWidth, maxWidth = tileWidth, minHeight = minHeight)
        val tiles = measurables.map { it.measure(tileConstraints) }
        val height = if (stacked) tiles.sumOf { it.height } + gap else tiles.maxOf { it.height }
        layout(constraints.maxWidth, height) {
            tiles.first().placeRelative(0, 0)
            if (stacked) {
                tiles.last().placeRelative(0, tiles.first().height + gap)
            } else {
                tiles.last().placeRelative(half + gap, 0)
            }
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
