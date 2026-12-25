package com.aicfo.data.repository

import com.aicfo.core.common.Clock
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.dao.AccountWithBalance
import com.aicfo.core.database.entity.TransactionEntity
import com.aicfo.core.model.Account
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Money
import com.aicfo.core.model.Reconciliation
import com.aicfo.core.model.TransactionType

/*
 * What a balance the user typed does to the stored rows (ADR-0092, FR-ACC-006).
 *
 * Separate from `AccountRepository.kt`, which is at detekt's function ceiling. Everything here runs
 * inside a database transaction the caller opened.
 */

/**
 * Saves an edited account, and the balance the user typed for it if they changed it.
 *
 * Why:    the editor shows the current balance, so changing it says "it holds this now".
 *
 *         **With nothing recorded yet, the amount is corrected in place.** That is a typing mistake
 *         being fixed, and an adjustment row would be noise. **Otherwise the difference is posted as
 *         an adjustment**, because FR-ACC-006 forbids changing a balance silently.
 * Result: the account as it now stands, or `null` when [id] names nothing live.
 * Input:  the receiver, inside a transaction; [id]; [draft] — validated; [clock] (TIM-001); [ids].
 * Output: `AccountWithBalance?`.
 * Changelog: 2026-12-24 — Created.
 *            2026-12-25 — "Nothing recorded" is a count of rows, not a zero total (proofs/Cfo.lean).
 */
internal suspend fun CfoDatabase.writeAccountEdit(
    id: String,
    draft: AccountDraft,
    clock: Clock,
    ids: IdGenerator,
): AccountWithBalance? {
    val today = clock.today().toString()
    val existing = accountDao().findWithBalance(id, today) ?: return null
    val held = existing.held()
    val stated = draft.openingBalance?.takeIf { it != held }
    // Asked of the rows, not of their sum: ₹500 in yesterday and ₹500 out today also sum to nothing,
    // and restating the balance as of today would then leave today's ₹500 out on top of it.
    val correctsInPlace = stated != null && !transactionDao().hasMovedSinceStated(id, today)

    val edited =
        existing.account.copy(
            name = draft.name,
            type = draft.type.storedValue,
            currencyCode = draft.currencyCode,
            institution = draft.institution,
            includeInNetWorth = draft.includeInNetWorth,
            updatedAtUtcMillis = clock.nowUtcMillis(),
        )
    accountDao().update(
        if (stated != null && correctsInPlace) {
            edited.copy(openingBalanceMinor = stated.minor, balanceStatedOnIsoDate = today)
        } else {
            edited
        },
    )
    if (stated != null && !correctsInPlace) {
        accountDao().findWithBalance(id, today)?.toAccount()?.let { writeAdjustment(it, stated, clock, ids) }
    }
    return accountDao().findWithBalance(id, today)
}

/**
 * What an account holds, worked out from its rows (DB-001).
 * Why:    `current_balance_minor` is a cache that only the nightly job and a correction refresh, so a
 *         figure read from it misses today's spending. Every reader asks here instead.
 * Result: the stated balance plus what has moved it. Input: the receiver. Output: [Money], signed.
 * Changelog: 2026-12-25 — Created; the card and debt figures had been reading the cache.
 */
internal fun AccountWithBalance.held(): Money = Money(account.openingBalanceMinor) + Money(movementMinor)

/**
 * The day a new account's balance is stored against.
 * Why:    a user may only know what the account held a few days ago. A day still to come is never true
 *         of a balance; the calendar does not offer one, but first run can move to a time zone where
 *         "today" is still yesterday, and that must not block the account.
 * Result: the draft's day, or [today] when there is none, it is not a date, or it is still to come.
 * Input:  the receiver; [today] — ISO, in the profile zone (TIM-001). Output: ISO `yyyy-MM-dd`.
 * Changelog: 2026-12-25 — Created.
 */
internal fun AccountDraft.statedOn(today: String): String =
    statedOnIsoDate?.takeIf(DateFormatter::isCalendarDate)?.let { minOf(it, today) } ?: today

/**
 * Posts the adjustment, or decides none is needed (issue 2.7; FR-ACC-006).
 *
 * Why:    a top-level function rather than a method, for the same reason [toAccount] and
 *         [requireRowTouched] below are: `RoomAccountRepository` is at detekt's function ceiling,
 *         and this is a pure step over the database it is handed rather than a piece of the
 *         repository's own state. Split out of `reconcile` so the transactional boundary there
 *         reads as one thing without folding the *why* comments away.
 *
 *         **Assumes it is already inside `withTransaction`.** Every write below has to land or none
 *         of them can — an adjustment written without its cache refresh would leave the integrity
 *         job reporting drift the user had just fixed.
 *
 *         **The cache is re-derived, not asserted.** Setting the column to the statement figure
 *         would be true by construction today and quietly wrong the moment anything else about the
 *         derivation changes; running the same `UPDATE` DB-001's nightly job runs means there is
 *         exactly one definition of what the cached balance means.
 * Result: the [Reconciliation] describing what happened; writes one transaction row and refreshes
 *         the profile's cached balances, unless the app already agreed with the statement.
 * Input:  the receiver — the database, inside a transaction; [account] — with its balance freshly
 *         derived; [statementBalance] — what the user typed; [clock] — TIM-001; [ids] — P-08.
 * Output: [Reconciliation].
 * Changelog: 2026-08-02 — Created for issue 2.7.
 *            2026-12-24 — Moved here; an edited balance uses it too (ADR-0092).
 */
internal suspend fun CfoDatabase.writeAdjustment(
    account: Account,
    statementBalance: Money,
    clock: Clock,
    ids: IdGenerator,
): Reconciliation {
    val now = clock.nowUtcMillis()
    val bookedOn = clock.today().toString()
    // Money's checked arithmetic (MNY-001): an absurd statement throws rather than wrapping.
    val delta = statementBalance - account.balance
    if (delta == Money.ZERO) {
        return Reconciliation(account.id, account.balance, statementBalance, delta, null, bookedOn)
    }
    // The prefix lives on TransactionRepository since issue 3.1, which is where this comment's
    // predecessor always said it would move. The literal is unchanged, so ids already written by
    // this flow still read the same way.
    val adjustmentId = ids.newId(TransactionRepository.ID_PREFIX)
    transactionDao().upsert(
        TransactionEntity(
            id = adjustmentId,
            // The **account's** profile, not the active one. Reconciling while the demo is on must
            // leave the row where `DemoDao.deleteTransactions` can reach it (ADR-0006).
            profileId = account.profileId,
            accountId = account.id,
            amountMinor = delta.minor,
            currencyCode = account.currencyCode,
            occurredAtUtcMillis = now,
            bookedOnIsoDate = bookedOn,
            source = AccountRepository.SOURCE_RECONCILIATION,
            // Issue 3.2: §20.2's `adjustment` — the one type whose sign is genuinely free, because a
            // correction runs in whichever direction the user's records were wrong in. Typing it as
            // an expense would put every balance correction into spend totals.
            type = TransactionType.ADJUSTMENT.storedValue,
            // Issue 3.4: an adjustment is booked today and is an actual the instant it is written —
            // it exists to make a balance match a statement *now*. It is never scheduled, so it is
            // stamped here rather than waiting for `ScheduledTransactionWorker` to notice it.
            postedAtUtcMillis = now,
            createdAtUtcMillis = now,
            updatedAtUtcMillis = now,
        ),
    )
    accountDao().refreshCachedBalances(account.profileId, now)
    return Reconciliation(account.id, account.balance, statementBalance, delta, adjustmentId, bookedOn)
}
