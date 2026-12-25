# 2026-12-25 — The balance flow, second UX review

## 1. Decisions this session

- **A new account's balance can be from an earlier day.** "Balance as of" starts as today and appears once
  a balance is typed. [ADR-0092](../adr/0092-the-balance-you-type-is-what-the-account-holds-now.md), point 2.
- **First run never drops a typed balance.** With no name, Finish asks for one; an unreadable amount is
  marked on its field. **Skip creates no account, whatever was typed.**
- **A debt is corrected in words**, not with a signed figure: "You owed X and now owe Y: Z less."
- **Save and "Save correction" stay active** and name what is missing. The panel shows its own errors.
- **Leaving a form with something typed asks first**, for Cancel and for the phone's Back.
- No dependency added.

**Known:** the hi/kn/ta strings are AI-written and need a native reader. Not tried on a device: the Back
question, and whether number keyboards offer a minus for an overpaid card.

## 2. Flow changed this session

```
create → balance_stated_on_iso_date = AccountDraft.statedOn(today)   the chosen day, never after today
onboarding Finish → findAccountProblems → on the field | persistFirstAccount
onboarding Skip on the account step → finish(withAccount = false)
```

`FLOW.md`, "The typed balance is today's", is updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/…/AccountRepository.kt`, `StatedBalance.kt` | A draft can carry the balance's day |
| `core/designsystem/…/CfoDateField.kt`, `ScrollHereWhen.kt` (moved) | An error line and a last day; shared scroll-to |
| `feature/accounts/…/OwedChange.kt`, `DiscardDialog.kt` (new), `ReconcilePanel.kt`, `AccountEditor*.kt` | The fixes above |
| `feature/onboarding/…/FirstAccountAnswers.kt`, `OnboardingAccountStep.kt`, `OnboardingSavedState.kt` (new) | The step, its checks, and the saved answers, split out |

Tests were added in the matching test files, with two new pictures and one changed.
