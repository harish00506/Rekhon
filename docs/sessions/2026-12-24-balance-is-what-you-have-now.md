# 2026-12-24 — The balance you type is what the account holds now (ADR-0092)

## 1. Decisions this session

- **The typed balance is today's, and its day is stored.** The owner asked for the "Opening balance" to
  be the amount in the bank account now. Full reasoning:
  [ADR-0092](../adr/0092-the-balance-you-type-is-what-the-account-holds-now.md).
- **An edited balance posts an adjustment**, unless nothing is recorded yet. An untouched one is not sent.
- **Existing accounts keep their balances.** They have no stored day.
- **The account form checks everything before it stores anything** (UX review, ten fixes). A forgotten
  statement day used to leave an account behind, and the corrected Save made a second one. A half-filled
  loan was dropped without a word.
- **Errors sit on their field**, and the form scrolls to the first. **A changed balance says what saving
  will do.** "Reconcile" is now "Correct balance", and its panel opens under its account.
- **Amount fields draw ₹ and Indian commas** through one `CfoAmountField`; the stored text stays plain.
- **The three "Add …" prompts on the accounts list are links**, and an existing account's type is one line.
- No dependency added.

**Test fixtures changed:** three households and one back-dating test created an account "today" and then
booked history into it. They now use `trackedSince`; no expected figure changed.

**Not run:** the migration test and the restore drill need a device. The migration's SQL was compared
with the exported schema 37 in SQLite, and matches.

**Known:** the hi/kn/ta strings are AI-written and need a native reader.

## 2. Flow changed this session

```
create → opening_balance_minor + balance_stated_on_iso_date = today
every balance read → MOVEMENT_AS_OF
edit → AccountRepository.update → writeAccountEdit → corrected in place | writeAdjustment
save → findProblems (all fields) → create | update → remember the id → card or loan terms
```

`FLOW.md`, "The typed balance is today's" and the editor's save path, are updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `core/database/…/Entities.kt`, `Migrations.kt`, `CfoDatabase.kt`, `schemas/37.json` | The new column; schema 37 |
| `core/database/…/Daos.kt` | One definition of an account's movement; the stale-day search looks backwards too |
| `data/repository/…/StatedBalance.kt` (new), `AccountRepository.kt` | What a typed balance does to the rows |
| `feature/accounts/…/AccountEditor*.kt`, `OpeningBalance.kt`, `AccountsUiState.kt` | Shows and edits the current balance |
| `strings.xml` in accounts and onboarding (en, hi, kn, ta) | The new wording |

Tests added: `StatedBalanceTest`, four editor cases, `migrate36To37`. Screenshots re-recorded.

**UX review:** `AccountEditorValidation.kt` (which field is wrong), `AccountEditorTerms.kt`,
`AccountEditorBalanceField.kt`, `AccountEditorCardFields.kt` and `EditorFieldFrame.kt` are new in
`:feature:accounts`; `CfoAmountField.kt` is new in `:core:designsystem`; `MoneyFormatter.editable` is new.
Tests: `AccountEditorSaveTest`, `AccountEditorValidationTest`, `AccountEditorFormTest`,
`CfoAmountFieldTest`, three `AccountsFlowTest` cases, and five new pictures.
