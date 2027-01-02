# 2027-01-02 — First-time setup keeps every answer, once

The same check as [the other screens](2027-01-02-payments-are-recorded-once.md), on onboarding. Each fault has a test
that failed before the fix.

## Decisions this session

- **Next refuses a monthly figure it cannot read**, over leaving it out: a rent typed as "2.5.0" vanished without a word
  and the budget was worked out as if there were none. Skip still passes whatever was typed. This replaces the test
  `unparseable amounts are left unanswered`, which fixed the old behaviour in place.
- **The budget preview is hidden while a figure cannot be read**; it showed a plan that ignored that figure.
- `the account is created in the profile's currency` finished setup twice, which only worked because of the double-save
  fault. It now walks the steps once; what it asserts is unchanged.
- **`QuickSetupInput.canRead` is the one rule**, asked by onboarding and by Settings, and backed by the engine's own check.
- **A monthly amount is at most ₹1,000 crore.** A longer one overflowed in the engine, which runs on every keystroke, so
  typing it crashed the app. Accepted amounts give the same plan as before, so the engine version stays 1.0.
- **Next undoes an earlier Skip.** Skip, Back, then typed figures were thrown away.
- **Nothing runs once setup has finished**: a second tap on Finish, while the screen was leaving, saved the account again.
- **Trying again after a failure corrects the account already created** instead of adding another. This is remembered
  while the app is open, not after it is closed.
- No schema change, no new dependency.

## Flow changed this session

```
Next on quick setup → findQuickSetupProblems() → any? stay, mark the fields, scroll to the first
Finish → … → persistFirstAccount() → created before? update : create → attach the rules
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `domain/engines/quicksetup/…/QuickSetupEngine.kt`, `DefaultQuickSetupEngine.kt` | the limit and the one rule |
| `feature/onboarding/…/QuickSetupAnswers.kt`, `QuickSetupField.kt` | which figures cannot be read |
| `feature/onboarding/…/OnboardingViewModel.kt`, `OnboardingUiState.kt`, `OnboardingSteps.kt` | refusing, marking, `isBusy` |
| `feature/onboarding/…/FinancialSetupCoordinator.kt` | a retry corrects the account |
| `feature/settings/…/MoneyPlanWriter.kt` | asks the same rule |
