package com.aicfo.core.designsystem.theme

import com.aicfo.core.designsystem.theme.accent.HexColor

/**
 * The Rekhon neutral palette, as plain values (UXPilot design system, 2026-11; ADR-0083).
 *
 * Why:  the theme and the contrast tests must read the *same* numbers. Writing them once here,
 *       as [HexColor] rather than Compose `Color`, lets `AccentPaletteTest` and
 *       `ColorContrastTest` check exactly the surfaces the app draws on, with no Compose runtime.
 * What: the slate scale the design specifies (Slate Dark `#0F172A`, Slate Medium, Slate Light,
 *       Slate BG `#F8FAFC`), white cards, and a dark-mode counterpart the design did not draw.
 * Result: `Color.kt` builds both schemes from these; nothing else holds a neutral hex literal.
 * Changelog: 2026-11-25 — Created when the app adopted the UXPilot "Rekhon" design.
 *
 * The design's Slate Medium `#64748B` is used only for outlines. Its own stylesheet overrides
 * secondary text to `#475569`, because `#64748B` is 4.3:1 on Slate BG, below AA for body text, and
 * this palette follows the override.
 */
internal object RekhonPalette {
    /** Slate Dark — the design's ink: headings, primary buttons. */
    val ink = HexColor(0x0F172A)

    /** Slate BG — the page. */
    val pageLight = HexColor(0xF8FAFC)

    /** Cards sit on the page in white. */
    val cardLight = HexColor(0xFFFFFF)

    /** Icon tiles and inputs: one step darker than the page. */
    val tileLight = HexColor(0xF1F5F9)

    /** Secondary text: the design's override of Slate Medium, chosen for AA. */
    val mutedTextLight = HexColor(0x475569)

    /** Slate Medium — outlines that must be visible (inputs: 1.4.11 wants 3:1). */
    val outlineLight = HexColor(0x64748B)

    /** Slate Light — hairline card borders and dividers, decorative only. */
    val hairlineLight = HexColor(0xCBD5E1)

    /** Dark mode page: a step below Slate Dark so cards can lift off it. */
    val pageDark = HexColor(0x0B1120)

    /** Dark mode cards. */
    val cardDark = HexColor(0x1E293B)

    /** Dark mode tiles and inputs. */
    val tileDark = HexColor(0x334155)

    /** Dark mode body text. */
    val textDark = HexColor(0xF1F5F9)

    /** Dark mode secondary text. */
    val mutedTextDark = HexColor(0xCBD5E1)

    /** Dark mode visible outlines. */
    val outlineDark = HexColor(0x94A3B8)

    /** Every surface an accent can be drawn on in light mode — the accent must read on all. */
    val lightPages: List<HexColor> = listOf(pageLight, cardLight, tileLight)

    /** Every surface an accent can be drawn on in dark mode. */
    val darkPages: List<HexColor> = listOf(pageDark, cardDark, tileDark)
}
