package com.aicfo.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import com.aicfo.core.designsystem.theme.CfoDimens

/*
 * The shared components every screen builds from (SRS §24, §21.6, ACC-*; ADR-0083).
 *
 * Why:  a design system is only worth having if using it is easier than not. These are kept to the
 *       handful of shapes the app actually repeats — a card, two button weights, a list row — so
 *       there is nothing here nobody uses. Each takes its padding, radius and minimum size from
 *       [CfoDimens], which is what makes "no hardcoded dimensions" (§21.6) a thing a reviewer can
 *       check rather than a thing they must remember.
 * What: CfoCard, CfoButton, CfoSecondaryButton, CfoListRow. The Rekhon additions (hero card,
 *       section header, accent buttons, pill, progress bar, icon tile) live in their own files.
 * Result: consistent spacing and touch targets without every screen re-deciding them.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — Rekhon redesign: white bordered cards, ink buttons, icon rows.
 *            2026-12-27 — A button label that wraps is centred; [isLargeFont] is public.
 *
 * Every clickable here is at least [CfoDimens.minTouchTarget] (48dp) tall. That is the most
 * commonly failed accessibility rule in review, so it is encoded in the component rather than left
 * to each call site.
 */

/**
 * The standard surface for a block of content.
 * Why:    cards are the app's main grouping device; sharing one means corner radius and border
 *         cannot drift between screens. The design draws them white on the slate page with a
 *         hairline border instead of a shadow, which also survives dark mode and greyscale.
 * Result: a themed container.
 * Input:  [modifier]; [contentPadding] — the standard inset unless the card holds a single row, which
 *         brings its own height; [content] — the card's contents, laid out in a column.
 * Output: the rendered card.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — White surface, hairline border, 24dp corners (was tinted, 12dp).
 *            2026-12-24 — [contentPadding], so a one-row card is not twice as tall as its row.
 */
@Composable
fun CfoCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CfoDimens.spaceMd + CfoDimens.spaceXs),
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CfoDimens.radiusLg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(CfoDimens.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) { content() }
    }
}

/**
 * The primary action on a screen.
 * Why:    one button definition so weight, radius and minimum height are decided once. The height
 *         floor is the accessibility requirement, not a style choice. The design fills every
 *         save/commit action with ink (Slate Dark), which stays the strongest element on the
 *         screen whatever accent the user picks.
 * Result: a filled ink button that is always tappable.
 * Input:  [text] — the label, supplied by the caller from its own `strings.xml`; [onClick];
 *         [modifier]; [enabled].
 * Output: the rendered button.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — Ink fill (M3 `secondary`), 16dp corners, taller padding.
 */
@Composable
fun CfoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(CfoDimens.radiusMd),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
        contentPadding = ButtonPadding,
        modifier = modifier.defaultMinSize(minHeight = CfoDimens.minTouchTarget),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/**
 * A secondary action, for the choice a user is less likely to want.
 * Why:    pairing an outlined button with the filled one gives a visible hierarchy without a
 *         second colour, which keeps the distinction legible in greyscale.
 * Result: an outlined button on the card colour with the same touch-target floor.
 * Input:  [text], [onClick], [modifier], [enabled]. Output: the rendered button.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — Hairline border, ink label, 16dp corners.
 */
@Composable
fun CfoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(CfoDimens.radiusMd),
        border = BorderStroke(CfoDimens.hairline, MaterialTheme.colorScheme.outlineVariant),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = ButtonPadding,
        modifier = modifier.defaultMinSize(minHeight = CfoDimens.minTouchTarget),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/**
 * One line in a list: an optional icon tile, a label, an optional supporting line, and trailing
 * content.
 * Why:    transaction lists, account lists and settings all share this shape. The trailing slot
 *         exists so an amount can be placed with [CfoAmountText] rather than the row inventing its
 *         own money rendering. The leading tile is the design's 48dp rounded square.
 * Result: a row with a consistent height floor and spacing.
 * Input:  [title]; [modifier]; [supporting] — optional second line; [leadingIcon] — optional;
 *         [trailing] — optional slot, usually an amount; [menu] — optional ⋮ button, kept at the
 *         row's right edge at every font size; [trailingBelow] — `true` puts [trailing] under the
 *         text at every font size, not only at a large one.
 * Output: the rendered row.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — Optional leading icon tile; semibold title.
 *            2026-12-03 — UI audit: no horizontal padding; the container pads the sides. At a
 *            font scale of 1.5 or more the trailing slot goes under the text.
 *            2026-12-25 — [menu], which never moves: a ⋮ in the trailing slot dropped under the
 *            text at a large font, where it read as part of the sentence above it.
 *            2026-12-25 — [trailingBelow], for a row whose title needs the full width.
 */
@Suppress("LongParameterList") // Every one past the title is an optional slot.
@Composable
fun CfoListRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    menu: (@Composable () -> Unit)? = null,
    trailingBelow: Boolean = false,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CfoDimens.minTouchTarget)
                // Vertical only: every row sits inside a card, a sheet or a screen that already
                // pads its sides, and a second inset here pushed the icons 16dp in from the
                // container's own title (UI audit 2026-12-03).
                .padding(vertical = CfoDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        if (leadingIcon != null) CfoIconTile(icon = leadingIcon)
        // At a large font scale the trailing amount moves under the text. Beside it, the amount is
        // measured first at full width and the text column gets what is left: at 200% that was a
        // few dp, and an account name broke into "HDF / C / Savi / ngs" (UI audit 2026-12-03).
        val stacked = trailingBelow || isLargeFont()
        Column(modifier = Modifier.weight(1f)) {
            CfoListRowText(title = title, supporting = supporting)
            if (stacked && trailing != null) trailing()
        }
        if (!stacked && trailing != null) trailing()
        if (menu != null) menu()
    }
}

/**
 * A list row's title and optional supporting line.
 * Why:    split from [CfoListRow] when the stacked large-font layout pushed it past the 40-line
 *         guide (§21.6).
 * Result: the two lines of text, the second muted.
 * Input:  [title]; [supporting] — optional. Output: the rendered text.
 * Changelog: 2026-12-03 — Split out of [CfoListRow] for the UI audit.
 */
@Composable
private fun CfoListRowText(
    title: String,
    supporting: String?,
) {
    Text(text = title, style = MaterialTheme.typography.titleSmall)
    if (supporting != null) {
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Whether the user's font is large enough that side-by-side content no longer fits.
 * Why:    one threshold, so a row and a field on the same screen change layout together.
 * Result: `true` from a font scale of 1.5. Input: none. Output: [Boolean].
 * Changelog: 2026-12-25 — Extracted from [CfoListRow] when the amount field needed it.
 */
@Composable
fun isLargeFont(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

/** The font scale from which rows and fields stack instead of sitting side by side. */
private const val LARGE_FONT_SCALE = 1.5f

/** The design's button padding: generous height, so labels sit like the mockups' `py-3.5`. */
private val ButtonPadding =
    PaddingValues(horizontal = CfoDimens.spaceLg, vertical = CfoDimens.spaceMd - CfoDimens.spaceXs)
