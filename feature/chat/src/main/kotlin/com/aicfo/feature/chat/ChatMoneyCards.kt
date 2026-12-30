package com.aicfo.feature.chat

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountLine
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoStepSlider
import com.aicfo.core.designsystem.component.CfoToggleRow
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.component.proportionOf
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.domain.engines.emergencyfund.CoverLine
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.CoverState
import com.aicfo.domain.engines.emergencyfund.EmergencyWhatIf
import com.aicfo.domain.engines.emergencyfund.countsBillsApart
import com.aicfo.domain.engines.safetospend.SafeToSpendComponent

/**
 * Build an emergency fund: what a month covers, how many months, how much to put away (ADR-0094, §10.1).
 *
 * Why:  the size of a fund is three choices, and a sentence can only state one combination of them.
 * Result: the switches and sliders, the target they give and when it would be full. Every figure is
 *         AI-EMF's answer to the controls above it. The save button appears once a switch differs.
 * Changelog: 2026-12-28 — Created.
 *
 * Input:  [card]; [onChange]; [onSave]. Output: none.
 */
@Composable
internal fun ColumnScope.EmergencyFundCard(
    card: ChatCard.EmergencyFund,
    onChange: (ChatCardChange) -> Unit,
    onSave: () -> Unit,
) {
    val months = pluralStringResource(R.plurals.chat_months, card.months, card.months)
    CardTitle(stringResource(R.string.chat_fund_title))
    card.answer.lines.forEach { line ->
        CoverRow(line, card) { onChange(ChatCardChange.CoverParts(it)) }
    }
    card.answer.monthlyCover?.let { CfoAmountLine(stringResource(R.string.chat_fund_month), maskedAmount(it)) }
    CfoStepSlider(
        label = stringResource(R.string.chat_fund_hold),
        valueText = months,
        step = card.months,
        range = ChatCard.EmergencyFund.MONTHS,
        onStep = { onChange(ChatCardChange.CoverMonths(it)) },
    )
    CfoAmountLine(stringResource(R.string.chat_fund_target), maskedAmount(card.answer.target), isTotal = true)
    CfoAmountLine(stringResource(R.string.chat_fund_ready), maskedAmount(card.plan.liquidFunds))
    if (card.answer.shortfall > Money.ZERO) SetAside(card, onChange)
    Quiet(whenFull(card.answer))
    if (card.hasChanges) {
        CfoSecondaryButton(stringResource(R.string.chat_fund_save), onSave)
        Quiet(stringResource(R.string.chat_fund_save_note))
    }
}

/** The gap and the monthly slider that closes it. Input: [card]; [onChange]. Output: none. */
@Composable
private fun SetAside(
    card: ChatCard.EmergencyFund,
    onChange: (ChatCardChange) -> Unit,
) {
    CfoAmountLine(stringResource(R.string.chat_fund_shortfall), maskedAmount(card.answer.shortfall))
    CfoStepSlider(
        label = stringResource(R.string.chat_fund_set_aside),
        valueText = maskedAmount(card.answer.setAside),
        step = card.setAsideSteps,
        range = ChatCard.EmergencyFund.STEPS,
        onStep = { onChange(ChatCardChange.SetAside(it)) },
    )
}

/** Result: when the fund would be full, in words. Input: [answer]. Output: [String]. */
@Composable
private fun whenFull(answer: EmergencyWhatIf): String {
    val months = answer.monthsToTarget
    val date = answer.fullOnIsoDate
    return when {
        answer.shortfall <= Money.ZERO -> stringResource(R.string.chat_fund_enough)
        months == null || date == null -> stringResource(R.string.chat_fund_move)
        else -> pluralStringResource(R.plurals.chat_fund_full, months, months, DateFormatter.day(date))
    }
}

/**
 * One part of a month of cover: needs as a line, the rest as switches.
 * Result: the composition. Input: [line]; [card]; [onChoose]. Output: none.
 * Changelog: 2026-12-28 — Created.
 */
@Composable
private fun CoverRow(
    line: CoverLine,
    card: ChatCard.EmergencyFund,
    onChoose: (EmergencyCoverChoice) -> Unit,
) {
    val choice = card.choice
    val needs =
        if (card.answer.lines.countsBillsApart()) R.string.chat_fund_needs_besides_bills else R.string.chat_fund_needs
    val amount = line.monthly?.let { maskedAmount(it) }.orEmpty()
    val (label, toggled) =
        when (line.part) {
            CoverPart.NEEDS -> needs to null
            CoverPart.SUBSCRIPTIONS ->
                R.string.chat_fund_subscriptions to choice.copy(subscriptions = !choice.subscriptions)
            CoverPart.WANTS -> R.string.chat_fund_wants to choice.copy(wants = !choice.wants)
            CoverPart.INVESTMENTS -> R.string.chat_fund_investments to choice.copy(investments = !choice.investments)
        }
    when {
        toggled == null -> CfoAmountLine(stringResource(label), amount)
        line.state == CoverState.INSIDE_NEEDS -> Quiet(stringResource(R.string.chat_fund_inside_needs))
        line.state == CoverState.NOT_MEASURED ->
            Quiet(stringResource(R.string.chat_fund_not_measured, stringResource(label)))
        else ->
            CfoToggleRow(
                label = stringResource(R.string.chat_a_month, stringResource(label), amount),
                checked = line.state == CoverState.COUNTED,
                onCheckedChange = { onChoose(toggled) },
            )
    }
}

/**
 * How the safe-to-spend figure adds up, line by line (P-02).
 * Result: the engine's own lines and their total. Input: [card]. Output: none.
 * Changelog: 2026-12-28 — Created.
 */
@Composable
internal fun ColumnScope.SafeToSpendCard(card: ChatCard.SafeToSpendWorking) {
    CardTitle(stringResource(R.string.chat_sts_title))
    card.figure.lines.forEach { line ->
        CfoAmountLine(stringResource(lineLabel(line.component)), maskedAmount(line.signedAmount))
    }
    CfoAmountLine(stringResource(R.string.chat_sts_total), maskedAmount(card.figure.amount), isTotal = true)
}

/** Result: what a safe-to-spend line is called. Input: [component]. Output: a resource id. */
private fun lineLabel(component: SafeToSpendComponent): Int =
    when (component) {
        SafeToSpendComponent.INCOME -> R.string.chat_sts_income
        SafeToSpendComponent.BUFFER -> R.string.chat_sts_buffer
        SafeToSpendComponent.SPENT -> R.string.chat_sts_spent
        SafeToSpendComponent.SCHEDULED -> R.string.chat_sts_scheduled
        SafeToSpendComponent.RECURRING -> R.string.chat_sts_recurring
        SafeToSpendComponent.LOANS -> R.string.chat_sts_loans
        SafeToSpendComponent.GOALS -> R.string.chat_sts_goals
        SafeToSpendComponent.SHORTFALL -> R.string.chat_sts_shortfall
    }

/**
 * Every budget as a bar, the tightest first.
 * Result: the composition. Input: [card]. Output: none. Changelog: 2026-12-28 — Created.
 */
@Composable
internal fun ColumnScope.BudgetsCard(card: ChatCard.Budgets) {
    CardTitle(stringResource(R.string.chat_budgets_title))
    ShortList(card.rows) { BudgetBar(it) }
}

/**
 * One budget: its name, what is left, and how far along it is.
 * Why:    the engine's `budgeted` already holds what was carried over, so it is the whole of the bar.
 * Result: the composition. Input: [row]. Output: none.
 * Changelog: 2026-12-28 — Created. 2026-12-29 — No longer adds the carried-over money a second time.
 */
@Composable
private fun BudgetBar(row: CategoryBudget) {
    val status = row.status
    val left =
        if (status.isOverspent) {
            stringResource(R.string.chat_budget_over, maskedAmount(Money(-status.remaining.minor)))
        } else {
            stringResource(R.string.chat_budget_left, maskedAmount(status.remaining))
        }
    CfoAmountLine(row.category.name, left)
    CfoProgressBar(
        fraction = proportionOf(status.spent, status.budgeted),
        contentDescription =
            stringResource(
                R.string.chat_budget_bar,
                row.category.name,
                maskedAmount(status.spent),
                maskedAmount(status.budgeted),
            ),
        tone = if (status.isOverspent) CfoTone.NEGATIVE else CfoTone.ACCENT,
    )
}
