package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aicfo.core.designsystem.theme.CfoDimens

/*
 * The accent-coloured button weights (Rekhon redesign; ADR-0083).
 *
 * Why:  the design separates *commit* actions (ink, `CfoButton`) from *in-context confirmations*
 *       ("Review", "Looks right", "Looks good, continue"), which take the accent. Two weights:
 *       a solid accent button for the one confirmation on a screen, and a tonal one — accent text
 *       on a pale accent tint — for a confirmation repeated down a list.
 * What: CfoAccentButton, CfoTonalButton.
 * Result: the user's accent appears on the confirmations, with contrast guaranteed by the theme.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 */

/**
 * The solid accent button.
 * Result: an accent-filled button; its label takes `onPrimaryContainer`, readable for any accent.
 * Input:  [text], [onClick], [modifier], [enabled]. Output: the rendered button.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
fun CfoAccentButton(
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
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        contentPadding = AccentButtonPadding,
        modifier = modifier.defaultMinSize(minHeight = CfoDimens.minTouchTarget),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * The tonal accent button — the design's `bg-mint/10 text-mint`.
 * Result: readable accent text on the pale accent tint (`secondaryContainer`).
 * Input:  [text], [onClick], [modifier], [enabled]. Output: the rendered button.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
fun CfoTonalButton(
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
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        contentPadding = AccentButtonPadding,
        modifier = modifier.defaultMinSize(minHeight = CfoDimens.minTouchTarget),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Matches `CfoButton`'s padding so mixed rows of buttons line up. */
private val AccentButtonPadding =
    PaddingValues(horizontal = CfoDimens.spaceLg, vertical = CfoDimens.spaceMd - CfoDimens.spaceXs)
