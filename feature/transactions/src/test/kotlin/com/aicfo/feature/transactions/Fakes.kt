package com.aicfo.feature.transactions

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.model.Account
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.Reconciliation
import com.aicfo.core.model.Tag
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionSplit
import com.aicfo.core.model.TransactionType
import com.aicfo.core.model.Transfer
import com.aicfo.data.repository.AccountDraft
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.CashFlowSummary
import com.aicfo.data.repository.FilteredTransaction
import com.aicfo.data.repository.MonthlyLedger
import com.aicfo.data.repository.ReceiptAttachment
import com.aicfo.data.repository.ReceiptRepository
import com.aicfo.data.repository.ReceiptScan
import com.aicfo.data.repository.RecurringRepository
import com.aicfo.data.repository.SmsAccess
import com.aicfo.data.repository.SmsDraft
import com.aicfo.data.repository.SmsRepository
import com.aicfo.data.repository.SplitDraft
import com.aicfo.data.repository.TransactionDraft
import com.aicfo.data.repository.TransactionFilter
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.data.repository.TransferDraft
import com.aicfo.domain.engines.classification.CategorySuggestion
import com.aicfo.domain.engines.nature.NatureBreakdown
import com.aicfo.domain.engines.nature.NatureVerdict
import com.aicfo.domain.engines.receipt.ReceiptFields
import com.aicfo.domain.engines.recurring.Cadence
import com.aicfo.domain.engines.recurring.RecurringOccurrence
import com.aicfo.domain.engines.recurring.RecurringRules
import com.aicfo.domain.engines.recurring.RecurringSeries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * An in-memory [TransactionRepository] for the ViewModel tests (issue 3.1).
 *
 * Why:  a ViewModel test's subject is *what the screen does with what it is given* — whether the
 *       first account is preselected, whether the expense toggle becomes a sign, whether a refused
 *       write clears `isSaving`. Driving that through Robolectric and real SQLite would prove the
 *       repository again, slowly, and would make a failure ambiguous between the two.
 *       `TransactionRepositoryTest` is where the SQL is proven.
 * What: mutable lists behind the interface, with an injectable failure and call recording.
 * Result: every branch of the ViewModel, including the error paths, is reachable without a database.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *
 * **[created] records the draft, not the resulting transaction.** The claim these tests exist to
 * check is what the ViewModel *asks for* — an expense arriving as a positive amount would be a real
 * bug that recording the outcome would hide.
 *
 * Input:  [failWith] — when non-null, [create] returns `Err` with it.
 * Output: a fake repository.
 */
internal class FakeTransactionRepository(
    var failWith: AppError? = null,
) : TransactionRepository {
    private val transactions = MutableStateFlow<List<Transaction>>(emptyList())
    private val upcoming = MutableStateFlow<List<Transaction>>(emptyList())
    private val categories = MutableStateFlow<List<Category>>(emptyList())

    /** Every draft passed to [create], in order. */
    val created: MutableList<TransactionDraft> = mutableListOf()

    /**
     * Every draft passed to [createTransfer], in order (issue 3.2).
     *
     * The **draft**, not the resulting transfer: what these tests check is what the ViewModel *asks
     * for*, and a transfer whose source and destination were swapped would be a real bug that
     * recording the outcome would hide.
     */
    val transfersCreated: MutableList<TransferDraft> = mutableListOf()

    /** Every transaction id passed to [delete], in order (issue 3.2). */
    val deleted: MutableList<String> = mutableListOf()

    /**
     * Every draft passed to [createSplit], in order (issue 3.3).
     *
     * The **draft**, because what these tests check is what the ViewModel *asks for* — lines that
     * arrived unsigned, or not summing to their parent, would be a real bug that recording the
     * outcome would hide.
     */
    val splitsCreated: MutableList<SplitDraft> = mutableListOf()

    /**
     * When non-null, **both** observation flows throw this instead of emitting.
     *
     * Separate from [failWith] because they are different failures: a write that is refused leaves
     * the list intact, while a read that throws is a database that would not open at all — and that
     * failure does not pick one query, which is why one switch covers both here.
     */
    var failOnObserve: AppError? = null

    /** Seeds the recent list. Input: [seed] — the transactions to hold. Output: none. */
    fun setTransactions(vararg seed: Transaction) {
        transactions.value = seed.toList()
    }

    /**
     * Seeds the **scheduled** list (issue 3.4; FR-TXN-010).
     *
     * Separate from [setTransactions] because the real store keeps them separate: the real
     * `observeFiltered`'s unfiltered case stops at today and `observeUpcoming` starts tomorrow, so a
     * fake that served one list to both would let a ViewModel test pass while the screen showed a
     * scheduled payment among its actuals.
     *
     * **This fake does not enforce that bound itself, on this list or on [observeRecent] below** —
     * here, unlike the real repository, "what's recent" and "what's upcoming" are exactly what a
     * test chooses to seed into each list, not something a date comparison decides. A test that
     * wants to prove the *real* boundary belongs in `TransactionRepositoryTest`, against real dates.
     *
     * Input: [seed] — the future-dated transactions to hold. Output: none.
     */
    fun setUpcoming(vararg seed: Transaction) {
        upcoming.value = seed.toList()
    }

    /** Seeds the category chips. Input: [seed]. Output: none. */
    fun setCategories(vararg seed: Category) {
        categories.value = seed.toList()
    }

    /** Every call to [postDueTransactions], counted (issue 3.4). */
    var postDueCalls: Int = 0
        private set

    /** Every bulk call, in order, as `"operation:id,id"` (issue 3.6; FR-TXN-008). */
    val bulkCalls: MutableList<String> = mutableListOf()

    /**
     * What [deleteAll] reports as removed, when it should differ from what it was asked (issue 3.6).
     *
     * Why: deleting one leg of a transfer removes both (FR-TXN-003), and the undo batch has to name
     *      both. Injecting the extra ids is how a ViewModel test drives that without a database — a
     *      fake that always echoed its input could never fail the test that matters.
     */
    var deleteAllReturns: List<String>? = null

    /** The tags the filter sheet offers (issue 3.6). */
    private val tags = MutableStateFlow<List<Tag>>(emptyList())

    /** Seeds the tag chips (issue 3.6). Input: [seed]. Output: none. */
    fun setTags(vararg seed: Tag) {
        tags.value = seed.toList()
    }

    /**
     * The filter every [observeFiltered] call has been made with, in order (issue 3.6).
     *
     * The claim the ViewModel tests make is that a chip tap becomes a *query*, and this is the only
     * place that can be observed — the rows a fake returns would look the same either way.
     */
    val filtersQueried: MutableList<TransactionFilter> = mutableListOf()

    override fun observeFiltered(filter: TransactionFilter): Flow<PagingData<FilteredTransaction>> {
        filtersQueried += filter
        return transactions.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            // Filtered in Kotlin rather than ignored: a ViewModel test asserting "typing narrows the
            // list" would otherwise pass against a fake that never narrowed anything. Only the
            // facets the ViewModel is actually tested on — the SQL is proven in `TransactionSearchTest`.
            PagingData.from(
                data = list.filter { it.matches(filter) }.map { FilteredTransaction(it) },
                sourceLoadStates = LOADED,
            )
        }
    }

    override fun observeDayTotals(filter: TransactionFilter): Flow<Map<String, Money>> =
        transactions.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            list.filter { it.matches(filter) }
                .groupBy { it.bookedOn }
                .mapValues { (_, rows) -> rows.fold(Money.ZERO) { running, row -> running + row.amount } }
        }

    /**
     * Sorted and bounded by [limit] — **not date-bounded** (issue 5.1 review, 2026-08-16). The real
     * `TransactionRepository.observeRecent` excludes future-dated rows; this fake does not, matching
     * every other read here — a test that seeds a future-dated row into [setTransactions] and needs
     * it excluded should use [setUpcoming] instead, or assert the real bound in
     * `TransactionRepositoryTest`.
     */
    override fun observeRecent(limit: Int): Flow<List<FilteredTransaction>> =
        transactions.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            list.sortedByDescending { it.occurredAtUtcMillis }.take(limit).map { FilteredTransaction(it) }
        }

    /**
     * Sums whatever [setTransactions] holds — **not month-bounded** (issue 5.1 review, 2026-08-16),
     * for the same reason [observeRecent] above isn't: the real `MonthWindow`-bound query is
     * `TransactionRepositoryTest`'s to prove, not this fake's to re-derive.
     */
    override fun observeMonthCashFlow(): Flow<CashFlowSummary> =
        transactions.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            val income =
                list.filter { it.type == TransactionType.INCOME }
                    .fold(Money.ZERO) { running, row -> running + row.amount }
            val expenseSigned =
                list.filter { it.type == TransactionType.EXPENSE }
                    .fold(Money.ZERO) { running, row -> running + row.amount }
            val expense = Money.ZERO - expenseSigned
            CashFlowSummary(income = income, expense = expense, net = income - expense)
        }

    override fun observeSources(): Flow<List<TransactionSource>> =
        transactions.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            val present = list.mapTo(mutableSetOf()) { it.source }
            TransactionSource.entries.filter { it in present }
        }

    override fun observeTags(): Flow<List<Tag>> =
        tags.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            list
        }

    override suspend fun recategoriseAll(
        ids: List<String>,
        categoryId: String?,
    ): Result<Int, AppError> {
        bulkCalls += "recategorise:${ids.joinToString(",")}:${categoryId.orEmpty()}"
        failWith?.let { return Err(it) }
        return Ok(ids.size)
    }

    override suspend fun retagAll(
        ids: List<String>,
        tagNames: List<String>,
    ): Result<Int, AppError> {
        bulkCalls += "retag:${ids.joinToString(",")}:${tagNames.joinToString(",")}"
        failWith?.let { return Err(it) }
        return Ok(ids.size)
    }

    override suspend fun deleteAll(ids: List<String>): Result<List<String>, AppError> {
        bulkCalls += "deleteAll:${ids.joinToString(",")}"
        failWith?.let { return Err(it) }
        val removed = deleteAllReturns ?: ids
        transactions.value = transactions.value.filterNot { it.id in removed }
        return Ok(removed)
    }

    override suspend fun restoreAll(ids: List<String>): Result<Int, AppError> {
        bulkCalls += "restoreAll:${ids.joinToString(",")}"
        failWith?.let { return Err(it) }
        return Ok(ids.size)
    }

    override fun observeUpcoming(): Flow<List<Transaction>> =
        upcoming.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            list
        }

    override suspend fun postDueTransactions(): Result<Int, AppError> {
        postDueCalls++
        failWith?.let { return Err(it) }
        return Ok(0)
    }

    override fun observeCategories(): Flow<List<Category>> =
        categories.map { list ->
            failOnObserve?.let { throw IllegalStateException(it.code) }
            list
        }

    /**
     * What [suggestCategory] should answer, keyed by the merchant asked about (issue 4.2).
     *
     * Why:    a map rather than a single value, because the assertions that matter are about which
     *         merchant was asked about — a debounce that fired on a stale keystroke would return the
     *         *right* suggestion for the *wrong* merchant and look correct in a one-value fake.
     * Result: an unlisted merchant answers `Ok(null)`, which is Stage 1's ordinary "I don't know".
     */
    val suggestions: MutableMap<String, CategorySuggestion> = mutableMapOf()

    /** Every merchant [suggestCategory] was asked about, in order (issue 4.2). */
    val suggestionQueries: MutableList<String> = mutableListOf()

    override suspend fun suggestCategory(merchant: String): Result<CategorySuggestion?, AppError> {
        suggestionQueries += merchant
        failWith?.let { return Err(it) }
        return Ok(suggestions[merchant])
    }

    /**
     * What [natureOf] should answer, keyed by transaction id (issue 4.3).
     *
     * An unlisted id answers `Err(NotFound)` rather than a plausible nature: a test that opened a
     * sheet for a row it never classified should say so loudly, not render a Want.
     */
    val natures: MutableMap<String, NatureVerdict> = mutableMapOf()

    /** Every `(id, nature)` pair passed to [setNature], in order — `null` meaning "withdrawn". */
    val natureOverrides: MutableList<Pair<String, CategoryNature?>> = mutableListOf()

    override suspend fun natureOf(transactionId: String): Result<NatureVerdict, AppError> =
        natures[transactionId]?.let { Ok(it) } ?: Err(AppError.NotFound)

    override suspend fun setNature(
        transactionId: String,
        nature: CategoryNature?,
    ): Result<Unit, AppError> {
        natureOverrides += transactionId to nature
        failWith?.let { return Err(it) }
        // Mirrors the real store closely enough for a ViewModel test: the next read reflects the
        // write, which is what lets a test assert the sheet **re-reads** rather than assuming the
        // answer. A withdrawal (`null`) leaves the derived verdict alone, exactly as the real store
        // does — what the rules then say is the repository's to decide, not this fake's.
        natures[transactionId]?.let { existing ->
            if (nature != null) natures[transactionId] = existing.copy(nature = nature)
        }
        return Ok(Unit)
    }

    override fun observeNatureBreakdown(): Flow<NatureBreakdown> = MutableStateFlow(NatureBreakdown())

    // Issue 7.2 added this to the interface. Empty rather than unsupported: nothing in this
    // module reads a multi-month history, and a fake that threw would fail a test that only
    // happens to share the repository.
    override fun observeMonthlyLedger(months: Int): Flow<List<MonthlyLedger>> = MutableStateFlow(emptyList())

    override suspend fun create(draft: TransactionDraft): Result<Transaction, AppError> {
        created += draft
        failWith?.let { return Err(it) }
        val transaction =
            Transaction(
                id = "txn:${transactions.value.size + 1}",
                accountId = draft.accountId,
                amount = draft.amount,
                occurredAtUtcMillis = 0L,
                bookedOn = "2026-08-02",
                categoryId = draft.categoryId,
                merchant = draft.merchant,
                note = draft.note,
                source = TransactionSource.MANUAL,
                type = if (draft.amount < Money.ZERO) TransactionType.EXPENSE else TransactionType.INCOME,
            )
        transactions.value = transactions.value + transaction
        return Ok(transaction)
    }

    override suspend fun createTransfer(draft: TransferDraft): Result<Transfer, AppError> {
        transfersCreated += draft
        failWith?.let { return Err(it) }
        // Both legs, as the real store writes them: the fake holds the same two rows so a list test
        // can assert the collapsing without a database.
        val transferId = "tfr:${transfersCreated.size}"
        val legs =
            listOf(
                draft.fromAccountId to Money.ZERO - draft.amount,
                draft.toAccountId to draft.amount,
            ).mapIndexed { index, (accountId, amount) ->
                Transaction(
                    id = "txn:${transactions.value.size + index + 1}",
                    accountId = accountId,
                    amount = amount,
                    occurredAtUtcMillis = 0L,
                    bookedOn = "2026-08-02",
                    categoryId = null,
                    merchant = null,
                    note = draft.note,
                    source = TransactionSource.MANUAL,
                    type = if (amount < Money.ZERO) TransactionType.TRANSFER_OUT else TransactionType.TRANSFER_IN,
                    transferId = transferId,
                )
            }
        transactions.value = transactions.value + legs
        return Ok(
            Transfer(
                id = transferId,
                fromAccountId = draft.fromAccountId,
                toAccountId = draft.toAccountId,
                amount = draft.amount,
                bookedOn = "2026-08-02",
                note = draft.note,
            ),
        )
    }

    override suspend fun createSplit(draft: SplitDraft): Result<Transaction, AppError> {
        splitsCreated += draft
        failWith?.let { return Err(it) }
        val parentId = "txn:${transactions.value.size + 1}"
        val parent =
            Transaction(
                id = parentId,
                accountId = draft.accountId,
                amount = draft.amount,
                occurredAtUtcMillis = 0L,
                bookedOn = "2026-08-02",
                // The lines carry the categories; the parent deliberately carries none.
                categoryId = null,
                merchant = draft.merchant,
                note = draft.note,
                source = TransactionSource.MANUAL,
                type = if (draft.amount < Money.ZERO) TransactionType.EXPENSE else TransactionType.INCOME,
                splits =
                    draft.lines.mapIndexed { index, line ->
                        TransactionSplit(
                            id = "spl:$parentId:$index",
                            transactionId = parentId,
                            amount = line.amount,
                            categoryId = line.categoryId,
                            note = line.note,
                        )
                    },
            )
        transactions.value = transactions.value + parent
        return Ok(parent)
    }

    override suspend fun delete(transactionId: String): Result<Unit, AppError> {
        deleted += transactionId
        val target = transactions.value.firstOrNull { it.id == transactionId }
        return when {
            failWith != null -> Err(failWith!!)
            target == null -> Err(AppError.NotFound)
            else -> {
                // Mirrors the real store: a transfer leg takes its sibling with it (FR-TXN-003), so
                // a list test sees the whole row disappear rather than half of it.
                transactions.value =
                    target.transferId
                        ?.let { id -> transactions.value.filterNot { it.transferId == id } }
                        ?: transactions.value.filterNot { it.id == transactionId }
                Ok(Unit)
            }
        }
    }
}

/**
 * A minimal in-memory [AccountRepository] for the add screen's picker (issue 3.1).
 *
 * Why:  the add-transaction ViewModel reads accounts from the real interface (there is one
 *       definition of "which accounts are pickable" and it is not duplicated onto the transactions
 *       store), so its tests need a double for it. Only the observation is implemented — this module
 *       never writes an account, and a fake that pretended to would invite a test to assert
 *       something `:feature:accounts` owns.
 * What: a mutable list behind `observeAccounts`; every write path throws.
 * Result: the picker's states — none, one, several — are all reachable.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 */
internal class FakeAccountRepository : AccountRepository {
    private val accounts = MutableStateFlow<List<Account>>(emptyList())

    /** Seeds the picker. Input: [seed] — the accounts to offer. Output: none. */
    fun setAccounts(vararg seed: Account) {
        accounts.value = seed.toList()
    }

    override fun observeAccounts(includeArchived: Boolean): Flow<List<Account>> =
        accounts.map { list -> list.filter { includeArchived || !it.isArchived } }

    override fun observeAccounts(
        profileId: String,
        includeArchived: Boolean,
    ): Flow<List<Account>> = observeAccounts(includeArchived)

    override suspend fun find(id: String): Result<Account, AppError> =
        accounts.value.firstOrNull { it.id == id }?.let { Ok(it) } ?: Err(AppError.NotFound)

    // Nothing in :feature:transactions writes an account. Throwing rather than returning a plausible
    // value means a test that starts to depend on one fails loudly instead of quietly proving
    // something that belongs to :feature:accounts.
    override suspend fun create(draft: AccountDraft): Result<Account, AppError> = unsupported()

    override suspend fun update(
        id: String,
        draft: AccountDraft,
    ): Result<Account, AppError> = unsupported()

    override suspend fun setArchived(
        id: String,
        archived: Boolean,
    ): Result<Unit, AppError> = unsupported()

    override suspend fun delete(id: String): Result<Unit, AppError> = unsupported()

    override suspend fun reconcile(
        accountId: String,
        statementBalance: Money,
    ): Result<Reconciliation, AppError> = unsupported()

    override suspend fun refreshCachedBalances(): Result<Int, AppError> = unsupported()

    /** Result: never — always throws. Input: none. Output: nothing. */
    private fun unsupported(): Nothing =
        throw UnsupportedOperationException(":feature:transactions does not write accounts")
}

/**
 * A ready-made account for a test to seed, built by copying [BASE_ACCOUNT].
 * Why:    `copy` rather than a builder with a parameter per field — an `Account` has nine of them and
 *         a caller should name only what the test is actually about. The same shape
 *         `:feature:accounts` settled on.
 * Result: the base account with [changes] applied. Input: [changes]. Output: [Account].
 * Changelog: 2026-08-02 — Created for issue 3.1.
 */
internal fun account(changes: Account.() -> Account = { this }): Account = BASE_ACCOUNT.changes()

/** The default fixture every [account] call starts from. */
private val BASE_ACCOUNT =
    Account(
        id = "account:1",
        profileId = "local",
        name = "HDFC Savings",
        type = AccountType.BANK,
        institution = "HDFC Bank",
        openingBalance = Money(1_00_000_00L),
        balance = Money(1_00_000_00L),
        currencyCode = "INR",
        isArchived = false,
    )

/**
 * A ready-made transaction for a test to seed.
 * Result: the base transaction with [changes] applied. Input: [changes]. Output: [Transaction].
 * Changelog: 2026-08-02 — Created for issue 3.1.
 */
internal fun transaction(changes: Transaction.() -> Transaction = { this }): Transaction = BASE_TRANSACTION.changes()

/** The default fixture every [transaction] call starts from: a ₹250 expense booked today. */
private val BASE_TRANSACTION =
    Transaction(
        id = "txn:1",
        accountId = "account:1",
        amount = Money(-250_00L),
        occurredAtUtcMillis = 1_785_000_000_000L,
        bookedOn = "2026-08-02",
        categoryId = null,
        merchant = null,
        note = null,
        source = TransactionSource.MANUAL,
        type = TransactionType.EXPENSE,
    )

/**
 * A pair of transfer legs for a list test to seed (issue 3.2; FR-TXN-003).
 * Why:    a transfer is two rows sharing an id, and building them by hand in each test invites the
 *         one mistake the collapsing logic must never make — legs that do not actually balance.
 *         Here the second leg is derived from the first, so they always do.
 * Result: the outgoing leg then the incoming one, both booked on the same day.
 * Input:  [transferId]; [amount] — positive; [from], [to] — the two accounts; [bookedOn].
 * Output: `List<Transaction>`.
 * Changelog: 2026-08-02 — Created for issue 3.2.
 */
internal fun transferLegs(
    transferId: String = "tfr:1",
    amount: Money = Money(5_000_00L),
    from: String = "account:1",
    to: String = "account:2",
    bookedOn: String = "2026-08-02",
): List<Transaction> =
    listOf(
        transaction {
            copy(
                id = "$transferId:out",
                accountId = from,
                amount = Money.ZERO - amount,
                bookedOn = bookedOn,
                type = TransactionType.TRANSFER_OUT,
                transferId = transferId,
            )
        },
        transaction {
            copy(
                id = "$transferId:in",
                accountId = to,
                amount = amount,
                bookedOn = bookedOn,
                type = TransactionType.TRANSFER_IN,
                transferId = transferId,
            )
        },
    )

/**
 * Whether a transaction would survive a filter (issue 3.6; FR-TXN-007).
 * Why: [FakeTransactionRepository] narrows the rows it returns so a ViewModel test asserting "typing
 *       narrows the list" is actually asserting something — a fake that ignored the filter would pass
 *       whether or not the ViewModel ever built one. **Only the facets the ViewModel is tested on**:
 *       the full predicate is SQL and is proven against a real engine in `TransactionSearchTest`, and
 *       reimplementing it here would be a second definition to drift.
 * Result: `true` when the row matches every facet the fake honours.
 * Input:  the receiver; [filter]. Output: [Boolean].
 * Changelog: 2026-08-04 — Created for issue 3.6.
 */
internal fun Transaction.matches(filter: TransactionFilter): Boolean {
    val term = filter.searchTerm
    val textMatches =
        term == null ||
            merchant?.contains(term, ignoreCase = true) == true ||
            note?.contains(term, ignoreCase = true) == true
    return textMatches &&
        (filter.source == null || source == filter.source) &&
        (filter.accountId == null || accountId == filter.accountId) &&
        (filter.type == null || type == filter.type)
}

/**
 * The load states a fully-loaded, single-page [PagingData] carries (issue 3.6).
 *
 * Why:  `PagingData.from(list)` **without** them leaves `refresh` on `Loading` for ever, and two
 *       things then hang rather than fail: `asSnapshot` waits for a pager that never goes idle, and
 *       the screen's empty state — which keys off `loadState.refresh is NotLoading` so it cannot
 *       flash "add your first one" at a user whose first page has not arrived — never renders.
 *       Both cost a minute of test timeout each and neither names paging in its failure.
 * Result: a page that says it is complete, which is what a hand-built fixture is.
 * Changelog: 2026-08-04 — Created for issue 3.6.
 */
internal val LOADED: LoadStates =
    LoadStates(
        refresh = LoadState.NotLoading(endOfPaginationReached = true),
        prepend = LoadState.NotLoading(endOfPaginationReached = true),
        append = LoadState.NotLoading(endOfPaginationReached = true),
    )

/**
 * An in-memory [RecurringRepository] for the ViewModel and Compose tests (issue 3.7; FR-TXN-006).
 *
 * Why:  the same argument [FakeTransactionRepository] makes. What a ViewModel test checks here is
 *       that a card's two buttons reach the store with the *whole series* and that a refused write
 *       surfaces rather than silently swallowing the user's answer — none of which needs a detector
 *       or a database. `RecurringRepositoryTest` is where the SQL and the exclusion are proven, and
 *       `RecurringEngineTest` is where the detection is.
 * What: a mutable list of proposals behind the interface, with an injectable failure and call
 *       recording for both answers.
 * Result: every branch of the recurring section is reachable without Room.
 * Changelog: 2026-08-05 — Created for issue 3.7.
 *
 * **[confirmed] and [dismissed] record the series, not a merchant name.** The claim worth checking
 * is what the ViewModel *hands over* — a screen that passed back a name and let the repository
 * re-derive the amount would be a real bug that recording only the name would hide.
 *
 * Input:  [failWith] — when non-null, both writes return `Err` with it.
 * Output: a fake repository.
 */
internal class FakeRecurringRepository(
    var failWith: AppError? = null,
) : RecurringRepository {
    private val suggestions = MutableStateFlow<List<RecurringSeries>>(emptyList())

    /** Every series passed to [confirm], in order. */
    val confirmed: MutableList<RecurringSeries> = mutableListOf()

    /** Every series passed to [dismiss], in order. */
    val dismissed: MutableList<RecurringSeries> = mutableListOf()

    /** Result: what the section will render. Input: [series]. Output: none. */
    fun setSuggestions(series: List<RecurringSeries>) {
        suggestions.value = series
    }

    override fun observeSuggestions(): Flow<List<RecurringSeries>> = suggestions

    override suspend fun confirm(series: RecurringSeries): Result<Unit, AppError> = record(confirmed, series)

    override suspend fun dismiss(series: RecurringSeries): Result<String, AppError> =
        record(dismissed, series).flatMap { Ok("rule:${series.merchant}") }

    /**
     * Records one answer and removes the proposal, as the real store's re-emission would.
     * Why:    the fake has to *behave* like the thing it stands in for on the one point the section
     *         depends on — a card that stayed put after being answered would let a ViewModel bug
     *         through. On a failure nothing is removed, which is also what the real store does: an
     *         answer that was not written is an answer the user should be able to give again.
     * Result: `Ok(Unit)`, or `Err(failWith)` with the proposal untouched.
     * Input:  [log] — where to record it; [series] — the answer. Output: `Result<Unit, AppError>`.
     */
    private fun record(
        log: MutableList<RecurringSeries>,
        series: RecurringSeries,
    ): Result<Unit, AppError> {
        failWith?.let { return Err(it) }
        log += series
        suggestions.value = suggestions.value.filterNot { it.merchant == series.merchant }
        return Ok(Unit)
    }
}

/**
 * A proposed series, for the tests that render or answer one (issue 3.7).
 * Result: a [RecurringSeries] with plausible evidence.
 * Input:  [merchant]; [minor] — signed paise; [cadence]; [dates] — the occurrences, oldest first.
 * Output: [RecurringSeries].
 * Changelog: 2026-08-05 — Created for issue 3.7.
 */
internal fun series(
    merchant: String = "Landlord",
    minor: Long = -25_000_00L,
    cadence: Cadence = Cadence.MONTHLY,
    dates: List<String> = listOf("2026-06-03", "2026-07-03", "2026-08-03"),
): RecurringSeries =
    RecurringSeries(
        merchant = merchant,
        cadence = cadence,
        medianAmount = Money(minor),
        nextDueIsoDate = "2026-09-03",
        occurrences = dates.mapIndexed { index, day -> RecurringOccurrence("t:$merchant-$index", day) },
        provenance =
            EngineProvenance(
                engineId = "recurring-detector",
                engineVersion = "1.0",
                computedAtUtcMillis = 1_754_000_000_000L,
                evidence = listOf(RecurringRules.SERIES_MATCH),
            ),
    )

/**
 * A [ReceiptRepository] whose scans and attachments the test decides (issue 3.8; FR-OCR-*).
 *
 * Why:  the real one needs ML Kit, a Keystore and a camera. Faking it is what lets the review
 *       screen's two rules — FR-OCR-004's save gate and FR-OCR-006's merge offer — be asserted on
 *       the JVM, which is where the requirements can actually be pinned.
 * What: an injectable scan result, a recorded save/merge/delete, and one attachment per transaction.
 * Result: every branch of the review screen and the detail sheet's receipt row is reachable.
 * Changelog: 2026-08-06 — Created for issue 3.8.
 *
 * **[saved] records the draft, not just the fact of a save.** The claim worth checking is what the
 * ViewModel *hands over* — a screen that saved the parser's reading rather than the user's
 * correction would be a real bug that recording only a count would hide.
 *
 * Input:  [failWith] — when non-null, every operation returns `Err` with it.
 * Output: a fake repository.
 */
internal class FakeReceiptRepository(
    var failWith: AppError? = null,
) : ReceiptRepository {
    /** What the next [scan] returns. */
    var nextScan: ReceiptScan = ReceiptScan(emptyFields(), emptyList())

    /** What [findDuplicates] returns. */
    var duplicates: List<Transaction> = emptyList()

    /** Every draft passed to [save], in order, with the bytes it was given. */
    val saved: MutableList<Pair<TransactionDraft, ByteArray?>> = mutableListOf()

    /** Every transaction id passed to [mergeInto], in order. */
    val merged: MutableList<String> = mutableListOf()

    /** Every attachment id passed to [deleteImage], in order. */
    val deleted: MutableList<String> = mutableListOf()

    private val attachments = MutableStateFlow<Map<String, ReceiptAttachment>>(emptyMap())

    /** Result: the transaction now has a receipt. Input: [transactionId]; [attachment]. Output: none. */
    fun attach(
        transactionId: String,
        attachment: ReceiptAttachment,
    ) {
        attachments.value = attachments.value + (transactionId to attachment)
    }

    override suspend fun scan(bytes: ByteArray): Result<ReceiptScan, AppError> {
        failWith?.let { return Err(it) }
        return Ok(nextScan)
    }

    override suspend fun findDuplicates(
        amount: Money,
        bookedOn: LocalDate,
    ): Result<List<Transaction>, AppError> {
        failWith?.let { return Err(it) }
        return Ok(duplicates)
    }

    override suspend fun save(
        draft: TransactionDraft,
        imageBytes: ByteArray?,
    ): Result<Transaction, AppError> {
        failWith?.let { return Err(it) }
        saved += draft to imageBytes
        return Ok(
            Transaction(
                id = "txn:receipt",
                accountId = draft.accountId,
                amount = draft.amount,
                occurredAtUtcMillis = 0L,
                bookedOn = draft.bookedOn?.toString().orEmpty(),
                categoryId = draft.categoryId,
                merchant = draft.merchant,
                note = draft.note,
                source = TransactionSource.OCR,
                type = TransactionType.EXPENSE,
            ),
        )
    }

    override suspend fun mergeInto(
        transactionId: String,
        imageBytes: ByteArray,
    ): Result<Unit, AppError> {
        failWith?.let { return Err(it) }
        merged += transactionId
        return Ok(Unit)
    }

    override fun observeAttachment(transactionId: String): Flow<ReceiptAttachment?> =
        attachments.map { it[transactionId] }

    override suspend fun readImage(attachment: ReceiptAttachment): Result<ByteArray, AppError> {
        failWith?.let { return Err(it) }
        return Ok(byteArrayOf(1, 2, 3))
    }

    override suspend fun deleteImage(attachmentId: String): Result<Unit, AppError> {
        failWith?.let { return Err(it) }
        deleted += attachmentId
        attachments.value = attachments.value.filterValues { it.id != attachmentId }
        return Ok(Unit)
    }
}

/**
 * A parse that read nothing — the default [FakeReceiptRepository.nextScan] (issue 3.8).
 * Why:    the honest default. Most tests care about one field, and a fake that pre-filled all four
 *         would let a ViewModel that ignored the scan entirely still look correct.
 * Result: [ReceiptFields] with every field null. Input: none. Output: the fields.
 * Changelog: 2026-08-06 — Created for issue 3.8.
 */
internal fun emptyFields(): ReceiptFields =
    ReceiptFields(
        total = null,
        date = null,
        merchant = null,
        tax = null,
        provenance =
            EngineProvenance(
                engineId = "receipt-parser",
                engineVersion = "1.0",
                computedAtUtcMillis = 0L,
                confidenceBps = 0,
            ),
    )

/**
 * An [SmsRepository] a test can drive (issue 3.9; §18, §23, P-01).
 *
 * Why:  the ViewModel's job is entirely about *which* of four faces to show and *what* the user's
 *       taps do — and both depend on the two permission flags moving independently. So this exposes
 *       them as separate switches rather than one "ready" boolean, which is what lets a test assert
 *       the privacy ordering: consent before permission, always.
 *
 *       [accepted] records the draft ids **and the transaction drafts** they produced, because the
 *       sign is derived by the ViewModel and there is nowhere else to check it.
 * Result: a fake covering every call `SmsDraftsViewModel` makes.
 * Changelog: 2026-08-07 — Created for issue 3.9.
 */
internal class FakeSmsRepository : SmsRepository {
    private val access = MutableStateFlow(SmsAccess())
    private val pending = MutableStateFlow<List<SmsDraft>>(emptyList())

    /** What [scan] will return; a failure models an inbox that refused the query. */
    var scanResult: Result<Int, AppError> = Ok(0)

    /** What [accept] will return for every call; a failure leaves the draft pending. */
    var acceptFails: Boolean = false

    /** Every accepted draft, with the transaction the ViewModel built from it. */
    val accepted: MutableList<Pair<String, TransactionDraft>> = mutableListOf()

    /** Every dismissed draft id. */
    val dismissed: MutableList<String> = mutableListOf()

    /** How many times [scan] was called, so a test can assert an automatic scan after a grant. */
    var scanCount: Int = 0
        private set

    /** Sets the two permissions. Input: [consent], [permission]. Output: none. */
    fun setAccess(
        consent: Boolean,
        permission: Boolean,
    ) {
        access.value = SmsAccess(consentGranted = consent, permissionGranted = permission)
    }

    /** Seeds the review list. Input: [drafts]. Output: none. */
    fun setDrafts(vararg drafts: SmsDraft) {
        pending.value = drafts.toList()
    }

    override fun observeAccess(): Flow<SmsAccess> = access

    override fun observePending(): Flow<List<SmsDraft>> = pending

    override suspend fun scan(): Result<Int, AppError> {
        scanCount++
        return scanResult
    }

    override suspend fun accept(
        draftId: String,
        draft: TransactionDraft,
    ): Result<Transaction, AppError> {
        if (acceptFails) return Err(AppError.Storage("FakeSmsRepository"))
        accepted += draftId to draft
        pending.value = pending.value.filterNot { it.id == draftId }
        return Ok(
            Transaction(
                id = "t-$draftId",
                accountId = draft.accountId,
                amount = draft.amount,
                occurredAtUtcMillis = 0L,
                bookedOn = (draft.bookedOn ?: LocalDate.of(2026, 8, 7)).toString(),
                categoryId = draft.categoryId,
                merchant = draft.merchant,
                note = draft.note,
                source = TransactionSource.SMS,
                type = if (draft.amount < Money.ZERO) TransactionType.EXPENSE else TransactionType.INCOME,
            ),
        )
    }

    /** When non-null, a dismissal is refused with this and the draft stays (ADR-0091). */
    var dismissFailsWith: AppError? = null

    override suspend fun dismiss(draftId: String): Result<Unit, AppError> {
        dismissFailsWith?.let { return Err(it) }
        dismissed += draftId
        pending.value = pending.value.filterNot { it.id == draftId }
        return Ok(Unit)
    }

    /** Magnitudes (paise) the ledger "already holds", for "Add all"'s duplicate check (2026-12-09). */
    var duplicateMagnitudes: Set<Long> = emptySet()

    /** Every amount "Add all" asked about, so a test can assert the check ran before any write. */
    val duplicateChecks: MutableList<Money> = mutableListOf()

    // "Add all" (2026-12-09) is the one caller in :feature:transactions: it leaves a draft that
    // looks like an existing entry for review. Revocation still belongs to the settings screen.
    override suspend fun findDuplicates(
        amount: Money,
        bookedOn: LocalDate,
    ): Result<List<Transaction>, AppError> {
        duplicateChecks += amount
        val magnitude = if (amount.minor < 0L) -amount.minor else amount.minor
        if (magnitude !in duplicateMagnitudes) return Ok(emptyList())
        return Ok(
            listOf(
                Transaction(
                    id = "existing-$magnitude",
                    accountId = "a1",
                    amount = amount,
                    occurredAtUtcMillis = 0L,
                    bookedOn = bookedOn.toString(),
                    categoryId = null,
                    merchant = null,
                    note = null,
                    source = TransactionSource.MANUAL,
                    type = TransactionType.EXPENSE,
                ),
            ),
        )
    }

    override suspend fun onConsentRevoked(): Result<Unit, AppError> = smsUnsupported()

    /**
     * Result: never returns. Input: none. Output: [Nothing].
     * Why:    a fake that answered these would let a test prove something that belongs to
     *         `SmsRepositoryTest`, where they are exercised against real SQL.
     */
    private fun smsUnsupported(): Nothing = error("SmsDraftsViewModel does not call this — see FakeSmsRepository")
}
