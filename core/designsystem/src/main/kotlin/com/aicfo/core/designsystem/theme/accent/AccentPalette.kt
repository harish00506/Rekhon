package com.aicfo.core.designsystem.theme.accent

/**
 * Turns any user-chosen accent into readable theme roles (issue UX-HEX; ACC-*, P-08).
 *
 * Why:    the user may type any hex code at all — a neon yellow, a near-black navy. Refusing the
 *         ones that fail contrast would refuse most bright colours, the design's own mint
 *         included. Instead the chosen colour is used **as is** wherever it is a large fill, and a
 *         nudged variant is derived for every place it has to be read as text or a thin mark. The
 *         user gets their colour; the app stays readable; nothing is refused but a malformed code.
 * What:   a deterministic derivation: same accent and theme → same roles, every time.
 * Result: an [AccentRoles] whose pairs all meet WCAG AA, which `AccentPaletteTest` checks for
 *         thousands of colours.
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 */
object AccentPalette {
    /** The design's Modern Mint — what the app looks like until the user picks something else. */
    val DEFAULT: HexColor = HexColor(0x2DD4BF)

    /** Slate Dark, the design's ink: the dark choice for text on a fill. */
    val INK: HexColor = HexColor(0x0F172A)

    /** Plain white: the light choice for text on a fill. */
    val WHITE: HexColor = HexColor(0xFFFFFF)

    /**
     * The swatches offered beside the hex field in Settings.
     * Why:    most people do not know a hex code by heart; a row of one-tap swatches makes the
     *         feature usable without one. It starts with the design's mint so "back to the
     *         original" is always one tap away, and spreads round the hue wheel without a pure red
     *         or green, which the finance roles already use for loss and gain (P-02).
     * Result: mint, sky, indigo, violet, rose, amber.
     * Changelog: 2026-11-25 — Created (moved here from the settings feature: palette data lives with
     *            the palette).
     */
    val PRESETS: List<HexColor> =
        listOf(
            DEFAULT,
            HexColor(0x38BDF8),
            HexColor(0x6366F1),
            HexColor(0x8B5CF6),
            HexColor(0xF472B6),
            HexColor(0xF59E0B),
        )

    /** How finely the readable variant is searched; 1/64 steps are below what the eye can tell. */
    private const val STEPS = 64

    /** How far the soft tint sits towards the page: 88% page, 12% accent — the design's `mint/10`. */
    private const val SOFT_TOWARDS_PAGE = 0.88

    /**
     * Derives the roles for one theme.
     * Why:    light and dark pages need opposite nudges — darker on a pale page, lighter on a dark
     *         one — so the page colours are inputs, not assumptions.
     * Result: the four roles. [AccentRoles.readable] is the first mix of the accent towards
     *         [towards] (ink in light, white in dark) that reaches 4.5:1 on every one of [pages]
     *         and on the soft tint; mixing all the way always gets there, so a result always exists.
     * Input:  [accent] — the user's colour; [pages] — every surface the accent is drawn on, at
     *         least one; [towards] — the colour to nudge towards.
     * Output: [AccentRoles].
     */
    fun derive(
        accent: HexColor,
        pages: List<HexColor>,
        towards: HexColor,
    ): AccentRoles {
        require(pages.isNotEmpty()) { "at least one page colour is needed" }
        val soft = ContrastMath.mix(accent, pages.first(), SOFT_TOWARDS_PAGE)
        val surfaces = pages + soft
        val readable =
            (0..STEPS)
                .asSequence()
                .map { ContrastMath.mix(accent, towards, it.toDouble() / STEPS) }
                .firstOrNull { candidate -> surfaces.all { meetsText(candidate, it) } }
                ?: towards
        return AccentRoles(fill = accent, onFill = textOn(accent), readable = readable, soft = soft)
    }

    /** Pure black: the last resort for text on a mid-tone fill where ink falls short. */
    val BLACK: HexColor = HexColor(0x000000)

    /**
     * The colour of text on a fill: ink or white, falling back to pure black.
     * Why:    for any colour, pure black or pure white reaches at least 4.58:1 — a property of the
     *         WCAG formula. Ink is a touch lighter than black, so for a band of mid-tone blues
     *         (e.g. `#0070FF`) neither ink (4.41:1) nor white clears 4.5. The sweep in
     *         `AccentPaletteTest` found that; black closes the gap while keeping ink everywhere
     *         it does read, which is almost everywhere.
     * Result: [INK] or [WHITE] when one reaches AA (the better of the two; ties go to ink),
     *         else [BLACK].
     * Input:  [fill]. Output: [HexColor].
     * Changelog: 2026-11-25 — black fallback after the cube sweep found ink short on mid blues.
     */
    fun textOn(fill: HexColor): HexColor {
        val ink = ContrastMath.contrastRatio(INK, fill)
        val white = ContrastMath.contrastRatio(WHITE, fill)
        return when {
            ink >= white && ink >= ContrastMath.AA_TEXT -> INK
            white >= ContrastMath.AA_TEXT -> WHITE
            ink >= ContrastMath.AA_TEXT -> INK
            else -> BLACK
        }
    }

    /** Input: [fg], [bg]. Output: whether the pair reaches AA for text. */
    private fun meetsText(
        fg: HexColor,
        bg: HexColor,
    ): Boolean = ContrastMath.contrastRatio(fg, bg) >= ContrastMath.AA_TEXT
}
