package com.aicfo.feature.goals

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.domain.engines.goals.GoalProjection

/**
 * A goal's progress track (Rekhon redesign; ADR-0083).
 * Why:    shared by the goal list and the goal detail, so both draw the same bar from the same
 *         engine figures. TalkBack reads the engine's own "₹X of ₹Y saved" sentence.
 * Result: the bar. Input: [goal]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
internal fun GoalProgressBar(goal: GoalProjection) {
    CfoProgressBar(
        fraction = goal.fillFraction(),
        contentDescription =
            stringResource(
                R.string.goals_saved_of_target,
                MoneyFormatter.format(goal.saved),
                MoneyFormatter.format(goal.target),
            ),
        tone = goal.tone(),
    )
}

/**
 * How full a goal's progress track is drawn (Rekhon redesign; ADR-0083).
 * Why:    the design shows each goal as a filling bar. This is a drawing proportion from the
 *         engine's own saved and target figures, never a number shown to the user (P-03) — the
 *         "₹X of ₹Y saved" sentence beside it is still the engine's. Computed on `Long` paise; only
 *         the final ratio is a float, because that is what a layout weight is.
 * Result: saved ÷ target, clamped to 0..1; a zero target is drawn full.
 * Input:  the receiver. Output: [Float].
 * Changelog: 2026-11-25 — Created.
 */
internal fun GoalProjection.fillFraction(): Float {
    if (target.minor <= 0L) return 1f
    return (saved.minor.toDouble() / target.minor).toFloat().coerceIn(0f, 1f)
}

/**
 * The colour meaning of a goal's pace.
 * Result: on track → the accent, behind → warning (a shortfall is a caution, not a loss).
 * Input:  the receiver. Output: [CfoTone].
 * Changelog: 2026-11-25 — Created.
 */
internal fun GoalProjection.tone(): CfoTone = if (onTrack) CfoTone.ACCENT else CfoTone.WARNING
