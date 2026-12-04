package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme

/**
 * A small rounded status label — "On track", "Verified", "3 alerts" (Rekhon redesign).
 *
 * Why:  the design marks state with a pale pill and coloured text rather than a loud badge, so a
 *       screen full of statuses stays calm. Fixing the colours per [CfoTone] keeps "warning"
 *       meaning the same thing everywhere.
 * What: tinted rounded text.
 * Result: `CfoStatusPill("On track", CfoTone.ACCENT)`.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * Input:  [text] — the label (always present: P-02); [tone]; [modifier].
 * Output: the rendered pill.
 */
@Composable
fun CfoStatusPill(
    text: String,
    tone: CfoTone,
    modifier: Modifier = Modifier,
) {
    val (container, content) = pillColors(tone)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        modifier =
            modifier
                .background(container, RoundedCornerShape(CfoDimens.radiusXs))
                .padding(horizontal = CfoDimens.spaceSm, vertical = CfoDimens.spaceXs),
    )
}

/**
 * The container and text colour for a tone.
 * Why:    the warning and negative pills use the solid role with its `on…` colour, because a pale
 *         tint of those roles would need its own contrast proof; the accent pill uses the soft
 *         tint, which `AccentPalette` already proves.
 * Result: a (container, content) pair meeting AA. Input: [tone]. Output: [Pair].
 * Changelog: 2026-11-25 — Created.
 */
@Composable
internal fun pillColors(tone: CfoTone): Pair<Color, Color> =
    when (tone) {
        CfoTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        CfoTone.ACCENT -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        CfoTone.WARNING -> CfoTheme.extendedColors.warning to CfoTheme.extendedColors.onWarning
        CfoTone.NEGATIVE -> CfoTheme.extendedColors.negative to CfoTheme.extendedColors.onNegative
    }
