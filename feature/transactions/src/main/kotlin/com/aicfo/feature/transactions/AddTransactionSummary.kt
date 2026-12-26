package com.aicfo.feature.transactions

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.LocalCurrency
import com.aicfo.core.model.MoneyFormatter
import java.time.LocalDate

/**
 * One line above Save: what it will record, or what is still missing.
 *
 * Why:  Save was a bare word that went grey with no reason given, and nothing on screen restated the
 *       entry as a whole before it was filed (screen review 2026-12-08; feedback, proximity, Postel).
 *       The line sits right above the button, so the reason and the action are read together.
 * What: a hint while Save is disabled for a reason the user can fix, otherwise the entry in words —
 *       "₹1,250.00 spent on Fuel, yesterday". The amount is the one the user typed, formatted, never
 *       computed (P-03).
 * Result: the line, or nothing while loading, saving, or with no account (that has its own notice).
 * Changelog: 2026-12-08 — Created.
 *
 * Input:  [uiState]; [modifier]. Output: none.
 */
@Composable
internal fun SaveSummary(
    uiState: AddTransactionUiState,
    modifier: Modifier = Modifier,
) {
    val text = summaryText(uiState) ?: return
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * Result: the hint or the sentence for [uiState], or `null` when there is nothing useful to say.
 * Input: [uiState]. Output: a localised string or `null`. Changelog: 2026-12-08 — Created.
 */
@Composable
private fun summaryText(uiState: AddTransactionUiState): String? {
    val amount = uiState.amount
    return when {
        uiState.isLoading || uiState.isSaving || uiState.hasNoAccount -> null
        amount == null -> stringResource(R.string.add_txn_hint_amount)
        uiState.isTransfer && uiState.toAccountId == null -> stringResource(R.string.add_txn_hint_destination)
        !uiState.canSave -> null
        else -> entrySentence(uiState, MoneyFormatter.format(amount, LocalCurrency.current))
    }
}

/**
 * Result: the entry in words, by direction, naming the category or destination when there is one.
 * Input: [uiState]; [amount] — already formatted. Output: a localised string.
 * Changelog: 2026-12-08 — Created.
 */
@Composable
private fun entrySentence(
    uiState: AddTransactionUiState,
    amount: String,
): String {
    val day = dayWord(uiState.bookedOn, uiState.todayInProfileZone)
    val category = uiState.categories.firstOrNull { it.id == uiState.selectedCategoryId }?.name
    val destination = uiState.accounts.firstOrNull { it.id == uiState.toAccountId }?.name
    return when (uiState.direction) {
        TransactionDirection.EXPENSE ->
            if (category == null || uiState.isSplit) {
                stringResource(R.string.add_txn_summary_expense, amount, day)
            } else {
                stringResource(R.string.add_txn_summary_expense_category, amount, category, day)
            }
        TransactionDirection.INCOME -> stringResource(R.string.add_txn_summary_income, amount, day)
        TransactionDirection.TRANSFER ->
            stringResource(R.string.add_txn_summary_transfer, amount, destination.orEmpty(), day)
    }
}

/**
 * Result: "today", "yesterday", or the day as the list headers write it.
 * Input: [bookedOn] — `null` means today (issue 3.4); [today] — the profile's today (TIM-001).
 * Output: a localised string. Changelog: 2026-12-08 — Created.
 */
@Composable
private fun dayWord(
    bookedOn: LocalDate?,
    today: LocalDate,
): String =
    when (bookedOn) {
        null, today -> stringResource(R.string.add_txn_summary_today)
        today.minusDays(1) -> stringResource(R.string.add_txn_summary_yesterday)
        else -> TransactionLabels.dayHeader(bookedOn.toString())
    }
