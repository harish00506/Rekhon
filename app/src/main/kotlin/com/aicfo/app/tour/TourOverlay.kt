package com.aicfo.app.tour

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.component.CfoTourAnchors
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The running tour: one step at a time over a dimmed screen.
 *
 * Why:  the only place that knows which step is showing. It is keyed by the step, not by a number, so
 *       a control that appears or goes part-way cannot shift the user onto the wrong one.
 * What: scrolls the step's control into view, then draws the mask and the bubble.
 * Result: Next, Back, Skip and Done work; the system Back button closes the tour.
 * Changelog: 2026-12-31 — Created for the Home tour.
 *
 * Input:  [steps] — those whose control exists, never empty; [anchors]; [origin] — where
 *         the overlay sits in the window; [onFinish]. Output: none.
 */
@Composable
internal fun TourOverlay(
    steps: List<TourStep>,
    anchors: CfoTourAnchors,
    origin: Offset,
    onFinish: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(steps.first()) }
    // The chosen step's control has gone: carry on with the next one there is.
    val step = steps.firstOrNull { it >= chosen } ?: steps.last()

    BackHandler(onBack = onFinish)
    LaunchedEffect(step) { anchors.bringIntoView(step.target) }
    val bounds = anchors.boundsOf(step.target) ?: return
    TourSpotlight(target = bounds.translate(-origin), origin = origin) {
        TourBubble(steps = steps, index = steps.indexOf(step), onGoTo = { chosen = it }, onFinish = onFinish)
    }
}

/**
 * The dimmed screen with one hole in it, and the bubble beside the hole.
 * Why:    taps outside the bubble are swallowed, so the user cannot leave Home by accident mid-step.
 *         Nothing here is animated, which is also what the reduced-motion setting asks for.
 * Result: the composition. Input: [target] — in the overlay's pixels; [origin]; [bubble]. Output: none.
 * Changelog: 2026-12-31 — Created.
 */
@Composable
private fun TourSpotlight(
    target: Rect,
    origin: Offset,
    bubble: @Composable () -> Unit,
) {
    val hole = with(LocalDensity.current) { target.inflate(CfoDimens.spaceXs.toPx()) }
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA)
    // The ring keeps the hole visible in dark mode, where a dimmed screen is close to the plain one.
    val ring = MaterialTheme.colorScheme.primary
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures {} }
                .drawBehind { drawMask(hole, origin, scrim, ring) },
    ) {
        BubbleLayout(hole = hole, bubble = bubble)
    }
}

/**
 * Draws the mask and the ring round the hole.
 * Why:    the overlay starts below the status bar, so the mask is drawn past its own edges by
 *         [origin] to dim that strip too.
 * Result: pixels. Input: [hole]; [origin] — the overlay's place in the window; [scrim]; [ring].
 * Output: none. Changelog: 2026-12-31 — Created.
 */
private fun DrawScope.drawMask(
    hole: Rect,
    origin: Offset,
    scrim: Color,
    ring: Color,
) {
    val corner = CornerRadius(minOf(hole.minDimension / 2, CfoDimens.radiusXl.toPx()))
    val mask =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(-origin.x, -origin.y, size.width + origin.x, size.height))
            addRoundRect(RoundRect(hole, corner))
        }
    drawPath(mask, scrim)
    drawRoundRect(ring, hole.topLeft, hole.size, corner, style = Stroke(CfoDimens.chartStroke.toPx()))
}

/**
 * Places the bubble and its arrow with [TourBubblePlacer].
 * Result: the composition. Input: [hole] — in this layout's pixels; [bubble]. Output: none.
 * Changelog: 2026-12-31 — Created.
 */
@Composable
private fun BubbleLayout(
    hole: Rect,
    bubble: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(bubble, { Arrow(pointsUp = false) }, { Arrow(pointsUp = true) }),
        modifier = Modifier.fillMaxSize(),
    ) { (bubbles, downArrows, upArrows), constraints ->
        val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
        val margin = CfoDimens.spaceMd.roundToPx()
        val placer = TourBubblePlacer(screen, hole, margin, gap = ArrowHeight.roundToPx() + margin / 2)
        val width = minOf(BubbleMaxWidth.roundToPx(), screen.width - 2 * margin)
        val body = bubbles.single().measure(Constraints(maxWidth = width, maxHeight = placer.maxHeight))
        val arrow = (if (placer.isBelow) upArrows else downArrows).single().measure(Constraints())
        val bodySize = IntSize(body.width, body.height)
        layout(screen.width, screen.height) {
            body.place(placer.bubbleAt(bodySize))
            arrow.place(placer.arrowAt(IntSize(arrow.width, arrow.height), bodySize, CfoDimens.radiusLg.roundToPx()))
        }
    }
}

/**
 * The triangle that joins the bubble to its target.
 * Result: a shape in the bubble's own colour. Input: [pointsUp]. Output: none.
 * Changelog: 2026-12-31 — Created.
 */
@Composable
private fun Arrow(pointsUp: Boolean) {
    val triangle =
        remember(pointsUp) {
            GenericShape { size, _ ->
                val base = if (pointsUp) size.height else 0f
                moveTo(0f, base)
                lineTo(size.width, base)
                lineTo(size.width / 2, size.height - base)
                close()
            }
        }
    Surface(
        modifier = Modifier.size(width = ArrowHeight * 2, height = ArrowHeight),
        shape = triangle,
        color = MaterialTheme.colorScheme.surface,
        content = {},
    )
}

/** Dark enough that the highlighted control is plainly the subject, light enough to see where you are. */
private const val SCRIM_ALPHA = 0.7f
private val ArrowHeight = 10.dp
private val BubbleMaxWidth = 340.dp
