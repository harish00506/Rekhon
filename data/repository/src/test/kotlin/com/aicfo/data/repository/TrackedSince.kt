package com.aicfo.data.repository

import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.Account

/**
 * Makes an account one the user added on [isoDate], rather than today (ADR-0092).
 *
 * Why:    a fixture creates its account "today" and then books three months of history into it. A
 *         balance typed today already includes that history, so without this the history would not
 *         move it, and the fixture would not be the household it describes.
 * Result: every transaction from [isoDate] on counts; returns the account as it now stands.
 * Input:  the receiver; [account] — just created; [isoDate] — earlier than its first transaction.
 * Output: [Account].
 * Changelog: 2026-12-24 — Created.
 */
internal suspend fun CfoDatabase.trackedSince(
    account: Account,
    isoDate: String = "2026-01-01",
): Account {
    val row = checkNotNull(accountDao().findWithBalance(account.id, isoDate)).account
    accountDao().update(row.copy(balanceStatedOnIsoDate = isoDate))
    return checkNotNull(accountDao().findWithBalance(account.id, isoDate)?.toAccount())
}
