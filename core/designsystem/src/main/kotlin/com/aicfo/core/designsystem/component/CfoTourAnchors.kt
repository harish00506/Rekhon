package com.aicfo.core.designsystem.component

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize

/**
 * Where each [CfoTourTarget] is on screen right now.
 *
 * Why:  the tour draws above the whole app and has to know where the real controls are, and which of
 *       them exist: "See all" is only drawn once there is a transaction.
 * What: a map the controls fill in as they are laid out and leave when they go.
 * Result: a step whose control is absent can be left out instead of pointing at nothing.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
@Stable
class CfoTourAnchors {
    private val spots = mutableStateMapOf<CfoTourTarget, Spot>()

    /** The targets on screen, or a scroll away. Output: a read-only set, observable by Compose. */
    val present: Set<CfoTourTarget> get() = spots.keys.toSet()

    /** Result: the target's bounds in root pixels, `null` when absent. Input: [target]. */
    fun boundsOf(target: CfoTourTarget): Rect? = spots[target]?.bounds

    /** Result: the target is scrolled into view; nothing if it is absent. Input: [target]. Output: none. */
    suspend fun bringIntoView(target: CfoTourTarget) {
        spots[target]?.requester?.bringIntoView()
    }

    /** Records a laid-out control. Input: [target]; [bounds] in root pixels; [requester]. Output: none. */
    internal fun place(
        target: CfoTourTarget,
        bounds: Rect,
        requester: BringIntoViewRequester,
    ) {
        val spot = Spot(bounds, requester)
        // Written only when it moved: this runs on every layout pass and each write recomposes.
        if (spots[target] != spot) spots[target] = spot
    }

    /**
     * Forgets a control that left the screen.
     * Why:    during a screen change the new copy can arrive before the old one goes, so only the copy
     *         that registered may remove itself.
     * Input:  [target]; [requester] — identifies the copy. Output: none.
     */
    internal fun remove(
        target: CfoTourTarget,
        requester: BringIntoViewRequester,
    ) {
        if (spots[target]?.requester === requester) spots.remove(target)
    }

    /** One control's place, and the handle that scrolls to it. */
    private data class Spot(val bounds: Rect, val requester: BringIntoViewRequester)
}

/** The tour's anchors; `null` in previews and feature tests, where marking a control does nothing. */
val LocalTourAnchors = staticCompositionLocalOf<CfoTourAnchors?> { null }

/**
 * Marks a control as something the Home tour can point at.
 * Why:    the control says what it is; the tour never searches the tree for it.
 * Result: the control's bounds are kept in [LocalTourAnchors] while it is composed.
 * Input:  the receiver; [target] — `null` for a control the tour does not use. Output: the modifier.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
fun Modifier.cfoTourTarget(target: CfoTourTarget?): Modifier =
    composed {
        val anchors = LocalTourAnchors.current
        if (anchors == null || target == null) return@composed Modifier
        val requester = remember { BringIntoViewRequester() }
        DisposableEffect(anchors, target) { onDispose { anchors.remove(target, requester) } }
        Modifier.bringIntoViewRequester(requester).onGloballyPositioned { coordinates ->
            // Unclipped, unlike boundsInRoot: a control below the fold still has a real size.
            anchors.place(target, Rect(coordinates.positionInRoot(), coordinates.size.toSize()), requester)
        }
    }
