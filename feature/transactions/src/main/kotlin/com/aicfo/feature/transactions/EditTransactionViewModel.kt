package com.aicfo.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionType
import com.aicfo.data.repository.MerchantEdit
import com.aicfo.data.repository.MerchantEditRepository
import com.aicfo.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.abs

/**
 * Drives the edit sheet: rename a payee, give it a category and a type (FR-TXN-005).
 *
 * Why:    its own ViewModel rather than more handlers on `TransactionsViewModel`, which is already
 *         past the 500-line ceiling; the edit has its own state, its own repository and its own
 *         lifecycle (open, type, save, close), and none of it touches the list's paging.
 * What:   opens on a row, counts how many rows share its payee, keeps the fields as typed, and on
 *         Save sends only what changed to [MerchantEditRepository].
 * Result: the sheet's [uiState]; the ledger is changed by the repository and the list, the
 *         recurring proposals and the dashboard follow through their Room flows.
 * Changelog: 2026-12-20 — Created.
 *
 * Input:  [edits] — the payee editor; [transactions] — the category list.
 * Output: a ViewModel.
 */
@HiltViewModel
class EditTransactionViewModel
    @Inject
    constructor(
        private val edits: MerchantEditRepository,
        transactions: TransactionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(EditTransactionUiState())

        /** The sheet's state (ARC-004). */
        val uiState: StateFlow<EditTransactionUiState> = _uiState.asStateFlow()

        init {
            // A failed category read leaves the picker empty; renaming still works without it.
            transactions.observeCategories()
                .onEach { categories -> _uiState.update { it.copy(categories = categories) } }
                .catch { }
                .launchIn(viewModelScope)
        }

        /**
         * Applies one user action.
         * Result: the state updated, or a save started. Input: [event]. Output: none.
         */
        fun onEvent(event: EditTransactionEvent) {
            when (event) {
                is EditTransactionEvent.Opened -> open(event.transaction)
                is EditTransactionEvent.NameChanged -> _uiState.update { it.copy(name = event.name, errorCode = null) }
                is EditTransactionEvent.CategoryPicked -> _uiState.update { it.copy(categoryId = event.categoryId) }
                is EditTransactionEvent.PlanChanged -> _uiState.update { it.copy(plan = event.plan) }
                is EditTransactionEvent.AmountChanged ->
                    _uiState.update { it.copy(amountText = event.text, errorCode = null) }
                is EditTransactionEvent.DateChanged -> _uiState.update { it.copy(bookedOn = event.isoDate) }
                is EditTransactionEvent.TypePicked ->
                    _uiState.update { if (it.typeEditable) it.copy(type = event.type) else it }
                EditTransactionEvent.Saved -> save()
                EditTransactionEvent.Dismissed -> _uiState.update { EditTransactionUiState(categories = it.categories) }
            }
        }

        /**
         * Opens the sheet on [transaction] and counts the rows that share its payee.
         * Why:    the count arrives after the sheet is open, so the sheet never waits on a query.
         * Result: the state reset to this row. Input: [transaction]. Output: none.
         */
        private fun open(transaction: Transaction) {
            _uiState.update {
                EditTransactionUiState(
                    transaction = transaction,
                    name = transaction.merchant.orEmpty(),
                    categoryId = transaction.categoryId,
                    type = editableType(transaction),
                    categories = it.categories,
                    plan = transaction.recurringPlan.orEmpty(),
                    amountText = MoneyFormatter.editable(transaction.amount.magnitude()),
                    bookedOn = transaction.bookedOn,
                )
            }
            viewModelScope.launch {
                val count = (edits.countSameName(transaction.id) as? Ok)?.value
                _uiState.update { state ->
                    if (state.transaction?.id == transaction.id) state.copy(sameNameCount = count) else state
                }
            }
        }

        /**
         * Sends the edit, closing the sheet on success.
         * Why:    category and type are sent only when the user changed them, so a rename alone
         *         never flattens every row of the payee into this row's category (see
         *         [MerchantEdit]).
         * Result: the sheet closed, or `errorCode` set with the fields kept. Output: none.
         */
        private fun save() {
            val state = _uiState.value
            val transaction = state.transaction ?: return
            if (!state.canSave) return
            _uiState.update { it.copy(saving = true, errorCode = null) }
            viewModelScope.launch {
                when (val outcome = edits.apply(state.toEdit(transaction))) {
                    is Ok -> _uiState.update { EditTransactionUiState(categories = it.categories) }
                    is Err -> _uiState.update { it.copy(saving = false, errorCode = outcome.error.code) }
                }
            }
        }
    }

/**
 * The type the sheet may change, or `null` when this row's type is fixed.
 * Why:    a transfer leg must stay equal and opposite to its sibling, a split parent's lines must
 *         keep summing to it, and an adjustment is a balance correction rather than spending.
 * Result: [TransactionType.EXPENSE] or [TransactionType.INCOME], or `null`.
 * Input:  [transaction]. Output: [TransactionType]?.
 * Changelog: 2026-12-20 — Created.
 */
internal fun editableType(transaction: Transaction): TransactionType? =
    transaction.type.takeIf {
        (it == TransactionType.EXPENSE || it == TransactionType.INCOME) && !transaction.isSplit
    }

/**
 * The edit to send: the name always, category, type and plan only when changed.
 * Why:    the plan is sent as typed when it changed, so clearing the field sends `""`, which the
 *         repository reads as "untag"; an untouched field sends `null` and leaves every row's tag.
 * Result: a [MerchantEdit]. Input: the receiver — the sheet's state; [transaction] — the row.
 * Output: [MerchantEdit].
 * Changelog: 2026-12-20 — Created.
 *            2026-12-20 — The recharge plan.
 *            2026-12-25 — The amount and the day, when this row may change them.
 *            2027-01-02 — A removed category is sent as removed; it read as "unchanged".
 */
internal fun EditTransactionUiState.toEdit(transaction: Transaction): MerchantEdit =
    MerchantEdit(
        transactionId = transaction.id,
        name = name.trim(),
        categoryId = categoryId.takeIf { it != transaction.categoryId },
        type = type.takeIf { it != transaction.type },
        plan = plan.trim().takeIf { it != transaction.recurringPlan.orEmpty() },
        amount = amount.takeIf { typeEditable && it != transaction.amount.magnitude() },
        bookedOn = bookedOn.takeIf { typeEditable && it != transaction.bookedOn }?.let(LocalDate::parse),
        clearsCategory = categoryId == null && transaction.categoryId != null,
    )

/** Result: the amount without its sign, as the sheet shows it. Input: the receiver. Output: [Money]. */
private fun Money.magnitude(): Money = Money(abs(minor))
