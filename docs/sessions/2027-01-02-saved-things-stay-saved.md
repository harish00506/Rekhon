# 2027-01-02 — Saved things stay saved, on the other screens

The vehicle screen lost data in ways no test looked for. The same questions were put to accounts, investments, goals,
budgets, bills and things you own: save, reopen, edit, save twice, fail halfway. Each fault got a test that failed first.

## Decisions this session

- **An edit keeps what its form does not show**: a goal's place in the order (FR-GOAL-005) and an investment's price key.
  Both were reset by any edit, including clearing a goal's typed figure.
- **A second tap stores nothing.** Goals, investments and things you own stored a new row twice. Accounts and budgets
  already refused the second tap; bills are marked by id, so a second tap changes nothing.
- **Marking a renewal done is refused by the repository once it is no longer due**, over a guard on the button: a second
  tap moved the date on two years, and its reminder with it.
- **A retry continues a half-finished save.** An investment and its entries are separate writes. After a refused entry,
  saving again added the investment a second time; the form now keeps the ids already stored.
- **Emptying a card's or loan's details removes them**, over keeping the old ones and reporting success. Details that
  could not be read are never removed this way.
- Budgets and bills needed no change. No schema change, no new dependency.

## Flow changed this session

```
AccountEditorViewModel.save() → section empty and on file → CreditCardRepository.remove() / LoanRepository.remove()
HoldingsViewModel.save() → saveHolding() → id into the form → saveLot() → id into the form → close, or stay open to retry
OwnedViewModel.write() → Mutex → still wanted? → repository
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/…/GoalRepository.kt`, `InvestmentRepository.kt` | keep the order and the price key on an edit |
| `data/repository/…/CreditCardRepository.kt`, `LoanRepository.kt` | `remove(accountId)`, a soft delete (DB-002) |
| `data/repository/…/StoredOwnershipRepository.kt` | a renewal that is not due is not moved on |
| `feature/accounts/…/AccountEditorViewModel.kt`, `HoldingsViewModel.kt` | emptied details; one save at a time; retry |
| `feature/goals/…/GoalsViewModel.kt`, `GoalDetailViewModel.kt` | one save at a time; Undo survives a double clear |
| `feature/owned/…/OwnedViewModel.kt` | one write at a time |
