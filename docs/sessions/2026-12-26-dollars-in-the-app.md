# 2026-12-26 — Dollars in the app

The first step of a US version: a profile can be in US dollars, and every amount says so.

## 1. Decisions this session

- **A profile is in rupees or in dollars**, chosen at setup and never converted
  ([ADR-0093](../adr/0093-a-profile-is-in-rupees-or-dollars.md)). Existing profiles stay in rupees.
- **`MoneyFormatter` has no default currency**, so a forgotten one does not compile. Repositories do
  default to rupees; each one that is wired has a dollar test.
- **Rupee reference amounts are not reused in dollars.** No forecast buffer, no starter-fund cap,
  budgets rounded to $1, and no service price until the household has its own bills.
- **Goals, the purchase advisor and vehicles now hide amounts** when "Hide amounts" is on. Many of their
  sentences skipped it, against ADR-0022. Found because these sentences needed the currency too.
- No dependency added.

**Tests changed on purpose:** formatter calls name the currency. The chat draft's pinned surface is four
fields, not three. The order-of-operations golden file, which is in rupees, is not asked to cover
`BUFFER_SIZE_UNKNOWN`. "Offers the rupee" became "rupees first, then dollars". The receipt's tax is a
`Money`, no longer also a text with a ₹ in it.

**Known, not changed:** not tried on a device. SMS reading, tax, market signals, merchants and the
receipt's day-first dates are still Indian. The dollar crunch card reads "under your $0.00 buffer".

## 2. Flow changed this session

`SettingsSnapshot.displayCurrency → MainViewModel.currency → LocalCurrency → MoneyFormatter`, and the same
value through `DemoModeRepository.activeCurrency` to repositories and chat, and through the workers to
notifications and the widget. `ArchiveRepository.import → SettingsStore.setCurrencyCode`. See `FLOW.md` §2.0.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `core/model/…/AppCurrency.kt` (new), `MoneyFormatter.kt` | The two currencies; every rendering takes one |
| `core/designsystem/…/DisplayCurrency.kt` (new), `PrivacyBlur.kt`, `CfoAmountField.kt` | `LocalCurrency`, and the text and field that read it |
| `core/datastore/…/Model.kt`, `DemoModeRepository.kt` | The currency to show now; rupees in the demo |
| `app/…/MainViewModel.kt`, `MainActivity.kt`, `undo/`, `notification/`, `work/`, `di/` | Provide it to screens, notifications, widget and repositories |
| `widget/…` | Stores the currency beside the figures |
| `domain/engines/{budget,forecast,orderofoperations}` | `forCurrency` on the rules |
| `domain/engines/vehicle/…/VehiclePrices.kt` (new), `OwnershipReader.kt` | Drop rupee service prices in dollars |
| `domain/engines/{guardrail,chat}`, `ml/llm` | One currency per answer; prices asked in dollars |
| `ArchiveRepository.kt` | A restore sets the currency |
| `feature/onboarding/…` | The rupee or dollar choice |
| `feature/{accounts,transactions,goals,advisor,vehicle,owned,settings,dashboard}` | Read the currency; no ₹ in strings |
