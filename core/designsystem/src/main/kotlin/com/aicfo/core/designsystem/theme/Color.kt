package com.aicfo.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aicfo.core.designsystem.theme.accent.AccentPalette
import com.aicfo.core.designsystem.theme.accent.AccentRoles
import com.aicfo.core.designsystem.theme.accent.HexColor

/*
 * The colour tokens (SRS §24, §21.6, ACC-*; ADR-0083).
 *
 * Why:  §21.6 bans a hardcoded colour in any composable, which only becomes enforceable once
 *       there is somewhere else to get one. This file is that somewhere. Since 2026-11-25 the
 *       neutrals come from the UXPilot "Rekhon" design (`RekhonPalette`) and the accent is the
 *       user's choice — mint `#2DD4BF` until they change it — derived into readable roles by
 *       `AccentPalette`.
 * What: the light and dark `ColorScheme` builders, and the three finance roles Material has no
 *       slot for.
 * Result: every screen reads colour from the theme, dark mode is one branch, and a new accent is
 *       one argument.
 * Changelog: 2026-07-25 — Created for issue 1.8 from the docs/Design.md proposal.
 *            2026-11-25 — Rekhon redesign: slate neutrals, user-chosen accent, ink buttons.
 *
 * **How the design maps onto Material roles.** The design has two button colours: ink (Slate
 * Dark) for every save/commit action, and the accent for in-context confirmations ("Looks right").
 *   - `secondary`/`onSecondary`        → ink: `CfoButton`.
 *   - `primaryContainer`/`on…`         → the accent exactly as chosen: hero cards, accent buttons.
 *   - `primary`/`onPrimary`            → the accent nudged until it reads as text on every page
 *                                        surface: links, progress, switches, the selected tab.
 *   - `secondaryContainer`/`on…`       → a pale accent tint with readable accent on it: chips,
 *                                        tonal buttons, the navigation indicator.
 *
 * **P-02: colour never carries meaning alone.** `positive`/`negative` exist to reinforce a sign
 * and a label, never to replace them. They are deliberately **not** user-customisable: a user who
 * picked a red accent must still be able to tell a loss from their theme.
 */

/** Input: a palette value. Output: the Compose colour. */
private fun HexColor.compose(): Color = Color(toArgbLong())

private val PositiveLight = Color(0xFF146C2E)
private val PositiveDark = Color(0xFF7DDC97)
private val OnPositiveLight = Color(0xFFFFFFFF)
private val OnPositiveDark = Color(0xFF00390F)

private val NegativeLight = Color(0xFFBA1A1A)
private val NegativeDark = Color(0xFFFFB4AB)
private val OnNegativeLight = Color(0xFFFFFFFF)
private val OnNegativeDark = Color(0xFF690005)

private val WarningLight = Color(0xFF8A5000)
private val WarningDark = Color(0xFFFFB86B)
private val OnWarningLight = Color(0xFFFFFFFF)
private val OnWarningDark = Color(0xFF4A2800)

/**
 * The accent roles for light mode.
 * Why:    derivation is pure and deterministic, so it lives beside the palette it is checked
 *         against rather than inside a composable.
 * Result: roles readable on every light surface. Input: [accent]. Output: [AccentRoles].
 * Changelog: 2026-11-25 — Created.
 */
internal fun lightAccentRoles(accent: HexColor): AccentRoles =
    AccentPalette.derive(accent, RekhonPalette.lightPages, AccentPalette.INK)

/** Input: [accent]. Output: roles readable on every dark surface. Changelog: 2026-11-25 — Created. */
internal fun darkAccentRoles(accent: HexColor): AccentRoles =
    AccentPalette.derive(accent, RekhonPalette.darkPages, AccentPalette.WHITE)

/**
 * The M3 roles for light mode.
 * Why:    a function of the accent, because the accent is now the user's.
 * Result: the scheme `CfoTheme` installs. Input: [accent] — defaults to mint. Output: [ColorScheme].
 * Changelog: 2026-07-25 — Created. 2026-11-25 — Rekhon palette; accent became a parameter.
 */
fun cfoLightColorScheme(accent: HexColor = AccentPalette.DEFAULT): ColorScheme {
    val roles = lightAccentRoles(accent)
    val p = RekhonPalette
    return lightColorScheme(
        primary = roles.readable.compose(),
        onPrimary = AccentPalette.textOn(roles.readable).compose(),
        primaryContainer = roles.fill.compose(),
        onPrimaryContainer = roles.onFill.compose(),
        secondary = p.ink.compose(),
        onSecondary = Color.White,
        secondaryContainer = roles.soft.compose(),
        onSecondaryContainer = roles.readable.compose(),
        tertiary = WarningLight,
        onTertiary = OnWarningLight,
        background = p.pageLight.compose(),
        onBackground = p.ink.compose(),
        surface = p.cardLight.compose(),
        onSurface = p.ink.compose(),
        surfaceVariant = p.tileLight.compose(),
        onSurfaceVariant = p.mutedTextLight.compose(),
        surfaceContainerLowest = p.cardLight.compose(),
        surfaceContainerLow = p.pageLight.compose(),
        surfaceContainer = p.cardLight.compose(),
        surfaceContainerHigh = p.tileLight.compose(),
        surfaceContainerHighest = p.tileLight.compose(),
        inverseSurface = p.ink.compose(),
        inverseOnSurface = p.pageLight.compose(),
        inversePrimary = roles.fill.compose(),
        outline = p.outlineLight.compose(),
        outlineVariant = p.hairlineLight.compose(),
        error = NegativeLight,
        onError = OnNegativeLight,
    )
}

/**
 * The M3 roles for dark mode.
 * Why:    the design drew only light screens; dark mode inverts the slate scale and keeps the
 *         accent's fill, lightening only its readable variant.
 * Result: the dark scheme. Input: [accent]. Output: [ColorScheme].
 * Changelog: 2026-07-25 — Created. 2026-11-25 — Rekhon palette; accent became a parameter.
 */
fun cfoDarkColorScheme(accent: HexColor = AccentPalette.DEFAULT): ColorScheme {
    val roles = darkAccentRoles(accent)
    val p = RekhonPalette
    return darkColorScheme(
        primary = roles.readable.compose(),
        onPrimary = AccentPalette.textOn(roles.readable).compose(),
        primaryContainer = roles.fill.compose(),
        onPrimaryContainer = roles.onFill.compose(),
        secondary = p.textDark.compose(),
        onSecondary = p.ink.compose(),
        secondaryContainer = roles.soft.compose(),
        onSecondaryContainer = roles.readable.compose(),
        tertiary = WarningDark,
        onTertiary = OnWarningDark,
        background = p.pageDark.compose(),
        onBackground = p.textDark.compose(),
        surface = p.cardDark.compose(),
        onSurface = p.textDark.compose(),
        surfaceVariant = p.tileDark.compose(),
        onSurfaceVariant = p.mutedTextDark.compose(),
        surfaceContainerLowest = p.pageDark.compose(),
        surfaceContainerLow = p.pageDark.compose(),
        surfaceContainer = p.cardDark.compose(),
        surfaceContainerHigh = p.tileDark.compose(),
        surfaceContainerHighest = p.tileDark.compose(),
        inverseSurface = p.textDark.compose(),
        inverseOnSurface = p.ink.compose(),
        inversePrimary = roles.fill.compose(),
        outline = p.outlineDark.compose(),
        outlineVariant = p.tileDark.compose(),
        error = NegativeDark,
        onError = OnNegativeDark,
    )
}

/** The light scheme with the default accent — what previews and the contrast test read. */
internal val CfoLightColorScheme: ColorScheme = cfoLightColorScheme()

/** The dark scheme with the default accent. */
internal val CfoDarkColorScheme: ColorScheme = cfoDarkColorScheme()

/**
 * The finance roles Material 3 has no slot for.
 *
 * Why:    money needs three meanings M3 does not model — a gain, a loss, and a caution (a budget
 *         at 80%, a forecast cash crunch). Reaching for `error` to mean "you spent money" would be
 *         wrong: spending is normal, and colouring it like a failure trains users to ignore real
 *         errors.
 * What:   the three pairs, resolved per theme and carried in a [CompositionLocal].
 * Result: a component asks for `CfoTheme.extendedColors.negative` instead of inventing a red.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *
 * Input:  the six colours. Output: an immutable holder read through `CfoTheme.extendedColors`.
 */
@Immutable
data class CfoExtendedColors(
    val positive: Color,
    val onPositive: Color,
    val negative: Color,
    val onNegative: Color,
    val warning: Color,
    val onWarning: Color,
    // Rekhon redesign (2026-11-25): the ink hero. Fixed ink in both themes, white text, and the
    // accent's dark-theme readable variant for its figures — proved ≥ 4.5:1 on ink because ink's
    // luminance lies between the dark page and the dark card it was derived against.
    val heroInk: Color = HeroInk,
    val onHeroInk: Color = Color.White,
    val accentOnInk: Color = darkAccentRoles(AccentPalette.DEFAULT).readable.compose(),
)

/** The ink hero's fill — Slate Dark, the design's ink. */
private val HeroInk = Color(RekhonPalette.ink.toArgbLong())

/**
 * The finance roles with the ink-hero accent derived for [accent].
 * Result: [base] with `accentOnInk` for this accent. Input: [base], [accent]. Output: the copy.
 * Changelog: 2026-11-25 — Created.
 */
internal fun CfoExtendedColors.forAccent(accent: HexColor): CfoExtendedColors =
    copy(accentOnInk = darkAccentRoles(accent).readable.compose())

/** Finance roles for light mode. */
internal val CfoLightExtendedColors =
    CfoExtendedColors(
        positive = PositiveLight,
        onPositive = OnPositiveLight,
        negative = NegativeLight,
        onNegative = OnNegativeLight,
        warning = WarningLight,
        onWarning = OnWarningLight,
    )

/** Finance roles for dark mode. */
internal val CfoDarkExtendedColors =
    CfoExtendedColors(
        positive = PositiveDark,
        onPositive = OnPositiveDark,
        negative = NegativeDark,
        onNegative = OnNegativeDark,
        warning = WarningDark,
        onWarning = OnWarningDark,
    )

/**
 * Carries the finance roles down the tree.
 * Why:    `static` because these change only when the theme itself does; a non-static local would
 *         invalidate every reader on any recomposition.
 * Result: `CfoTheme.extendedColors` resolves without threading a parameter through every call.
 */
internal val LocalCfoExtendedColors =
    staticCompositionLocalOf { CfoLightExtendedColors }
