# 2026-12-04 — The Laws of UX open items, and a walk through onboarding and the lock screen

Follows [2026-12-03 — UI audit](2026-12-03-ui-audit-header-toggle-insets-and-scroll.md). Yesterday's
flow review ([report](../report/2026-12-03-laws-of-ux-flow-review.md)) left seven items open. The
owner asked for them to be fixed too.

## Decisions this session

### Dates are written for India, whatever the phone's region

`DateFormatter.day` used `FormatStyle.MEDIUM` in the full device locale, so an English phone set
to the US showed "Mar 3, 2027". The app serves India (P-06), so the language comes from the device
and the region is always India. English uses an explicit `d MMM yyyy`, because the platform's
own en-IN medium pattern differs between the JDK ("03-Mar-2027") and Android releases. Hindi,
Kannada and Tamil keep their localised order with region IN. A `locale` parameter (defaulting to
the device) makes this testable without touching the JVM default. The guardrail's
`AllowedRenderings` already accepts `d MMM uuuu`, so LLM replies that quote a date are unaffected.

### Hide amounts hides the money charts' shapes

A bar's length is a ratio of two amounts; "spent nearly all of what came in" is what the blur
exists to keep off a shared screen (P-01). Cash flow, needs/wants, the typical month and the
forecast draw nothing while the blur is on; their masked sentences stay. The health ring keeps
drawing, because it shows a score, not an amount. The calculator's results, which used plain
`MoneyFormatter.format`, now go through `maskedAmount` like the rest of the app.

### Home shows "Add this month's income" once

ADR-0085 kept two identical buttons on purpose: the hero's and the checklist's. But the hero is empty
exactly when the income step is open (`SetupProgress` marks income done when `safeToSpend` exists),
so the checklist row directly above it is always there. The hero keeps its sentence and loses the
button. `DashboardFlowLawsTest` now expects one. This supersedes that line of ADR-0085.

### The smaller open items

- **Chat avatar.** The blank square is gone; side, colour and border say who is speaking.
- **Account types.** The eleven types appear under four headings (Everyday, Borrowing,
  Investments, Property and other) as chips. `AccountTypeGroup` is presentation only, and a
  test pins every type in exactly one group.
- **Calculator working memory.** Each result opens with the inputs that produced it. Edits already
  clear a result (ADR-0085), so the restated values are always the ones it came from.

### Onboarding and the lock screen were walked on a fresh install, without touching the owner's data

`pm clear` would also have deleted the app's Keystore keys, so a file backup of the encrypted
database could never have been restored. The walk ran under a temporary second Android user
instead, which gets its own install and its own keys. That user was removed afterwards.
`FLAG_SECURE` was lifted on the local debug build for the walk, as for yesterday's audit, and
restored.

The walk found:

- **The lock keypad moved under the user's finger.** A wrong-PIN card pushed the keypad down.
  Typing the next digit cleared the error, which removed the card and pulled the keypad back up,
  so the following digits landed on other keys. A correct PIN entered at normal speed failed
  and used up attempts towards a lockout. The error now sits in a fixed two-line slot, and the
  attempts line is always reserved. The Dismiss button went too, because typing already clears
  the error.
- **Stale copy.** "This build has no settings screen to change it in later" appeared on the
  bank-messages and app-lock steps. Settings has had both for weeks, and the line pushed users to
  decide a privacy question under false urgency. It now says where to change it.
- **Scroll carried between steps.** One scroll state served all six steps, so step 6 opened under
  its own title. It now resets per step.
- **Labels.** Time zones are labelled by city, and the one-option currency radio became a
  sentence. The quick-setup budget figures moved from the inflow green to the body colour. Step 6
  dropped a skip instruction that duplicated its "Skip for now" link.
- **A dead end.** Home's "Set your first budget" opened an empty Budgets screen with no control.
  Budgets are set on a category that has spending, so the empty state now says so and offers
  **Record a spend**. That is a new lambda on `BudgetsScreen`, wired in `CfoNavHost`; ARC-001 is
  unchanged.

Also seen and left: the goal detail's Linked movements print a raw ISO date ("2026-08-01"), bypassing `DateFormatter`. That was already there before this session.

Seen and left: the step-5 preview promises needs/wants/savings "envelopes". Those feed
Safe-to-spend and Reports' plan bar, not the Budgets screen's per-category limits. The copy is
accurate, but a user may still expect to see them under Budgets. That is a product question, not
a UI fix.

### Every screen reviewed again, from the screenshot baselines

The owner then asked for a review of all the screens. The 131 Paparazzi baselines cover 30
screens in light, dark, 200% font and the three Indian languages, and they render every state
without lifting `FLAG_SECURE` again. They were tiled into contact sheets and read one by one.
Fixed:

- **An unsigned amount takes the text colour.** `CfoAmountText` coloured by sign even with
  `showSign = false`, so debts ("Credit card ₹80,000"), minimum payments, tax totals and the
  emergency fund's monthly need were drawn in the income green. Its own doc says colour only
  reinforces the sign, so no sign now means no sign colour. That also stops transfer rows from
  carrying meaning in colour alone. The debt and emergency-fund stat values ("132 months", "2.5
  months of cover") moved from the accent to ink, because the teal read as on track next to a
  hero saying Building up.
- **Raw ISO dates** on goals ("Needed by 2028-04-30" and the ETA), the goal detail's linked
  movements and funding rows, vehicles' next service, and the SMS drafts' sender line now go
  through `DateFormatter`.
- **Chat** showed "From model=template, tools=1, RULE-STS". The input window is audit data, so
  it stays stored and is no longer shown; the line reads "Worked out by the app: RULE-STS". The
  title "Ask your CFO" became "Ask Rekhon", matching the Home button that opens it.
- **The calculator's inputs line** (added earlier today) could read "For ₹0.00 against ,". It
  now appears only when a loan is chosen and a sum typed.
- **Copy.** "3 days ahead fall under your buffer" became "Your balance dips under your buffer on
  3 days. The first is …" (English). "Where your money should go" wrapped to an orphan word in the
  top bar and is now "Spare money plan" (four locales). "SMS parsing is off" became "Reading bank
  messages is off".
- **200% font:** the Settings switch was pushed off the card by its label; the label now wraps.

Then, at the owner's request, the remaining items were fixed too:

- **Row actions in one ⋮ menu everywhere.** A new `CfoOverflowMenu` (with `CfoMenuItem`) in
  `:core:designsystem` now holds Edit / Reconcile / Close or Reopen / Delete on accounts, Delete on
  holdings, and Edit / Delete on goals. Holdings stays a visible button on an investment account,
  because it is navigation, not an action, as does Goals' "What is behind this figure". The old
  width-squeeze test on archived rows became "every action is in the menu", because a menu cannot
  squeeze.
- **Account balances lose the "+".** An account holds money; it did not just receive it. A
  liability keeps its minus and its red.
- **Vehicles** folds the add form behind "Add another vehicle" once one exists. It stays open while
  a name is half typed.
- **Holdings and Allocation** footers use `CfoFootnote`. The §11.1 wording is unchanged.
- **The receipt check's date** is a calendar (`ReceiptDateField`). It shows "4 Aug 2026" and keeps
  FR-OCR-004's flag as a word. An OCR value that is not a date is shown as read, so it can be
  corrected.
- **Dates follow the in-app language.** `LocalisedContent` swapped only the resources, so
  `Locale.getDefault()`, which `DateFormatter` reads, stayed the phone's below Android 13.
  `mirrorDefaultLocale` sets it to the chosen language (or back to the phone's).
  `MoneyFormatter` is unaffected by design and its locale test still holds.
- The Transactions filter tabs at 200% are left as they are: they scroll, and the cut-off tab is
  the cue.

## Flow changed this session

```
Home (Dashboard)  empty hero → (no button; SetupChecklist's income row → AddTransaction)
Plan (Budgets)    BudgetsScreen(onRecordSpend) → empty state "Record a spend" → AddTransaction
LockScreen        LockHeader → ErrorLine(code)  [always composed, 2 lines] → LockPinPad
                  → LockoutOrAttempts  [always one line] → Unlock
OnboardingContent LaunchedEffect(step) { scroll.scrollTo(0) } → the step
DateFormatter.day(iso, locale = default) → formatterFor(language + region IN)
```

## Code changed this session

| Path | What it does now |
|---|---|
| `core/model/.../DateFormatter.kt` | Region fixed to India; English `d MMM yyyy`; `locale` parameter |
| `core/model/.../LocaleFormattingTest.kt` | US phone → "3 Mar 2027"; Hindi in region IN; empty language → English |
| `core/designsystem/.../CfoChatBubble.kt` | No avatar |
| `feature/accounts/.../AccountTypeGroup.kt` | New: the four headings and their types |
| `feature/accounts/.../AccountTypePicker.kt` | New: grouped chips, moved out of `AccountEditorScreen.kt` |
| `feature/accounts/.../AccountTypeGroupTest.kt` | New: every type in exactly one group |
| `feature/advisor/.../SimulatorsScreen.kt`, `SimulatorResults.kt`, `SimulatorsUiState.kt` | Inputs line on each result; amounts masked under Hide amounts |
| `feature/advisor/.../SimulatorsScreenTest.kt` | Inputs-line tests |
| `feature/dashboard/.../ReportsCharts.kt` | Money charts return early under the blur |
| `feature/dashboard/.../ReportsChartsPrivacyTest.kt` | New: charts on with the blur off, gone with it on |
| `feature/dashboard/.../SafeToSpendHero.kt` | Empty hero has no button; unused `actions` parameter removed |
| `feature/dashboard/.../DashboardFlowLawsTest.kt`, `InsightFeedSectionTest.kt` | One income button; Indian date order |
| `feature/budgets/.../BudgetsScreen.kt` | `onRecordSpend`; empty state explains and offers Record a spend |
| `feature/budgets/.../BudgetsEmptyStateTest.kt` | New: the button, and none without a callback |
| `app/.../navigation/CfoNavHost.kt` | Budgets `onRecordSpend` → AddTransaction |
| `app/.../lock/LockScreen.kt` | `ErrorLine` in a fixed slot; attempts line always reserved; no Dismiss |
| `app/.../lock/LockScreenLayoutTest.kt` | New: the "5" key stays put across error, attempts and typing |
| `app/build.gradle.kts`, `feature/budgets/build.gradle.kts`, `feature/dashboard/build.gradle.kts` | Release variant excludes the three new Robolectric Compose tests |
| `feature/onboarding/.../OnboardingScreen.kt` | Scroll resets on each step |
| `feature/onboarding/.../OnboardingProfileStep.kt` | New: the profile step (moved for detekt), city labels, lone-currency sentence |
| `feature/onboarding/.../OnboardingOptions.kt` | `zoneLabel` |
| `feature/onboarding/.../QuickSetupSummary.kt` | Budget figures in the body colour |
| `feature/onboarding/.../OnboardingSteps.kt` | `ChoiceRow` internal; profile step moved out |
| strings in `:app`, accounts, advisor, budgets, dashboard, onboarding (4 locales) | New and rewritten copy; `dashboard_add_income_action` and `lock_error_dismiss` removed |
| Paparazzi baselines | Re-recorded for every module whose screens changed, including goals, settings and transactions, whose screens show dates (only the date order differs) |
| `docs/report/2026-12-03-laws-of-ux-flow-review.md` | §5 open items fixed, §6 the walk, scorecard 28 ✅ / 2 ⚠️ |
| `core/designsystem/.../CfoAmountText.kt` | `showSign = false` uses the text colour |
| `feature/advisor/.../DebtOverviewScreen.kt`, `feature/emergencyfund/.../EmergencyFundHero.kt` | Stat values in ink |
| `feature/goals/.../GoalsScreen.kt`, `GoalDetailScreen.kt`, `feature/vehicle/.../VehicleCard.kt`, `feature/transactions/.../SmsDraftsScreen.kt` | Dates through `DateFormatter` |
| `feature/chat/.../ChatScreen.kt`, chat strings (4 locales) | Plain provenance line; title "Ask Rekhon" |
| `feature/settings/.../SettingsScreen.kt` | Toggle label wraps |
| dashboard and transactions strings | Crunch sentence, "Spare money plan", SMS-off title |
| `core/designsystem/.../CfoOverflowMenu.kt`, `CfoMenuItem.kt` | New: the shared ⋮ menu |
| `feature/accounts/.../AccountRow.kt`, `HoldingsScreen.kt`, `AllocationScreen.kt` | ⋮ menus; unsigned balances; `CfoFootnote` |
| `feature/goals/.../GoalsScreen.kt` | Edit and Delete in a ⋮ menu |
| `feature/vehicle/.../VehiclesScreen.kt` | Add form folds behind a button |
| `feature/transactions/.../ReceiptDateField.kt` | New: the receipt date as a calendar |
| `app/.../AppLanguage.kt` | `mirrorDefaultLocale` |
| Tests | `ReceiptDateFieldTest`, `DefaultLocaleMirrorTest`, vehicle fold tests; account and goal tests open the menu |
| `DECISIONS.md`, `FLOW.md` | Decision rows; the Home and Budgets call paths |
