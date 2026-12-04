package com.aicfo.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.HexColor

/**
 * The app's Material 3 theme.
 *
 * Why:  one wrapper so no screen assembles its own colours or typography — §21.6's "every colour
 *       and dimension from theme tokens" is only true if there is a single theme to take them
 *       from. It also makes dark mode a property of the app rather than a feature each screen has
 *       to remember to support.
 * What: picks the light or dark scheme for the chosen accent, installs the Rekhon typography and
 *       shapes, and provides the finance colour roles Material has no slot for.
 * Result: `CfoTheme { … }` wraps any screen, preview or screenshot test identically.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — Rekhon redesign: [accent] parameter (user-chosen hex), rounded shapes.
 *
 * **No dynamic colour.** Material You would recolour the app from the user's wallpaper, which
 * would override the deliberate contrast of the `positive`/`negative` roles. The accent the user
 * *types* is different: it only ever reaches the accent roles, and `AccentPalette` proves those
 * readable for any colour.
 *
 * Input:  [darkTheme] — defaults to the system setting; [accent] — the user's colour, mint by
 *         default; [content] — the UI to theme.
 * Output: the themed composition.
 */
@Composable
fun CfoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: HexColor = AccentPalette.DEFAULT,
    content: @Composable () -> Unit,
) {
    // remember: the derivation searches up to 65 mixes; it should run when the accent or the
    // mode changes, not on every recomposition of the root.
    val colorScheme =
        remember(darkTheme, accent) {
            if (darkTheme) cfoDarkColorScheme(accent) else cfoLightColorScheme(accent)
        }
    val extendedColors =
        remember(darkTheme, accent) {
            (if (darkTheme) CfoDarkExtendedColors else CfoLightExtendedColors).forAccent(accent)
        }

    CompositionLocalProvider(LocalCfoExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CfoTypography,
            shapes = CfoShapes,
            content = content,
        )
    }
}

/**
 * The design's corner radii, as M3 shapes.
 * Why:    the design is soft — 12dp inputs, 24dp cards, 32dp hero cards — and M3 components
 *         (dialogs, sheets, text fields, chips) read these slots, so setting them once restyles
 *         every stock component the app uses.
 * Result: the [Shapes] passed to `MaterialTheme`.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 */
internal val CfoShapes =
    Shapes(
        extraSmall = RoundedCornerShape(CfoDimens.radiusXs),
        small = RoundedCornerShape(CfoDimens.radiusSm),
        medium = RoundedCornerShape(CfoDimens.radiusMd),
        large = RoundedCornerShape(CfoDimens.radiusLg),
        extraLarge = RoundedCornerShape(CfoDimens.radiusXl),
    )

/**
 * Accessors for the parts of the theme Material does not carry.
 * Why:    mirrors `MaterialTheme.colorScheme` so a reader does not have to learn a second idiom.
 * Result: `CfoTheme.extendedColors.negative` inside any composable.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 */
object CfoTheme {
    /** Input: none. Output: the finance colour roles for the current theme. */
    val extendedColors: CfoExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCfoExtendedColors.current

    /** Input: none. Output: the spacing and sizing tokens. */
    val dimens: CfoDimens
        get() = CfoDimens
}
