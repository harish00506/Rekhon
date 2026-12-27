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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme

/*
 * The accent-coloured button weights (Rekhon redesign; ADR-0083).
 *
 * Why:  the design separates *commit* actions (ink, `CfoButton`) from *in-context confirmations*
 *       ("Review", "Looks right", "Looks good, continue"), which take the accent. Two weights:
 *       a solid accent button for the one confirmation on a screen, and a tonal one — accent text
 *       on a pale accent tint — for a confirmation repeated down a list.
 * What: CfoAccentButton, CfoTonalButton, CfoDangerButton, CfoHeroPrimaryButton.
 * Result: the user's accent appears on the confirmations, with contrast guaranteed by the theme.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *            2026-12-24 — The danger and hero buttons; one private shape behind all four.
 *            2026-12-27 — A label that wraps is centred.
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
    val colors = MaterialTheme.colorScheme
    CfoFilledButton(text, onClick, colors.primaryContainer, colors.onPrimaryContainer, modifier, enabled)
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
    val colors = MaterialTheme.colorScheme
    CfoFilledButton(text, onClick, colors.secondaryContainer, colors.onSecondaryContainer, modifier, enabled)
}

/**
 * The button for something that cannot be undone.
 * Why:    the erase button had the same fill as every Save in the app, so nothing at the moment of
 *         tapping said this one was different (screen review 2026-12-24; Von Restorff). The label
 *         still names the act; the colour is never the only signal (P-02).
 * Result: a button in the theme's error colour. Input: [text], [onClick], [modifier], [enabled].
 * Output: the rendered button.
 * Changelog: 2026-12-24 — Created.
 */
@Composable
fun CfoDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    CfoFilledButton(text, onClick, colors.error, colors.onError, modifier, enabled)
}

/**
 * The primary action inside a hero card, readable on either tone.
 * Why:    `CfoButton` is ink. On an ink hero that is a dark button on a dark card, which is what
 *         "Can I afford this?" became in the month a person most needs it (screen review
 *         2026-12-24). On ink the button turns light; on the accent it stays ink.
 * Result: a filled button that stands out from the card. Input: [text]; [onClick]; [tone] — the
 *         card's own; [modifier]. Output: the rendered button.
 * Changelog: 2026-12-24 — Created.
 */
@Composable
fun CfoHeroPrimaryButton(
    text: String,
    onClick: () -> Unit,
    tone: CfoHeroTone,
    modifier: Modifier = Modifier,
) {
    val extended = CfoTheme.extendedColors
    when (tone) {
        CfoHeroTone.ACCENT -> CfoButton(text = text, onClick = onClick, modifier = modifier)
        CfoHeroTone.INK -> CfoFilledButton(text, onClick, extended.onHeroInk, extended.heroInk, modifier)
    }
}

/**
 * The one shape every coloured button here shares; only the two colours differ.
 * Result: a filled button at the 48dp floor. Input: [text]; [onClick]; [container] and [content] —
 *         a pair proved readable together; [modifier]; [enabled]. Output: the rendered button.
 * Changelog: 2026-12-24 — Split out when a third and fourth colouring arrived.
 */
@Suppress("LongParameterList") // A button's text, action and two colours, then the usual two defaults.
@Composable
private fun CfoFilledButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(CfoDimens.radiusMd),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = AccentButtonPadding,
        modifier = modifier.defaultMinSize(minHeight = CfoDimens.minTouchTarget),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Matches `CfoButton`'s padding so mixed rows of buttons line up. */
private val AccentButtonPadding =
    PaddingValues(horizontal = CfoDimens.spaceLg, vertical = CfoDimens.spaceMd - CfoDimens.spaceXs)
