package com.aicfo.app.undo

import androidx.paging.PagingData
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.Money
import com.aicfo.core.model.Tag
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.Transfer
import com.aicfo.data.repository.CashFlowSummary
import com.aicfo.data.repository.FilteredTransaction
import com.aicfo.data.repository.MonthlyLedger
import com.aicfo.data.repository.RecentSaves
import com.aicfo.data.repository.RepositoryFactory
import com.aicfo.data.repository.SplitDraft
import com.aicfo.data.repository.TransactionDraft
import com.aicfo.data.repository.TransactionFilter
import com.aicfo.data.repository.TransactionRepository
import com.aicfo.data.repository.TransferDraft
import com.aicfo.data.repository.UndoableSave
import com.aicfo.domain.engines.classification.CategorySuggestion
import com.aicfo.domain.engines.nature.NatureBreakdown
import com.aicfo.domain.engines.nature.NatureVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app-level half of "Saved · Undo" (ADR-0085; DB-002).
 *
 * Why:  Undo is a delete, and a delete of the wrong row — or of a transfer by its pair id, which the
 *       store would not find — is the failure that matters. These tests pin which id reaches the
 *       store, that a transfer never reaches it, that a failure comes back to say so, and that the
 *       channel the add flow writes is the one the snackbar reads.
 * What: undo deletes the announced row; a transfer is not undone; a store failure is returned; the
 *       channel delivers an announcement to a collector.
 * Result: the snackbar's action does exactly what it says.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class UndoSaveViewModelTest {
    private val store = DeletingTransactionRepository()
    private val channel: RecentSaves = RepositoryFactory.recentSaves()

    @Test
    fun `undo deletes the row that was announced and reports success`() =
        runTest(UnconfinedTestDispatcher()) {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = UndoSaveViewModel(channel, store)
            val outcomes = mutableListOf<Boolean>()
            val job = launch { viewModel.outcomes.collect { outcomes += it } }

            viewModel.undo(UndoableSave(transactionId = "txn:7", amountText = "450"))

            assertEquals(listOf("txn:7"), store.deleted)
            assertEquals(listOf(true), outcomes)
            job.cancel()
            Dispatchers.resetMain()
        }

    @Test
    fun `a transfer is never sent to delete`() =
        runTest(UnconfinedTestDispatcher()) {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            UndoSaveViewModel(channel, store).undo(UndoableSave(transactionId = null, amountText = "5000"))

            assertTrue(store.deleted.isEmpty())
            Dispatchers.resetMain()
        }

    @Test
    fun `a store failure is reported, not swallowed`() =
        runTest(UnconfinedTestDispatcher()) {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            store.deleteResult = Err(AppError.NotFound)
            val viewModel = UndoSaveViewModel(channel, store)
            val outcomes = mutableListOf<Boolean>()
            val job = launch { viewModel.outcomes.collect { outcomes += it } }

            viewModel.undo(UndoableSave("txn:7", "450"))

            assertEquals(listOf(false), outcomes)
            job.cancel()
            Dispatchers.resetMain()
        }

    @Test
    fun `an announcement reaches a collector`() =
        runTest(UnconfinedTestDispatcher()) {
            val received = mutableListOf<UndoableSave>()
            val job = launch { UndoSaveViewModel(channel, store).saved.collect { received += it } }

            channel.announce(UndoableSave("txn:1", "250"))

            assertEquals(listOf(UndoableSave("txn:1", "250")), received)
            job.cancel()
        }
}

private class DeletingTransactionRepository : TransactionRepository {
    /** How many times the worker asked for a posting run. Zero is the point, when locked. */
    var callCount: Int = 0
        private set

    /** What [postDueTransactions] returns; one row stamped unless a test says otherwise. */
    var result: Result<Int, AppError> = Ok(1)

    override suspend fun postDueTransactions(): Result<Int, AppError> {
        callCount++
        return result
    }

    override fun observeFiltered(filter: TransactionFilter): Flow<PagingData<FilteredTransaction>> =
        flowOf(PagingData.empty())

    override fun observeUpcoming(): Flow<List<Transaction>> = flowOf(emptyList())

    override fun observeDayTotals(filter: TransactionFilter): Flow<Map<String, Money>> = flowOf(emptyMap())

    override fun observeRecent(limit: Int): Flow<List<FilteredTransaction>> = flowOf(emptyList())

    override fun observeMonthCashFlow(): Flow<CashFlowSummary> =
        flowOf(CashFlowSummary(income = Money.ZERO, expense = Money.ZERO, net = Money.ZERO))

    override fun observeSources(): Flow<List<TransactionSource>> = flowOf(emptyList())

    override fun observeTags(): Flow<List<Tag>> = flowOf(emptyList())

    override fun observeCategories(): Flow<List<Category>> = flowOf(emptyList())

    override suspend fun suggestCategory(merchant: String): Result<CategorySuggestion?, AppError> = unsupported()

    override suspend fun natureOf(transactionId: String): Result<NatureVerdict, AppError> = unsupported()

    override suspend fun setNature(
        transactionId: String,
        nature: CategoryNature?,
    ): Result<Unit, AppError> = unsupported()

    override fun observeNatureBreakdown(): Flow<NatureBreakdown> = unsupported()

    // Issue 7.2 added this to the interface. `unsupported()` like every other read here: the
    // worker writes, and a read reaching it would be a change worth failing loudly on.
    override fun observeMonthlyLedger(months: Int): Flow<List<MonthlyLedger>> = unsupported()

    override suspend fun create(draft: TransactionDraft): Result<Transaction, AppError> = unsupported()

    override suspend fun createTransfer(draft: TransferDraft): Result<Transfer, AppError> = unsupported()

    override suspend fun createSplit(draft: SplitDraft): Result<Transaction, AppError> = unsupported()

    /** Every id delete() was asked for. */
    val deleted: MutableList<String> = mutableListOf()

    /** What delete() returns. */
    var deleteResult: Result<Unit, AppError> = Ok(Unit)

    override suspend fun delete(transactionId: String): Result<Unit, AppError> {
        deleted += transactionId
        return deleteResult
    }

    override suspend fun recategoriseAll(
        ids: List<String>,
        categoryId: String?,
    ): Result<Int, AppError> = unsupported()

    override suspend fun retagAll(
        ids: List<String>,
        tagNames: List<String>,
    ): Result<Int, AppError> = unsupported()

    override suspend fun deleteAll(ids: List<String>): Result<List<String>, AppError> = unsupported()

    override suspend fun restoreAll(ids: List<String>): Result<Int, AppError> = unsupported()

    /** Result: never — always throws. Input: none. Output: nothing. */
    private fun unsupported(): Nothing =
        throw UnsupportedOperationException("the posting worker only calls postDueTransactions")
}
