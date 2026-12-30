package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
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
import com.aicfo.core.designsystem.component.CfoHeadlineAmountText
import com.aicfo.core.designsystem.component.CfoHeroCard
import com.aicfo.core.designsystem.component.CfoHeroPrimaryButton
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.safetospend.SafeToSpend
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent

/*
 * The dashboard's two headline figures: the safe-to-spend hero and net worth (ADR-0083).
 *
 * Why:  split out of DashboardScreen.kt when the Rekhon hero pushed that file past the 500-line limit;
 *       the headline figures are one responsibility, the rest of the screen another.
 * Changelog: 2026-11-25 — Created (moved from DashboardScreen.kt, unchanged).
 *            2026-11-29 — Net worth moved to the Money tab; the working collapsed (ADR-0085).
 *            2026-12-19 — Fourth Home review: no empty hero, a meaning line, one filled button.
 */

/**
 * The headline figure.
 * Why:    split out of [DashboardContent] to stay within the 40-line function limit (§21.6).
 * Result: the hero card, or nothing at all before there is a figure. Input: [uiState]; [actions].
 * Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *            2026-08-16 — Issue 5.2: Safe-to-Spend became a real figure with a breakdown.
 *            2026-12-19 — Fourth Home review (ADR-0085): no hero without a figure (rule A); "Ask
 *            Rekhon" is a text button, so "Can I afford this?" is the page's one filled one (rule B).
 */
@Composable
internal fun MoneySummary(
    uiState: DashboardUiState,
    actions: DashboardActions,
) {
    // Rule A (2026-12-19): an accent card with no figure in it was a hero with no answer, and its
    // "add this month's income" repeated the checklist row above it. Safe-to-spend is null exactly
    // when SetupProgress lists INCOME as open, so the checklist is the way in.
    val safeToSpend = uiState.safeToSpend ?: return
    // The accent says "good news"; a month already past its plan is not (screen review 2026-12-24).
    val tone = if (safeToSpend.shortfall() == null) CfoHeroTone.ACCENT else CfoHeroTone.INK
    CfoHeroCard(label = stringResource(R.string.dashboard_safe_to_spend_label), tone = tone) {
        val onHero = LocalContentColor.current
        SafeToSpendSection(safeToSpend)
        CfoHeroPrimaryButton(
            text = stringResource(R.string.dashboard_advisor_action),
            onClick = actions.onNavigateToPurchaseAdvisor,
            tone = tone,
            modifier = Modifier.fillMaxWidth(),
        )
        // Rule B: one filled button per page. Ask Rekhon is also on the quick-actions sheet, so a
        // text button here keeps it one tap away without a second big target in the hero.
        TextButton(onClick = actions.onNavigateToChat, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.dashboard_chat_action),
                color = onHero,
            )
        }
    }
}

/**
 * The figure, the line that says what it means, and its working one tap away.
 * Why:    split from [MoneySummary] to keep each composable short (§21.6).
 * Result: the composition. Input: [safeToSpend] — the engine's result. Output: none.
 * Changelog: 2026-08-16 — Created for issue 5.2.
 *            2026-12-19 — The meaning line (rule A; screen-design move 2). No pending text: the
 *            hero is no longer drawn without a figure.
 *            2026-12-27 — TalkBack says the figure: its description was only "Safe to spend this
 *            month", which replaced the amount. A long figure shrinks to fit rather than being cut.
 */
@Composable
private fun SafeToSpendSection(safeToSpend: SafeToSpend) {
    val onHero = LocalContentColor.current
    val name = stringResource(R.string.dashboard_safe_to_spend_description)
    CfoHeadlineAmountText(
        amount = safeToSpend.amount,
        // Name and figure: a description replaces the text it sits on. Dropped while blurred.
        contentDescription = "$name, ${maskedWholeAmount(safeToSpend.amount)}",
        style = CfoHeroAmountTextStyle,
        // On the hero the figure takes the on-accent colour: green or red on an arbitrary accent
        // has no contrast guarantee, and a shortfall's minus already says which way it goes (P-02).
        color = onHero,
    )
    Meaning(safeToSpend)
    var open by rememberSaveable { mutableStateOf(false) }
    InlineTextButton(
        text =
            stringResource(
                if (open) R.string.dashboard_sts_hide_working else R.string.dashboard_sts_show_working,
            ),
        onClick = { open = !open },
        color = onHero,
    )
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
            color = LocalContentColor.current,
        )
    }
    val citation = safeToSpend.provenance.evidence.firstOrNull() ?: return
    Text(
        text = stringResource(R.string.dashboard_reason_rule, citation.ruleId, citation.ruleVersion),
        style = MaterialTheme.typography.bodySmall,
        color = LocalContentColor.current,
    )
}

/**
 * What the figure means, in one line.
 * Why:    "Yours to spend" over a month past its plan told the user that all was well, and the amount
 *         showed only in the folded working (screen review 2026-12-24).
 * Result: how far past the plan the month is, or until when the figure lasts. Both come from the
 *         engine's own result; no number is made here (P-03). Input: [safeToSpend]. Output: none.
 * Changelog: 2026-12-24 — Split out of [SafeToSpendSection]; the shortfall is said.
 */
@Composable
private fun Meaning(safeToSpend: SafeToSpend) {
    val shortfall = safeToSpend.shortfall()
    val end = SafeToSpendMeaning.periodEnd(safeToSpend.provenance.inputWindow)
    val text =
        when {
            shortfall != null -> stringResource(R.string.dashboard_sts_beyond, maskedAmount(shortfall))
            end != null -> stringResource(R.string.dashboard_sts_meaning, DateFormatter.day(end))
            else -> return
        }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current)
}

/**
 * How far past the plan the month is.
 * Why:    `RULE-STS.floor_at_zero` decides how the engine says it: a zero with a named shortfall, or a
 *         headline below zero. It ships as the second, and only the first was read here, so a month
 *         ₹4,000 over still said "Yours to spend".
 * Result: the amount, or `null` when the month is within its plan. Output: [Money]?.
 * Changelog: 2026-12-24 — Created. 2026-12-30 — Reads a headline below zero too.
 */
private fun SafeToSpend.shortfall(): Money? =
    lines.firstOrNull { it.component == SafeToSpendComponent.SHORTFALL }?.amount
        ?: amount.takeIf { it < Money.ZERO }?.let { Money.ZERO - it }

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
            SafeToSpendComponent.LOANS -> R.string.dashboard_sts_loans
            SafeToSpendComponent.GOALS -> R.string.dashboard_sts_goals
            SafeToSpendComponent.SHORTFALL -> R.string.dashboard_sts_shortfall
        }
