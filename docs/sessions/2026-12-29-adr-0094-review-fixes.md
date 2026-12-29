# 2026-12-29 — Fixes after reviewing ADR-0094

Three reviewers read the chat cards, the emergency cover and the payday change, argued over what they
found, fixed it, then attacked each other's fixes and corrected those. [ADR-0094](../adr/0094-chat-answers-with-cards-the-fund-counts-bills-and-payday-can-be-the-last-working-day.md)
is amended; no new ADR and no new dependency.

## 1. Decisions this session

**Payday and bills**

- **One selector says which rule is the salary.** Settings, the forecast and the goals each had their own
  way, so rent received could hide the salary in one of them and be moved to payday by another. A credit
  is the declared salary when it is at least half of it, with no upper limit, and the closest one wins
  (`salary_match`). A first version allowed 25% either way, and a raise beyond that was counted as a second
  salary. Settings now names the credit it took.
- **The last working day is judged on the latest three or more months in a row.** An older early payment
  used to block it for as long as it stayed in the history.
- **A bill takes out only the payments that match it**, in the fund and in the forecast. A yearly plan used
  to take a month's groceries at the same shop with it.
- **A bill can be ended, and brought back at any time.** Without that, a cancelled subscription was counted
  for ever. Ending is a tap by the user, never a guess (P-07). The way back is a stored list, not an undo
  that goes with the screen.
- **An ended bill hides payments only up to the day it was stopped.** A first version matched payee and
  price with no date, so a bill taken up again stayed hidden for ever.
- **The instalment check uses needs alone.** The cover total holds bills that the obligations already count.
  Rent filed as a need is still subtracted twice there, as before this change.

**Chat**

- **The fund, the bills and the salary yield** to the question they are only the background of
  (`yields_to`), and chips alone reach every answer that has a control.
- **Open cards follow what is stored.** A card left open while Settings changed used to save the old state.
- **Bills that wait for a yes are named as such.** "Not enough recorded" was untrue when they were found.

**Fund screen, settings, demo and archive**

- **The app no longer says the user entered their needs.** Quick setup asks for income and estimates needs
  from it. The bills beside that estimate are said to be "not added on top yet", and nothing is said
  when there are none.
- **The demo keeps its own choice of parts**, in one field cleared whenever the demo starts or ends. Copying
  the real choice aside and putting it back was rejected: a crash between the two would lose it.
- **The payday slider hands over one day, when the finger lifts.** That day is sent even when it equals the
  stored one, because an earlier save may still be on its way. Saves run one at a time.
- **The archive carries the choice, as an optional key.** Absent means "leave the phone's as it is", so an
  older file restores as before. The version, schema and profile checks and the encryption are untouched.
- `ArchiveRepository.kt` and `EmergencyFundRepositoryTest.kt` were over 500 lines and are under it again.

**Checked.** 7,610 unit tests, screenshots, coverage, lint and the AI evaluations pass, and SonarQube has no open issue over
875 files. The cards, the stopped-bill list and the payday slider were driven on an emulator in airplane mode.

**Known, not changed:** the instalment check above, and bank holidays, which the app does not know.

## 2. Flow changed this session

`EmergencyFundViewModel → BillRepository.stop | resume → recurring_rule → fund, forecast, streams, chat`, and
`BillRepository.observeStopped → "Stopped bills" → resume`, and
`observeUnconfirmedCount → "N payments look recurring" → Transactions`, and
`ChatCardRepository.observeSaved → card.withSaved → answered`, and
`ArchiveRepository.import → restoreFrom → SettingsStore.setEmergencyCover`. See `FLOW.md` §2.05, §2.6,
§2.17 and the recurring series.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/…/BillRepository.kt`, `StoppedBill.kt`, `BillPayments.kt`, `BillCycles.kt`, `EndedBill.kt`, `InvestedPayees.kt` (new) | Ends a bill, lists the ended ones, counts the ones waiting, and says which payment paid which bill |
| `data/repository/…/PaydayRules.kt`, `PaydayRepository.kt` | The one salary selector |
| `data/repository/…/CoverLedger.kt`, `ForecastRepository.kt`, `StreamRepository.kt`, `RecurringRepository.kt` | Match real charges and leave out an ended bill's payments up to its last day |
| `data/repository/…/PurchaseAdvisorRepository.kt`, `domain/engines/purchase` | The instalment check on needs alone |
| `domain/engines/recurring` | The latest run of months; `isSameSalaryAs` |
| `domain/engines/chat`, `ai/skills/tool-registry.json`, `ml/llm` | `yields_to`, `keeps`, opening chips, and the sentence for unconfirmed bills |
| `data/repository/…/ChatCardSaved.kt`, `ChatCardBuilder.kt` (new), `feature/chat` | Cards that follow what is stored |
| `data/repository/…/ArchivedSettings.kt` (new), `Archive.kt`, `ArchiveRepository.kt` | The fund choice in the archive, and what a restore gives the settings store |
| `core/datastore` | The demo's own choice of parts |
| `core/designsystem/…/CfoStepSlider.kt`, `CfoPaydayPicker.kt`, `feature/settings/…/Payday*.kt` | One day per drag, one save at a time |
| `feature/emergencyfund/…/EmergencyBills.kt` (new), `EmergencyCoverCard.kt`, `EmergencyFundViewModel.kt` | Ending a bill, the stopped list, the bills waiting, and true sentences about an estimate |
| `app/…/CfoNavHost.kt` | The emergency fund opens Transactions |
