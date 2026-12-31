package com.aicfo.app.tour

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Works out where a tour bubble goes.
 *
 * Why:  the bubble must stay on screen whatever it points at, and that is arithmetic worth testing
 *       without drawing anything.
 * What: the side with more room, centred on the target and kept inside the margins.
 * Result: positions in the overlay's own pixels.
 * Changelog: 2026-12-31 — Created for the Home tour.
 *
 * Input:  [screen] — the overlay's size; [hole] — the highlighted area; [margin] — kept clear at the
 *         screen edges; [gap] — between the hole and the bubble, where the arrow sits.
 * Output: the answers below.
 */
internal data class TourBubblePlacer(
    val screen: IntSize,
    val hole: Rect,
    val margin: Int,
    val gap: Int,
) {
    /** Whether the bubble goes under the target: when the target is in the top half. */
    val isBelow: Boolean get() = hole.center.y < screen.height / 2f

    /** The tallest the bubble may be. Output: pixels, never negative. */
    val maxHeight: Int
        get() {
            val room = if (isBelow) screen.height - hole.bottom else hole.top
            return (room.roundToInt() - gap - margin).coerceAtLeast(0)
        }

    /** Result: the bubble's top-left corner. Input: [bubble] — its measured size. Output: [IntOffset]. */
    fun bubbleAt(bubble: IntSize): IntOffset {
        val y = if (isBelow) hole.bottom.roundToInt() + gap else hole.top.roundToInt() - gap - bubble.height
        return IntOffset(
            x = clamp(hole.center.x.roundToInt() - bubble.width / 2, bubble.width, screen.width),
            y = clamp(y, bubble.height, screen.height),
        )
    }

    /**
     * Result: the arrow's top-left corner, touching the bubble and under or over the target's centre.
     * Input:  [arrow] and [bubble] — measured sizes; [corner] — the bubble's corner radius, which the
     *         arrow keeps clear of. Output: [IntOffset].
     */
    fun arrowAt(
        arrow: IntSize,
        bubble: IntSize,
        corner: Int,
    ): IntOffset {
        val at = bubbleAt(bubble)
        val first = at.x + corner
        val last = (at.x + bubble.width - corner - arrow.width).coerceAtLeast(first)
        return IntOffset(
            x = (hole.center.x.roundToInt() - arrow.width / 2).coerceIn(first, last),
            y = if (isBelow) at.y - arrow.height else at.y + bubble.height,
        )
    }

    /** Result: [start] moved so [length] fits inside the margins of [total]. Output: pixels. */
    private fun clamp(
        start: Int,
        length: Int,
        total: Int,
    ): Int = start.coerceIn(margin, (total - margin - length).coerceAtLeast(margin))
}
