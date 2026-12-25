# 2026-12-25 — Calmer lists: Transactions, Budgets, Accounts

Four changes from comparing the app with other finance apps, approved by the user.

## 1. Decisions this session

- **Red is kept for problems.** `CfoAmountText` draws money out in the text colour; the minus sign says
  which way it went (P-02). Still red: an overspent budget, an overdrawn account, a month that spent more
  than it received, errors. A card or loan balance is not red: it is below zero by nature.
- **A transaction row shows its category**: its icon, and its name under the merchant's. The name is not
  repeated when it is already the title. An unknown category keeps the shop icon.
- **A budget card's Change and Remove are in a ⋮ menu**, and what is left shares a line with its band.
- **An account's balance sits under its name** (`CfoListRow(trailingBelow = true)`).
- An overspent budget says "Over budget" even before its alert has been computed.
- No dependency added.

**Test changed on purpose:** `a note still wins over the category` asserted that the category was absent
from a row with a note. The note is still the title; the category is now under it.

**Known, not changed:** not tried on a device.

## 2. Flow changed this session

None.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `core/designsystem/…/CfoAmountText.kt`, `Components.kt`, `CfoCategoryGlyph.kt` | The colour rule, `trailingBelow`, a glyph by id and name |
| `feature/transactions/…/TransactionRowUi.kt` (new) | The ledger row, moved out of `TransactionsScreen.kt` (over 500 lines) |
| `feature/budgets/…/BudgetCard.kt` (new), `BudgetFigures.kt` | The shorter card |
| `feature/accounts/…/AccountRow.kt` | Balance under the name, `isOverdrawn` |
| `feature/dashboard/…/ReportsCharts.kt`, `ReportsSections.kt` | Spent bar is slate; a shortfall stays red |
