package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.domain.engines.recurring.RecurringSeries

/*
 * The recurring-detection section of the transactions list (issue 3.7; FR-TXN-006).
 *
 * Why:  its own file, matching the split issue 3.6 left behind — `TransactionsScreen.kt` is already
 *       at detekt's function-per-file ceiling (§21.6). The seam is a real one: everything here
 *       renders a *proposal*, not a transaction, and it renders at all only for a profile whose
 *       ledger already contains a repeating merchant.
 * What: the section, one card per proposal, and its evidence line.
 * Result: FR-TXN-006's confirm/reject surface, beside the very rows that produced it.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 */

/**
 * The proposals, above everything else on the list (issue 3.7; FR-TXN-006).
 *
 * Why:    **it sits at the top and it renders nothing when there is nothing to propose.** A section
 *         that pushed the user's transactions down with an "no subscriptions found" placeholder
 *         would cost every user screen space to tell almost none of them anything. When it does
 *         appear it is above the ledger, because a question the app is asking is the one thing on
 *         this screen the user cannot discover by scrolling.
 * Result: one line that opens the proposals, or nothing at all.
 * Input:  the receiver — the list's scope; [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-24 — One line until opened, instead of every card at once.
 */
internal fun LazyListScope.recurringSection(
    uiState: TransactionsUiState,
    onEvent: (TransactionsEvent) -> Unit,
) {
    if (!uiState.hasSuggestions) return

    item(key = RECURRING_SECTION_KEY) {
        RecurringProposals(suggestions = uiState.suggestions, onEvent = onEvent)
    }
}

/**
 * One line saying how many proposals wait, and the proposals themselves once asked for.
 * Why:    three open cards filled the first screen, so the user scrolled past questions to reach
 *         their own transactions (screen review 2026-12-24).
 * Result: closed on first render; the open state survives rotation and scrolling away.
 * Input:  [suggestions] — never empty; [onEvent]. Output: none. Changelog: 2026-12-24 — Created.
 */
@Composable
private fun RecurringProposals(
    suggestions: List<RecurringSeries>,
    onEvent: (TransactionsEvent) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column {
        // Sides only: the row already pads its own top and bottom.
        CfoCard(contentPadding = PaddingValues(horizontal = CfoDimens.spaceMd + CfoDimens.spaceXs)) {
            CfoListRow(
                title =
                    pluralStringResource(
                        R.plurals.transactions_recurring_summary,
                        suggestions.size,
                        suggestions.size,
                    ),
                trailing = {
                    val action =
                        if (open) R.string.transactions_recurring_hide else R.string.transactions_recurring_review
                    TextButton(onClick = { open = !open }) { Text(stringResource(action)) }
                },
            )
        }
        if (open) {
            suggestions.forEach { series ->
                // Label and amount since 2026-12-20: one payee can hold several plans (Jio ₹299 and ₹719).
                key(series.label, series.medianAmount.minor) {
                    SuggestionCard(
                        series = series,
                        onConfirm = { onEvent(RecurringEvent.Confirm(series)) },
                        onDismiss = { onEvent(RecurringEvent.Dismiss(series)) },
                    )
                }
            }
        }
    }
}

/**
 * One proposed series, with the evidence behind it (issue 3.7; FR-TXN-006, P-02).
 *
 * Why:    **the card shows its own working.** P-02 says a recommendation shows its inputs and the
 *         rule that fired, and "we think you have a Netflix subscription" is a verdict the user has
 *         to take on trust. So the card names the merchant, the amount, the cadence, *how many*
 *         payments were found and *when they were* — a claim the user can check against their own
 *         memory in a second, and reject in one tap if it is wrong.
 *
 *         **Both buttons are answers, neither is a close.** "Not recurring" writes a decision the
 *         app keeps; there is no way to make the card go away without saying something, because a
 *         proposal that could be swiped into limbo would come straight back (P-07).
 * Result: the composition.
 * Input:  [series] — the proposal; [onConfirm] and [onDismiss] — the user's two answers.
 * Output: none.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *            2026-12-27 — A long payee and the two answers wrap at a large font.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SuggestionCard(
    series: RecurringSeries,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = CfoDimens.spaceXs)) {
        Column(
            modifier = Modifier.padding(CfoDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        ) {
            // Wraps: beside a long payee the amount goes under it, never off the card.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                // The label: the payee, plus the plan the user tagged ("Jio · Unlimited 28d").
                Text(
                    text = series.label,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(end = CfoDimens.spaceMd),
                )
                // Through CfoAmountText, never interpolated into a string: Indian digit grouping
                // (₹1,23,456.78) lives in MoneyFormatter and nowhere else (P-06).
                CfoAmountText(amount = series.medianAmount)
            }
            EvidenceLine(series = series)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
                TextButton(onClick = onConfirm) {
                    Text(stringResource(R.string.transactions_recurring_confirm))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.transactions_recurring_reject))
                }
            }
        }
    }
}

/**
 * The two lines under the amount: what was found, and what it predicts (P-02).
 *
 * Why:    split from [SuggestionCard] to keep both under detekt's 40-line limit (§21.6), and the
 *         seam is where the *evidence* ends and the *projection* begins — the dates are things that
 *         happened, the next-due date is a claim about the future that only holds if the user
 *         confirms.
 *
 *         **The dates are joined here rather than in a translated sentence**, because their order
 *         and separator are locale business that `TransactionLabels.dayHeader` already owns; a
 *         format string with three date placeholders would be untranslatable for a series of five.
 * Result: the composition. Input: [series]. Output: none.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 */
@Composable
private fun EvidenceLine(series: RecurringSeries) {
    // "Every 84 days" for a prepaid plan, with its own length; the calendar word otherwise.
    val cadence =
        series.everyDays?.let { days -> pluralStringResource(R.plurals.transactions_cadence_every_n_days, days, days) }
            ?: stringResource(TransactionLabels.cadenceName(series.cadence))
    val count =
        pluralStringResource(
            R.plurals.transactions_recurring_occurrences,
            series.occurrences.size,
            series.occurrences.size,
        )
    val dates = series.occurrences.joinToString { TransactionLabels.dayHeader(it.bookedOn) }
    val evidence = "$cadence, $count, $dates"

    // One Text, not three: a screen reader should read "Monthly, 3 payments, 3 Jun…" as one
    // sentence rather than as three fragments it has to reassemble.
    Text(text = evidence, style = MaterialTheme.typography.bodySmall)
    Text(
        text =
            stringResource(
                R.string.transactions_recurring_next_due,
                TransactionLabels.dayHeader(series.nextDueIsoDate),
            ),
        style = MaterialTheme.typography.bodySmall,
    )
}

/** A stable list key for the heading, so it cannot collide with an ISO date or a transaction id. */
private const val RECURRING_SECTION_KEY = "section:recurring"
