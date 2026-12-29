package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics

/**
 * One line of a breakdown: what it is on the left, how much on the right.
 *
 * Why:  a breakdown is read down its right edge, so the amounts have to line up there.
 * Result: read out as one item; the amount drops under the label when both do not fit (200% font).
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *
 * Input:  [label]; [value] — already formatted and masked by the caller; [modifier];
 *         [isTotal] — the line the others add up to, in a heavier style.
 * Output: the line.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CfoAmountLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isTotal: Boolean = false,
) {
    val style = if (isTotal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    FlowRow(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = style)
        Text(text = value, style = style)
    }
}
