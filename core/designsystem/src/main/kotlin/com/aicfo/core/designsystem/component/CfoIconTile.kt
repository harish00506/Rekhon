package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The rounded square behind a list row's icon (Rekhon redesign).
 *
 * Why:  every list in the design leads with a 48dp tile holding a glyph — accounts, alerts,
 *       settings rows — and it is what makes a list scannable at a glance. One component keeps the
 *       size, radius and tint identical everywhere.
 * What: a tinted rounded box with a centred icon.
 * Result: the leading slot of `CfoListRow`, or used on its own.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * Input:  [icon]; [modifier]; [container] — the tile colour, the slate tile by default;
 *         [content] — the glyph colour.
 * Output: the rendered tile. The icon has no content description: it sits beside a text label and
 *         carries no meaning of its own (P-02).
 */
@Composable
fun CfoIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier =
            modifier
                .size(CfoDimens.iconTile)
                .background(container, RoundedCornerShape(CfoDimens.radiusMd)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = content)
    }
}
