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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.aicfo.domain.engines.goals.GoalProjection

/**
 * A goal's ink hero: the ring, the saved amount, the engine's sentence and what is left to go
 * (Rekhon design, 11 Goal Detail).
 * Why:    split out of `ProgressCard` for the 40-line limit. Every figure is the goal engine's; the
 *         ring's fill is a drawing proportion only (P-03).
 * Result: the hero. Input: [goal]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-27 — The two lines stay centred under the figure when they wrap at 200% font.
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
            HeroLine(
                text =
                    stringResource(
                        R.string.goals_saved_of_target,
                        maskedAmount(goal.saved),
                        maskedAmount(goal.target),
                    ),
                color = onInk,
            )
            HeroLine(
                text =
                    stringResource(
                        R.string.goal_detail_to_go,
                        maskedAmount(goal.remaining),
                        DateFormatter.day(goal.targetDateIso),
                    ),
                color = CfoTheme.extendedColors.accentOnInk,
            )
        }
    }
}

/**
 * One small line under the hero's figure, centred with it.
 * Why:    the column centres the line's box, not its words: wrapped at 200% font they fell back to
 *         the left edge under a centred amount.
 * Result: the line. Input: [text]; [color]. Output: the composition.
 * Changelog: 2026-12-27 — Split out of [GoalHero].
 */
@Composable
private fun HeroLine(
    text: String,
    color: Color,
) {
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = color, textAlign = TextAlign.Center)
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
