package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * One step on a vertical roadmap (Rekhon design; Priority Roadmap).
 *
 * Why:  the order of operations is a sequence — each step is filled before the next — and the
 *       design draws it as one: a marker per step joined by a line, done steps checked, the
 *       current one in ink, later ones muted with a lock. A stack of identical cards hid that.
 * What: a marker column (tile + connector) beside the step's content.
 * Result: `CfoTimelineStep(CfoStepStatus.ACTIVE, isLast = false) { Text(...) }`.
 * Changelog: 2026-11-25 — Created.
 *
 * Input:  [status]; [isLast] — drops the connector under the final step; [modifier]; [content].
 * Output: the step. The marker is decorative; the caller's words carry the status (P-02).
 */
@Composable
fun CfoTimelineStep(
    status: CfoStepStatus,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
            Marker(status)
            if (!isLast) {
                Box(
                    modifier =
                        Modifier
                            .width(2.dp)
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(bottom = CfoDimens.spaceLg)
                    .alpha(if (status == CfoStepStatus.WAITING) WAITING_ALPHA else 1f),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
            content = content,
        )
    }
}

/**
 * The marker tile for a status.
 * Result: accent check, ink arrow, or slate lock. Input: [status]. Output: the tile.
 */
@Composable
private fun Marker(status: CfoStepStatus) {
    val (container, tint, icon) =
        when (status) {
            CfoStepStatus.DONE ->
                Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    CfoIcons.Check,
                )
            CfoStepStatus.ACTIVE ->
                Triple(
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.onSecondary,
                    CfoIcons.Chevron,
                )
            CfoStepStatus.WAITING ->
                Triple(
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    CfoIcons.Lock,
                )
        }
    Box(
        modifier = Modifier.size(MARKER).background(container, RoundedCornerShape(CfoDimens.radiusSm)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint)
    }
}

/** The design's 40px step marker. */
private val MARKER = 40.dp

/**
 * How faded a waiting step is. 0.6 keeps its text above 4.5:1 for `onSurface` on the page, so a
 * locked step is quieter without becoming unreadable.
 */
private const val WAITING_ALPHA = 0.6f
