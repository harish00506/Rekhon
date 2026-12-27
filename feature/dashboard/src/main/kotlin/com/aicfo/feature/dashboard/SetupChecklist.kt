package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoNavRow
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The "finish setting up" card at the top of the dashboard (ADR-0085).
 *
 * Why:  the laws-of-UX review found every empty card on a new user's dashboard was a dead end. This
 *       card names what is left, shows how much is done (goal-gradient), and stays until it is all
 *       done (Zeigarnik) — then disappears, so a set-up household never sees it again.
 * What: a progress bar, "N of M done", and one row per open step that goes where the step is done.
 * Result: nothing when setup is complete; otherwise the next actions, first one first.
 * Changelog: 2026-11-29 — Created for the laws-of-UX review.
 *            2026-12-27 — The title is a heading for TalkBack (rule C).
 *
 * Input:  [progress] — from [SetupProgress.of]; [actions] — where each step is done. Output: none.
 */
@Composable
internal fun SetupChecklist(
    progress: SetupProgress,
    actions: DashboardActions,
) {
    if (progress.isComplete) return
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            val doneText =
                pluralStringResource(R.plurals.setup_progress, progress.done.size, progress.done.size, progress.total)
            Text(doneText, style = MaterialTheme.typography.bodySmall)
            CfoProgressBar(fraction = progress.done.size.toFloat() / progress.total, contentDescription = doneText)
            progress.remaining.forEach { step ->
                CfoNavRow(
                    title = stringResource(step.label()),
                    icon = step.icon(),
                    onClick = step.action(actions),
                )
            }
        }
    }
}

/** Result: the row title for an open step. */
private fun SetupStep.label(): Int =
    when (this) {
        SetupStep.INCOME -> R.string.setup_step_income
        SetupStep.BUDGET -> R.string.setup_step_budget
        SetupStep.FIRST_TRANSACTION -> R.string.setup_step_transaction
    }

/** Result: the row icon for an open step. */
private fun SetupStep.icon() =
    when (this) {
        SetupStep.INCOME -> CfoIcons.Money
        SetupStep.BUDGET -> CfoIcons.Plan
        SetupStep.FIRST_TRANSACTION -> CfoIcons.Receipt
    }

/** Result: where an open step is done. */
private fun SetupStep.action(actions: DashboardActions): () -> Unit =
    when (this) {
        SetupStep.INCOME, SetupStep.FIRST_TRANSACTION -> actions.onNavigateToAddTransaction
        SetupStep.BUDGET -> actions.onNavigateToBudgets
    }
