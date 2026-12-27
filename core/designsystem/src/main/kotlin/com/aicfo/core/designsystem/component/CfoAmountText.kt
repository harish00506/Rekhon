package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.aicfo.core.designsystem.R
import com.aicfo.core.designsystem.theme.CfoAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money

/**
 * Renders a monetary amount — the one component every screen in this app will use.
 *
 * Why:  three things must be true of every amount on screen, and each is easy to get wrong once
 *       and then everywhere. It must be formatted the Indian way (₹1,23,456.78 — done by
 *       [MoneyFormatter] from issue 1.2, never re-implemented here). It must use tabular figures
 *       so a column of balances aligns. And it must not rely on colour alone to say whether money
 *       came in or went out (**P-02**) — so the sign is always rendered, and colour only
 *       reinforces it. A red number with no `−` is meaningless in greyscale, to a colour-blind
 *       user, and under the privacy-blur mode.
 * What: formats a [Money], prefixes an explicit sign for non-zero values, and colours it with the
 *       `positive`/`negative` finance roles.
 * Result: one canonical way to show money, accessible by construction.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *
 * **Copy stays out of the design system.** [contentDescription] is a parameter because only the
 * calling screen knows whether this figure is "spent", "received" or "balance", and that wording
 * belongs in the feature's `strings.xml` (§21.6). Without one, the screen reader falls back to the
 * formatted amount, which is terse but never wrong.
 *
 * Changelog: 2026-08-16 — Issue 5.3: honours [LocalPrivacyBlur].
 *            2026-11-25 — Rekhon redesign: optional [style] for hero figures.
 *            2026-12-03 — Rendering shared with [CfoHeadlineAmountText] via `AmountLine` (ADR-0085).
 *            2026-12-25 — Money out is text-coloured, not red: red is kept for problems.
 *            2026-12-04 — `showSign = false` also drops the sign colour; the text colour is used.
 *
 * **The privacy blur is read here, not passed in** (issue 5.3). Fourteen call sites render an
 * amount through this component and none of them has to know the feature exists — which is the
 * point, because the one screen somebody forgot to wire would be the one still showing a balance in
 * a meeting. The caller's [contentDescription] is **discarded while blurred**: a screen reader
 * announcing "Safe to spend this month, ₹34,600" would read out loud exactly what the user just
 * hid, and the caller's wording usually contains the figure.
 *
 * Input:  [amount] — the value, `Long` paise; [modifier]; [contentDescription] — localised
 *         wording from the caller, used only when the blur is off; [showSign] — false only where a
 *         sign would be noise, such as a column that is already labelled "spending"; [textAlign];
 *         [style] — `CfoAmountTextStyle` by default, `CfoHeroAmountTextStyle` on a hero card;
 *         [color] — `null` keeps the sign colour (the text colour when [showSign] is false), a
 *         hero card passes its on-accent colour.
 * Output: the rendered amount, or its mask.
 */
@Suppress("LongParameterList") // A Compose component: every parameter after `amount` is an optional, defaulted slot.
@Composable
fun CfoAmountText(
    amount: Money,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    showSign: Boolean = true,
    textAlign: TextAlign? = null,
    style: TextStyle = CfoAmountTextStyle,
    color: Color? = null,
) {
    val blurred = LocalPrivacyBlur.current
    val formatted = maskedAmount(amount)
    val text =
        when {
            !showSign -> formatted
            // No leading "+" on a mask: it would be the one glyph that varies with the value, and a
            // masked column where some rows gained a character would leak which figures are inflows.
            blurred -> formatted
            amount.minor > 0L -> "+$formatted"
            // A negative amount already carries its own minus from the formatter.
            else -> formatted
        }
    // No sign, no sign colour: colour only reinforces the sign (above), so an unsigned figure (a
    // debt, a tax total, a budget, a transfer's size) takes the text colour. Green on "you owe
    // ₹80,000" read as good news (screen review 2026-12-04).
    val ink = color ?: if (showSign) null else LocalContentColor.current
    AmountLine(amount, text, modifier, contentDescription, textAlign, style, ink)
}

/**
 * A headline figure — a hero card's one number — to the nearest rupee (ADR-0085).
 *
 * Why:  the laws-of-UX review found two paise digits competing with the one number a hero card
 *       exists for. This shows it to the nearest rupee (`MoneyFormatter.formatWhole`, half-even),
 *       for display only: the [Money] is untouched, and the working beneath a hero keeps paise so it
 *       still sums exactly (P-02). Never signed with "+": a headline is a balance, not an inflow; a
 *       negative keeps its minus. A separate component rather than a flag on [CfoAmountText], so
 *       neither takes more parameters than a reader can hold, and the privacy blur applies the same.
 * Result: the rounded figure, or the same mask any amount gets.
 * Input:  [amount]; [modifier]; [contentDescription] — the caller's wording, dropped while blurred;
 *         [style] — usually `CfoHeroAmountTextStyle`; [color] — the hero's on-colour, or `null`.
 * Output: the rendered figure.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 *            2026-12-19 — Formats through [maskedWholeAmount], shared with Home's sentences.
 *            2026-12-27 — Set smaller when it would not fit: at 200% font a figure in lakhs ran off the
 *            card and lost its last digits. A size that fits is kept, so other figures look the same.
 */
@Composable
fun CfoHeadlineAmountText(
    amount: Money,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    style: TextStyle = CfoAmountTextStyle,
    color: Color? = null,
) {
    val text = maskedWholeAmount(amount)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints {
        val available = constraints.maxWidth
        val size =
            remember(text, style, available, density) {
                fittedSize(style.fontSize) { candidate ->
                    val sized = style.copy(fontSize = candidate)
                    measurer.measure(text, sized, softWrap = false, maxLines = 1).size.width <= available
                }
            }
        val fitted = style.copy(fontSize = size)
        AmountLine(amount, text, modifier, contentDescription, textAlign = null, style = fitted, color = color)
    }
}

/**
 * The largest size, from [wanted] down in tenths, that fits.
 * Why:    a plain function, so the stepping is tested without a composition.
 * Result: [wanted] when it fits, never below [MIN_HEADLINE_SIZE], the type scale's own floor.
 * Input:  [wanted]; [fits] — whether the text fits at a size. Output: [TextUnit].
 * Changelog: 2026-12-27 — Created.
 */
internal fun fittedSize(
    wanted: TextUnit,
    fits: (TextUnit) -> Boolean,
): TextUnit =
    generateSequence(wanted) { it * SHRINK_STEP }
        .takeWhile { it.value > MIN_HEADLINE_SIZE.value }
        .firstOrNull(fits) ?: MIN_HEADLINE_SIZE

/**
 * The amount typeface at another style's size.
 * Why:    amounts are Inter with tabular figures and never Outfit, which has no ₹ (`Type.kt`), so a
 *         figure borrows a heading's size, not its face.
 * Result: [CfoAmountTextStyle] at the receiver's size. Input: the receiver. Output: [TextStyle].
 * Changelog: 2026-12-27 — Created.
 */
fun TextStyle.asAmount(): TextStyle = CfoAmountTextStyle.copy(fontSize = fontSize)

private const val SHRINK_STEP = 0.9f
private val MIN_HEADLINE_SIZE = 12.sp

/**
 * The one-line rendering both amount components share.
 * Why:    the no-wrap rule, the blur-aware announcement and the sign colour are stated once, so a
 *         headline and an ordinary amount cannot drift apart on any of them.
 * Result: the text, never wrapped. Input: [amount] — for colour; [text] — already formatted or
 *         masked; [modifier]; [contentDescription]; [textAlign]; [style]; [color].
 * Output: none.
 * Changelog: 2026-12-03 — Extracted from CfoAmountText when CfoHeadlineAmountText arrived (ADR-0085).
 */
@Suppress("LongParameterList") // The shared body of two components; every argument is one of their slots.
@Composable
private fun AmountLine(
    amount: Money,
    text: String,
    modifier: Modifier,
    contentDescription: String?,
    textAlign: TextAlign?,
    style: TextStyle,
    color: Color?,
) {
    val announced =
        if (LocalPrivacyBlur.current) {
            stringResource(
                R.string.cfo_amount_hidden,
            )
        } else {
            contentDescription ?: text
        }
    Text(
        text = text,
        style = style,
        color = color ?: amountColor(amount),
        textAlign = textAlign,
        // An amount must never wrap. At 200% font the screenshot test caught "-₹2,450.0" breaking
        // with the final "0" on the next line — which reads as a completely different number.
        // A truncated amount is obviously incomplete; a wrapped one is quietly wrong.
        maxLines = 1,
        softWrap = false,
        modifier =
            modifier.semantics {
                this.contentDescription = announced
            },
    )
}

/**
 * Picks the colour for an amount.
 * Why:    kept separate so the rule is stated once — and so it is obvious that zero is neutral.
 *         Colouring a zero balance green or red implies a judgement the app has not made.
 *         **Money out is not red.** Most rows of any ledger are spending, so red on each of them
 *         said "problem" all day and nothing was left for a real one: an overspent budget, an
 *         overdrawn account, an error. The minus sign says which way the money went (P-02).
 * Result: the `positive` role for money in, the default text colour otherwise.
 * Input:  [amount] — the value. Output: a [Color] from the theme, never a literal.
 * Changelog: 2026-07-25 — Created for issue 1.8.
 *            2026-12-25 — Negative takes the text colour (design comparison).
 */
@Composable
private fun amountColor(amount: Money): Color =
    if (amount.minor > 0L) CfoTheme.extendedColors.positive else MaterialTheme.colorScheme.onSurface
