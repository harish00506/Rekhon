package com.aicfo.core.designsystem.theme.accent

/**
 * An opaque sRGB colour written as a hex code (issue UX-HEX).
 *
 * Why:    the user can now pick the app's accent by typing a hex code, so the app needs one place
 *         that decides what counts as a valid code and how it is stored. Keeping it a plain Kotlin
 *         value class (no Compose, no Android) means the rules are unit-testable on the JVM and the
 *         datastore can hold the result as a string without depending on this module.
 * What:   a 24-bit RGB value with a parser and a canonical `#RRGGBB` form.
 * Result: `HexColor.parse("2dd4bf")` → `Valid(HexColor(0x2DD4BF))`, rendered back as `#2DD4BF`.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 *
 * Alpha is deliberately not accepted. A translucent accent would take its readable contrast from
 * whatever happens to be behind it, which no contrast check can promise in advance.
 *
 * Input:  [rgb] — `0xRRGGBB`, 0..0xFFFFFF. Output: the value.
 */
@JvmInline
value class HexColor(
    val rgb: Int,
) {
    init {
        require(rgb in 0..MAX_RGB) { "rgb must be 24-bit, was $rgb" }
    }

    /** Red channel 0..255. */
    val red: Int get() = (rgb shr RED_SHIFT) and CHANNEL_MASK

    /** Green channel 0..255. */
    val green: Int get() = (rgb shr GREEN_SHIFT) and CHANNEL_MASK

    /** Blue channel 0..255. */
    val blue: Int get() = rgb and CHANNEL_MASK

    /**
     * The canonical stored and displayed form.
     * Why:    one spelling, so `2dd4bf`, `#2DD4BF` and `#2db` (expanded) compare and store equal.
     * Result: `#RRGGBB`, upper case. Input: none. Output: [String].
     */
    fun toHexString(): String = "#" + rgb.toString(HEX_RADIX).uppercase().padStart(HEX_DIGITS, '0')

    /**
     * The colour as a Compose-ready ARGB long with full alpha.
     * Why:    `Color(Long)` is how the theme turns this into a Compose colour without this file
     *         importing Compose.
     * Result: `0xFFRRGGBB`. Input: none. Output: [Long].
     */
    fun toArgbLong(): Long = OPAQUE_ALPHA or rgb.toLong()

    companion object {
        private const val MAX_RGB = 0xFFFFFF
        private const val CHANNEL_MASK = 0xFF
        private const val RED_SHIFT = 16
        private const val GREEN_SHIFT = 8
        private const val HEX_RADIX = 16
        private const val HEX_DIGITS = 6
        private const val SHORT_DIGITS = 3
        private const val OPAQUE_ALPHA = 0xFF000000L

        /**
         * Builds a colour from three channels.
         * Why:    the contrast maths mixes channels and needs to rebuild a colour from them.
         * Result: the packed colour; each channel is clamped to 0..255 so rounding can never throw.
         * Input:  [red], [green], [blue] — 0..255. Output: [HexColor].
         */
        fun of(
            red: Int,
            green: Int,
            blue: Int,
        ): HexColor =
            HexColor(
                (red.coerceIn(0, CHANNEL_MASK) shl RED_SHIFT) or
                    (green.coerceIn(0, CHANNEL_MASK) shl GREEN_SHIFT) or
                    blue.coerceIn(0, CHANNEL_MASK),
            )

        /**
         * Reads what the user typed.
         * Why:    people paste codes from design tools in every spelling — with or without `#`,
         *         lower or upper case, CSS shorthand, stray spaces. All of those are accepted; any
         *         other character is refused with a reason rather than guessed at.
         * Result: [HexColorParse.Valid] or [HexColorParse.Invalid] naming the problem.
         * Input:  [input] — free text. Output: [HexColorParse].
         */
        fun parse(input: String): HexColorParse {
            val digits = input.trim().removePrefix("#").trim()
            return when {
                digits.isEmpty() -> HexColorParse.Invalid(HexColorError.EMPTY)
                digits.any { it.digitToIntOrNull(HEX_RADIX) == null } ->
                    HexColorParse.Invalid(HexColorError.BAD_CHARACTER)
                digits.length == SHORT_DIGITS ->
                    HexColorParse.Valid(HexColor(digits.map { "$it$it" }.joinToString("").toInt(HEX_RADIX)))
                digits.length == HEX_DIGITS -> HexColorParse.Valid(HexColor(digits.toInt(HEX_RADIX)))
                else -> HexColorParse.Invalid(HexColorError.BAD_LENGTH)
            }
        }

        /**
         * Reads a stored value, falling back when it is missing or damaged.
         * Why:    the stored string is read on every launch before the lock screen; a corrupt value
         *         must never crash the app or leave it uncoloured.
         * Result: the parsed colour, or [fallback]. Input: [stored] — may be null/blank;
         *         [fallback]. Output: [HexColor].
         */
        fun parseOr(
            stored: String?,
            fallback: HexColor,
        ): HexColor = (stored?.let(::parse) as? HexColorParse.Valid)?.color ?: fallback
    }
}

/**
 * The outcome of [HexColor.parse].
 * Why:    §21.6 — no exceptions across a boundary; a bad code is an expected input, not a crash.
 * Result: either the colour or the reason it was refused.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 */
sealed interface HexColorParse {
    /** Input: [color]. Output: a successful parse. */
    data class Valid(
        val color: HexColor,
    ) : HexColorParse

    /** Input: [error]. Output: a refused parse. */
    data class Invalid(
        val error: HexColorError,
    ) : HexColorParse
}
