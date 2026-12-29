package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money

/**
 * A rounded progress track — budget spent, goal saved, cushion filled (Rekhon redesign).
 *
 * Why:  the design draws every "how far along" as the same thick rounded bar. The fraction is an
 *       input, never computed here (P-03): the engine decides how full it is, the bar only shows
 *       it. It reports itself to TalkBack as a progress bar with a description, because a bar
 *       alone says nothing to someone who cannot see it.
 * What: a slate track with a tone-coloured fill.
 * Result: `CfoProgressBar(fraction = 0.52f, tone = CfoTone.ACCENT, contentDescription = "52% spent")`.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * Input:  [fraction] — 0..1, clamped (an overspent budget is drawn full, its label says by how
 *         much); [contentDescription] — what TalkBack reads; [modifier]; [tone].
 * Output: the rendered bar.
 */
@Composable
fun CfoProgressBar(
    fraction: Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tone: CfoTone = CfoTone.ACCENT,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(CfoDimens.chartBarHeight)
                .clip(RoundedCornerShape(CfoDimens.radiusXs))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics {
                    this.contentDescription = contentDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .background(fillColor(tone)),
        )
    }
}

/**
 * The fill colour for a tone.
 * Why:    the fill is a non-text mark, so it needs 3:1 against the track (WCAG 1.4.11); the
 *         readable accent (`primary`) and the finance roles all clear that on the slate track.
 * Result: the colour. Input: [tone]. Output: [Color].
 * Changelog: 2026-11-25 — Created.
 */
@Composable
private fun fillColor(tone: CfoTone): Color =
    when (tone) {
        CfoTone.NEUTRAL -> MaterialTheme.colorScheme.secondary
        CfoTone.ACCENT -> MaterialTheme.colorScheme.primary
        CfoTone.WARNING -> CfoTheme.extendedColors.warning
        CfoTone.NEGATIVE -> CfoTheme.extendedColors.negative
    }

/**
 * How full a [CfoProgressBar] is drawn for [part] of [whole].
 * Why:    a drawing proportion, not a figure the user reads (P-03). Taken from `Long` paise; only the
 *         ratio is a float, because that is what a layout weight is.
 * Result: held to 0..1; nothing at all to compare with is drawn full once anything is spent.
 * Input:  [part]; [whole]. Output: [Float].
 * Changelog: 2026-12-28 — Moved from the budgets feature, now that chat draws budgets too (ADR-0094).
 */
fun proportionOf(
    part: Money,
    whole: Money,
): Float =
    if (whole.minor <= 0L) {
        if (part.minor > 0L) 1f else 0f
    } else {
        (part.minor.toDouble() / whole.minor).toFloat().coerceIn(0f, 1f)
    }
