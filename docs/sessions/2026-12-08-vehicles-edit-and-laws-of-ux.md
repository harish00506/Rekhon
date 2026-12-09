# 2026-12-08 — Vehicles become editable; Vehicles and Add transaction follow the Laws of UX

Follows [2026-12-04](2026-12-04-laws-of-ux-open-items-and-onboarding-walk.md). The owner reported
that the Vehicles page on the phone gave no way to add or edit items, and asked for it to be
brought in line with the Laws of UX. Later the same session they asked for the Add transaction
screen to be made friendlier the same way.

## Decisions this session

### What "no way to edit" meant in the code

A vehicle could be added and removed, and new readings, services and renewals could be logged.
Nothing could be changed afterwards:

- **The vehicle.** There was no rename and no way to change its class. A car added as a hatchback
  that is really an SUV was predicted on the wrong intervals and prices for as long as it existed.
  The only fix was to remove it, and that lost the link to its history.
- **The history.** The card showed counts only ("1 reading, 1 service recorded"). A mistyped
  odometer figure steered the rate, and so every due date, with no way to reach it.
- **Renewals.** "Insurance renewed today" and "PUC done today" could only record today, with no
  price. A renewal without a price is chased but never enters the forecast (P-03).
- **Add.** Once one vehicle existed, "Add another vehicle" sat below every card, off the first
  screen as soon as a card had alerts.

### Corrections re-upsert the same id

`logOdometer` and `logService` take an optional `replacingId`. Given one, the row is written with
that id, and `REPLACE` overwrites it. This was chosen over delete-then-insert, which is two writes
with a window where the prediction has neither row, and over new `update*` DAO methods, which would
duplicate the validation `log*` already does. If a reading is moved onto a day that already has
one, the unique `(profile, vehicle, day)` index replaces that other row. That is the existing
"one reading per day" rule, not a new one. The corrected row's `createdAt` becomes the time of the
correction. Nothing reads `createdAt` for these tables, so this costs nothing today.

### Deletes are soft, and every removal asks first

`removeRecord` soft-deletes through two new DAO queries, `softDeleteOdometer` and
`softDeleteService`. These are queries, not schema changes, so there is no migration (DB-002,
DB-003). Removing a vehicle and deleting an entry both go through one confirmation dialog. The
dialog says the history stays in the backup, so the question is honest about what is lost.

### `updateVehicle` refuses a removed vehicle

`findVehicle` does not filter soft-deleted rows. Without the `deletedAtUtcMillis` check, an edit
open on a vehicle that was removed elsewhere would have rewritten the row and kept it deleted, so
the change would vanish without a word. The check returns `NotFound` instead, and the profile
scope makes another profile's id `NotFound` too. Both are tested.

### The Laws of UX, applied

| Law | Before | After |
|---|---|---|
| Hick | the open log showed a reading form, a service form and three renewal buttons: eight controls | Reading, Service and Renewal tabs, one form and one save button at a time |
| Jakob | no edit; Remove a full-width button | a ⋮ menu on the vehicle and on each history row, as on Accounts, Holdings, Goals and Transactions |
| Von Restorff | alerts were grey sentences like the rest | due is an amber pill, overdue or expired a red one |
| Fitts / discoverability | "Add another vehicle" below every card | a primary button directly under the intro |
| Miller (chunking) | counts only | the three newest entries, then "Show all N" |
| Postel | dates typed as `YYYY-MM-DD` | a calendar, the same pattern as the receipt check |
| Error prevention | Remove was one tap | a yes/no dialog; a refusal keeps what was typed instead of clearing it |
| Feedback | none | the row being corrected is labelled, the form says "Correcting the entry from 2 Aug 2026." and its button reads "Update" |

### A refused write no longer clears the form

The view model used to clear a field after any write, even a refused one, while the banner said
"Check what you typed". Forms now clear only on `Ok`.

### The 200%-font header wraps the ⋮ under the name

At 2× font, `CfoListRow` moves its trailing slot below the text. That is the shared component's
existing behaviour (`ListRowLayoutTest`), and other screens do the same, so it was left alone.

### Add transaction: a second pass that keeps ADR-0085's shape

ADR-0085 already reordered this screen: capture row first, details folded, Save pinned. This pass
keeps that order and the FR-TXN-002 path (type the amount, tap Save), and changes four things:

| Law | Before | After |
|---|---|---|
| Fitts, Jakob | Expense / Income / Transfer as 20dp radio circles | `CfoSegmentedTabs` pills, the kind-chooser Transactions and Accounts already use. The component gained `isEnabled`, so Transfer stays off with one account, as issue 3.2 requires |
| Hick, Fitts | one date button that always opened a calendar | Today, Yesterday, Other day chips. Yesterday's spend typed the next morning is the common back-dated entry (ADR-0012). Today sends today, which the reducer already folds to `null`, so no ViewModel change |
| Progressive disclosure | the split switch in the main column on every expense with an amount | in the fold with merchant and note, now labelled "Add merchant, note or split"; it stays open while a split is on |
| Feedback, proximity | Save went grey with no reason | one line right above Save: "Type an amount to save." / "Choose the account the money goes to." while blocked, otherwise "₹1,250.00 spent on Fuel, today." The amount is the typed one, formatted, never computed (P-03). A split drops the category from the sentence, because it no longer describes the entry |

Not changed: the Scan receipt / From bank SMS row stays above the amount. ADR-0085 put it there
deliberately, and nothing new argues against it.

The shared `CfoSegmentedTabs` change is additive, with a default of every pill enabled. Every other
screen's Paparazzi baseline re-rendered pixel-identical, which shows the default left them alone.

The screenshot fixture had `isLoading` at its default of `true`, so it was rendering a loading
screen. It now renders the loaded screen a user actually sees, which is why the empty baseline
also changed: it gained the "Type an amount to save." hint.

## Flow changed this session

```
VehiclesScreen
├─ ⋮ Edit name and kind → EditVehicle → SaveVehicle
│     → VehicleRepository.updateVehicle(id, label, class)
│           findVehicle(profile, id) → NotFound if missing or removed → upsertVehicle(copy)
├─ ⋮ Remove → RemovalDialog → Remove(id) → softDeleteVehicle
└─ Record or edit → VehicleLog
      ├─ tabs: Reading | Service | Renewal        (SelectLogTab drops any correction)
      ├─ Log*(…, replacingId = editingRecordId) → upsert with the same id (REPLACE)
      ├─ SetRenewal(item, date, cost?)          → vehicle_renewal
      └─ VehicleHistory (VehicleEntry.records, newest first)
            ├─ ⋮ Edit   → EditRecord → VehiclesFormReducer.prefill → that tab, filled in
            └─ ⋮ Delete → RemovalDialog → RemoveRecord → softDeleteOdometer | softDeleteService

AddTransactionContent
├─ DirectionToggle → CfoSegmentedTabs(isEnabled = Transfer only with ≥ 2 accounts) → DirectionChanged
├─ ScheduleField: Today | Yesterday → ScheduleEvent.DateSelected · Other day → DatePickerOpened
├─ OptionalDetails (open when it holds text or a split) → merchant · note · SplitToggle · SplitEditor
└─ SaveSummary(uiState) → hint | sentence → CfoButton(Save)

StoredVehicleRepository.observeVehicles()
└─ entryFor() → VehicleRows.records(readings, services) → VehicleEntry.records
```

## Code changed this session

| Path | What it does now |
|---|---|
| `core/database/.../dao/Daos.kt` | `VehicleDao.softDeleteOdometer` and `softDeleteService`: one-row soft deletes |
| `data/repository/.../VehicleRepository.kt` | `updateVehicle`, `removeRecord`, and `replacingId` on `logOdometer`/`logService`; `VehicleEntry` moved out |
| `data/repository/.../VehicleEntry.kt` | `VehicleEntry` in its own file, plus `records` |
| `data/repository/.../VehicleRecord.kt` | sealed `Reading`/`Service`: a history row with its id |
| `data/repository/.../VehicleRows.kt` | pure row-to-value conversions (`records`, `renewal`), split out for detekt's function limit |
| `feature/vehicle/.../VehiclesUiState.kt` | vehicle-edit, log-tab, correction and renewal fields; the new events |
| `feature/vehicle/.../VehicleLogTab.kt` | the enum of log forms |
| `feature/vehicle/.../VehiclesFormReducer.kt` | pure `state + event → state` for every non-writing event; prefill and clear rules |
| `feature/vehicle/.../VehiclesViewModel.kt` | writes only; clears a form on `Ok` only; ends a correction when its row is deleted |
| `feature/vehicle/.../VehiclesScreen.kt` | add button above the list, Cancel on the add form, the removal dialog |
| `feature/vehicle/.../VehicleCard.kt` | header with a ⋮ menu (Edit, Remove), inline edit form, alert pills |
| `feature/vehicle/.../VehicleLog.kt` | tabs, one form each, Update/Cancel while correcting, renewal with date and price |
| `feature/vehicle/.../VehicleHistory.kt` | history rows with a ⋮ menu (Edit, Delete), folded after three |
| `feature/vehicle/.../VehicleFields.kt` | `NumberField`, a calendar `VehicleDateField`, shared name-and-class fields |
| `feature/vehicle/.../VehicleSentences.kt` | the card's sentences, moved out, plus `recordSentence` |
| `feature/vehicle/.../RemovalQuestion.kt` | the question carried from a card to the dialog |
| `feature/vehicle/src/main/res/values*/strings.xml` | new strings in English, Hindi, Kannada and Tamil; the "today"-only renewal strings removed |
| `core/designsystem/.../CfoSegmentedTabs.kt` | optional `isEnabled` per pill, disabled pills dimmed and announced as disabled |
| `feature/transactions/.../AddTransactionScreen.kt` | direction as pills; split removed from the main column; `SaveSummary` above Save |
| `feature/transactions/.../AddTransactionSummary.kt` | the hint or sentence above Save |
| `feature/transactions/.../ScheduleField.kt` | Today / Yesterday / Other day chips and a time chip |
| `feature/transactions/.../CaptureRoutes.kt` | `OptionalDetails` holds the split switch and editor |
| `feature/transactions/src/main/res/values*/strings.xml` | 11 new strings in four languages |
| `feature/transactions/build.gradle.kts`, `feature/vehicle/build.gradle.kts` | the two new Compose UI test classes are excluded from the release unit-test run, like their neighbours (the test manifest is debug-only); the first full run failed until they were |
| transaction tests | new `AddTransactionSummaryTest` (10); five `AddTransactionFlowTest` cases updated to the new controls; screenshot fixture now loaded; baselines re-recorded |
| tests | `VehicleRepositoryTest` +7; new `VehiclesFormReducerTest`, `VehiclesEditViewModelTest` and `VehiclesEditScreenTest`; `logOpen_light` screenshot; baselines re-recorded |
