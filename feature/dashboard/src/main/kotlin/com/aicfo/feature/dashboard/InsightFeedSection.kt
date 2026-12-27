package com.aicfo.feature.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.component.CfoStatusPill
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Money
import com.aicfo.data.repository.FeedInsight
import com.aicfo.domain.engines.insight.Insight
import com.aicfo.domain.engines.insight.InsightType
import com.aicfo.domain.engines.insight.Severity

/**
 * What needs attention — the Insight Orchestrator's feed (issue 9.5; §7.2, FR-HOME-001, FR-AI-002).
 *
 * Why:  FR-HOME-001 asks the dashboard for the "top 3 AI insights", and FR-AI-002 says what a card
 *       must carry: the finding, the evidence behind it, its confidence, and **at most one**
 *       recommended action. Every figure here was published by another engine, and the card names
 *       which one (AI-ARC-006) — so a reader can always get from "you are over budget" to the
 *       engine, the rule and the version that said so.
 * What: one card per insight, each with the two verdicts the user can give it (§FR-AI-001's
 *       "dismiss / snooze / act").
 * Result: nothing at all when the feed is empty — silence is the app agreeing that nothing needs
 *       attention, which is a claim worth making by saying nothing.
 * Changelog: 2026-09-20 — Created for issue 9.5.
 *            2026-12-19 — The section heading moved to [NeedsYouSection], which also holds the
 *            next-best-rupee card (fourth Home review, rule C).
 *
 * Input:  [uiState]; [onEvent] — the verdicts go up as events. Output: the composition.
 */
@Composable
internal fun InsightFeed(
    uiState: DashboardUiState,
    onEvent: (DashboardEvent) -> Unit,
) {
    InsightFeedSection(
        insights = uiState.insights,
        onDismiss = { onEvent(DashboardEvent.InsightDismissed(it)) },
        onSnooze = { onEvent(DashboardEvent.InsightSnoozed(it)) },
    )
}

/**
 * The feed itself, with no dependency on the screen's state (issue 9.5).
 * Why:    stateless, so a render test can pass any feed without a ViewModel — the split
 *         `DashboardContent` already makes for the screen as a whole.
 * Result: the composition. Input: [insights]; [onDismiss]; [onSnooze]. Output: none.
 * Changelog: 2026-09-20 — Created for issue 9.5.
 */
@Composable
internal fun InsightFeedSection(
    insights: List<FeedInsight>,
    onDismiss: (String) -> Unit,
    onSnooze: (String) -> Unit,
) {
    // The heading is NeedsYouSection's (2026-12-19); an empty feed still draws nothing.
    if (insights.isEmpty()) return
    insights.forEach { card ->
        InsightCard(card = card, onDismiss = onDismiss, onSnooze = onSnooze)
    }
}

/**
 * One card: how much it matters, the finding, what to do, its working, and a ⋮ to put it away.
 * Why:    severity is a word in a pill (rekhon rule 5), toned so a CRITICAL card still reads as
 *         more urgent than an over-budget one (§14's anti-anxiety tone). Until 2026-12-19 the whole
 *         finding of a CRITICAL card was set in red — a paragraph of alarm whose meaning was only
 *         the colour. Later and Dismiss moved into the ⋮: three cards had shown nine controls.
 * Result: the composition. Input: [card]; [onDismiss]; [onSnooze]. Output: none.
 * Changelog: 2026-09-20 — Created for issue 9.5.
 *            2026-12-03 — UI audit: the source line folds behind "How is this worked out?".
 *            2026-12-09 — Drawn inside a CfoCard (law of common region).
 *            2026-12-19 — Fourth Home review (ADR-0085, rule D): severity pill, body-coloured
 *            finding, Later/Dismiss in a ⋮ menu.
 *            2026-12-27 — TalkBack reads the ⋮ after the finding it acts on.
 */
@Composable
private fun InsightCard(
    card: FeedInsight,
    onDismiss: (String) -> Unit,
    onSnooze: (String) -> Unit,
) {
    // 2026-12-09: each insight in its own card (common region). Loose on the page, one card's
    // Later/Dismiss sat closer to the next card's finding than to its own.
    CfoCard(modifier = Modifier.fillMaxWidth().semantics { isTraversalGroup = true }) {
        val insight = card.insight
        InsightCardTop(card = card, onDismiss = onDismiss, onSnooze = onSnooze)
        Text(text = finding(insight), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(insight.type.action()),
            style = MaterialTheme.typography.bodySmall,
        )
        // The source folds behind a tap; the finding and what to do stay in view (UI audit 2026-12-03).
        CfoWorking {
            Text(
                text =
                    stringResource(
                        R.string.dashboard_insights_evidence,
                        insight.sourceEngineId,
                        insight.sourceEngineVersion,
                        insight.citations.joinToString(", ") { "${it.ruleId} v${it.ruleVersion}" },
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The card's top line: the severity pill, and the ⋮ menu holding Later and Dismiss.
 * Why:    split from [InsightCard] to keep it short (§21.6); the two verdicts are still one tap
 *         behind the ⋮, and TalkBack reads the menu button by its description.
 * Result: the composition. Input: [card]; [onDismiss]; [onSnooze]. Output: none.
 * Changelog: 2026-12-19 — Created for the fourth Home review (rule D).
 */
@Composable
private fun InsightCardTop(
    card: FeedInsight,
    onDismiss: (String) -> Unit,
    onSnooze: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val severity = card.insight.severity
        CfoStatusPill(text = stringResource(severity.label()), tone = severity.tone())
        Spacer(modifier = Modifier.weight(1f))
        CfoOverflowMenu(
            items =
                listOf(
                    CfoMenuItem(stringResource(R.string.dashboard_insights_later)) { onSnooze(card.id) },
                    CfoMenuItem(stringResource(R.string.dashboard_insights_dismiss)) { onDismiss(card.id) },
                ),
            contentDescription = stringResource(R.string.dashboard_insights_more),
            // Drawn first, read last: "this insight" means nothing before the finding is heard.
            modifier =
                Modifier.semantics {
                    isTraversalGroup = true
                    traversalIndex = 1f
                },
        )
    }
}

/**
 * The pill's word for a severity.
 * Why:    a `when`, so a new severity fails to compile until it has a word (P-02: never colour alone).
 * Result: a string resource. Input: the receiver. Output: a resource id.
 * Changelog: 2026-12-19 — Created for the fourth Home review (rule D).
 */
@StringRes
internal fun Severity.label(): Int =
    when (this) {
        Severity.CRITICAL -> R.string.dashboard_insights_severity_critical
        Severity.WARNING -> R.string.dashboard_insights_severity_warning
        Severity.INFO -> R.string.dashboard_insights_severity_info
    }

/**
 * The pill's tone for a severity.
 * Why:    the colour only backs up the word: negative for money running out, warning for off track,
 *         neutral for worth knowing.
 * Result: a [CfoTone]. Input: the receiver. Output: [CfoTone].
 * Changelog: 2026-12-19 — Created for the fourth Home review (rule D).
 */
internal fun Severity.tone(): CfoTone =
    when (this) {
        Severity.CRITICAL -> CfoTone.NEGATIVE
        Severity.WARNING -> CfoTone.WARNING
        Severity.INFO -> CfoTone.NEUTRAL
    }

/**
 * The finding, as a sentence built from the card's own figures.
 * Why:    §21.6 — the words are resources and the numbers are the engine's; the composable only
 *         puts them together. Every amount goes through the privacy blur like any other.
 * Result: the sentence. Input: [insight]. Output: [String].
 * Changelog: 2026-09-20 — Created for issue 9.5.
 *            2026-12-19 — Amounts in whole rupees: they sit in a sentence (rule G).
 */
@Composable
private fun finding(insight: Insight): String {
    val amount = maskedWholeAmount(insight.amount ?: Money.ZERO)
    val secondary = maskedWholeAmount(insight.secondary ?: Money.ZERO)
    val count = insight.quantity ?: 0
    return when (insight.type) {
        InsightType.CRUNCH_DAY ->
            pluralStringResource(
                R.plurals.dashboard_insights_crunch,
                count,
                count,
                insight.date?.toString()?.let(DateFormatter::day).orEmpty(),
                amount,
                secondary,
            )
        InsightType.BUDGET_OVERSPENT ->
            stringResource(R.string.dashboard_insights_budget, insight.subjectLabel.orEmpty(), amount)
        InsightType.EMERGENCY_FUND_SHORT ->
            stringResource(R.string.dashboard_insights_emergency, amount, secondary)
        InsightType.GOAL_BEHIND ->
            stringResource(
                R.string.dashboard_insights_goal,
                insight.subjectLabel.orEmpty(),
                amount,
                DateFormatter.day(insight.period),
            )
        InsightType.SEASONAL_MONTH -> stringResource(R.string.dashboard_insights_seasonal, insight.period, amount)
        InsightType.HEALTH_LEVER ->
            pluralStringResource(
                R.plurals.dashboard_insights_lever,
                count,
                count,
                stringResource(leverName(insight.subject)),
            )
        InsightType.RENEWAL_DUE, InsightType.ITEM_SERVICE_DUE, InsightType.ITEM_PAST_LIFE -> ownedFinding(insight)
    }
}

/**
 * The finding for something the household owns or renews (ADR-0090).
 * Why:    split from [finding], which is at the function-length limit.
 * Result: the sentence; a renewal with no price on file names none (P-03).
 * Input:  [insight]. Output: [String]. Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Composable
private fun ownedFinding(insight: Insight): String {
    val name = insight.subjectLabel.orEmpty()
    val day = DateFormatter.day(insight.period)
    val low = insight.amount?.let { maskedWholeAmount(it) }
    val high = insight.secondary?.let { maskedWholeAmount(it) }
    return when {
        insight.type == InsightType.ITEM_PAST_LIFE -> stringResource(R.string.dashboard_insights_past_life, name, day)
        // A quantity on a renewal is the days since its date passed.
        insight.quantity != null -> stringResource(R.string.dashboard_insights_renewal_late, name, day)
        low == null -> stringResource(R.string.dashboard_insights_renewal_no_price, name, day)
        high == null -> stringResource(R.string.dashboard_insights_renewal, name, day, low)
        else -> stringResource(R.string.dashboard_insights_service, name, day, low, high)
    }
}

/**
 * The one recommended action (FR-AI-002 — at most one).
 * Why:    a `when`, so a new insight type fails to compile until someone has decided what the user
 *         should do about it. A card with no action would be a worry with no exit.
 * Result: a string resource. Input: the receiver. Output: a resource id.
 */
@StringRes
private fun InsightType.action(): Int =
    when (this) {
        InsightType.CRUNCH_DAY -> R.string.dashboard_insights_action_crunch
        InsightType.BUDGET_OVERSPENT -> R.string.dashboard_insights_action_budget
        InsightType.EMERGENCY_FUND_SHORT -> R.string.dashboard_insights_action_emergency
        InsightType.GOAL_BEHIND -> R.string.dashboard_insights_action_goal
        InsightType.SEASONAL_MONTH -> R.string.dashboard_insights_action_seasonal
        InsightType.HEALTH_LEVER -> R.string.dashboard_insights_action_lever
        InsightType.RENEWAL_DUE -> R.string.dashboard_insights_action_renewal
        InsightType.ITEM_SERVICE_DUE -> R.string.dashboard_insights_action_service
        InsightType.ITEM_PAST_LIFE -> R.string.dashboard_insights_action_past_life
    }

/**
 * The health lever's name, reusing the health card's own words so one signal is called one thing
 * across the screen. Result: a string resource. Input: [signal] — AI-FHS's signal name.
 */
@StringRes
private fun leverName(signal: String?): Int =
    when (signal) {
        "RUNWAY" -> R.string.dashboard_health_lever_runway
        "OBLIGATIONS" -> R.string.dashboard_health_lever_obligations
        "CARD_UTILISATION" -> R.string.dashboard_health_lever_cards
        "SAVINGS_RATE" -> R.string.dashboard_health_lever_savings
        "BUDGET_ADHERENCE" -> R.string.dashboard_health_lever_budgets
        else -> R.string.dashboard_health_lever_goals
    }
