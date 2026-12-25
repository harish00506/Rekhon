package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A round glyph in a tone's colours, set beside the words it belongs to (screen review 2026-12-24).
 *
 * Why:  a verdict on a hero card needs to look like what it says, and the hero's own fill belongs to
 *       the accent. A badge carries the tone in the pair of colours [CfoStatusPill] already uses, so
 *       "warning" is the same colour in both places and its contrast is already proved.
 * What: an icon on a filled circle.
 * Result: `CfoToneBadge(CfoIcons.Caution, CfoTone.WARNING)`.
 * Changelog: 2026-12-24 — Created for the screen review.
 *
 * Decorative to a screen reader: the words beside it carry the meaning (P-02).
 *
 * Input:  [icon]; [tone]; [modifier]. Output: the badge.
 */
@Composable
fun CfoToneBadge(
    icon: ImageVector,
    tone: CfoTone,
    modifier: Modifier = Modifier,
) {
    val (container, content) = pillColors(tone)
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = content,
        modifier =
            modifier
                .size(CfoDimens.spaceXl)
                .background(container, CircleShape)
                .padding(CfoDimens.spaceXs),
    )
}
