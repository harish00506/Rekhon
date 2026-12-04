package com.aicfo.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aicfo.core.designsystem.R

/*
 * The type tokens (SRS §24; ADR-0083).
 *
 * Why:  the Rekhon design pairs **Outfit** for headings with **Inter** for everything else. Both
 *       are bundled as resources (SIL OFL 1.1, see NOTICE) rather than fetched with downloadable
 *       fonts, because a font request is a network call on the first frame — P-01 and P-04 forbid
 *       one on a core path, and the lock screen is the first frame.
 * What: the M3 type scale in the two families, plus the amount styles.
 * Result: text sizes still scale with the system font setting; headings look like the design.
 * Changelog: 2026-07-25 — Created for issue 1.8 (Roboto, no bundled font).
 *            2026-11-25 — Rekhon redesign: Outfit + Inter bundled; hero amount style added.
 *            2026-12-03 — UI audit: label tracking near zero, now that no label is uppercase.
 *
 * **Amounts are always Inter, never Outfit.** Outfit has no ₹ glyph (U+20B9) — checked against the
 * font's cmap — so an Outfit amount would draw its rupee sign in the system fallback font, a
 * visibly different weight beside the digits. Inter has ₹ and tabular figures (`tnum`), which is
 * what a column of money needs. Scripts neither family covers (Devanagari, Kannada, Tamil) fall
 * back to the system font per glyph, as before.
 */

/** Outfit — headings. Only the two weights the design uses are bundled. */
internal val OutfitFamily =
    FontFamily(
        Font(R.font.outfit_semibold, FontWeight.SemiBold),
        Font(R.font.outfit_bold, FontWeight.Bold),
    )

/** Inter — body, labels, amounts. */
internal val InterFamily =
    FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
    )

/**
 * The M3 scale, in the design's families and weights.
 * Why:    written out rather than taking Material's defaults so the design and the code cannot
 *         drift apart silently. Display/headline/titleLarge are Outfit Bold (screen titles,
 *         section headers); titleMedium and below are Inter (card titles, body, labels).
 * Result: the typography passed to `MaterialTheme`.
 */
internal val CfoTypography =
    Typography(
        displayLarge = TextStyle(fontFamily = OutfitFamily, fontSize = 57.sp, fontWeight = FontWeight.Bold),
        displayMedium = TextStyle(fontFamily = OutfitFamily, fontSize = 45.sp, fontWeight = FontWeight.Bold),
        displaySmall = TextStyle(fontFamily = OutfitFamily, fontSize = 36.sp, fontWeight = FontWeight.Bold),
        headlineLarge = TextStyle(fontFamily = OutfitFamily, fontSize = 32.sp, fontWeight = FontWeight.Bold),
        headlineMedium = TextStyle(fontFamily = OutfitFamily, fontSize = 28.sp, fontWeight = FontWeight.Bold),
        headlineSmall = TextStyle(fontFamily = OutfitFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold),
        titleLarge = TextStyle(fontFamily = OutfitFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontFamily = InterFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontFamily = InterFamily, fontSize = 16.sp, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontFamily = InterFamily, fontSize = 12.sp, fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelMedium =
            TextStyle(
                fontFamily = InterFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                // Near-zero, as for labelSmall below: no label is uppercase any more.
                letterSpacing = 0.1.sp,
            ),
        // The design's floor is 12px (its stylesheet lifts every 8–11px class to 12px), so the
        // smallest label is 12sp too — nothing in this app renders below that.
        // Near-zero tracking: 0.8sp was for all-caps overlines, and the app no longer uppercases a
        // label, so the wide tracking only spread out mixed-case sentences (UI audit 2026-12-03).
        labelSmall =
            TextStyle(
                fontFamily = InterFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
            ),
    )

/**
 * The style every monetary figure uses.
 *
 * Why:    proportional digits make a column of amounts ragged — ₹1,11,111 is visibly narrower than
 *         ₹8,88,888 — so balances and running totals do not line up and are far harder to scan.
 *         `tnum` switches Inter to tabular (fixed-width) figures, which is the one typographic
 *         detail a finance app cannot skip.
 * What:   a title-sized style with tabular figures, semibold.
 * Result: `CfoAmountText` renders alignable money.
 * Input:  none (a constant). Output: the [TextStyle] for amounts.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-11-25 — Inter SemiBold (was Roboto Medium).
 */
val CfoAmountTextStyle: TextStyle =
    TextStyle(
        fontFamily = InterFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
    )

/**
 * The style of the one big figure on a hero card (Safe to spend, Net worth, a goal's saved total).
 * Why:    the design leads each tab with a single large number. It is Inter, not Outfit, for the
 *         ₹ reason above.
 * Result: a 40sp tabular amount. Input: none. Output: [TextStyle].
 * Changelog: 2026-11-25 — Created for the Rekhon hero card.
 */
val CfoHeroAmountTextStyle: TextStyle =
    CfoAmountTextStyle.copy(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)
