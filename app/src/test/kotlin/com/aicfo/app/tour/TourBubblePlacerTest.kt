package com.aicfo.app.tour

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [TourBubblePlacer]: the bubble stays on screen and never covers its target.
 * Why:    the targets sit in the corners and along the bottom edge, where a centred bubble would not fit.
 * Result: a bubble off screen, or an arrow off its bubble, fails here.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
class TourBubblePlacerTest {
    private val screen = IntSize(400, 800)
    private val bubble = IntSize(300, 200)
    private val arrow = IntSize(20, 10)

    /** Result: a placer with a 16px margin and an 18px gap. Input: [hole]. Output: the placer. */
    private fun placer(hole: Rect) = TourBubblePlacer(screen, hole, margin = 16, gap = 18)

    @Test
    fun `a target at the bottom gets its bubble above`() {
        val placer = placer(Rect(170f, 720f, 230f, 780f))

        assertFalse(placer.isBelow)
        assertEquals(50, placer.bubbleAt(bubble).x)
        assertEquals(720 - 18 - 200, placer.bubbleAt(bubble).y)
        assertEquals(720 - 18 - 16, placer.maxHeight)
    }

    @Test
    fun `a target at the top gets its bubble below`() {
        val placer = placer(Rect(170f, 10f, 230f, 60f))

        assertTrue(placer.isBelow)
        assertEquals(60 + 18, placer.bubbleAt(bubble).y)
        assertEquals(800 - 60 - 18 - 16, placer.maxHeight)
    }

    @Test
    fun `a target in either corner keeps the bubble inside the margin`() {
        assertEquals(400 - 16 - 300, placer(Rect(350f, 10f, 398f, 58f)).bubbleAt(bubble).x)
        assertEquals(16, placer(Rect(2f, 10f, 50f, 58f)).bubbleAt(bubble).x)
    }

    @Test
    fun `the arrow touches the bubble and points at the target`() {
        val below = placer(Rect(170f, 10f, 230f, 60f))
        val above = placer(Rect(170f, 720f, 230f, 780f))

        assertEquals(190, below.arrowAt(arrow, bubble, corner = 24).x)
        assertEquals(below.bubbleAt(bubble).y - 10, below.arrowAt(arrow, bubble, corner = 24).y)
        assertEquals(above.bubbleAt(bubble).y + 200, above.arrowAt(arrow, bubble, corner = 24).y)
    }

    @Test
    fun `the arrow stays off the bubble's round corners`() {
        val placer = placer(Rect(390f, 10f, 400f, 58f))

        assertEquals(400 - 16 - 24 - 20, placer.arrowAt(arrow, bubble, corner = 24).x)
    }

    @Test
    fun `a target that fills the screen leaves no room but nothing breaks`() {
        val placer = placer(Rect(0f, 0f, 400f, 800f))

        assertEquals(0, placer.maxHeight)
        assertEquals(16, placer.bubbleAt(IntSize(500, 900)).x)
        assertEquals(16, placer.bubbleAt(IntSize(500, 900)).y)
    }
}
