package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.isLargeFont
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Account
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.card.CardStatus
import com.aicfo.domain.engines.loan.AmortisationRow

/**
 * An account's balance, red only when an account that should hold money is overdrawn.
 * Why:    a card or a loan is below zero by nature; red there marked every loan as a fault.
 * Result: the figure under the account's name. Input: [account]. Output: the composition.
 * Changelog: 2026-12-25 — Split out of [AccountRow] (detekt); a liability is no longer red.
 */
@Composable
private fun AccountBalance(account: Account) {
    CfoAmountText(
        amount = account.balance,
        showSign = false,
        color = if (account.isOverdrawn) CfoTheme.extendedColors.negative else null,
    )
}

/**
 * One account in the list.
 * Why:    the balance shown is the **derived** one (DB-001); the opening balance it starts from is in
 *         the editor.
 * Result: a row with its balance and a ⋮ menu of actions.
 * Input:  [account]; [figures]; [actions]; [onEvent]. Output: the composition.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-04 — Actions in a ⋮ menu; Holdings stays a button.
 *            2026-12-25 — The balance sits under the name.
 */
@Composable
internal fun AccountRow(
    account: Account,
    figures: AccountFigures,
    actions: AccountsActions,
    onEvent: (AccountsEvent) -> Unit,
) {
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            AccountSummary(account = account, actions = actions, onEvent = onEvent)
            AccountDetails(account = account, figures = figures, actions = actions)
        }
    }
}

/**
 * An account's name, kind, balance and ⋮ menu.
 * Why:    at 200% font the icon and the ⋮ leave the text about half the card, and a balance never wraps,
 *         so ₹12,34,56,789.00 was cut after its seventh digit. There it takes the card's full width,
 *         under the row. The parts are one stop for TalkBack; the ⋮ stays its own.
 * Result: the row. Input: [account]; [actions]; [onEvent]. Output: the composition.
 * Changelog: 2026-12-27 — Split out of [AccountRow]; the balance goes full width at a large font.
 */
@Composable
private fun AccountSummary(
    account: Account,
    actions: AccountsActions,
    onEvent: (AccountsEvent) -> Unit,
) {
    val isWide = isLargeFont()
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        CfoListRow(
            title = account.rowTitle(),
            supporting = account.rowSupporting(),
            // Rekhon redesign (ADR-0083): the account kind's icon tile.
            leadingIcon = account.type.icon(),
            trailing = if (isWide) null else ({ AccountBalance(account) }),
            // Beside the name, the balance and the ⋮ left it a third of the row, and
            // "ICICI Amazon Pay" took three lines.
            trailingBelow = true,
            menu = { AccountMenu(account = account, actions = actions, onEvent = onEvent) },
        )
        if (isWide) AccountBalance(account)
    }
}

/**
 * What only some kinds of account show under their row.
 * Why:    split from [AccountRow], which was choosing between kinds as well as drawing the row
 *         (Sonar S3776).
 * Result: a card's limit, a loan's next instalment, an investment's value, or nothing.
 * Input:  [account]; [figures]; [actions]. Output: the composition.
 * Changelog: 2026-12-25 — Split out of [AccountRow].
 */
@Composable
private fun AccountDetails(
    account: Account,
    figures: AccountFigures,
    actions: AccountsActions,
) {
    when (account.type) {
        // Issue 6.1: only a credit card has a limit to be a share of.
        AccountType.CREDIT_CARD ->
            CardUtilisation(figures.card, onAddTerms = { actions.onEditAccount(account.id) })
        // Issue 6.2: only a loan has an instalment to split.
        AccountType.LOAN ->
            NextInstalment(figures.instalment, onAddTerms = { actions.onEditAccount(account.id) })
        // Issue 6.3: only these three hold instruments with a value and a return.
        in INVESTABLE_TYPES -> {
            InvestmentSummary(figures.holdings)
            HoldingsButton(isEmpty = figures.holdings.isNullOrEmpty(), onClick = { actions.onOpenHoldings(account.id) })
        }
        else -> Unit
    }
}

/**
 * The way to an investment account's holdings.
 * Why:    navigation, not an action on the row, so it stays a button rather than a menu item.
 * Result: a button worded for adding or for seeing. Input: [isEmpty]; [onClick]. Output: none.
 * Changelog: 2026-12-25 — Split out of [AccountRow].
 */
@Composable
private fun HoldingsButton(
    isEmpty: Boolean,
    onClick: () -> Unit,
) {
    val label = if (isEmpty) R.string.accounts_investments_none else R.string.accounts_investments_open
    CfoSecondaryButton(text = stringResource(label), onClick = onClick)
}

/**
 * The row's ⋮ menu: Edit, Correct balance, Close or Reopen, Delete.
 * Why:    four full-width buttons on every account, Delete as large as Edit, made the list a wall of
 *         buttons (screen review 2026-12-04; Von Restorff, Hick). Transactions and Categories already
 *         keep row actions in a ⋮ menu. The balance loses its "+": an account holds money, it did
 *         not just receive it (Cognitive Bias). A liability keeps its minus.
 * Result: the menu. Input: [account]; [actions]; [onEvent]. Output: none.
 * Changelog: 2026-08-24 — Created as `AccountRowActions` for issue 6.3.
 *            2026-12-04 — The buttons moved into a ⋮ menu beside the balance.
 *            2026-12-25 — The menu alone; the balance is the row's trailing slot.
 */
@Composable
private fun AccountMenu(
    account: Account,
    actions: AccountsActions,
    onEvent: (AccountsEvent) -> Unit,
) {
    CfoOverflowMenu(
        items =
            listOf(
                CfoMenuItem(
                    stringResource(R.string.account_editor_title_edit),
                ) { actions.onEditAccount(account.id) },
                // Offered on a closed account too: recording its final statement balance is
                // exactly when a user reaches for this (FR-ACC-006 with FR-ACC-007).
                CfoMenuItem(stringResource(R.string.accounts_reconcile)) {
                    onEvent(AccountsEvent.OpenReconcile(account.id))
                },
                CfoMenuItem(
                    stringResource(
                        if (account.isArchived) R.string.accounts_unarchive else R.string.accounts_archive,
                    ),
                ) { onEvent(AccountsEvent.SetArchived(account.id, !account.isArchived)) },
                CfoMenuItem(stringResource(R.string.accounts_delete)) { onEvent(AccountsEvent.Delete(account.id)) },
            ),
        contentDescription = stringResource(R.string.accounts_more, account.name),
    )
}

/**
 * Whether an account that should hold money is below zero.
 * Result: `true` for an overdrawn asset; never for a card or a loan. Input: the receiver.
 * Output: [Boolean]. Changelog: 2026-12-25 — Created.
 */
internal val Account.isOverdrawn: Boolean get() = !type.isLiability && balance < Money.ZERO

/** Result: the row's title — the name, marked when closed (FR-ACC-007). Output: a [String]. */
@Composable
private fun Account.rowTitle(): String =
    if (isArchived) {
        "$name (${stringResource(R.string.accounts_archived_label)})"
    } else {
        name
    }

/**
 * Result: the row's second line — the type, and the institution when there is one. Output: a [String].
 * Changelog: 2026-12-24 — No opening balance: a second amount beside the balance read as another
 *            figure to act on. It stays in the editor (screen review).
 */
@Composable
private fun Account.rowSupporting(): String =
    listOfNotNull(
        stringResource(AccountLabels.typeLabel(type)),
        institution?.takeIf { it.isNotBlank() },
    ).joinToString(", ")

/**
 * How much of a card's limit is in use, on its row (issue 6.1; FR-ACC-002, P-02).
 *
 * Why:    the one figure a card owner checks without opening anything, and the app holds **two** of
 *         them. This shows the **live** one — everything owed right now, which is what the user
 *         feels — and says so in words, because the alert acts on the *statement* figure and the two
 *         disagree by design (ADR-0025). An unlabelled percentage would be one of two true numbers
 *         with no way to tell which.
 *
 *         Amounts go through `maskedAmount`, so the privacy blur reaches this row like every other
 *         (issue 5.3). The bar itself is not masked: a proportion with no figures beside it says
 *         nothing about how much money is involved.
 * Result: a labelled bar, or a prompt when the card has no terms yet — never a 0% bar, which would
 *         tell a user with a balance that they are using none of their limit (P-03).
 * Input:  [card] — the computed status, or `null` when the terms have not been entered;
 *         [onAddTerms] — opens the form the prompt describes.
 * Output: the composition.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 *            2026-12-27 — The app's own progress bar, as on budgets and goals.
 */
@Composable
private fun CardUtilisation(
    card: CardStatus?,
    onAddTerms: () -> Unit,
) {
    val ratioBps = card?.live?.ratioBps
    if (card == null || ratioBps == null) {
        CfoSecondaryButton(text = stringResource(R.string.accounts_card_no_terms), onClick = onAddTerms)
        return
    }

    val used = maskedAmount(card.live.used ?: Money.ZERO)
    val limit = maskedAmount(card.creditLimit)
    val percent = ratioBps / BPS_PER_PERCENT
    // Resolved before the semantics block, which is not composable.
    val spoken = stringResource(R.string.accounts_card_utilisation_description, percent, used, limit)
    Column(
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        // One node for a screen reader, not three: a bar, a percentage and a caption announced
        // separately are three fragments the user has to reassemble.
        modifier =
            Modifier.semantics(mergeDescendants = true) {
                contentDescription = spoken
            },
    ) {
        // The bar draws an over-limit card full; the figure below still says 110%.
        CfoProgressBar(fraction = ratioBps.toFloat() / BPS_FULL, contentDescription = spoken)
        Text(
            text =
                stringResource(R.string.accounts_card_utilisation_percent, percent) + ", " +
                    stringResource(R.string.accounts_card_utilisation, used, limit),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * The next EMI and where it goes, on a loan's row (issue 6.2; FR-ACC-003, P-02, P-03).
 *
 * Why:    a loan's balance is the one balance that tells a borrower almost nothing. "You owe
 *         ₹28,40,000" is true and useless; what they cannot see anywhere else is that this month's
 *         ₹26,034.70 is ₹21,250.00 of interest and only ₹4,784.70 of principal. That split is the
 *         whole point of the engine, and this row is where it first reaches a user.
 *
 *         **Both halves are shown, never one.** Interest alone reads as a complaint and principal
 *         alone reads as progress; the two together are the fact, and they sum to the instalment
 *         above them so the reader can check the line without trusting it (P-02).
 *
 *         Amounts go through `maskedAmount`, so the privacy blur reaches this row like every other
 *         (issue 5.3).
 * Result: two lines — the instalment with its date, then the split — or a prompt when the loan has
 *         no terms yet or is repaid. **Never a ₹0 EMI**, which would tell a borrower with twenty
 *         years left that they owe nothing this month (P-03).
 * Input:  [instalment] — the next row due, or `null`; [onAddTerms] — opens the form. Output: the composition.
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
@Composable
private fun NextInstalment(
    instalment: AmortisationRow?,
    onAddTerms: () -> Unit,
) {
    if (instalment == null) {
        CfoSecondaryButton(text = stringResource(R.string.accounts_loan_no_terms), onClick = onAddTerms)
        return
    }

    val amount = maskedAmount(instalment.amount)
    val principal = maskedAmount(instalment.principal)
    val interest = maskedAmount(instalment.interest)
    val due = DateFormatter.day(instalment.dueIsoDate)
    // Resolved before the semantics block, which is not composable.
    val spoken = stringResource(R.string.accounts_loan_next_emi_description, amount, due, principal, interest)
    Column(
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        // One node for a screen reader, not two: an amount and its split announced separately are
        // two fragments the listener has to reassemble into one sentence.
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        Text(
            text = stringResource(R.string.accounts_loan_next_emi, amount, due),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.accounts_loan_split, principal, interest),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** 100 bps = 1%, so a ratio in basis points becomes the whole percent a sentence uses (MNY-002). */
private const val BPS_PER_PERCENT = 100

/** 10 000 bps = 100% — the full width of the utilisation bar (MNY-002). */
private const val BPS_FULL = 10_000f
