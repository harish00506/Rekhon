package com.aicfo.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountLine
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoPaydayPicker
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.CfoToggleRow
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.domain.engines.emergencyfund.BillTotals
import com.aicfo.domain.engines.emergencyfund.MonthlyBill

/**
 * The cards and the link under one answer (ADR-0094).
 *
 * Why:  the app chose these from the tool that ran, so a model's words can never decide which control
 *       the user is offered or what it shows (P-03, AI-ARC-004).
 * Result: each card, then the way to the full screen. Nothing for an answer with neither.
 * Changelog: 2026-12-28 — Created.
 *
 * Input:  [turnId]; [extras]; [onEvent]; [onOpen]. Output: none.
 */
@Composable
internal fun TurnExtrasView(
    turnId: String,
    extras: TurnExtras,
    onEvent: (ChatEvent) -> Unit,
    onOpen: (ChatLink) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        extras.cards.forEachIndexed { index, live ->
            val key = CardKey(turnId, index)
            ChatCardView(
                live = live,
                onChange = { onEvent(ChatEvent.MoveCard(key, it)) },
                onSave = { onEvent(ChatEvent.SaveCard(key)) },
            )
        }
        extras.link?.let { link -> CfoSecondaryButton(stringResource(link.label), { onOpen(link) }) }
    }
}

/**
 * One card, by kind.
 * Why:    a `when` over a sealed type: a new kind of card cannot ship without a way to draw it.
 * Result: the composition, with how its last action went. Input: [live]; [onChange]; [onSave].
 * Output: none. Changelog: 2026-12-28 — Created.
 */
@Composable
internal fun ChatCardView(
    live: LiveCard,
    onChange: (ChatCardChange) -> Unit,
    onSave: () -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            when (val card = live.card) {
                is ChatCard.EmergencyFund -> EmergencyFundCard(card, onChange, onSave)
                is ChatCard.Bills -> BillsCard(card, onChange)
                is ChatCard.SafeToSpendWorking -> SafeToSpendCard(card)
                is ChatCard.Budgets -> BudgetsCard(card)
                is ChatCard.Purchase -> PurchaseCard(live, card, onChange)
                is ChatCard.PaydayPick -> PaydayPickCard(card, onChange, onSave)
                is ChatCard.Calculator -> CalculatorCard(card, onChange)
            }
            if (live.hasFailed) Announced(stringResource(R.string.chat_card_failed))
            if (live.isSaved) Announced(stringResource(R.string.chat_card_saved))
        }
    }
}

/**
 * The bills, each with a switch that imagines it stopped.
 * Result: what they cost together, what the ones switched off would save, and how many payments are not in
 *         it because nobody confirmed them. Input: [card]; [onChange]. Output: none.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — Switches are told apart by the bill's id; the unconfirmed ones are named.
 */
@Composable
private fun ColumnScope.BillsCard(
    card: ChatCard.Bills,
    onChange: (ChatCardChange) -> Unit,
) {
    CardTitle(stringResource(R.string.chat_bills_title))
    ShortList(card.bills) { bill -> BillSwitch(bill, bill.id !in card.stopped, onChange) }
    CfoAmountLine(stringResource(R.string.chat_bills_total), costOf(card.total))
    if (card.stopped.isNotEmpty()) {
        CfoAmountLine(stringResource(R.string.chat_bills_saved), costOf(card.saved), isTotal = true)
    }
    if (card.unconfirmed > 0) {
        Quiet(pluralStringResource(R.plurals.chat_bills_unconfirmed, card.unconfirmed, card.unconfirmed))
    }
    Quiet(stringResource(R.string.chat_bills_note))
}

/** One bill's switch; on means it is kept. Input: [bill]; [isKept]; [onChange]. Output: none. */
@Composable
private fun BillSwitch(
    bill: MonthlyBill,
    isKept: Boolean,
    onChange: (ChatCardChange) -> Unit,
) = CfoToggleRow(
    label = stringResource(R.string.chat_a_month, bill.name, maskedAmount(bill.monthly)),
    checked = isKept,
    onCheckedChange = { kept -> onChange(ChatCardChange.StopBill(bill.id, stopped = !kept)) },
)

/** Result: "₹X a month, ₹Y a year". Input: [totals]. Output: [String]. */
@Composable
private fun costOf(totals: BillTotals): String =
    stringResource(R.string.chat_bills_cost, maskedAmount(totals.monthly), maskedAmount(totals.yearly))

/**
 * The payday picker with its own save.
 * Why:    saving moves the forecast, so it waits for a tap and never follows the slider (P-07).
 * Result: the composition. Input: [card]; [onChange]; [onSave]. Output: none.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — Names the credit taken as the salary, so a wrong guess can be seen (P-02).
 */
@Composable
private fun ColumnScope.PaydayPickCard(
    card: ChatCard.PaydayPick,
    onChange: (ChatCardChange) -> Unit,
    onSave: () -> Unit,
) {
    CardTitle(stringResource(R.string.chat_payday_title))
    CfoPaydayPicker(card.chosen, { onChange(ChatCardChange.PickPayday(it)) })
    if (card.hasChanges) {
        CfoSecondaryButton(stringResource(R.string.chat_payday_save), onSave)
    } else {
        card.status.nextIsoDate?.let { Quiet(stringResource(R.string.chat_payday_next, DateFormatter.day(it))) }
    }
    card.status.salaryFrom?.let { Quiet(stringResource(R.string.chat_payday_from, it)) }
}

/** A card's title. Input: [text]. Output: none. Changelog: 2026-12-28 — Created. */
@Composable
internal fun CardTitle(text: String) = Text(text = text, style = MaterialTheme.typography.titleMedium)

/** A muted note. Input: [text]. Output: none. Changelog: 2026-12-28 — Created. */
@Composable
internal fun Quiet(text: String) =
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** A line a screen reader says when it appears. Input: [text]. Output: none. Changelog: 2026-12-28 — Created. */
@Composable
internal fun Announced(text: String) =
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.announced(),
    )

/**
 * The first few rows, with the rest one tap away.
 * Why:    twenty bills would push the answer they belong to off the screen.
 * Result: the composition. Input: [rows]; [row] — draws one. Output: none.
 * Changelog: 2026-12-28 — Created.
 */
@Composable
internal fun <T> ColumnScope.ShortList(
    rows: List<T>,
    row: @Composable (T) -> Unit,
) {
    rows.take(ROWS_SHOWN).forEach { row(it) }
    if (rows.size > ROWS_SHOWN) {
        CfoWorking(label = stringResource(R.string.chat_card_more)) { rows.drop(ROWS_SHOWN).forEach { row(it) } }
    }
}

/** How many rows a card shows before folding the rest. */
private const val ROWS_SHOWN = 5
