package com.aicfo.feature.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoCategoryGlyph
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Category
import com.aicfo.data.repository.CategoryBudget
import com.aicfo.domain.engines.budget.BudgetAlertBand

/**
 * One planned category: FR-BUD-003's four figures and its actions.
 * Why:    what is left is the question a budget answers, so it sits under the bar. Change and
 *         Remove are rare, and as two buttons on every card they were a third of its height; they
 *         are in the ⋮ menu, as on Accounts and Transactions (Laws of UX: Pareto, Hick).
 * Result: a card. Input: [budget]; [band] — FR-BUD-004's crossed band, `null` when none;
 *         [usedPct] — the share used, for the band's words; [onEvent]. Output: the composition.
 * Changelog: 2026-08-11 — Created for issue 4.4.
 *            2026-08-13 — Added the band chip for issue 4.5.
 *            2026-11-25 — Rekhon redesign: progress track above the chip.
 *            2026-12-25 — Shorter: category icon, what is left beside its band, actions in a menu.
 *            Moved here from `BudgetsScreen.kt`.
 */
@Composable
internal fun BudgetCard(
    budget: CategoryBudget,
    band: BudgetAlertBand?,
    usedPct: Int,
    onEvent: (BudgetsEvent) -> Unit,
) {
    // An overspent budget reads as over even before the alert that says so has been computed.
    val shownBand = if (budget.status.isOverspent) BudgetAlertBand.EXCEEDED else band
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            CfoListRow(
                title = budget.category.name,
                supporting = spentText(budget),
                leadingIcon = budget.category.icon(),
                trailing = {
                    BudgetAmountText(
                        amount = budget.status.spent,
                        contentDescription = stringResource(R.string.budgets_spent_description),
                    )
                },
                menu = { BudgetMenu(budget = budget, onEvent = onEvent) },
            )
            BudgetProgress(budget = budget, band = shownBand)
            RemainingLine(status = budget.status, band = shownBand, usedPct = usedPct)
            BudgetFigures(budget = budget)
        }
    }
}

/**
 * The card's ⋮ menu: Change, and Remove once the budget is stored.
 * Result: the menu, named after its category for TalkBack. Input: [budget]; [onEvent]. Output: none.
 * Changelog: 2026-12-25 — Created from the card's two buttons.
 */
@Composable
private fun BudgetMenu(
    budget: CategoryBudget,
    onEvent: (BudgetsEvent) -> Unit,
) {
    val change = stringResource(R.string.budgets_edit)
    val remove = stringResource(R.string.budgets_delete)
    CfoOverflowMenu(
        items =
            listOfNotNull(
                CfoMenuItem(change) { onEvent(BudgetsEvent.EditClicked(budget.category.id)) },
                budget.id?.let { id -> CfoMenuItem(remove) { onEvent(BudgetsEvent.DeleteClicked(id)) } },
            ),
        contentDescription = stringResource(R.string.budgets_more, budget.category.name),
    )
}

/**
 * Result: the category's picture, or a receipt when none is known, so rows line up.
 * Input: the receiver. Output: [ImageVector]. Changelog: 2026-12-25 — Created.
 */
internal fun Category.icon(): ImageVector = CfoCategoryGlyph.forCategory(this) ?: CfoIcons.Receipt
