package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme

/**
 * The card that leads a tab with its one big figure (Rekhon redesign).
 *
 * Why:  each tab in the design opens on a single answer in the accent colour — "Safe to spend
 *       ₹11,640" on Home, net worth on Money. It is the one place the user's chosen accent is used
 *       at full strength, so it must also be the place its contrast is guaranteed: text inside
 *       takes `onPrimaryContainer`, which `AccentPalette` proves readable for any colour.
 * What: an accent-filled rounded card with an uppercase label, a free content slot for the figure
 *       and its supporting lines, and an optional faint watermark glyph.
 * Result: `CfoHeroCard(label = "Safe to spend") { CfoAmountText(...) }`.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * Input:  [label] — the uppercase caption; [modifier]; [watermark] — a decorative glyph drawn at
 *         10% in the corner, `null` for none; [tone] — accent (headline answers) or ink (a detail
 *         screen's metric; its figures use `CfoTheme.extendedColors.accentOnInk`); [content] — the
 *         figure and anything below it, with the content colour already set.
 * Output: the rendered card.
 * Changelog: 2026-11-25 — [tone] added for the design's ink heroes.
 *            2026-12-03 — UI audit: the label is sentence case, not an uppercase eyebrow.
 */
@Composable
fun CfoHeroCard(
    label: String,
    modifier: Modifier = Modifier,
    watermark: ImageVector? = CfoIcons.Shield,
    tone: CfoHeroTone = CfoHeroTone.ACCENT,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ink = tone == CfoHeroTone.INK
    val container = if (ink) CfoTheme.extendedColors.heroInk else MaterialTheme.colorScheme.primaryContainer
    val onContainer = if (ink) CfoTheme.extendedColors.onHeroInk else MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CfoDimens.radiusXl))
                .background(container),
    ) {
        if (watermark != null) {
            Icon(
                imageVector = watermark,
                contentDescription = null,
                tint = onContainer,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = WatermarkOffset, y = WatermarkOffset)
                        .size(WatermarkSize)
                        .alpha(WATERMARK_ALPHA),
            )
        }
        CompositionLocalProvider(LocalContentColor provides onContainer) {
            Column(
                modifier = Modifier.padding(CfoDimens.heroPadding),
                verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            ) {
                // Sentence case, untracked: the label names the figure, it is not an eyebrow
                // (UI audit 2026-12-03).
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = onContainer,
                )
                content()
            }
        }
    }
}

/**
 * The quieter button inside a hero card — the design's translucent "Ask Rekhon".
 * Why:    an accent button on an accent card vanishes (it is the same colour), and an ink one
 *         would compete with the hero's primary action. A 15% wash of the on-accent colour reads as
 *         a button on any accent, with the label in the on-accent colour `AccentPalette` proved.
 * Result: a translucent rounded button. Input: [text], [onClick], [modifier]. Output: the button.
 * Changelog: 2026-11-25 — Created after the first render showed the accent button disappear.
 *            2026-11-29 — Outlined in the on-accent colour so it reads as a button (ADR-0085).
 *            2026-12-03 — UI audit: filled with the card colour so the watermark does not show through.
 */
@Composable
fun CfoHeroSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    // Laws-of-UX review (ADR-0085, selective attention): a 15% wash of the on-accent colour read as
    // part of the card, not as a button. An outline in the full on-accent colour keeps it clearly
    // secondary to the solid primary beside it while still reading as something to press.
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(CfoDimens.radiusMd),
        border = androidx.compose.foundation.BorderStroke(CfoDimens.hairline * 2, onContainer),
        // Filled with the card's own colour, not transparent: the card's watermark showed through
        // a transparent button and read as a shape colliding with it (UI audit 2026-12-03).
        colors =
            androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = onContainer,
            ),
        modifier = modifier.touchTargetFloor(),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Input: the receiver. Output: the 48dp touch-target floor. */
private fun Modifier.touchTargetFloor(): Modifier =
    this.then(Modifier.defaultMinSize(minHeight = CfoDimens.minTouchTarget))

/** The watermark's size and how far it bleeds off the corner — the design's `-mr-8 -mb-8`. */
private val WatermarkSize = 140.dp
private val WatermarkOffset = 24.dp

/** The design draws the watermark at `opacity-10`. */
private const val WATERMARK_ALPHA = 0.1f
