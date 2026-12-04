package com.aicfo.feature.accounts

import com.aicfo.core.model.AccountType

/**
 * The four headings FR-ACC-001's eleven account types are shown under.
 *
 * Why:  eleven radio rows in one list is a long scan before the first field (Laws of UX review
 *       2026-12-03, Hick's Law and Chunking). Four named groups of two or three are read as four
 *       choices, then one. The grouping is presentation only: storage, engines and the net-worth
 *       rule still see the plain [AccountType].
 * What: each group's heading and members, in the order the editor shows them.
 * Result: [AccountTypePicker] draws one heading and one chip row per entry; every type sits in
 *       exactly one group (pinned by `AccountTypeGroupTest`).
 * Changelog: 2026-12-04 — Created.
 * Input:  [labelRes] — the heading's string resource; [types] — the members, in display order.
 */
enum class AccountTypeGroup(
    val labelRes: Int,
    val types: List<AccountType>,
) {
    /** Money you hold and spend from. */
    EVERYDAY(R.string.account_type_group_everyday, listOf(AccountType.BANK, AccountType.CASH)),

    /** Money you owe. */
    BORROWING(
        R.string.account_type_group_borrowing,
        listOf(AccountType.CREDIT_CARD, AccountType.LOAN, AccountType.PAYABLE),
    ),

    /** Money you put to work. */
    INVESTMENTS(
        R.string.account_type_group_investments,
        listOf(AccountType.INVESTMENT, AccountType.GOLD, AccountType.CRYPTO),
    ),

    /** Things you own, and money others owe you. */
    OTHER(
        R.string.account_type_group_other,
        listOf(AccountType.PROPERTY, AccountType.VEHICLE, AccountType.RECEIVABLE),
    ),
}
