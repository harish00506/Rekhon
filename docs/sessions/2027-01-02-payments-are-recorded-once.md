# 2027-01-02 — Payments are recorded once, and the other small losses

The check made on vehicles, goals and accounts, repeated on transactions, categories, the buy list, tax and settings.
Each fault below has a test that failed before the fix, except the last decision.

## Decisions this session

- **A bank message or a receipt photo is written in one database transaction with its payment**, over deleting the
  payment when the second write fails: the delete can fail too. Before, a failed second write said "failed" and kept the
  payment, so trying again recorded it twice.
- **A message already added is refused by the repository**, and its buttons do nothing while it is being added. A double
  tap on Add recorded the payment twice.
- **`MerchantEdit.clearsCategory`**, over a sentinel id: `null` already meant "unchanged", so a removed category stayed
  while the sheet reported success. Removing applies to the whole payee, as picking one does.
- **"Add all" checks duplicates with the corrected amount**, the one it stores.
- **A rent or savings figure that cannot be read is refused under its own field.** It was read as blank, which removed
  the rent bill and said "Saved". "Saved" also goes as soon as a figure changes.
- **Saving the monthly money keeps the account** onboarding attached to the salary and the rent.
- **The tax screen drops an answer to figures that have since changed.**
- Second taps are ignored on: merging a receipt, adding a wish, asking about a wish, deleting a row or a category.
- Answering and removing a wish each run in a transaction, so they cannot undo each other. **No test of its own.**
- No schema change, no new dependency.

## Flow changed this session

```
SmsRepository.accept() → withTransaction { still pending? → TransactionRepository.create() → mark accepted }
ReceiptRepository.save() → image file → withTransaction { create() → attachment row } → on failure erase the file
MoneyPlanWriter.save() → every figure readable? → engine → seeds → envelopes and rules
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/…/SmsRepository.kt`, `ReceiptRepository.kt` | payment and source written together |
| `data/repository/…/SmsDraft.kt` | `SmsDraft`, moved out of `SmsRepository.kt` for the 500-line limit |
| `data/repository/…/MerchantEditRepository.kt`, `core/database/…/MerchantEditDao.kt` | a category can be removed |
| `data/repository/…/QuickSetupRepository.kt`, `BuyListRepository.kt` | the account is kept; one transaction per change |
| `feature/transactions/…` | one write per tap; duplicates checked on the corrected amount |
| `feature/settings/…/MoneyPlanWriter.kt`, `SettingsViewModel.kt`, `MoneySection.kt` | unreadable figures refused |
| `feature/advisor`, `feature/categories`, `feature/tax` ViewModels | second taps; late tax answer |
