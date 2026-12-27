package com.aicfo.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * How much the widget can draw in the space the launcher gave it (design-skill pass 2026-12-27).
 *
 * Why:  two labelled figures need about 102dp of height, and the smallest size the widget declares
 *       is 70dp. RemoteViews do not shrink to fit: the launcher cut the top label and the net-worth
 *       figure. A long amount had the same problem sideways, where a wrapped figure reads as another
 *       number. The arithmetic lives here, outside Glance, so it can be tested on the JVM.
 * What: whether net worth fits as well, and how large text may be drawn.
 * Result: safe-to-spend always whole; net worth beside it whenever there is room.
 * Changelog: 2026-12-27 — Created.
 *
 * Input:  [size] — what the launcher gave; [fontScale] — the system's font size setting.
 * Output: an immutable value.
 */
internal data class WidgetLayout(
    private val size: DpSize,
    private val fontScale: Float,
) {
    /** Whether both figures fit at the user's font size. */
    val showNetWorth: Boolean = size.height >= BOTH_FIGURES * fontScale + MIN_GAP + VERTICAL_PADDING * 2

    /** The space between the two figures: the full gap where there is room for it. */
    val gap: Dp = (size.height - BOTH_FIGURES * fontScale - VERTICAL_PADDING * 2).coerceIn(MIN_GAP, MAX_GAP)

    /** How far text shrinks so a lone figure and its label fit the height; 1 when they already do. */
    private val heightFactor: Float =
        if (showNetWorth) {
            1f
        } else {
            ((size.height - VERTICAL_PADDING * 2) / (ONE_FIGURE * fontScale)).coerceIn(MIN_FACTOR, 1f)
        }

    /**
     * The size to draw [text] at so that all of it fits on one line.
     * Why:    Glance cannot measure text, so the width is estimated at [GLYPH_WIDTH] of the size per
     *         character, a little wider than Roboto's bold digits: a figure is drawn slightly small
     *         rather than cut.
     * Result: [wanted], or less. Input: [text]; [wanted] — in sp. Output: [TextUnit].
     * Changelog: 2026-12-27 — Created.
     */
    fun fit(
        text: String,
        wanted: Float,
    ): TextUnit {
        val needed = text.length * GLYPH_WIDTH * wanted * fontScale
        val widthFactor = (size.width - HORIZONTAL_PADDING * 2).value / needed.coerceAtLeast(1f)
        return (wanted * minOf(heightFactor, widthFactor, 1f).coerceAtLeast(MIN_FACTOR)).sp
    }

    /** The paddings the composable draws and this arithmetic must agree on, and the line heights. */
    companion object {
        val HORIZONTAL_PADDING = 12.dp
        val VERTICAL_PADDING = 8.dp

        /** A 12sp label and a 22sp figure, with the platform's font padding. */
        private val ONE_FIGURE = 46.dp

        /** The same, plus a 12sp label and a 15sp figure. */
        private val BOTH_FIGURES = 82.dp
        private val MIN_GAP = 4.dp
        private val MAX_GAP = 8.dp
        private const val GLYPH_WIDTH = 0.6f

        /** Text never shrinks below half the size asked for; past that an ellipsis is more honest. */
        private const val MIN_FACTOR = 0.5f
    }
}
