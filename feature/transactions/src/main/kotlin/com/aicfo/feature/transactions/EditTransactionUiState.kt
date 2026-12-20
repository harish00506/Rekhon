package com.aicfo.feature.transactions

import androidx.compose.runtime.Immutable
import com.aicfo.core.model.Category
import com.aicfo.core.model.Transaction
import com.aicfo.core.model.TransactionType

/**
 * What the edit sheet shows (FR-TXN-005; ARC-004).
 *
 * Why:    one immutable value per screen, as every screen here has. The sheet edits a payee, not a
 *         row, so it carries [sameNameCount] to say how many transactions the save will change
 *         before the user commits to it.
 * What:   the row being edited, the fields as typed, the categories to pick from, and whether a
 *         save is running or failed.
 * Result: rendered by `EditTransactionSheet`; `null` [transaction] means the sheet is closed.
 * Changelog: 2026-12-20 — Created.
 *
 * Input:  [transaction] — the tapped row, or `null` when closed; [name] — as typed;
 *         [categoryId] — the chosen category, or `null` for none; [type] — `EXPENSE` or `INCOME`,
 *         or `null` when the row's type cannot be edited; [categories] — the pickable list;
 *         [sameNameCount] — live rows sharing the payee name, including this one, or `null` until
 *         counted; [saving] — a save is in flight; [errorCode] — `AppError.code` of a failed save.
 * Output: an immutable value.
 */
@Immutable
data class EditTransactionUiState(
    val transaction: Transaction? = null,
    val name: String = "",
    val categoryId: String? = null,
    val type: TransactionType? = null,
    val categories: List<Category> = emptyList(),
    val sameNameCount: Int? = null,
    val saving: Boolean = false,
    val errorCode: String? = null,
) {
    /** Whether the Save button is live: a name to save and no save already running. */
    val canSave: Boolean get() = name.isNotBlank() && !saving

    /** Whether the type row is shown: a transfer leg or a split parent keeps its type. */
    val typeEditable: Boolean get() = type != null

    /** Rows besides this one that the save will also change; 0 when it changes only this row. */
    val otherRows: Int get() = ((sameNameCount ?: 1) - 1).coerceAtLeast(0)
}

/**
 * What the user can do in the edit sheet (ARC-004: events flow up as a sealed interface).
 * Why:    one handler in the ViewModel, so every change to the sheet's state is in one place.
 * Result: consumed by `EditTransactionViewModel.onEvent`.
 * Changelog: 2026-12-20 — Created.
 */
sealed interface EditTransactionEvent {
    /** The user asked to edit [transaction] from its detail sheet. */
    data class Opened(val transaction: Transaction) : EditTransactionEvent

    /** The name field changed to [name]. */
    data class NameChanged(val name: String) : EditTransactionEvent

    /** A category tile was tapped; `null` when the selected one was tapped again. */
    data class CategoryPicked(val categoryId: String?) : EditTransactionEvent

    /** The Expense / Income choice changed. */
    data class TypePicked(val type: TransactionType) : EditTransactionEvent

    /** The user tapped Save. */
    data object Saved : EditTransactionEvent

    /** The user closed the sheet without saving. */
    data object Dismissed : EditTransactionEvent
}
