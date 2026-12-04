---
title: "07 — Test Strategy and Cases"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: What each test level proves, how the suite is run, and one test case per requirement.
---

# 07 — Test Strategy and Cases

[← Master Blueprint](00-master-blueprint.md) ·
Related: [02 Requirements](02-requirements-and-acceptance-criteria.md) ·
[03 Flows & Use Cases](03-business-flows-and-use-cases.md) ·
[10 Traceability](10-traceability-matrix.md)

> **The constraint that shaped this strategy.** There is one developer and no QA team
> (`CON-008`). A checklist a human runs is a gate that eventually does not run, so every
> promise in this document is a task that fails a build. The project has already shipped
> one gate that nothing ever ran — `koverVerify` with zero rules, which passed at 0%
> coverage — and that experience is why each row below names the mechanism rather than
> the intention.
>
> **Current size:** 432 Kotlin files in test source sets — 386 test classes plus 46 fakes
> and fixtures — carrying **3,986 test cases** (3,923 on the JVM, 63 instrumented),
> 115 committed screenshot renders, at `v0.13.10`.

---

## 1. Test levels, and what each one proves

| Level | Proves | Tools | Where it runs |
|---|---|---|---|
| **Engine unit** | A pure function maps fixed input to fixed output, for every branch | JUnit, pure Kotlin | `:core:*`, `:domain:*` — no device, no Android |
| **Golden file** | The engine's answer has not changed since it was frozen, byte for byte | A golden harness that **refuses to be vacuous and never rewrites its own fixture** (ADR-0064) | `:domain:engines:*` |
| **Property** | A mathematical identity holds over generated inputs — splits sum, forecasts are monotonic, a balance equals its ledger | JUnit with generated cases | `:core:model`, `:domain:*` |
| **Repository** | A query returns what the schema holds, and a migration does not lose data | Room in-memory, plus real pre-change fixtures | `:core:database`, `:data:*` |
| **ViewModel** | The full `UiState` sequence including loading and error | Turbine on `StateFlow` | `:feature:*` |
| **Compose UI** | A critical flow works through the real composables | Compose UI test, Robolectric | `:feature:*`, `:app` |
| **Screenshot** | Every screen still looks like its committed render, in light, dark and at 200% font | Paparazzi, 115 baselines | `:feature:*`, `:app` (its own JVM — ADR-0082) |
| **Drift** | A typed Kotlin mirror still agrees with the `ai/` data row it claims to copy | 36 drift-test classes, 252 cases, with the data files declared as Gradle task **inputs** so the gate cannot go stale | Across the tree |
| **AI evaluation** | Accuracy against a frozen labelled dataset clears an absolute floor | Eval harness with versioned datasets (ADR-0065) | `:domain:engines:*`, `:ml:*` |
| **Instrumented end-to-end** | The app works on a real device — including in airplane mode | Emulator in CI, KVM | `:app` |
| **Release drill** | A backup actually restores on a fresh device | `restoreDrill` (ADR-0041) | Emulator in CI |
| **Lint detector** | The rule that fails a build actually fails it | 14 tests over the six custom detectors | `:lint` |

### 1.1 One command

`./gradlew unitTests` — never `testDebugUnitTest`, which is an Android variant task and
**silently skips** every pure-Kotlin module, `:lint`, and the Paparazzi verification.
`unitTests` depends on `testDebugUnitTest`, `test`, `verifyPaparazziDebug` and `jvmTest`
across every subproject, so a module cannot be missed by having the "wrong" kind of
build script.

---

## 2. Entry and exit criteria

| Gate | Entry | Exit |
|---|---|---|
| A feature is ready to start | The requirement has an id, an `AC`, and a `TC` planned | — |
| A feature is done | Code compiles, `unitTests` green | Every DoD item in [08 §6](08-development-and-delivery-plan.md#6-definition-of-ready-and-definition-of-done) |
| A PR may open | `/pre-merge` run locally | CI green: build, test, lint, evals, screenshot diff, OSV, release hardening |
| A promotion to `stage` or `main` | CI green on `dev` | **Plus** the restore drill and the offline end-to-end smoke on a device. A red drill blocks the release (DRL-001) |
| A commit | — | SonarQube clean, with the denominator checked (≈582 files / ≈51,400 ncloc; a run reporting ~293 files has dropped every Android module and means nothing) |

---

## 3. Environments and test data

| Aspect | Approach |
|---|---|
| Unit and golden | No environment. Pure Kotlin on the JVM, JDK 21 (Robolectric requires it) |
| Database | Room in-memory, plus **real** pre-change database fixtures for every migration test |
| Instrumented | An emulator in CI with KVM enabled; airplane mode is turned **on by a test**, and a check that could not fail was removed when it was found (ADR-0067) |
| Test data | Generated fixtures and the demo dataset. **No real user data exists anywhere** — there is no server, no analytics store, and no shared database, so the usual PII-in-test-data problem has nothing to draw from |
| PII in fixtures | Fixture names and merchants are invented. The privacy risk in this project is not test data; it is a log line, and `CfoPiiInLogs` is what addresses it |
| AI evaluation sets | Frozen, labelled and **versioned**; every run reports which dataset version it measured (ADR-0065), so an accuracy number is never quoted without saying what it was measured on |
| Golden fixtures | Committed per engine and per engine version. The harness never rewrites a fixture to make a test pass — recording is deliberate and separate (ADR-0064) |

### 3.1 Where the tests actually are

Counted from the tree, not quoted: `@Test`, `@ParameterizedTest` and `@RepeatedTest`
annotations in every non-`build` test source set.

| Module group | Test files | Test cases | What dominates |
|---|---|---|---|
| `domain/engines/*` | 129 | 1,257 | Golden fixtures, property tests and seeded-determinism tests. The engines are pure Kotlin, so this is the cheapest place to test and the project leans on that |
| `data/repository` | 57 | 791 | Room in-memory, profile scoping, soft-delete semantics, transaction boundaries |
| `feature/transactions` | 15 | 294 | The most-used screen, and the one with splits and transfers behind it |
| `core/model` | 23 | 227 | `Money`, the value classes, the enums, and the classification KB mirror |
| `app` | 28 | 159 | Navigation, the lock gate, and the module's own screenshot JVM (ADR-0082) |
| `feature/accounts` | 14 | 149 | Eleven account types, cards, loans, reconciliation |
| `core/common` | 13 | 111 | The engine registry, `SystemClock`, the SEC-003 audit |
| `feature/dashboard` | 11 | 108 | Card-by-card state, including every empty and error state |
| `core/database` | 11 | 100 | 32 migrations and the schema invariants |
| `feature/settings` | 10 | 97 | Consents, erase, backup, export |
| `ml/llm` | 10 | 78 | The verbaliser, the model manifest, the prompt |
| `core/crypto` | 4 | 66 | Keys, wrapping, rotation, Argon2id |
| Remaining 19 groups | 61 | 449 | Features, lint, network, widget, the KMP spike |
| **Total** | **386 `*Test.kt` files** | **3,986** | 3,923 on the JVM, 63 instrumented |

Two things in that table are worth a sentence.

**The engine modules hold a third of every test in the project.** That is the intended
shape: an engine is pure Kotlin with no Android dependency (`ARC-002`), so it can be
tested exhaustively for the price of a JVM test, and `P-08` means its output is fixed for
a fixed input. The expensive tests — instrumented, screenshot, device — are reserved for
what only a device can prove.

**63 instrumented cases against 3,923 on the JVM.** That ratio is deliberate and it has
a cost: the migration round-trip, the erase sweep and the restore drill are the paths
that need real hardware, and they are the ones that run least often. `MigrationSafetyTest`
exists precisely to move as much of that proof as possible onto the JVM, where it runs
every time (`08 §10.1`).

The counts above exclude 46 fakes and fixture files in the same source sets, which carry
no `@Test` of their own: 432 Kotlin files in test sources, of which 386 are test classes.
Python tooling adds 145 further test methods under `scripts/`, run by `scriptTests`.

---

---

## 4. Automation approach

| Principle | Consequence |
|---|---|
| Write the failing test first | The DoD's test items are not retrofitted |
| A gate must be able to fail | Proved by temporarily breaking it — the coverage bound was raised to an impossible 101% and watched go red |
| A gate must be reachable | `:lint`'s own 14 tests were reachable from nothing until `unitTests` existed; a detector could have broken while every gate stayed green |
| Data a test reads is a task input | Otherwise a threshold edit leaves every drift test `UP-TO-DATE` and the build green — true of 29 of them when ADR-0061 found it, and of all 36 today |
| A render is a test | 115 Paparazzi baselines mean a UI change that nobody looked at fails the build (ADR-0082) |
| Never change behaviour to satisfy a test written during a refactor | Assert the real behaviour, fix the comment that claimed otherwise, and report the finding |

### 4.1 The gates, and what each one has caught

A gate's value is not that it exists; it is that it has failed on something real. This
project has twice found a gate that could not fail, which is why the column on the right
is in this document at all.

| Gate | Command | Has it caught something? |
|---|---|---|
| Unit and golden tests | `unitTests` | Continuously. The two property tests on split rounding and amortisation each caught a real one-unit drift before release |
| Coverage floors | `koverVerify` | **The gate itself was the finding.** It was vacuous until it was proved able to fail by raising the bound to an impossible 101% and watching it go red |
| Drift tests | `unitTests` | **Twice.** The KB-versus-mirror divergence they exist for, and then the discovery that 29 of them could not fail because their data files were not declared Gradle inputs (ADR-0061) |
| Custom lint — six detectors | `:lint` | Yes: a `Double` on a monetary field, a wall-clock read in domain code, and hardcoded strings in feature modules. `:lint`'s own 14 tests were themselves unreachable until `unitTests` existed |
| Architecture guard | `unitTests` | Yes — `enforceNoAndroidPlugins()` has failed the build since issue 1.1 on a pure-Kotlin module applying an Android plugin |
| Screenshot renders | `verifyPaparazziDebug` | Yes, including the finding that the `:app` module needed its own JVM to render at all (ADR-0082) |
| AI evaluation | `aiEval` | Yes — a categorisation regression against the frozen set, caught before merge |
| Migration safety | `unitTests` | Yes: a missing exported schema fixture, which is the assertion that stops every other check in the file passing vacuously |
| OSV dependency scan | CI | **Yes, and the gate was wrong:** it was querying versions nobody had. Fixed in `7dfeda3` |
| Offline smoke | `offlineSmoke` | Yes — and a check inside it that could not fail was found and removed (ADR-0067) |
| Restore drill | `restoreDrill` | It is the release gate; a red drill blocks the promotion, with no override |
| Static analysis | `sonarAnalysis` | **Yes, and the first run was vacuous** — it had silently dropped every Android module, reporting ~293 files against a true ~582 (ADR-0081) |

**Four of those twelve rows record a gate that was broken rather than a defect it
caught.** That is the uncomfortable finding of this project's testing history, and it is
the reason `§4`'s second principle is "a gate must be able to fail" rather than "a gate
must exist". A gate nobody has seen go red is a hypothesis.

---

---

## 5. Test cases

**Type** — U unit · G golden · P property · R repository/migration · V ViewModel ·
C Compose UI · S screenshot · D drift · E AI evaluation · I instrumented · L lint.
**Edge** names the negative, boundary or failure case the row also covers.

| TC | Title | Type | Covers | Steps and expected result | Edge | Priority | Evidence in the tree |
|---|---|---|---|---|---|---|---|
| TC-001 | Onboarding completes and leaves a usable app | C | FR-001, AC-001 | Run the four steps; a profile, a security method and one account exist, and the dashboard opens | Keystore failure leaves no profile row | MUST | `OnboardingFlowTest` |
| TC-002 | Quick setup writes real rows | U, R | FR-002, AC-002 | Enter income, rent, savings; budget and recurring-rule rows exist afterwards | Savings exceeding income is refused | MUST | `QuickSetupPropertyTest` |
| TC-003 | The SMS step is skippable | C | FR-003, AC-003 | Skip it; onboarding completes, no permission is requested, the app is fully usable | Granting then revoking deletes drafts | MUST | `OnboardingConsentTest` |
| TC-004 | Demo mode is isolated and removable | R | FR-004, AC-004 | Enter demo mode, then leave; every demo row is gone and no real row is touched | An interrupted wipe is re-detected | SHOULD | `DemoModeRepositoryTest` |
| TC-005 | The default onboarding path has no blocking I/O | C | FR-005, AC-005 | Walk the default path; every step is reachable without waiting on a network or a disk scan | The three-minute figure is **not** asserted — nothing measures it (`GAP-004`) | SHOULD | `OnboardingFlowTest` |
| TC-006 | The dashboard shows all seven elements | S, V | FR-006, AC-006 | Load a populated profile; net worth, Safe-to-Spend, month-to-date, 14-day obligations, three insights and goal chips are present | An empty profile states what it needs instead of showing zeros | MUST | `DashboardViewModelTest`, `DashboardScreenshotTest` |
| TC-007 | Every dashboard figure routes somewhere | C | FR-007, AC-007 | Tap each figure; the explaining screen opens by a typed route | A route with a missing argument fails to compile, not at runtime | MUST | `CfoNavHostTest` |
| TC-008 | The privacy blur masks everything, everywhere | S | FR-008, AC-008 | Toggle the blur; every amount on every screen is a fixed-width mask and `FLAG_SECURE` is set | It fails **closed** when the stored state cannot be read | MUST | `PrivacyBlurTest`, every `*ScreenshotTest` |
| TC-009 | The dashboard renders with no network | I | FR-009, AC-009 | Airplane mode; the dashboard draws fully from local data | A cached market figure keeps its staleness label | MUST | `OfflineSmokeTest` |
| TC-010 | There is no dashboard edit mode | — | FR-010, AC-010 | Not built; recorded rather than tested (`OQ-007`) | — | SHOULD | Not applicable |
| TC-011 | The widget renders while the app is locked | U, S | FR-011, AC-011 | Lock the app; the widget still shows its last figures from Glance state | It never touches Room, which would throw | SHOULD | `CfoWidgetContentTest` |
| TC-012 | Pull-to-refresh degrades rather than blanks | V | FR-012, AC-012 | Refresh offline; insights recompute and the market figure keeps "as of <date>" | Stale cache is labelled, never silently refreshed | MUST | `DashboardViewModelTest` |
| TC-013 | A transaction round-trips every field | R | FR-013, AC-013 | Save with every field set, reload; all of them return | Null-hostile domain types reject a missing required field | MUST | `TransactionRepositoryTest` |
| TC-014 | A common expense takes three taps | C | FR-014, AC-014 | Amount, suggested category, save | A rejected suggestion still saves in three | MUST | `AddTransactionFabTest`, `AddTransactionFlowTest` |
| TC-015 | A transfer is one record with two legs | R, P | FR-015, AC-015 | Save a transfer, delete one leg; both vanish and both balances return | Source equal to destination is refused | MUST | `TransferTest`, `AccountBalancePropertyTest` |
| TC-016 | Split lines always sum to the parent | P | FR-016, AC-016 | Generate splits over random amounts and line counts; the sum identity holds every time | A three-way split of an indivisible amount loses no paise | MUST | `MoneySplitPropertyTest` |
| TC-017 | Classification runs and a correction sticks | U, E | FR-017, AC-017, FR-060 | Save at a known merchant; a category, a confidence and evidence appear; correct it and the correction is reused | An unknown merchant falls to a lower tier with a lower confidence | MUST | `ClassificationEvalTest`, `CategorySuggestionTest` |
| TC-018 | Recurring detection proposes, never creates | P | FR-018, AC-018 | Two matching transactions; a proposal appears and no rule exists until confirmed | A varying amount reports a range | MUST | `RecurringPropertyTest` |
| TC-019 | Search, filter, group and page | V | FR-019, AC-019 | Over 10,000 rows: search, combine filters, scroll; day groups carry totals | An empty result names the excluding filter | MUST | `TransactionsViewModelTest` |
| TC-020 | Bulk edit is undoable and soft | R | FR-020, AC-020 | Multi-select and delete; rows leave every view, undo restores them, nothing is hard-deleted | The seven-day compactor does not exist (`GAP-006`) | SHOULD | `BulkEditTest` |
| TC-021 | Every transaction records its source | R | FR-021, AC-021 | Create one from each path; `source` is correct in each | The reserved `aa` value is readable and unused | MUST | `AccountAggregatorReadinessTest` |
| TC-022 | A future-dated row is out of actuals and in the forecast | U, R | FR-022, AC-022 | Date a transaction ahead; month-to-date excludes it and the forecast includes it | On its day it counts even if the worker never ran | MUST | `AddTransactionScheduleTest` |
| TC-023 | Camera and gallery both reach the parser | C | FR-023, AC-023 | Capture, then import; both produce text for extraction | A denied camera permission leaves gallery import working | MUST | `ReceiptReviewScreenTest` |
| TC-024 | OCR opens no socket | I | FR-024, AC-024 | Scan in airplane mode; text is recognised | — | MUST | `OfflineSmokeTest` |
| TC-025 | Extraction yields total, date, merchant and GST with confidences | U, E | FR-025, AC-025 | Run the frozen receipt set; the total clears the ≥ 95% floor | A stored GST of zero is distinguished from absent (ADR-0077) | MUST | `ReceiptEvalTest` |
| TC-026 | Review refuses to save without an amount and a date | C | FR-026, AC-026, VAL-010 | Clear the amount; save is blocked and the field is flagged | A low-confidence field is visually flagged but still saveable | MUST | `ReceiptReviewScreenTest` |
| TC-027 | The image is encrypted, linked, and separately deletable | R | FR-027, AC-027 | Save with an image, then delete the image; the transaction survives | An orphaned blob is a known defect (`RISK-009`) | MUST | `AttachmentRepositoryTest` |
| TC-028 | The duplicate guard offers a merge | U | FR-028, AC-028 | A ₹500 manual row today, a ₹502 receipt yesterday; a merge is offered | ±1% and ±1 day are the boundaries, tested on both sides | MUST | `ReceiptDuplicateTest` |
| TC-029 | One budget per category per month | R | FR-029, AC-029, VAL-011 | Create, then create again; the second is refused | Rollover is not built (`GAP-008`) | MUST | `BudgetRepositoryTest` |
| TC-030 | Suggestions are a median with seasonality | G | FR-030, AC-030 | Run against three months of fixture history; the frozen figures reproduce | Under three months, the suggestion is withheld with a reason | MUST | `BudgetGoldenTest` |
| TC-031 | Spent, remaining, pace and projection | G, V | FR-031, AC-031 | Mid-month fixture; all four figures match the frozen expectations | Day 1 and the last day are both tested | MUST | `BudgetGoldenTest`, `BudgetsViewModelTest` |
| TC-032 | Alerts fire once per band per month | U, R | FR-032, AC-032, BR-019 | Cross 80%, then 100%; exactly one alert each, claimed | A worker skipped by Doze makes the alert late, not double | MUST | `BudgetAlertWorkerTest` |
| TC-033 | One review per closed month | R | FR-033, AC-033 | Close a month and run twice; one card exists | A month with no spend says so | SHOULD | `BudgetReviewTest` |
| TC-034 | The emergency fund is always present | R | FR-034, AC-034 | A new profile; the system goal exists and the other seven types are creatable | It cannot be deleted | MUST | `GoalRepositoryTest` |
| TC-035 | Required monthly, with no assumed return | G | FR-035, AC-035 | Target and date; the frozen figure reproduces and no rate is applied | An open-ended goal reports an ETA instead | MUST | `GoalGoldenTest` |
| TC-036 | Feasibility names the gap and three levers | G | FR-036, AC-036 | A goal beyond the surplus; gap and levers match the frozen output | A negative surplus points at the budget, not the goal | MUST | `GoalWaterfallGoldenTest` |
| TC-037 | Evidenced progress follows the transaction | R | FR-037, AC-037, BR-027 | Link a transaction, then delete it; progress rises then falls | Declared progress is stored and shown separately, never summed | MUST | `GoalContributionRepositoryTest` |
| TC-038 | The waterfall splits a short surplus by priority | P | FR-038, AC-038 | Generate competing goals; the split never exceeds the surplus and the shortfall is named | Re-prioritising recomputes deterministically | SHOULD | `GoalWaterfallPropertyTest` |
| TC-039 | All eleven account types | R, C | FR-039, AC-039 | Create one of each; each lands in its section | An unknown type from a newer archive renders as unrecognised | MUST | `AccountRepositoryTest`, `AccountsFlowTest` |
| TC-040 | A card cycle across a month boundary | G, P | FR-040, AC-040 | Statement day 25; cycle, unbilled, utilisation and due date are right | Day 31 in a 30-day month resolves to the last day | MUST | `BillingCycleTest`, `CardGoldenTest` |
| TC-041 | An amortisation schedule is stable and exact | G, P | FR-041, AC-041 | Read twice; identical to the paise, and the payoff date matches the last row | An EMI below the monthly interest reports that the loan never closes | MUST | `LoanGoldenTest`, `LoanEnginePropertyTest` |
| TC-042 | A valuation uses the observed price and its date | U | FR-042, AC-042 | Price a gold holding from cache; the label is the observation date | No price → coverage reported, **never** ₹0 | MUST | `MarketPriceRepositoryTest` |
| TC-043 | Net worth equals assets minus liabilities, daily | P | FR-043, AC-043 | Generate ledgers; the identity holds, and a back-dated entry repairs the series | Two runs on one date update rather than duplicate | MUST | `NetWorthPropertyTest` |
| TC-044 | Reconciliation posts an adjustment | R | FR-044, AC-044 | Enter a differing real balance; an adjustment transaction appears and no stored balance is edited | A zero difference posts nothing | MUST | `AccountReconciliationTest` |
| TC-045 | An archived account keeps history and leaves totals | R | FR-045, AC-045 | Archive it; history reads, active totals drop it | `archived_at` and `deleted_at` are independent | MUST | `AccountRepositoryTest` |
| TC-046 | XIRR is money-weighted and reproducible | G, P | FR-046, AC-046 | Frozen lots; the rate reproduces exactly, including across versions | Same-sign cash flows report that no rate exists | MUST | `InvestmentGoldenTest`, `InvestmentEnginePropertyTest` |
| TC-047 | Allocation cites the rule that fired | G, P | FR-047, AC-047, BR-021 | An over-weight portfolio; the breach names the rule id and version | Partial coverage is reported as coverage, not as zero | MUST | `AllocationGoldenTest`, `AllocationPropertyTest` |
| TC-048 | A vehicle records profile, odometer, service and renewals | R | FR-048, AC-048 | Record each; all persist | A lower odometer reading is refused (VAL-016) | MUST | `VehicleRepositoryTest` |
| TC-049 | Mileage anomaly detection | — | FR-049, AC-049 | Not testable: the fuel log it depends on is not built (`GAP-009`) | — | MUST | Not applicable |
| TC-050 | Monthly cost of ownership, minus fuel | G | FR-050, AC-050 | Service and renewals present; the figure matches the frozen output and does not imply a fuel component | — | SHOULD | `VehicleGoldenTest` |
| TC-051 | The advisor hub lists all five entries | S | FR-051, AC-051 | Open it; score, feed, advisor, simulators and chat are present | A sparse profile still renders | MUST | `AdvisorScreenshotTest`, `AdvisorScreenTest` |
| TC-052 | Every insight card carries its four parts | G | FR-052, AC-052 | Render each insight type; finding, evidence, confidence and at most one action | Two actions would fail the contract test | MUST | `InsightGoldenTest` |
| TC-053 | One verdict, with a stored gate-by-gate trace | G | FR-053, AC-053 | Run the advisor; the verdict and every gate row reproduce from the fixture | A gate with a missing input reports "cannot assess" | MUST | `PurchaseGoldenTest` |
| TC-054 | Chat refuses rather than invents | E, G | FR-054, AC-054 | Ask what no tool can answer; it declines | Measured against the frozen guardrail set | MUST | `ChatGoldenTest`, `GuardrailEvalTest` |
| TC-055 | The disclaimer is on every advisor screen | S | FR-055, AC-055 | Render each; the footer is present | Dark mode and 200% font both keep it visible | MUST | `AdvisorScreenshotTest` |
| TC-056 | Settings lists every group it has | S | FR-056, AC-056 | Open settings; each group renders | The recurring-rules manager is absent (`GAP-010`) | MUST | `SettingsScreenshotTest` |
| TC-057 | The archive round-trips losslessly, field by field | R | FR-057, AC-057 | Export, import into a fresh database, compare; every field returns | A renamed Kotlin property **fails the build**, because the archive format is a contract with files on users' phones | MUST | `ArchiveFormatTest`, `ArchiveRepositoryTest` |
| TC-058 | Erase destroys the key first | U, R | FR-058, AC-058, BR-015 | Run erase; the key goes, then files, then a report of what was unreachable | Biometric failure stops before the key | MUST | `EraseRepositoryTest`, `AndroidSecureEraserTest` |
| TC-059 | A revoke stops the dependent path at once | R | FR-059, AC-059, BR-028 | Revoke SMS and market data; drafts are deleted, the cached price is kept | Both grant and revoke timestamps are on the record | MUST | `ConsentsViewModelTest`, `ArchiveConsentRecordTest` |
| TC-060 | Stage 1 classification clears its accuracy floor | E, D | FR-060, AC-060 | Run the frozen labelled set; accuracy ≥ 92% | The KB and its typed mirror may not disagree | MUST | `ClassificationEvalTest`, `ClassificationKbDriftTest` |
| TC-061 | Stream classification is stable | G, D | FR-061, AC-061 | Frozen history; FIXED / SEMI_FIXED / VARIABLE reproduce | Too little history leaves it unclassified | MUST | `StreamGoldenTest`, `StreamKbDriftTest` |
| TC-062 | Nature classification, and only the override is stored | G, D | FR-062, AC-062 | Classify from account type; an override persists and an inference does not | The understatement is asserted, not hidden (ADR-0016) | MUST | `NatureGoldenTest`, `NatureKbDriftTest` |
| TC-063 | The forecast's bands and crunch days reproduce | G, P | FR-063, AC-063 | Frozen ledger; P10/P50/P90 and every crunch day match | Monotonic identities hold over generated inputs | MUST | `ForecastGoldenTest`, `ForecastPropertyTest` |
| TC-064 | Seasonality uses own history first | G, P | FR-064, AC-064 | Two years of one category; the index reproduces with the lookback divided out | A shared prior is only a fallback | MUST | `SeasonalityGoldenTest`, `SeasonalityPropertyTest` |
| TC-065 | The emergency fund uses a median, not a mean | G, P | FR-065, AC-065, BR-022 | Six months with one outlier; the target follows the median | The three absent multiplier terms are **asserted absent** | MUST | `EmergencyFundGoldenTest`, `EmergencyFundPropertyTest` |
| TC-066 | Investment intelligence cites its rulebook | G, D | FR-066, AC-066 | Run on a fixture portfolio; findings cite rule ids and versions | A drift test guards the mirror | MUST | `AllocationGoldenTest`, `MarketKbDriftTest` |
| TC-067 | Vehicle prediction never invents a price | G, P | FR-067, AC-067 | Frozen odometer trend; date and range reproduce | With no KB price it declines to quote | MUST | `VehicleGoldenTest`, `VehiclePropertyTest` |
| TC-068 | Appliance service, consumables, warranty, running cost | G, D | FR-068, AC-068 | Frozen appliance; all four reproduce | An unknown class uses a labelled generic interval | SHOULD | `ApplianceGoldenTest`, `ApplianceKbDriftTest` |
| TC-069 | The purchase gates run in order | G, P | FR-069, AC-069 | Frozen inputs; the gate sequence and verdict reproduce | An abstaining gate is named in the verdict | MUST | `PurchaseGoldenTest`, `PurchasePropertyTest` |
| TC-070 | The buy-list ladder removes nothing | G, P | FR-070, AC-070 | Score wishes, re-run; order changes, nothing disappears | An abandoned interview keeps its answers | SHOULD | `InterviewGoldenTest`, `InterviewPropertyTest` |
| TC-071 | The score reweights over present signals | G, P | FR-071, AC-071 | A sparse profile; the score reweights and names what it could not read | One signal alone withholds the band | MUST | `HealthGoldenTest`, `HealthPropertyTest` |
| TC-072 | Goal maths: required monthly, ETA, horizon | G, P | FR-072, AC-072 | Frozen targets; all three reproduce | A past target date is refused (VAL-012) | MUST | `GoalGoldenTest`, `GoalPropertyTest` |
| TC-073 | External data degrades to a labelled cache | U | FR-073, AC-073 | No host configured; every priced screen uses cache with its date | No socket is opened at all | MUST | `MarketPriceRepositoryTest` |
| TC-074 | The notification gate holds caps and quiet hours | G, P | FR-074, AC-074 | Several candidates inside quiet hours; none is delivered | A critical crunch alert outranks the cap | MUST | `NotificationGoldenTest`, `NotificationPropertyTest` |
| TC-075 | The feed deduplicates and ranks reproducibly | G, P | FR-075, AC-075 | Duplicate findings; one card, and a stable order | A dismissed insight returns only with a new fingerprint | MUST | `InsightGoldenTest`, `InsightPropertyTest` |
| TC-076 | The guardrail refuses an unverified figure | E, G, P | FR-076, AC-076, BR-011, BR-012 | Feed sentences containing figures no engine produced; each is refused, measured against a frozen set with an absolute threshold | Rounding stops at the rupee; a rendering outside the allowlist is refused | MUST | `GuardrailEvalTest`, `GuardrailGoldenTest`, `GuardrailPropertyTest` |
| TC-077 | Chat passes words, never rows | G, D, E | FR-077, AC-077 | Plan a question; only registry tools run and the model receives rendered words | The registry and its mirror may not drift | MUST | `ChatGoldenTest`, `ChatRegistryDriftTest`, `VerbaliserEvalTest` |
| TC-078 | Signals say what they cannot measure | G, P | FR-078, AC-078 | Short history; "not measurable yet" rather than a score | A measured hit rate accompanies every verdict | MUST | `MarketGoldenTest`, `MarketPropertyTest` |
| TC-079 | The eight stages account for the whole surplus | G, P | FR-079, AC-079, BR-023 | Generate surpluses; the stages' consumption sums to the input | A missing FOO data file refuses to run rather than hardcoding | MUST | `OrderOfOperationsGoldenTest`, `OrderOfOperationsPropertyTest` |
| TC-080 | Simulators share the loan engine's arithmetic | G, P | FR-080, AC-080 | Compare branches; both match the loan screen to the paise | With no loan, the simulator asks for one | MUST | `SimulatorGoldenTest`, `SimulatorPropertyTest` |
| TC-081 | The tax estimate names what it left out | G, D | FR-081, AC-081 | Run both regimes; the exclusions list is part of the output | A missing input excludes that component explicitly | MUST | `TaxGoldenTest`, `TaxKbDriftTest` |
| TC-082 | Cover gaps take the larger reading, and never say surrender | G, D | FR-082, AC-082 | Frozen declarations; the gap is the larger of two readings | No output recommends surrendering a policy | MUST | `ProtectionGoldenTest`, `ProtectionRulebookDriftTest` |
| TC-083 | Safe-to-Spend labels every withheld line | G, P | FR-083, AC-083 | Frozen month; the figure and every withheld line reproduce, buffer included | No declared income states the missing input instead of ₹0 | MUST | `SafeToSpendGoldenTest`, `SafeToSpendPropertyTest` |
| TC-084 | The lock holds, and the lockout doubles | U, V | FR-084, AC-084 | Five wrong PINs; a 30 s lockout that doubles, and no data path opens | The disable/unlock race that once crashed the app is covered (issue 2.8) | MUST | `AppLockViewModelTest`, `AppLockStoreTest` |
| TC-085 | The key is hardware-wrapped and rotatable | U, R | FR-085, AC-085 | Generate, rotate; the database survives and the key is never written unwrapped | Biometric re-enrolment rotates rather than orphaning the data | MUST | `KeystoreMasterKeyTest`, `DatabaseRekeyerTest` |
| TC-086 | Every screen is capture-guarded | S, U | FR-086, AC-086 | Render each screen; the secure flag is set | A new screen without the guard fails the sweep | MUST | `SecureWindowTest`, every `*ScreenshotTest` |
| TC-087 | A backup restores, and fails closed on a wrong passphrase | R | FR-087, AC-087 | Back up, restore; every row returns. Wrong passphrase → nothing written | Restoring into another profile is refused | MUST | `BackupRestoreTest`, `BackupCipherTest` |
| TC-088 | The drill blocks a release when restore breaks | I | FR-088, AC-088 | Run `restoreDrill`; a broken restore goes red | It runs on a device, not on the JVM | MUST | `BackupRestoreDrillTest` |
| TC-089 | Security events are logged and not exported | R | FR-089, AC-089 | Trigger events; rows land in `audit_log` and the archive does not carry them | The table has no `profile_id` to scope by | MUST | `AuditLogRepositoryTest`, `ArchiveFormatTest` |
| TC-090 | Four languages, proved | U, S | FR-090, AC-090 | Render in each locale; every string is translated | A missing translation fails the build | SHOULD | `AppLanguageTest` |
| TC-091 | Household aggregation leaks nothing | R | FR-091, AC-091, BR-006 | Two profiles; an aggregate composes scoped reads | A query without its profile scope fails the build | SHOULD | `ProfileScopingTest`, `HouseholdTest` |
| TC-092 | The business book is a second profile | R, D | FR-092, AC-092 | Use it; no transaction carries a business flag | A drift test holds the shape | SHOULD | `BusinessModeDriftTest` |
| TC-093 | A wiped import batch is verified, not trusted | R | FR-093, AC-093 | Import, then wipe; every created row is gone and the check proves it | An interrupted import leaves no orphans | MUST | `ImportBatchRepositoryTest` |
| TC-094 | Posting does not depend on the worker | U, R | FR-094, AC-094, BR-010 | Skip the worker for a week; the row still counts on its date | A future-dated transfer posts neither leg early | MUST | `ScheduledTransactionWorkerTest` |
| TC-095 | The integrity job detects a drifted balance | R | FR-095, AC-095, BR-007 | Tamper with the cached balance; the job raises an adjustment prompt | It proposes, never applies silently | MUST | `BalanceIntegrityWorkerTest` |
| TC-096 | Cold-start timing | — | NFR-001, AC-096 | Not automated (`GAP-004`); measured by hand when it is measured at all | — | MUST | Not applicable |
| TC-097 | Save latency | — | NFR-002, AC-097 | Not automated (`GAP-004`). The commit path is local and transactional, which is tested; the 100 ms bound is not | — | MUST | Not applicable |
| TC-098 | Recompute over 50k transactions | — | NFR-003, AC-098 | Not automated (`GAP-004`). Work is off the main thread by construction | — | MUST | Not applicable |
| TC-099 | Crash-free sessions | — | NFR-004, AC-099 | Not measurable before launch (`OQ-005`) | — | MUST | Not applicable |
| TC-100 | APK size is under budget | I | NFR-005, AC-100 | Assemble release; the artefact is measured in CI | — | MUST | CI release job |
| TC-101 | No unstructured background work | L | NFR-006, AC-101 | Introduce `GlobalScope`; the build fails | Every job is WorkManager and claim-keyed | MUST | `CfoLintDetectorsTest` |
| TC-102 | No data loss on process death | R | NFR-007, AC-102 | Kill mid-write; the database reopens consistent | WAL plus transactional writes | MUST | `MigrationSafetyTest`, repository tests |
| TC-103 | It runs on API 26 | I | NFR-008, AC-103 | Instrumented run at `minSdk`; core flows work | — | MUST | CI instrumented job |
| TC-104 | Every core flow works offline, on a device | I | NFR-009, AC-104 | Airplane mode enabled by the test; the end-to-end smoke passes | A check that could not fail was removed when found (ADR-0067) | MUST | `OfflineSmokeTest` |
| TC-105 | Dark mode and 200% font do not break a layout | S | NFR-010, AC-105 | Render all 115 baselines in both themes and at 200% | A full TalkBack pass remains manual (`GAP-012`) | MUST | All `*ScreenshotTest` |
| TC-106 | A hardcoded UI string fails the build | L | NFR-011, AC-106 | Add one in `:feature:*`; lint fails | `@Preview` sample data is exempt | MUST | `CfoLintDetectorsTest` |
| TC-107 | A floating-point money declaration fails the build | L | NFR-012, AC-107 | Declare `val totalAmount: Double`; lint fails | Detection is by **name** (ADR-0001), with its word list on record | MUST | `CfoLintDetectorsTest` |
| TC-108 | Coverage floors actually fail | U | NFR-013, AC-108 | Delete a money test; `koverVerify` goes red below 100% on `:core:model` | Proved by raising the bound to an impossible 101% | MUST | `koverVerify` configuration |
| TC-109 | A new static-analysis warning fails the build | L | NFR-014, AC-109 | Introduce one; `unitTests` fails | `:lint`'s own 14 tests are inside `unitTests` | MUST | `CfoLintDetectorsTest`, `CfoHandRolledCryptoDetectorTest` |
| TC-110 | The dependency scan reads shipped versions | U | NFR-015, AC-110 | Run the OSV scan; it queries resolved coordinates | An earlier version queried versions nobody had — fixed | MUST | `test_osv_scan.py` |
| TC-111 | The release build is hardened, read from the DEX | I | NFR-016, AC-111 | Assemble release; the log strip is verified by reading the shipped DEX | Config alone is not accepted as evidence | MUST | `verify_release_log_stripping.py` |
| TC-112 | The restore drill gates the release | I | NFR-017, AC-112 | Run it on an emulator; red blocks promotion | — | MUST | `BackupRestoreDrillTest` |
| TC-113 | A log line naming money fails the build | L | NFR-018, AC-113 | Log an amount; lint fails | Personal data is covered by the same detector | MUST | `CfoLintDetectorsTest` |
| TC-114 | An old insight still renders | R | NFR-019, AC-114 | Read a row written by an earlier engine version; it renders and its version explains it | `evidence_json` is versioned `{"v":1,…}` | MUST | `InsightRepositoryTest` |
| TC-115 | A changed screen fails until re-recorded | S | NFR-020, AC-115 | Change a composable; `verifyPaparazziDebug` fails | Recording is never automatic (ADR-0066) | MUST | All `*ScreenshotTest` |
| TC-116 | No query spans profiles | R | BR-006, FR-091 | Read every DAO query; each is profile-scoped | The test reads the queries rather than trusting review | MUST | `ProfileScopingTest` |
| TC-117 | A typed mirror may not drift from its data row | D | BR-018, FR-060 | Edit a threshold in `ai/`; the drift test fails | The data files are declared Gradle **inputs**, so the gate cannot be skipped | MUST | `RulebookDriftTest` and 28 siblings |
| TC-118 | A migration loses nothing | R | BR-017, FR-093 | Migrate every version from a real fixture; data survives each step | A destructive migration fails review and the test | MUST | `MigrationSafetyTest` |
| TC-119 | Engines import no Android | U | BR-013, NFR-019 | Run the convention-plugin guard; an Android import in `:domain:*` fails | This is also what made the KMP spike possible | MUST | `Arc002GuardTest`, `Arc002Test` |
| TC-120 | The engine registry matches the engines that exist | D | BR-013, FR-075 | Compare the registry with the modules; a new engine must be registered | Reconciled once and now checked (ADR-0076) | MUST | `EngineRegistryDriftTest` |
| TC-121 | The golden harness cannot be vacuous | G | BR-013, FR-063 | Empty a fixture; the harness fails rather than passing trivially, and never rewrites it | This is the audit G-01 lesson applied to goldens | MUST | `GoldenFixtureTest`, `GoldenSnapshotTest` |
| TC-122 | An eval run reports what it measured | E | NFR-019, FR-060 | Run any evaluation; the dataset version is in the report | A floor quoted without its dataset is not evidence | MUST | `EvalDatasetTest`, `EvalReportTest` |
| TC-123 | The DPDP matrix stays aligned with the app | D | FR-059, NFR-015 | Change a consent; the compliance drift test fails | Compliance is a checked document, not a claim | MUST | `DpdpComplianceDriftTest` |
| TC-124 | Hand-rolled crypto fails the build | L | BR-015, FR-085 | Add a cipher construction outside Tink; lint fails | Two exemptions exist and are argued (ADR-0063) | MUST | `Sec003AuditDriftTest`, `CfoHandRolledCryptoDetectorTest` |

---

## 6. Non-functional test approach, per category

| Category | Approach | Status |
|---|---|---|
| Performance | No automated benchmark exists. The architecture keeps work off the main thread and reads from local storage, which is tested; the three numeric bounds in NFR-001…003 are **not measured** | `GAP-004` — the most significant testing gap in this blueprint |
| Security | Six lint detectors, a crypto-audit drift test, an OSV scan over resolved coordinates, a DEX-level log-strip check, and a DPDP matrix drift test | Covered |
| Privacy | `CfoPiiInLogs`, the consent-record tests, and the archive tests that assert what the export does **not** carry | Covered |
| Accessibility | 115 renders in light, dark and 200% font; semantic tokens rather than raw colours | Partial — TalkBack is a manual pass (`GAP-012`) |
| Reliability | Migration safety across all 32 steps, the restore drill on a device, and claim-keyed workers | Covered |
| Offline | An end-to-end smoke with airplane mode turned on by the test | Covered |
| Determinism | Golden files per engine version, property tests for identities, and a harness that refuses to rewrite its own fixtures | Covered |
| AI accuracy | Frozen, versioned datasets with absolute floors: categorisation ≥ 92%, receipts ≥ 95%, and the guardrail's own threshold | Covered, except forecast MAPE (`GAP-003`) |

---

## 7. Requirements with no test

| Requirement | Why | Record |
|---|---|---|
| FR-010 — dashboard edit mode | Not built | `OQ-007` |
| FR-049 — mileage anomaly | Depends on the unbuilt fuel log | `GAP-009` |
| NFR-001, NFR-002, NFR-003 | No performance benchmark exists | `GAP-004` |
| NFR-004 — crash-free rate | Not observable before launch | `OQ-005` |
| Forecast accuracy (MAPE, part of FR-063's claim) | Accuracy tracking is deferred; the forecast itself is tested | `GAP-003` |

Every other `FR` and `NFR` has at least one `TC` above. The count is recomputed in
[10 §4](10-traceability-matrix.md#4-coverage-summary).

## 8. Tests with no requirement

| Test | Justification |
|---|---|
| `Arc002GuardTest`, `Arc002Test` | Architecture enforcement. Traced to BR-013 and NFR-019 rather than to a feature |
| `EngineRegistryDriftTest` | Internal consistency of the engine registry (ADR-0076). Infrastructure, no user-facing requirement expected |
| `GoldenFixtureTest`, `GoldenSnapshotTest` | The test harness testing itself, which is exactly the lesson of a gate that could not fail |
| `EvalDatasetTest`, `EvalReportTest` | The evaluation harness's own correctness |
| `test_osv_scan.py`, `test_release_metadata.py`, `verify_release_metadata.py`, `test_doc_builders.py` | Python tooling tests. Build and release infrastructure |
| `AccountAggregatorApiTest`, `AccountAggregatorReadinessTest` | Guard the **reserved** `aa` source value and the unconfigured client, so an unbuilt integration cannot rot (ADR-0074) |
| `test_install_llm_model.py`, `ModelManifestDriftTest` | Model provisioning and its manifest (ADR-0079) |

None of these is an orphan to be removed. Each is infrastructure whose parent is a
binding rule rather than a feature, which is recorded here instead of being left to look
like an accident.
