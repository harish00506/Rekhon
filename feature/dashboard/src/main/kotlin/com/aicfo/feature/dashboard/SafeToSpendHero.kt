package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoHeadlineAmountText
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroSecondaryButton
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent

/*
 * The dashboard's two headline figures: the safe-to-spend hero and net worth (ADR-0083).
 *
 * Why:  split out of DashboardScreen.kt when the Rekhon hero pushed that file past the 500-line limit;
 *       the headline figures are one responsibility, the rest of the screen another.
 * Changelog: 2026-11-25 — Created (moved from DashboardScreen.kt, unchanged).
 *            2026-11-29 — Net worth moved to the Money tab; the working collapsed (ADR-0085).
 */

/**
 * The headline figure.
 * Why:    split out of [DashboardContent] to stay within the 40-line function limit (§21.6).
 * Result: the summary cards. Input: [uiState]. Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-08-16 — Issue 5.2: Safe-to-Spend became a real figure with a breakdown.
 */
@Composable
internal fun MoneySummary(
    uiState: DashboardUiState,
    actions: DashboardActions,
) {
    // Rekhon redesign (ADR-0083): safe-to-spend leads as the hero, in the user's accent, with the
    // two questions it prompts — "can I afford it?" and "ask" — as its buttons. Net worth moved to
    // the Money tab, whose subject it is (ADR-0085).
    CfoHeroCard(label = stringResource(R.string.dashboard_safe_to_spend_label)) {
        SafeToSpendSection(uiState.safeToSpend)
        // Stacked, full width (2026-12-09): side by side, "Can I afford this?" wrapped to two lines
        // beside a one-line "Ask Rekhon" in English and worse in Hindi and Tamil
        // (aesthetic-usability). Full width is also the larger target (Fitts's law).
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            // "Can I afford this?" needs a safe-to-spend figure to answer against; before one exists
            // the hero offers the single action that creates it, not three (Hick's law, ADR-0085).
            if (uiState.safeToSpend != null) {
                CfoButton(
                    text = stringResource(R.string.dashboard_advisor_action),
                    onClick = actions.onNavigateToPurchaseAdvisor,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            CfoHeroSecondaryButton(
                text = stringResource(R.string.dashboard_chat_action),
                onClick = actions.onNavigateToChat,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The figure, or the way to get one; the working is one tap away (ADR-0085; P-02, Miller's law).
 * Why:    seven lines of arithmetic and a rule ID under the headline made the one number the screen
 *         exists for compete with its own explanation. The working stays on the card — collapsed,
 *         behind "How is this worked out?" — so the figure can still be checked line by line.
 *         No "+" on the figure: it is a balance, not an inflow; a shortfall keeps its minus.
 * Result: the amount and the toggle, or the pending line (the checklist above carries the action).
 * Input:  [safeToSpend]. Output: none.
 * Changelog: 2026-11-29 — Working collapsed; empty state got its action (ADR-0085).
 *            2026-12-04 — Empty state's button removed; the checklist's income row is the action.
 */
@Composable
private fun SafeToSpendSection(safeToSpend: SafeToSpend?) {
    if (safeToSpend == null) {
        // No button here: with no figure the income step is open, so the setup checklist directly
        // above already offers "Add this month's income". Two identical buttons on one screen were
        // two choices for one job (Laws of UX review 2026-12-03, Hick's Law).
        Text(text = stringResource(R.string.dashboard_safe_to_spend_pending))
        return
    }
    CfoHeadlineAmountText(
        amount = safeToSpend.amount,
        contentDescription = stringResource(R.string.dashboard_safe_to_spend_description),
        style = CfoHeroAmountTextStyle,
        // On the hero the figure takes the on-accent colour: green or red on an arbitrary accent
        // has no contrast guarantee, and a shortfall's minus already says which way it goes (P-02).
        color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) {
        Text(
            text =
                stringResource(
                    if (open) R.string.dashboard_sts_hide_working else R.string.dashboard_sts_show_working,
                ),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
    if (open) Working(safeToSpend)
}

/** The breakdown lines and the rule that produced the figure (P-02). */
@Composable
private fun Working(safeToSpend: SafeToSpend) {
    safeToSpend.lines.forEach { line ->
        Text(
            text =
                stringResource(
                    R.string.dashboard_safe_to_spend_line,
                    stringResource(line.component.labelRes),
                    // signedAmount, not amount: rendered as magnitudes the column reads as six
                    // additions that plainly do not sum to the headline, so a user cannot check the
                    // figure — which is the entire point of showing it (P-02).
                    maskedAmount(line.signedAmount),
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
    val citation = safeToSpend.provenance.evidence.firstOrNull() ?: return
    Text(
        text = stringResource(R.string.dashboard_reason_rule, citation.ruleId, citation.ruleVersion),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
}

/**
 * The `strings.xml` label for one breakdown term (issue 5.2; §21.6).
 * Why:    the mapping lives here, in the feature module, because `:domain:engines:safetospend` is
 *         pure Kotlin and must hold no user-visible copy (ARC-002) — the engine names a term and
 *         this names it in the user's language. An exhaustive `when` so a component added later
 *         fails to compile rather than rendering as a blank line on the card that exists to explain
 *         the figure.
 * Result: the string resource. Input: the receiver. Output: a resource id.
 * Changelog: 2026-08-16 — Created for issue 5.2.
 */
private val SafeToSpendComponent.labelRes: Int
    get() =
        when (this) {
            SafeToSpendComponent.INCOME -> R.string.dashboard_sts_income
            SafeToSpendComponent.BUFFER -> R.string.dashboard_sts_buffer
            SafeToSpendComponent.SPENT -> R.string.dashboard_sts_spent
            SafeToSpendComponent.SCHEDULED -> R.string.dashboard_sts_scheduled
            SafeToSpendComponent.RECURRING -> R.string.dashboard_sts_recurring
            SafeToSpendComponent.GOALS -> R.string.dashboard_sts_goals
            SafeToSpendComponent.SHORTFALL -> R.string.dashboard_sts_shortfall
        }
