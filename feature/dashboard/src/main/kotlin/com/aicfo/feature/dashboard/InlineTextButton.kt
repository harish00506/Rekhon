package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A text button whose words start on the same edge as the text above it.
 *
 * Why:  Material pads a text button 12dp at each side. Under a left-aligned figure that set the label
 *       12dp in from everything else in the card, and "See all steps" did not line up with the
 *       "How is this worked out?" directly above it.
 * What: a [TextButton] with no side padding; its 48dp touch height is Material's own.
 * Result: the button. Input: [text]; [onClick]; [color] — the on-card colour. Output: none.
 * Changelog: 2026-12-27 — Created (design-skill pass).
 */
@Composable
internal fun InlineTextButton(
    text: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(
        onClick = onClick,
        // Square: with no side padding, the usual pill cut the first letters of a two-line label.
        shape = RectangleShape,
        contentPadding = PaddingValues(vertical = CfoDimens.spaceSm),
    ) {
        Text(text = text, color = color)
    }
}
