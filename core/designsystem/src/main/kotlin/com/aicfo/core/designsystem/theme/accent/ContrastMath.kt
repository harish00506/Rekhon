package com.aicfo.core.designsystem.theme.accent

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * WCAG 2.2 contrast arithmetic over [HexColor] (ACC-*).
 *
 * Why:    once the user can choose the accent, contrast stops being a property of a palette a
 *         reviewer checked once and becomes something the app has to work out at runtime for a
 *         colour nobody has seen. This is that working-out, in plain Kotlin so it is tested on
 *         the JVM.
 * What:   relative luminance, the contrast ratio, and a linear mix between two colours.
 * Result: [AccentPalette] can prove every role it hands out is readable.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 */
object ContrastMath {
    /** WCAG AA for normal text. */
    const val AA_TEXT = 4.5

    /** WCAG AA for large text and non-text UI (1.4.11). */
    const val AA_LARGE = 3.0

    private const val CHANNEL_MAX = 255.0
    private const val LINEAR_THRESHOLD = 0.04045
    private const val LINEAR_DIVISOR = 12.92
    private const val OFFSET = 0.055
    private const val SCALE = 1.055
    private const val EXPONENT = 2.4
    private const val LUMA_RED = 0.2126
    private const val LUMA_GREEN = 0.7152
    private const val LUMA_BLUE = 0.0722
    private const val FLARE = 0.05

    /**
     * WCAG relative luminance.
     * Why:    contrast is defined on luminance, not on the raw channel values.
     * Result: 0.0 (black) .. 1.0 (white). Input: [color]. Output: [Double].
     */
    fun relativeLuminance(color: HexColor): Double =
        LUMA_RED * linear(color.red) + LUMA_GREEN * linear(color.green) + LUMA_BLUE * linear(color.blue)

    /**
     * The contrast ratio between two colours; order does not matter.
     * Result: 1.0 (identical) .. 21.0 (black on white). Input: [a], [b]. Output: [Double].
     */
    fun contrastRatio(
        a: HexColor,
        b: HexColor,
    ): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        return (maxOf(la, lb) + FLARE) / (minOf(la, lb) + FLARE)
    }

    /**
     * Mixes [from] towards [to].
     * Why:    darkening or lightening an accent by mixing with ink or white keeps its hue
     *         recognisable, which is what the user picked it for.
     * Result: [from] at 0.0, [to] at 1.0, channels rounded half-up.
     * Input:  [from], [to]; [fraction] — clamped to 0..1. Output: [HexColor].
     */
    fun mix(
        from: HexColor,
        to: HexColor,
        fraction: Double,
    ): HexColor {
        val f = fraction.coerceIn(0.0, 1.0)

        fun channel(
            a: Int,
            b: Int,
        ) = (a + (b - a) * f).roundToInt()
        return HexColor.of(channel(from.red, to.red), channel(from.green, to.green), channel(from.blue, to.blue))
    }

    /** sRGB transfer function. Input: [channel] 0..255. Output: linear 0..1. */
    private fun linear(channel: Int): Double {
        val c = channel / CHANNEL_MAX
        return if (c <= LINEAR_THRESHOLD) c / LINEAR_DIVISOR else ((c + OFFSET) / SCALE).pow(EXPONENT)
    }
}
