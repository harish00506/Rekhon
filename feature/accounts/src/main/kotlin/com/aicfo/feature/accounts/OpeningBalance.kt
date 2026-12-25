package com.aicfo.feature.accounts

import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter

/**
 * Reads the typed balance: what the account holds now (ADR-0092).
 * Why:    a blank field means zero — an account opened at nothing is ordinary. Anything else goes
 *         through `MoneyFormatter.parse`, which returns `null` for a value it cannot represent
 *         exactly rather than rounding it (MNY-001).
 * Result: the signed amount, or `null` when the text is not an exactly representable amount.
 * Input:  the receiver. Output: `Money?`.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-24 — A debt is typed as what is owed; [AccountType.signed] adds the minus.
 */
internal fun AccountEditorUiState.parsedOpeningBalance(): Money? =
    if (openingBalanceText.isBlank()) Money.ZERO else MoneyFormatter.parse(openingBalanceText)?.let(type::signed)

/**
 * The balance to save, or `null` when the user left it alone.
 * Why:    a transaction can arrive while the form is open. Sending back the amount the form loaded
 *         would undo it, so an untouched amount is not sent (ADR-0092). A field cleared on an existing
 *         account is not an answer either: it must not empty the account.
 * Result: the new balance, or `null`. Input: the receiver; [parsed] — the typed amount.
 * Output: `Money?`.
 * Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.changedBalance(parsed: Money): Money? =
    parsed.takeUnless { isEditing && (openingBalanceText.isBlank() || it == loadedBalance) }

/**
 * How far the typed balance is from the one the account holds, while editing.
 * Why:    P-02 — saving a changed balance adds an adjustment, so its size is shown first, as the
 *         "Correct balance" panel does (UX review 2026-12-24).
 * Result: the signed difference; `null` when nothing would change, or the text is not an amount.
 * Input:  the receiver. Output: `Money?`. Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.balanceChange(): Money? {
    val held = loadedBalance ?: return null
    val typed = parsedOpeningBalance()?.let(::changedBalance) ?: return null
    // Money refuses to overflow by throwing, and a half-typed run of digits can be that large.
    return runCatching { typed - held }.getOrNull()
}

/**
 * Changes the account's type, keeping the typed amount sensible under the new question.
 * Why:    "-5000" means overdrawn on a bank account, but under "How much do you owe?" it would mean
 *         overpaid. Correcting a card first entered as a bank account must not turn its debt into
 *         money, so the minus goes when the account becomes something owed.
 * Result: the state with [newType]. Input: the receiver; [newType]. Output: [AccountEditorUiState].
 * Changelog: 2026-12-24 — Created.
 */
internal fun AccountEditorUiState.withType(newType: AccountType): AccountEditorUiState {
    val amount = MoneyFormatter.parse(openingBalanceText)
    val becomesOwed = newType.isLiability && !type.isLiability
    val overdrawn = becomesOwed && amount != null && amount < Money.ZERO
    val text = if (overdrawn) MoneyFormatter.editable(newType.signed(amount)) else openingBalanceText
    return copy(type = newType, openingBalanceText = text)
}
