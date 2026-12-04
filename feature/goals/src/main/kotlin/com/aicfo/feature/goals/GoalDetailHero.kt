package com.aicfo.feature.goals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoRing
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.domain.engines.goals.GoalProjection

/**
 * A goal's ink hero: the ring, the saved amount, the engine's sentence and what is left to go
 * (Rekhon design, 11 Goal Detail).
 * Why:    split out of `ProgressCard` for the 40-line limit. Every figure is the goal engine's; the
 *         ring's fill is a drawing proportion only (P-03).
 * Result: the hero. Input: [goal]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
internal fun GoalHero(goal: GoalProjection) {
    val onInk = CfoTheme.extendedColors.onHeroInk
    CfoHeroCard(
        label = stringResource(GoalLabels.status(goal.status)),
        watermark = CfoIcons.Goal,
        tone = CfoHeroTone.INK,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            GoalRing(goal)
            CfoAmountText(
                amount = goal.saved,
                showSign = false,
                style = CfoHeroAmountTextStyle,
                color = onInk,
                modifier = Modifier.padding(top = CfoDimens.spaceMd),
            )
            // The engine's own sentence, kept on screen: it is what TalkBack and the tests read.
            Text(
                text =
                    stringResource(
                        R.string.goals_saved_of_target,
                        MoneyFormatter.format(goal.saved),
                        MoneyFormatter.format(goal.target),
                    ),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.goal_detail_to_go,
                        maskedAmount(goal.remaining),
                        DateFormatter.day(goal.targetDateIso),
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = CfoTheme.extendedColors.accentOnInk,
            )
        }
    }
}

/**
 * The goal's ring: filled by the engine's saved and target figures, "Saved" in the middle.
 * Result: the ring. Input: [goal]. Output: the composition.
 * Changelog: 2026-11-25 — Split out of [GoalHero] for the 40-line limit.
 */
@Composable
private fun GoalRing(goal: GoalProjection) {
    val onInk = CfoTheme.extendedColors.onHeroInk
    CfoRing(
        fraction = goal.fillFraction(),
        contentDescription = stringResource(R.string.goal_detail_target_line, maskedAmount(goal.target)),
        track = onInk.copy(alpha = RING_TRACK_ALPHA),
        fill = CfoTheme.extendedColors.accentOnInk,
    ) {
        Text(
            text = stringResource(R.string.goal_detail_saved_label),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** The ring's empty track on ink: the design's `white/10`. */
private const val RING_TRACK_ALPHA = 0.15f
