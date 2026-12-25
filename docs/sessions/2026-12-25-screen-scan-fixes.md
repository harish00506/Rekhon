# 2026-12-25 — The eight faults of the screen scan

Every screenshot was looked at, eight faults were fixed, and the uncovered screens got pictures. The new
pictures showed more faults, fixed here too.

## 1. Decisions this session

- **An edit can correct the amount and the day, for one row only.** The name still changes every row of
  that payee. Refused for a transfer, a split or a balance correction, whose amount is tied to other rows.
- **A moved row leaves a deleted copy on its old day.** Net-worth repair looks for the earliest changed
  day, so without the copy the days between would keep the old figure.
- **A row with no payee can be saved without inventing a name**, and changes nothing else.
- **One money box, `CfoAmountField`.** `wholeRupees` drops the paise: a caller that keeps only digits
  would read "1250.50" as 125050.
- No dependency added.

**Known, not changed:** not tried on a device. Only Home has pictures in Hindi, Kannada and Tamil. Those
strings are AI-written and need a native reader. `proofs/Cfo.lean` does not model the edited amount or day.

## 2. Flow changed this session

```
Save → toEdit(row): amount and day only if changed → MerchantEditRepository.apply → correctRow (this row)
  day changed → deleted copy on the old day → repairStaleHistory recomputes from there
```

`FLOW.md` is updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/…/MerchantEditRepository.kt` | Corrects one row's amount and day |
| `feature/transactions/…/EditTransaction*.kt` | Amount and date boxes |
| `core/designsystem/…/CfoAmountField.kt` | Whole rupees, help text, label above the box at large font |
| `core/designsystem/…/Components.kt`, `CfoSegmentedTabs.kt`, `CfoTopBar.kt` | `menu` slot at the row's edge; tabs wrap; titles get three lines |
| `feature/transactions/…/AddTransactionPickers.kt`, `AddTransactionCategoryPicker.kt` | Commas in the large amount; category names on two lines |
| `feature/emergencyfund/…/EmergencyFundHero.kt` | "41%" and "ready" on two lines |
| `feature/dashboard/…/OrderOfOperationsLabels.kt` | Tax step says "Compare your tax first" |
| `feature/accounts/…/HoldingEditorFields.kt` | Radio button beside its label |
| `feature/settings/…/AppearanceSection.kt` | Colour swatches wrap |
| `app/…/navigation/QuickActionsSheet.kt` | `QuickActionsContent`, so it can be pictured |

New pictures: quick actions, data export, the budget, goal and holding editors, Settings below the fold.
New test files: `OrderOfOperationsLabelsTest`, `MerchantEditAmountTest`; other cases are in the existing test files.
