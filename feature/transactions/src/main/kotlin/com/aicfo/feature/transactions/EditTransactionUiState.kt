package com.aicfo.feature.transactions

import androidx.compose.runtime.Immutable
import com.aicfo.core.model.Category
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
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
 *            2026-12-20 — [plan] and [planEditable] (recharge plans).
 *            2026-12-25 — [amountText] and [bookedOn].
 *
 * Input:  [transaction] — the tapped row, or `null` when closed; [name] — as typed;
 *         [categoryId] — the chosen category, or `null` for none; [type] — `EXPENSE` or `INCOME`,
 *         or `null` when the row's type cannot be edited; [categories] — the pickable list;
 *         [sameNameCount] — live rows sharing the payee name, including this one, or `null` until
 *         counted; [saving] — a save is in flight; [errorCode] — `AppError.code` of a failed save;
 *         [plan] — the recharge plan as typed, `""` for none (schema 35);
 *         [amountText] — the amount as typed, without a sign; [bookedOn] — the ISO day.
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
    val plan: String = "",
    val amountText: String = "",
    val bookedOn: String = "",
) {
    /** The typed amount, or `null` when it is not an exact amount above zero (MNY-001). */
    val amount: Money? get() = MoneyFormatter.parse(amountText)?.takeIf { it > Money.ZERO }

    /** Whether the name can be saved: a row that never had a payee may stay without one. */
    val hasUsableName: Boolean get() = name.isNotBlank() || transaction?.merchant.isNullOrBlank()

    /** Whether the plan field is shown: a transfer leg is not a recharge. */
    val planEditable: Boolean get() = transaction != null && transaction.transferId == null

    /** Whether the Save button is live: a usable name and amount, and no save already running. */
    val canSave: Boolean
        get() = transaction != null && hasUsableName && (!typeEditable || amount != null) && !saving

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

    /** The recharge plan field changed to [plan]. */
    data class PlanChanged(val plan: String) : EditTransactionEvent

    /** The amount field changed to [text]. */
    data class AmountChanged(val text: String) : EditTransactionEvent

    /** A day was picked; [isoDate] is ISO `yyyy-MM-dd`. */
    data class DateChanged(val isoDate: String) : EditTransactionEvent

    /** The Expense / Income choice changed. */
    data class TypePicked(val type: TransactionType) : EditTransactionEvent

    /** The user tapped Save. */
    data object Saved : EditTransactionEvent

    /** The user closed the sheet without saving. */
    data object Dismissed : EditTransactionEvent
}
