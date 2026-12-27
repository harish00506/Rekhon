package com.aicfo.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCategoryGlyph
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.model.Transaction

/**
 * What joins the two halves of a row's supporting line (issue 3.5).
 *
 * A middle dot rather than a comma or a dash: it reads as "and also" without implying a list or a
 * range, and it is the separator the transfer row already uses.
 */
private const val SUPPORTING_SEPARATOR = ", "

/**
 * One line: either a plain transaction or a whole transfer (issue 3.2; FR-TXN-003).
 * Why:    the `when` is exhaustive over [TransactionRow], so a future row kind cannot be added
 *         without deciding how it renders. Both kinds carry the same delete action, and neither
 *         passes a transfer id to it — the row hands over the transaction it was built from and the
 *         repository works out whether a sibling goes too.
 * Result: the composition. Input: [row], [names], [onDelete], [onClick]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.2, replacing issue 3.1's single-row composable.
 *            2026-08-03 — Issue 3.5: the source label, and [onClick] to open the detail sheet.
 *            2026-08-04 — Issue 3.6: [isSelected] and [showDelete], and the click handling moved out
 *            to the caller — the list needs long-press while the scheduled section does not.
 *            2026-08-08 — Issue 4.1: the account and category name maps merged into [RowNames], so
 *            a categorised row can name itself without this function taking a seventh parameter.
 *            2026-12-25 — The category's own icon, and its name under the merchant's. Moved here
 *            from `TransactionsScreen.kt`, which was past 500 lines.
 *            2026-12-27 — A selected row shows a tick for its picture, so the tint is not the only sign.
 */
@Composable
internal fun ListRow(
    row: TransactionRow,
    names: RowNames,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    selection: RowSelection = RowSelection(),
) {
    // A tinted background rather than a checkbox on every row: selection is a mode, and a permanent
    // control would cost a column of the row's width at 200% font for a feature most taps never use.
    val rowModifier =
        if (selection.isSelected) {
            modifier.background(MaterialTheme.colorScheme.secondaryContainer)
        } else {
            modifier
        }
    when (row) {
        is TransactionRow.Single ->
            CfoListRow(
                // Falls back through note → merchant → category → "Uncategorised" rather than
                // rendering a blank line: every field but the amount is optional (FR-TXN-001), and a
                // row a user cannot identify is a row they cannot decide to delete.
                //
                // **The category step was missing until issue 4.1, and the omission was invisible
                // until it landed.** No real profile had a category to attach, so a row with neither
                // note nor merchant genuinely was uncategorised. The moment the taxonomy was seeded,
                // a transaction saved against "Fuel" still rendered as "Uncategorised" — a label
                // that had quietly become a false statement about the row. Found on the emulator by
                // saving one, not by reading this.
                title =
                    row.transaction.ownName()
                        ?: names.categoryOf(row.transaction)
                        ?: stringResource(R.string.transactions_uncategorised),
                supporting = supportingLine(row, names),
                leadingIcon = selection.iconOr(names.iconOf(row.transaction)),
                trailing = { CfoAmountText(amount = row.transaction.amount) },
                menu = { RowMenu(selection, onDelete) },
                modifier = rowModifier,
            )

        is TransactionRow.TransferPair ->
            CfoListRow(
                // The two account names carry the direction, because a collapsed pair has no single
                // sign to colour. An id that no longer resolves to a name falls back to the id
                // rather than rendering an empty arrow.
                title = transferTitle(row = row, accountNames = names.accounts),
                leadingIcon = selection.iconOr(CfoIcons.Bank),
                // `showSign = false`: the amount is the size of the movement, and a leading "+" would
                // claim the user gained money they only moved.
                trailing = { CfoAmountText(amount = row.amount, showSign = false) },
                menu = { RowMenu(selection, onDelete) },
                modifier = rowModifier,
            )
    }
}

/**
 * The name lookups a row needs to describe itself (issue 4.1).
 *
 * Why:  a transfer row names its two accounts and a plain row may need its category's name, so
 *       [ListRow] needed two maps — and a sixth parameter put it past detekt's limit. Bundling them
 *       is not only appeasement: they are the same kind of thing (an id the row holds, resolved to
 *       words the user recognises), and a caller that has one almost always has the other.
 * Result: one argument instead of two.
 * Changelog: 2026-08-08 — Created for issue 4.1.
 *
 * Input:  [accounts] — account names by id; [categories] — category names by id. Both default to
 *         empty, which resolves nothing and falls back to the id or to "Uncategorised" — the
 *         behaviour every caller had before this issue.
 * Output: an immutable value.
 */
@Immutable
internal data class RowNames(
    val accounts: Map<String, String> = emptyMap(),
    val categories: Map<String, String> = emptyMap(),
) {
    /**
     * Result: the name of the transaction's category, or `null` when it has none or it is gone.
     * Input: [transaction]. Output: `String?`. Changelog: 2026-12-25 — Created.
     */
    fun categoryOf(transaction: Transaction): String? = transaction.categoryId?.let { categories[it] }

    /**
     * The row's picture.
     * Why:    one shop icon on every row said nothing; the category's own lets the eye find "fuel"
     *         without reading. An unknown category keeps the shop rather than a wrong guess.
     * Result: an icon, never `null`, so rows line up. Input: [transaction]. Output: [ImageVector].
     * Changelog: 2026-12-25 — Created.
     */
    fun iconOf(transaction: Transaction): ImageVector =
        transaction.categoryId?.let { CfoCategoryGlyph.forCategory(it, categories[it].orEmpty()) }
            ?: CfoIcons.Merchant
}

/**
 * Result: what the user or the source called this transaction — note, then merchant — or `null`.
 * Input: the receiver. Output: `String?`. Changelog: 2026-12-25 — Extracted for the row's two lines.
 */
private fun Transaction.ownName(): String? = note ?: merchant

/**
 * A transfer row's title: "Transfer · HDFC Savings → Cash Wallet" (issue 3.2; FR-TXN-003).
 * Why:    extracted so [ListRow] stays under detekt's 40-line ceiling (§21.6). An id that no longer
 *         resolves to a name falls back to the id rather than rendering an empty arrow — an account
 *         archived after a transfer is a real case (FR-ACC-007).
 * Result: the title string. Input: [row], [accountNames]. Output: [String].
 * Changelog: 2026-08-04 — Extracted from `ListRow` for issue 3.6.
 */
@Composable
private fun transferTitle(
    row: TransactionRow.TransferPair,
    accountNames: Map<String, String>,
): String =
    stringResource(
        R.string.transactions_transfer,
        accountNames[row.outAccountId] ?: row.outAccountId,
        accountNames[row.inAccountId] ?: row.inAccountId,
    )

/**
 * The second line of an ordinary row: its category, where it came from, and how it is split.
 *
 * Why:    `CfoListRow` has one supporting slot and three things want it. Combining them here
 *         rather than adding a second slot keeps the row one line tall at 200% font, and the order
 *         is deliberate: **provenance first**, because "Balance adjustment" explains what a row *is*
 *         while "3 lines" only describes how it was categorised.
 *
 *         **Manual rows contribute nothing** (`TransactionLabels.sourceLabel` returns null for
 *         them), so the overwhelmingly common row is unchanged from before this issue — the label
 *         exists to explain a row the user did not type.
 *         **The category leads, and only when the title is something else**: a row already called
 *         "Fuel" does not say so twice.
 * Result: `"Groceries"`, `"Balance adjustment"`, `"3 lines"`, `"From a receipt · 3 lines"`, or `null` for a plain
 *         hand-typed transaction.
 * Input:  [row] — the single-transaction row; [names]. Output: `String?`.
 * Changelog: 2026-08-03 — Created for issue 3.5.
 *            2026-12-25 — The category's name.
 */
@Composable
private fun supportingLine(
    row: TransactionRow.Single,
    names: RowNames,
): String? {
    val category = names.categoryOf(row.transaction).takeIf { row.transaction.ownName() != null }
    val source = TransactionLabels.sourceLabel(row.transaction.source)?.let { stringResource(it) }
    // Issue 3.3: a split says how many categories its one amount is spread across. The amount itself
    // is unchanged — the parent still holds all of it — so listing the lines here would show the
    // same money twice.
    val split =
        row.splitLineCount?.let { count ->
            pluralStringResource(R.plurals.transactions_split_lines, count, count)
        }
    return listOfNotNull(category, source, split).takeIf { it.isNotEmpty() }?.joinToString(SUPPORTING_SEPARATOR)
}
