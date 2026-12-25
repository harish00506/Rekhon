package com.aicfo.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.aicfo.core.designsystem.R
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A detail screen's top bar: back tile, centred title, optional action tile (Rekhon design).
 *
 * Why:  every screen below a tab in the design opens with this bar — "Emergency Fund", "Maldives
 *       Trip", "Bank Alerts" — so the way back is always top-left and the screen's name always
 *       centred. It replaces the "Back" buttons the app had at the bottom of long screens, which
 *       could be several scrolls away.
 * What: a row of a 48dp rounded back tile, the title and a matching action tile (or a spacer).
 * Result: `CfoTopBar(title = "Emergency fund", onBack = …)`.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-03 — UI audit: with no [action], shows [LocalHeaderAction] (the privacy toggle);
 *            the title keeps a gap from the tiles beside it.
 *
 * Input:  [title]; [onBack] — `null` hides the tile; [modifier]; [navigationIcon] — the back arrow
 *         by default, [CfoIcons.Close] for a capture screen; [navigationLabel] — what TalkBack
 *         reads for it; [action] — an optional trailing tile.
 * Output: the bar.
 */
@Suppress(
    "LongParameterList",
) // A Compose component: the parameters after the required ones are optional, defaulted slots.
@Composable
fun CfoTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector = CfoIcons.Back,
    navigationLabel: String = stringResource(R.string.cfo_back),
    action: (@Composable () -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(CfoDimens.minTouchTarget)) {
            if (onBack != null) CfoTileButton(icon = navigationIcon, label = navigationLabel, onClick = onBack)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            // Three, so "Export or import your data" is not cut at a 200% font (scan 2026-12-25).
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            // A gap on both sides: a long title ran into the back tile (UI audit 2026-12-03).
            modifier = Modifier.weight(1f).padding(horizontal = CfoDimens.spaceSm).semantics { heading() },
        )
        // The screen's own action wins; otherwise the app-wide one (UI audit 2026-12-03).
        val trailing = action ?: LocalHeaderAction.current
        Box(modifier = Modifier.size(CfoDimens.minTouchTarget)) { trailing?.invoke() }
    }
}

/**
 * The design's small square icon button — the back tile, the settings tile, the delete tile.
 * Result: a 48dp white rounded tile with a hairline border and a centred glyph.
 * Input:  [icon]; [label] — read by TalkBack; [onClick]; [modifier]. Output: the button.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
fun CfoTileButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(CfoDimens.radiusMd),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CfoDimens.hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.size(CfoDimens.minTouchTarget),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label) }
    }
}
