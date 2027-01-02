<!--
  Why:  docs/Architecture.md documents which module may depend on which — static structure. Nothing
        documented how execution actually travels: where the process starts, what runs before the
        first pixel, and what calls what once it does. 198 Kotlin files across 33 modules with no
        runtime map means every reader re-derives the same three paths by grep.
  What: FLOW — entry points, the cold-start spine, and one worked path for each of the four shapes
        the codebase repeats (screen, background worker, engine, home-screen widget).
  Result: A reader can follow a real call chain end to end without opening a file, and knows which
        shape any unfamiliar code belongs to.
  Changelog:
    2026-08-14 — Created. Traced against the code at commit 6ffccc5.
    2026-08-17 — Issue 5.5 added §4.5, Shape D: the widget. The first surface that renders outside
        the app's process and must work while the app is locked, which is why it earned a section
        rather than being a fourth screen.
    2026-09-06 — Issue 7.4 added §2.7: goal progress derived from linked movements, and the write
    path that creates the links. Still Shape A.
    2026-09-18 — Issue 8.1 added §2.06: the encrypted backup. Shape A, wrapped around §2.05's export.
        Issue 8.2 added its restore, wrapped around §2.05's import, and the import's profile check.
    2026-09-19 — Issue 9.1 added §2.07: AI-CLS Stage 2 on the dashboard.
    2026-09-19 — Issue 9.2 added §2.08: the 90-day forecast.
    2026-09-19 — Issue 9.3: §2.08 runs AI-SEAS before AI-FCT, over closed-month category history.
    2026-09-20 — Issue 9.4 added §2.09: the health score, assembled from seven repositories.
    2026-09-20 — Issue 9.5 added §2.10: the insight orchestrator — the first read that *writes*.
    2026-10-03 — Issue 13.1: §2.05's export gains `.withHousehold()` and its restore writes the
        household before the profile. Noted rather than given a section because household mode's
        own surface does not exist yet — `HouseholdMode.IS_ENABLED` is false and nothing calls
        `HouseholdAggregation`, so there is no runtime path to trace (ADR-0069).
    2026-10-03 — Issue 13.2: §2.05 also carries the three appliance tables. AI-APP likewise has
        no runtime path — `ApplianceMode.IS_ENABLED` is false and nothing calls the engine, so
        the only flow this issue changed is the backup's (ADR-0070). **Superseded 2026-12-23:** the
        flag is gone and the owned-things register calls AI-APP — §2.37 (ADR-0090).
    2026-10-03 — Issue 13.3 changed **no** call path at all. AI-INS is pure, has no entity and no
        repository, and `ProtectionMode.IS_ENABLED` is false, so nothing reaches it — not even the
        backup, which is what distinguished 13.1 and 13.2. Recorded rather than left blank, so a
        reader does not go looking for the box (ADR-0071).
    2026-10-09 — Issue 13.4: no call path either. AI-TAX is pure, has no entity and no
        repository, and `TaxMode.IS_ENABLED` is false. Three Epic 13 engines now exist that
        nothing reaches — which is what "design-for" means here, and is recorded so the
        absence reads as deliberate rather than missed (ADR-0072). **Superseded 2026-11-29:**
        `TaxMode` is on and the tax screen reaches AI-TAX — §2.34 (ADR-0084).
    2026-10-09 — Issue 13.5 changed no call path either, and built no engine: its AC is "ADR
        only in v1". Worth one line here for what it *found* about an existing path — the
        receipt flow extracts a GST figure, `ReceiptReviewScreen` shows it, and
        `ReceiptRepository.save` drops it, because `transactions` has no tax column (ADR-0073 §4). **Fixed
        2026-10-10 — see the entry below.**
    2026-10-09 — Issue 13.6 is the first Epic 13 issue to change a **surface**: the consents
        dashboard and the settings screen now list a fifth consent, `account_aggregator`, and the
        transaction source label can render "From your bank". Kotlin's exhaustive `when` forced
        all three, which is the correct outcome — a consent the user cannot see is not a consent
        (P-01). Nothing calls `AccountAggregatorApi`: the only implementation refuses (ADR-0074).
    2026-10-10 — Issue 13.7 changed no call path: `:spike:kmp` is a feasibility module nothing
        depends on. Noted because it measured one — **no engine can run on Kotlin/Native today**,
        since all thirty depend on `:core:model` and `Money` uses `BigDecimal` (ADR-0075).
    2026-10-10 — Maintenance: the receipt path now **keeps** the GST figure 13.5 found it dropping.
        One field, threaded through a chain that already existed end to end except for its last
        link (ADR-0077):
            ReceiptScanEngine (reads `gst`/`cgst`/`sgst`)
              → ReceiptReviewUiState.tax                       ← the field that was missing
                → ReceiptReviewViewModel.toDraftOrNull()
                  → TransactionDraft.tax: Money?
                    → TransactionRepository.validated()        ← refuses tax < 0 or tax > |amount|
                      → TransactionEntity.taxMinor
                        → transactions.tax_minor (schema 32, nullable, no default)
                          → CfoArchive (no change needed — it holds the entity, ADR-0023)
        Nothing *reads* the column yet; business mode will.
    2026-10-10 — Maintenance: `import_batches` (ADR-0078). Two changes to the spine, one of them
        not the one that was asked for.

        **The provenance chain**, built end to end and called by nothing yet — AA ingest is still
        stubbed, which is the point of a forward-compatibility table:
            ImportBatchRepository.record()
              → import_batches (schema 33)
            TransactionDraft.importBatchId
              → TransactionRepository.create()
                → ImportBatchDao.existsForAccount()      ← the refusal that stands in for a FK
                  → TransactionEntity.importBatchId
            ImportBatchRepository.batchFor(txnId)
              → ImportBatchDao.forTransaction()          ← §33's question, asked directly

        **The wipe**, which is the change that mattered. Both profile wipes were calling a
        hand-maintained subset of the DAO's deletes:
            DemoModeRepository.exit()      + 5 deletes (chat, 3 × appliance, attachments)
            ArchiveRepository.wipe()       + 11 deletes, so a restore replaces rather than merges
            DemoDao.countRowsFor()         + 5 terms, so it can no longer return 0 for a dirty profile
        Guarded now by `WipeCoverageTest` and `ProfileWipeCallSitesTest` rather than by the comment
        that said it was guarded.
    2026-09-03 — Issue 7.3 added §2.6, the goal waterfall. Still Shape A — a screen — but the first
        read assembled from four repositories, and the first write driven by a gesture, so it is
        traced beside §2.5 rather than folded into it.
-->

# Flow — how execution travels

> **Binding rule:** [`CLAUDE.md` §10](CLAUDE.md). Static structure: [`docs/Architecture.md`](docs/Architecture.md).
> Why any of it is this way: [`DECISIONS.md`](DECISIONS.md). What changed in a given session:
> [`docs/sessions/`](docs/sessions/).
> Companion diagram: [FLOW.drawio](FLOW.drawio).

**How to read this.** `→` is a call. Indentation is nesting. Names are real and greppable; if an
arrow here does not match the code, the code is right and this file is stale — fix it in the same
commit that made it stale.

> `ponytail:` this maps the **spine and four shapes**, not all 198 files. Everything else in the
> app is one of these shapes with different nouns, so a per-file call graph would add pages
> and no understanding, and would be stale within a week. **Ceiling:** issue 5.5 built `:widget`,
> which earned §4.5 by being the first surface that renders outside the app's process and must work
> while it is locked. `:sync:backup` is still a placeholder (issue 8.1's backup is a screen, not a
> worker). `:ml:llm` now holds a real model (ADR-0079), but it is the same shape as `:ml:ocr` — a
> native library behind a port, called from a repository — so it earns a branch in §2.17 rather than
> a section of its own; a fifth section waits for a genuinely different shape.

---

## Entry points

There are exactly three ways into this app. Every stack trace starts at one of them.

| # | Entry point | File | Triggered by |
|---|-------------|------|--------------|
| 1 | `CfoApplication.onCreate()` | `app/.../CfoApplication.kt` | Process start — always first, before any UI |
| 2 | `MainActivity.onCreate()` | `app/.../MainActivity.kt` | Launcher icon, or a notification/widget tap |
| 3 | `<Worker>.doWork()` | `app/.../work/*.kt` | WorkManager, on its own schedule — **the app need not be open** |

Entry point 3 is the one that surprises people: seven workers can run with no Activity alive.

---

## 1 · Cold start — the spine

```
process start
│
├─ CfoApplication.onCreate()                                  app/CfoApplication.kt
│   ├─ @HiltAndroidApp                       builds the object graph (ARC-003)
│   ├─ profileZoneProvider.start()           profile time zone → every Clock read (TIM-001)
│   ├─ smsConsentWatcher.start()             erases drafts when consent is revoked (P-01)
│   ├─ CfoNotifications.createChannels()     before anything can post into them
│   ├─ widgetBlurWatcher.start()            masks the home-screen widget with the app (5.5)
│   └─ schedule() × 7 workers                NetWorthSnapshot · BalanceIntegrity ·
│                                            ScheduledTransaction · SmsScan · BudgetAlert ·
│                                            CardAlert (daily, 6.1) ·
│                                            WidgetRefresh (6-hourly, + one refreshNow now)
│                                            all KEEP, so an existing job survives relaunch
│
└─ MainActivity.onCreate()                                    app/MainActivity.kt
    ├─ enableEdgeToEdge()                    BEFORE super.onCreate + setContent
    ├─ openTarget.request(intent.action)     a notification or widget tap; also from onNewIntent.
    │                                        OpenTarget is a closed list, so no other action navigates.
    │                                        OpenRequestedScreen (inside the lock gate) pushes the
    │                                        screen and clears the request once it has stayed up 1 s
    └─ setContent
        └─ CfoTheme                          design tokens; a screen never themes itself
            └─ Scaffold                      owns the window insets — the only one that does
                └─ AppLockGate { … }         SEC-002
                    │   Wraps the graph, is NOT a destination inside it. No deep link,
                    │   restored back stack or otherwise reaches a screen without passing it.
                    │
                    ├─ RereadStartWhenLocked   onDispose (lock shown, not a config change)
                    │      → MainViewModel.refreshStartDestination()  → null → re-read flags
                    │   (2026-12-09: the graph is rebuilt on every unlock, so it must not reuse
                    │   the cold-start answer — onboarding reappeared after unlock)
                    │
                    └─ MainViewModel.startDestination : StateFlow<CfoRoute?>
                        │   null until the stored onboarding flag is read — the surface stays
                        │   empty rather than guessing, so a returning user never sees the
                        │   welcome screen flash and vanish
                        │
                        └─ AppContent(startDestination, viewModel)
                            ├─ CfoDemoBanner          when a demo profile is loaded (FR-ONB-004)
                            ├─ CfoNavHost(...)        the typed graph — ARC-001
                            └─ CfoAddTransactionFab   hidden on Onboarding + AddTransaction
```

**The lock is load-bearing, not cosmetic.** `CoreModule.provideDatabase` runs
`check(sessionLock.isUnlocked.value)` and *throws* while the lock is closed. Anything that reaches
for the database before unlocking takes the process down — which is why workers check the lock
before they inject (see shape B).

**The gate opens on the session flag, never ahead of it.** `AppLockViewModel.toUiState` reports
`UNLOCKED` only when `sessionLock.isUnlocked` is true. With the lock switched off, `init` calls
`sessionLock.unlock()` in its own coroutine, so the gate stays `CHECKING` (draws nothing) for the
frame between reading the setting and that call:

```
AppLockGate ─ uiState
├─ stored == null                          → LOCKED     (unreadable store fails closed)
├─ sessionLock.isUnlocked                  → UNLOCKED   → content() → ViewModels may inject the DB
├─ !stored.enabled  (session not yet open) → CHECKING   → nothing; init's unlock() follows
└─ else                                    → LOCKED     → LockScreen
                                                          └─ FingerprintFirst(canUseBiometric)
                                                             → BiometricPrompt opens by itself;
                                                               "Use PIN"/cancel → PIN pad, no
                                                               failed attempt (2026-12-09)
```

`canUseBiometric` = a class-3 sensor is enrolled ∧ `AppLockSettings.biometricEnabled`. The flag is
written by `AppLockSetup.apply` (a new lock, in onboarding) and by Settings → App lock →
`SettingsEvent.BiometricToggled → appLockStore.setBiometricEnabled`. Nothing wrote it before
2026-12-09.

Until 2026-11-28 the lock-off branch returned `UNLOCKED` directly and raced `init`; when it won, the
launch crashed in `provideDatabase` (2 of 12 fresh installs on the emulator — session
`2026-11-28-persona-test-run-and-the-launch-race.md`).

> **Known limitation, recorded in [ADR-0003](docs/adr/0003-app-lock-gate-and-deferred-user-auth-key.md).**
> Hilt caches that provider per `@Singleton`, so the check runs on the **first** resolution, not on
> every later access. It proves "no financial data was read before the first unlock" — the property
> that matters on a cold start — but it does not re-assert after an idle re-lock. Closing that gap
> needs the auth-bound Keystore key from SEC-001, which is deferred.

**Navigation** is `CfoNavHost` matching a `CfoRoute` sealed type to a `composable<T> { }`. Feature
modules never call each other; they emit a route and `:app` resolves it (ARC-001).

---

## 2 · Shape A — a screen

Data flows **down** as one immutable `StateFlow`; events flow **up** through one sealed interface
(ARC-004). Budgets, as the worked example:

```
CfoNavHost      composable<CfoRoute.Budgets> { BudgetsScreen() }
│
└─ BudgetsScreen()                             feature/budgets/BudgetsScreen.kt
    ├─ hiltViewModel<BudgetsViewModel>()
    │   └─ init { observeBudgets(); observeSuggestions(); observeAlerts(); observeReview() }
    │       ├─ BudgetRepository.observeBudgets()      data/repository — ARC-005
    │       │   ├─ MonthWindow.current(clock.today())          injected Clock (TIM-001)
    │       │   ├─ onStart → BudgetContinuation.into(month)    copies each newest budget into this month,
    │       │   │                                              IGNORE; suggestions, review too (ADR-0095)
    │       │   ├─ database.budgetDao().observeCategoryBudgets(profileId, month.startIsoDate)
    │       │   └─ engine.status(...)                          → shape C
    │       │       └─ CategoryBudget(category, budgeted, spent, status)
    │       │
    │       └─ BudgetRepository.observeReview()      issue 4.6, §5.5
    │           ├─ reviewedMonth(clock.today())        last CLOSED month, one before .current()
    │           ├─ rawReview(profileId): combine(categories, budgets, actuals, history spend)
    │           │   └─ engine.review(...)                      → shape C
    │           │       └─ BudgetReview(totals, categories, provenance)?
    │           └─ .combine(budgetReviewDao().observeForMonth(...)) { review, claimed ->
    │                  if claimed != null → null }            once-per-month claim folded in
    │           ⇣
    │       _uiState.update { … }  →  uiState: StateFlow<BudgetsUiState>
    │
    └─ collectAsStateWithLifecycle()  →  recomposition
        ├─ BudgetAlertBanner(uiState)
        ├─ BudgetReviewSection(uiState, onEvent)          issue 4.6
        │    ⇡  onEvent(BudgetsEvent.AcceptReviewProposal) / DismissReview
        │    └─ BudgetsViewModel.onEvent(event)
        │        ├─ acceptReviewProposal() → repository.acceptReviewProposal(categoryId)
        │        │   └─ write(...) targeting MonthWindow.current — the month ahead, not reviewed
        │        └─ dismissReview() → repository.dismissReview()
        │            └─ budgetReviewDao().insertIfNew(...)     OnConflictStrategy.IGNORE
        │                └─ UNIQUE(profile_id, month_start_iso_date)
        │                    → observeReview() re-emits null next tick (Room invalidation)
        └─ BudgetCard(budget, band, onEvent)
             ⇡  onEvent(BudgetsEvent.Save)
             └─ BudgetsViewModel.onEvent(event)
                 └─ save() → repository.setBudget(categoryId, amount, rollover)
                     └─ database.budgetDao().upsert(...)
                         └─ Room invalidates → the Flow above re-emits → UI updates
```

**The loop closes through the database, never by hand.** A write does not push new state into the
`UiState`; it writes a row, Room invalidates the query, the `Flow` re-emits. There is exactly one
path by which the screen learns anything.

**The ViewModel computes no money** (P-03). Every figure on that screen arrived from an engine.

**Issue 5.1 reuses this identically, no new shape.** `DashboardViewModel` reads the same
`BudgetRepository.observeBudgets()` shown above — a second consumer of the exact mechanism, not a
new one — plus two new `TransactionRepository` reads that are plain repository sums, not engine
calls, so neither belongs in Shape C: `observeMonthCashFlow()` (one `CASE WHEN` SQL statement, no
`combine()` — an earlier version combined two `observeDayTotals` calls and hit
`kotlinx-coroutines-test`'s "different schedulers" error when two Room query flows met inside
`combine` under `UnconfinedTestDispatcher`; one query sidesteps it) and `observeRecent(limit)` (a
count-bounded `LIMIT` query, not the time-windowed `observeRecent` issue 3.6 removed — the full
ledger stays reachable through `observeFiltered`).

**The dashboard does *not* call `observeAlerts()`** — the one place its budget path differs from the
budgets screen's:

```
DashboardViewModel.observeBudgetStatus()                 ONE collector, not two
└─ BudgetRepository.observeBudgets()                     the combine() above, subscribed once
    └─ rows.mapNotNull(budgetRepository::alertFor)       synchronous, same engine.alert call
        └─ _uiState.update { copy(budgets, budgetAlerts) }   both figures, one emission, one catch
                                                             (4.7: an undecidable band is simply
                                                              absent here; only a failed *status*
                                                              reaches that catch)
```

`observeAlerts()` is literally `observeBudgets().map { mapNotNull(::alertFor) }`, so calling it
beside `observeBudgets()` opened that three-query `combine()` a second time for data the first
subscription already had — and let one read failure show two different faces (a banner from one
collector, a silently-emptied line from the other). `alertFor` is the same engine call reached
without the second subscription. `:feature:budgets` still calls `observeAlerts()` and is unchanged.

### 2.0 · The privacy blur — one flag, every amount (issue 5.3)

Not a screen: a value that travels **down the whole tree** and is read at the two places money is
rendered. The only path in the app shaped this way, and deliberately so.

```
MainViewModel.isPrivacyBlurred : StateFlow<Boolean>
└─ SettingsStore.observe()                    Proto DataStore — privacy_blur_enabled
    │   (read failure → false: the blur is a display preference, not a security
    │    boundary. The boundary is AppLockGate/SessionLock, which fails CLOSED.)
    ⇣
MainActivity.AppContent
├─ (the capture guard used to hang here, armed only while the blur was on — issue 11.2 made it
│   always-on and moved it to onCreate; see §2.21. The blur now masks text and nothing else.)
├─ headerAction = { CfoPrivacyBlurToggle(blurred, onToggle) }   null on Onboarding / AddTransaction
│   ⇡  onToggle → MainViewModel.setPrivacyBlur(enabled)
│       └─ SettingsStore.setPrivacyBlurEnabled()   persists, then re-emits above
├─ (2026-12-11) the same flag's second door, in Settings:
│   HideAmountsSection switch → AppearanceEvent.HideAmountsChanged(enabled)
│       └─ AppearanceActions → SettingsStore.setPrivacyBlurEnabled()   same write as the eye
│   SettingsStore.observe() → AppearanceActions.onStored → appearance.hideAmounts → the switch
└─ CompositionLocalProvider(LocalPrivacyBlur provides isBlurred,
                            LocalHeaderAction provides headerAction) {
       CfoNavHost(...)                        every destination, existing or added later
         └─ CfoScreenHeader / CfoTopBar      render LocalHeaderAction at the trailing edge
                                              (CfoTopBar only when the screen passes no action)
   }
   (UI audit 2026-12-03: the toggle used to float over the graph at top-end; scrolled content
    slid under it. In the header it scrolls away with the title.)
        ⇣  read at exactly two places, in :core:designsystem
        ├─ CfoAmountText(amount)              14 call sites — the component path
        └─ maskedAmount(amount)               ~24 call sites — the `stringResource("%1$s of %2$s")` path
             └─ maskOf(amount) → "-₹•••••••"  FIXED width, sign kept, no digits
```

**Why a `CompositionLocal` and not a parameter.** The alternative is a `Boolean` threaded through
forty call signatures, and the one screen somebody forgets is the one still showing a balance in a
meeting. A local cannot be forgotten.

**Why two read points and not one.** Amounts reach the screen two ways — a composable, and a
formatted string dropped into a `stringResource` placeholder, because a sentence cannot contain a
composable. `DashboardPrivacyBlurTest` sweeps every rendered string for `₹`-plus-digit, so a future
screen that reaches for `MoneyFormatter.format` in a composable fails the build on the dashboard.

**The currency travels the same way (ADR-0093).** One value per profile, chosen at setup:

```
OnboardingEvent.CurrencyChanged → completeOnboarding → SettingsStore (currency_code)
SettingsSnapshot.displayCurrency            INR while the demo is on, else the profile's
├─ MainViewModel.currency → MainActivity: LocalCurrency provides …     around the graph AND the Undo message
│     └─ maskedAmount / CfoAmountText / CfoAmountField → MoneyFormatter.format(amount, currency)
├─ DemoModeRepository.activeCurrency → budgets, forecast, order of operations, vehicles, owned, chat
│     └─ rules.forCurrency(…)               rupee reference amounts apply to rupees only
├─ alert and insight workers → notifier.notify(…, currency) → GuardrailEvidence(currency = …)
└─ WidgetRefreshWorker → CfoWidget.writeFigures(…, currency)           stored beside the figures
ArchiveRepository.import → restoreFrom: SettingsStore.setCurrencyCode(restored profile's)
                         → SettingsStore.setEmergencyCover(archive.emergencyCover)   absent → unchanged (ADR-0094)
```

During onboarding nothing is stored yet, so `OnboardingScreen` provides the currency being chosen.

**The worker reads the same flag, separately**, because it has no composition:

```
BudgetAlertWorker.doWork()
└─ settingsStore.observe().first()            once per batch, not per alert
    └─ notifier.notify(alert, blurAmounts)
        └─ compose(alert, blurAmounts)        blurred → category + band, NO digits at all
                                              (a lock-screen notification renders without the
                                               app lock — the most exposed surface there is)
```

### 2.05 · Export and import — the only path that can destroy everything (issue 5.4)

Two directions, and the ordering in the second is the whole safety of the feature.

```
EXPORT
DashboardEvent.ExportRequested
└─ ArchiveRepository.export()                        data/repository — ARC-005
    ├─ activeProfileId.first()                       the demo exports itself, never the real profile
    └─ archiveDao().<35 reads>                       SELECT *, tombstones INCLUDED, ORDER BY id
        ├─ .withHousehold(dao, profileId)            household scoped THROUGH profile.household_id
        │                                            — it has no profile_id (13.1, ADR-0069)
        │   + appliances · applianceServices · applianceConsumables   (13.2, schema 31)
        ├─ .withSettings(record, profileId)          consents (never imported) · emergencyCover (null in the demo)
        └─ Json.encodeToString(CfoArchive(...))      entities ARE the format (ADR-0023)
    ⇣  ArchiveUiState.ReadyToWrite(json)
ArchiveHost (STATEFUL half — owns the Uri)
└─ CreateDocument("application/json") → context.writeText(uri, json)
    ⇡ DashboardEvent.ExportWritten(written)  →  Exported | Failed("archive.writeFailed")

IMPORT
ArchiveHost └─ OpenDocument(["application/json"]) → context.readText(uri)
    ⇡ DashboardEvent.ImportPicked(json)
        └─ ArchiveUiState.PendingImport(json)        NOTHING TOUCHED YET
            └─ AlertDialog "Replace everything on this device?"
                ├─ ImportCancelled → Idle            costs nothing
                └─ ImportConfirmed
                    └─ ArchiveRepository.import(json)
                        ├─ decode(json, profileId)   PARSE + schemaVersion + profile CHECK **FIRST**
                        │   └─ Err → Validation(field), database untouched
                        └─ database.withTransaction {
                               wipe(profileId)       reuses DemoDao's 14 deletes, FK order
                               restore(archive)      archiveDao inserts, REPLACE
                                 household FIRST     the profile points at it; NOT in wipe(),
                                                     being the one row above the profile (13.1)
                                 restoreAppliances() the three 13.2 tables, after the accounts
                           }
                        └─ restoreFrom(archive)      currency, then the emergency-fund choice (settings store)
    ⇣  ArchiveUiState.Imported(rows, exportedAt)
```

**Three orderings carry the risk, and each is asserted.**

*Parse before delete.* `decode` runs outside the transaction. The failure this prevents is a wipe
followed by a parse error, which would be unrecoverable — `ArchiveRepositoryTest` asserts the row
count is unchanged after a refusal.

*Pick is not import.* `ImportPicked` only opens the dialog. `DashboardArchiveTest` asserts the
repository was never called, because wiring those together would look identical on screen until
someone's data was gone.

*One transaction.* Wipe and restore commit together or not at all.

**The Uri never leaves `ArchiveHost`.** The launchers need an `ActivityResultRegistryOwner`, so they
live in the stateful half; the body gets a plain lambda and the ViewModel deals in text. Putting them
in the stateless body broke every Paparazzi baseline at once, which is how the constraint was found.

### 2.06 · The encrypted backup and its restore (issues 8.1, 8.2)

Shape A again, from the settings screen. It reuses §2.05's export verbatim and adds two gates and a
cipher around it; the database is never read a second way.

```
SettingsEvent.CreateBackup
└─ BackupActions.createBackup()                       canCreateBackup re-checked, never trusted
    ├─ passphrase = passphraseText.toCharArray()
    ├─ BackupUiState(status = Sealing)               BOTH FIELDS CLEARED in the same update
    └─ BackupRepository.create(passphrase)            data/repository — ARC-005
        ├─ consents.observe(CLOUD_BACKUP).first()    P-01 gate **FIRST**; unreadable = refused
        │   └─ not granted → Validation("backup.consent")   archive never read
        ├─ ArchiveRepository.export()                exactly §2.05's export
        ├─ withContext(dispatchers.default)
        │   └─ BackupCipher.seal(bytes, passphrase)  core/crypto — SEC-003, SEC-005
        │       ├─ salt ← SecureRandom (16 B)
        │       ├─ BackupKdf.derive → Argon2id        BouncyCastle, the ONLY call into it (ADR-0039)
        │       └─ AesGcmJce(key).encrypt(pt, aad = header)   Tink draws the nonce; key zeroed after
        ├─ plaintext.fill(0)
        ├─ audit.record(BACKUP_CREATED)              best-effort; never undoes a backup
        └─ finally: passphrase.fill('\u0000')        every path, success or refusal
    ⇣  BackupStatus.ReadyToWrite(bytes)
BackupFileHost (STATEFUL half — owns the Uri)
└─ CreateDocument("application/octet-stream") → context.writeBytes(uri, bytes)   "wt" truncates
    ⇡ SettingsEvent.BackupWritten(written)  →  Written | Failed("backup.writeFailed")

REVOCATION
ConsentToggled(CLOUD_BACKUP, false) → observeConsents → ReadyToWrite dropped to Idle
```

**The file:** `"CFOB" | v1 | memoryKib | iterations | parallelism | saltLen | salt` (31 bytes, the
GCM associated data) then Tink's `nonce | ciphertext | tag`.

**Restore (issue 8.2)** — every refusal lands before the transaction opens:

```
BackupFileHost └─ OpenDocument(["*/*"]) → context.readBytes(uri)
    ⇡ SettingsEvent.RestoreFilePicked(bytes)  →  RestoreStatus.Picked(bytes)      NOTHING TOUCHED
        └─ RestorePassphraseChanged … ConfirmRestore   ("Replace everything with this backup")
            └─ BackupActions.confirmRestore()          passphrase cleared from state
                └─ BackupRepository.restore(bytes, passphrase)    NO consent (data comes IN)
                    ├─ BackupCipher.open               format + KDF bounds → GCM tag
                    │   └─ Err → Crypto("backup.open") | Validation("backup.*")   passphrase zeroed
                    ├─ ArchiveRepository.import(json)  §2.05's import:
                    │   ├─ decode(json, activeProfile) parse · schemaVersion · **profile**   FIRST
                    │   └─ withTransaction { wipe; restore }
                    └─ audit.record(BACKUP_RESTORED)   only on Ok
    ⇣  Restored(rows)  |  Picked(bytes, failure)  — a wrong passphrase keeps the file for a retry
```

### 2.07 · What recurs — AI-CLS Stage 2 (issue 9.1)

Shape A. The ledger read is §4.3's split-aware one. The engine only scores.

```
DashboardViewModel.observeStreams()
└─ StreamRepository.observeStreams()                 data/repository — ARC-005
    ├─ window = the 6 closed months before today     MonthWindow (TIM-001)
    └─ combine(
         transactionDao().observeNatureCandidates()  one row per unsplit txn / live split line
         recurringRuleDao().observeForProfile()      confirmed, live, outflow → Obligations.of()
       ) { rows, rules ->
         streams = expense rows (amount < 0) grouped by:
                   a confirmed bill's own payments → "recurring:<merchant>" (FIXED, CLS-STR-002)
                   else category id ("uncategorised" if none); a rule-named category → obligation
                   priorKey = "<profile>:category:<key>" → key, else null
         StreamEngine.classify(StreamInput)          domain/engines/stream — pure, exact BigDecimal
           └─ per stream: pin → obligation → cold start (n < 2: prior) → §8.2 score
       }
    ⇣  Result<StreamProfile>  →  uiState.streamProfile  →  StreamLoadSection
       "Fixed · Semi-fixed · Flexible", estimate note, "Rules: CLS-STR-… CLS-CAT-…"   (masked when blurred)
```

### 2.08 · The next 90 days — AI-FCT (issue 9.2)

Shape A. The one read that joins four repositories' worth of sources — and it takes balances and
streams from their own repositories rather than re-deriving them (ADR-0007, ADR-0043).

```
DashboardViewModel.observeForecast()
└─ ForecastRepository.observeForecast()              data/repository — ARC-005
    ├─ today = clock.today(); seed = today.toEpochDay()                  (TIM-001, P-08)
    └─ combine(
         AccountRepository.observeAccounts()          opening = Σ live bank + cash balances
         StreamRepository.observeStreams()            §2.07 — FIXED streams → monthly commitments
         recurringRuleDao().observeForProfile()       confirmed rules → commitments; Obligations.of
         categoryDao().observeForProfile()            names for FIXED streams / one-offs
         transactionDao().observeFirstBookedIsoDate() where "unknown" ends
         transactionDao().observeNatureCandidates(today−90 … today+90)
           ├─ ≤ today: liquid outflows − liquid↔liquid transfers − bills' own payments → everyday rows
           └─ > today: liquid rows → one-offs (future-dated)
         transactionDao().observeMonthlyCategorySpend(36 closed months)       (issue 9.3)
       ) → forecastOf()
          ├─ SeasonalityEngine.index(SeasonalityInput)  domain/engines/seasonality — pure (AI-SEAS)
          │    history → index per category/month (own first, else calendar; shrunk by k)
          │    everyday rows by category → factor per month, lookback's season divided out
          └─ ForecastEngine.forecast(ForecastInput + seasonality)   domain/engines/forecast — pure
               ├─ project commitments by cadence from their anchors
               ├─ SpendModel.fit: trimmed mean × weekend ratio × pay-cycle ratio; residuals
               ├─ seasonal(d) = predicted(d) × (factor − 1)                   (AI-FCT 1.1)
               └─ Bands.simulate: 500 seeded paths → P10/P50/P90; crunch = P50 < buffer
    ⇣  Result<CashFlowForecast> → uiState.forecast → ForecastSection → ComponentsLine, SeasonalLines
                                                                        (masked when blurred)
```

### 2.09 · Financial health — AI-FHS (issue 9.4)

Shape A, and the **widest read in the app**: seven repositories, no DAO. Each source is the one the
screen beside it uses, so the score cannot disagree with the card it summarises (ADR-0007, ADR-0045).

```
DashboardViewModel.observeHealthScore()
└─ HealthScoreRepository.observeHealthScore()        data/repository — ARC-005
    └─ combine(
         EmergencyFundRepository.observeEmergencyFund()   runway bps + personal M      (§10)
         TransactionRepository.observeMonthlyLedger(3)    income, needs/wants/liabilities → saved
         StreamRepository.observeStreams()                §2.07 — FIXED streams = fixed obligations
         LoanRepository.observeNextInstalments()          each loan's EMI
         TransactionRepository.observeCategories()        LIABILITY ids — drop an EMI counted twice
         CreditCardRepository.observeCardStatuses()       statement balance / limit
         BudgetRepository.observeBudgets()                set, and not overspent
         GoalRepository.observeGoals()                    with a target, on track or funded
       ) → HealthSignals.* → HealthScoreEngine.score()    domain/engines/healthscore — pure
            ├─ each signal on its line between two rulebook anchors
            ├─ pillar = mean of its signals; pillars with no signal are "—" and re-weighted
            └─ total, band, apportioned contributions, the biggest lever
    ⇣  Result<HealthScore> → uiState.health → HealthSection
```

### 2.10 · What needs attention — AI-ORCH (issue 9.5)

**A new shape: a read that writes.** Every other pipeline here computes on demand; this one runs the
engines, persists what it finds, and the screen reads rows (AI-ARC-005). That is what makes a
dismissal outlive a recomputation.

```
InsightRefreshWorker (daily, §7.2 day_rollover)   ┐
DashboardViewModel.init                           ┘→ InsightRepository.refresh()
└─ read once, in §7.2's order (AI-ARC-001):       data/repository — ARC-005
     ForecastRepository §2.08 · HealthScoreRepository §2.09 · EmergencyFundRepository ·
     BudgetRepository · GoalRepository
   → InsightSignals.*  → InsightEngine.insights()   domain/engines/insight — pure (AI-ORCH)
        ├─ one card per signal worth one; severity is the type's
        ├─ fingerprint = type|subject|period                    (RULE-INS-DEDUP)
        └─ order: severity, amount desc, fingerprint            (RULE-INS-RANK)
   → per card: insightDao().find(fingerprint) → upsert, keeping the id, the user's verdict
     and its suppression; then deleteStale(keep = the fingerprints just raised)

DashboardViewModel.observeInsights()
└─ InsightRepository.observeDashboard()
    └─ insightDao().observeFeed(profile, today)   the suppression is IN the query
  ⇣ uiState.insights → InsightFeedSection → DashboardEvent.InsightDismissed / InsightSnoozed
                                          → setStatus(status, suppressed_until = today + 7)
```

### 2.11 · Whether to interrupt — AI-NTF (issue 9.6)

**One gate, asked before anything is claimed.** Every worker that posts asks the same repository,
over one log, so there is one ration between them (NTF-001). The claim comes *after* the gate: a
claim is permanent and a hold is not.

```
BudgetAlertWorker · CardAlertWorker · InsightRefreshWorker (after refresh, §7.2 stage 6)
└─ pending alerts / the ACTIVE feed filtered by InsightNotifications.kindFor
   → NotificationCandidate(key, kind)          keys: budget:<id>:<band>:<yyyy-MM> ·
                                                     card:<acct>:<kind>:<cycle> · insight:<…>
   → NotificationRepository.decide(candidates)            data/repository — ARC-005
       ├─ notificationLogDao().sentSince(profile, 0) → SentNotification (local, clock.zone())
       ├─ NotificationPolicyEngine.decide()               domain/engines/notification — pure
       │    already sent → ALREADY_SENT
       │    22:00 ≤ now < 08:00, not critical → WAIT_FOR_QUIET_HOURS   (RULE-NTF-QUIET)
       │    today ≥ 2 or 7 days ≥ 8, not critical → FOLD_INTO_DIGEST   (RULE-NTF-BUDGET)
       │    else → DELIVER
       └─ upsert one notification_log row per key (DELIVER stamps sent_at) — before posting
   → for each DELIVER only: markNotified (budget/card) → *Notifier.notify(…, blurAmounts)
        → NumericGuardrail.verify → NotificationCompat on kind.channelId
  held / folded: nothing claimed — offered again on the next daily run; still in the feed/banner
```

### 2.12 · Whether a figure may be said at all — AI-GRD (issue 9.7)

**The last gate before any text with a number in it reaches a person.** It decides; it never
rewrites. Today three notifiers ask it; from epic 10 the chat layer asks it too, and the ladder is
what turns "that number is not backed by anything" into another attempt instead of a fabrication.

```
BudgetAlertNotifier · CardAlertNotifier · InsightNotifier   (:app, after NotificationRepository §2.11)
└─ compose title + body from engine fields only (P-03; MoneyFormatter / DateFormatter)
   → GuardrailEngine.verify(GuardrailInput(text, GuardrailEvidence(amounts, percents,
         percentsBps, counts, quantities, dates, names), attemptsMade))
       ├─ strike out names (spaces, so offsets survive)      domain/engines/guardrail — pure
       ├─ extract  rupees → paise → percentages → dates → any remaining number
       ├─ resolve each against the allowed renderings        (RULE-GRD-TRANSFORMS)
       └─ Pass | Regenerate(spans, attemptsLeft) | Refuse     (RULE-GRD-LADDER)
   → Pass: NotificationManagerCompat.notify(...)   · anything else: nothing is posted, nothing logged
```

### 2.13 · Can I afford this? — AI-PA (issue 10.1)

**The one screen that asks every engine at once.** Seven gates, one consistent read, and the card is
written to the database before it is shown — so what the user sees and what the history keeps are
the same card (§13.2).

```
DashboardScreen "Can I afford this?" → CfoRoute.PurchaseAdvisor → AdvisorScreen
└─ AdvisorViewModel: rupees typed → paise (MNY-001), nothing else computed
   → PurchaseAdvisorRepository.advise(PurchaseRequest)            data/repository — ARC-005
       ├─ one read of every source (AI-ARC-001):
       │    EmergencyFundRepository (liquid · target · essentials · needs, alone, for the EMI gate) · SafeToSpendRepository ·
       │    ForecastRepository §2.08 · ledger + streams + instalments → HealthSignals
       │    (typicalIncome, else Safe to spend's income, else unknown; fixedPayments, rent once — ADR-0098) ·
       │    GoalRepository (monthly contributions) · BudgetRepository (category remaining)
       ├─ PurchaseAdvisorEngine.advise()                    domain/engines/purchase — pure (AI-PA)
       │    affordability → cash flow → obligations → goals → budget → opportunity → timing
       │    verdict = worst of them, softened one step for urgency      (RULE-PA-GATES)
       └─ purchase_trace + purchase_trace_gate, in one transaction      (§13.2, AI-ARC-006)
   ⇣ uiState.card → verdict banner · gate table with figures · impact strip · alternatives ·
                    "From AI-PA v1.1 · <rules>"
AdvisorEvent.OpenKept(id) → find(id) → rebuilt from its rows, gates and citations included
```

### 2.14 · A wish, not a purchase — AI-PA-INT (issue 10.2)

**The list that asks before it agrees.** Adding is two fields; the questions arrive one at a time,
only while the band has one left; and a wish is never removed except by the user's tap.

```
AdvisorScreen → BuyListSection
├─ AddWish → BuyListRepository.add(name, price)            wishlist_item, parked at 50
├─ AnswerWish(item, answer)
│   → BuyListRepository.answer()                            data/repository — ARC-005
│       ├─ replace that question's row            interview_answer, unique (profile,item,question)
│       ├─ PurchaseInterviewEngine.assess()       domain/engines/purchase — pure (AI-PA-INT)
│       │     band = price ÷ income in bps              (RULE-PAI-LADDER)
│       │     ask = first N of the bank, minus answered
│       │     score = 50 + the counted deltas           (RULE-PAI-SCORE)
│       └─ want_score + last_interviewed_at written back
├─ AdviseWish(item) → BuyListRepository.advise() → PurchaseAdvisorRepository §2.13 (card kept)
└─ MoveWish(item, REMOVED | BOUGHT) → a status change, never a delete
  ⇣ each wish: score · band · the next question · the answers behind a removal suggestion
```

### 2.15 · What if I paid it off — AI-SIM (issue 10.3)

**Two questions, both answered as comparisons.** The screen writes nothing and pays nothing: a
simulation is arithmetic (P-07), so `SimulatorRepository` has no write methods at all.

```
DashboardScreen → "What if?" → SimulatorsScreen
├─ SimulatePrepay(loan, lump sum, expected return %, tax %)
│   → SimulatorsViewModel          rupees → paise, percent → bps, nothing else
│   → SimulatorRepository.prepayVsInvest()               data/repository — ARC-005
│       ├─ instalments[accountId].openingBalance          what is owed before the next EMI
│       ├─ loans.find(accountId).annualRateBps            the loan's own rate (FLT-004)
│       └─ PrepayVsInvestSimulator.simulate()     domain/engines/simulator — pure (AI-SIM)
│             baseline  = amortise(outstanding)           Money.percentOf(bps, over 12) — shared
│             prepaid   = amortise(outstanding − lump)    interest saved, months saved
│             invest    = futureValue(lump) over baseline.months, less tax
│             verdict   = PREPAY_AHEAD | INVEST_AHEAD | LEVEL    (RULE-PREPAY-VS-INVEST)
│             breakeven = bisect the return, 40 fixed steps      (P-08)
└─ SimulatePayoff(spare per month)
    → SimulatorRepository.payoff()
        ├─ observeDebts() = loans (rate from the loan) + cards (APR from its terms)
        │      a card with no APR, statement or minimum is left out, never guessed (P-03)
        └─ DebtPayoffSimulator.simulate()          both plans over the same money
              each month: interest on all → minimums on all → the spare on one target
              a cleared debt's minimum rolls into the next            (RULE-PAYOFF-ORDER)
              avalanche = dearest rate first · snowball = smallest balance first
  ⇣ both figures, the gap between them, the breakeven or clearing order, and the engine that said so
```

### 2.16 · What the car will cost, and when — AI-VEH (issue 10.4)

**Two numbers the household already has, turned into a date and a price.** The prediction is
recomputed on every read, because it depends on today; what is stored is the history it is made of.

```
DashboardScreen → "Your vehicles" → VehiclesScreen
├─ AddVehicle(label, class)        → vehicle                     class selects every KB interval
├─ LogOdometer(day, km)            → vehicle_odometer            one row per day (unique index)
├─ LogService(day, km, cost)       → vehicle_service             the clock AND the price evidence
├─ SetRenewal(item, day, cost?)    → vehicle_renewal             one row per item per vehicle
├─ EditVehicle → SaveVehicle       → updateVehicle(id, label, class)   findVehicle → upsert; NotFound if removed
├─ EditRecord → Log*(…replacingId) → same id upserted (REPLACE)  a correction, not a second row
├─ RemoveRecord(record)            → softDeleteOdometer | softDeleteService   DB-002; asks first
├─ Remove(vehicle)                 → softDeleteVehicle           ⋮ menu, asks first
└─ observeVehicles()               → VehicleRepository — ARC-005
      VehicleRows.records()        → VehicleEntry.records, id'd history newest first (the screen's edit list)
      combine(vehicles, odometer, services, renewals)
      → VehicleEngine.predict()    domain/engines/vehicle — pure (AI-VEH)
            kmPerMonth = median pairwise slope, 12-month window       (VEH-PREDICT)
            due        = min(lastService + interval_months,
                             latestReading + (dueOdo − km) ÷ rate)    (VEH-KB.service)
            cost       = KB range × median(paid ÷ midpoint), clamped  (VEH-PREDICT)
            alerts     = 30 days or 500 km · renewals at 30 and 7     (VEH-ALERTS)
  ⇣ the date and which limit set it · the range and whose prices · the alerts · the engine and rows

ForecastRepository.observeForecast()                             §2.9's horizon
├─ + vehicles.observePredictedOutflows()
│     → ScheduledItem(source = VEHICLE_PREDICTION)               a prediction, not a commitment
└─ + owned.observePredictedOutflows()                            §2.37 (ADR-0090)
      → ScheduledItem(source = OWNED_PREDICTION)
  ⇣ a service everyone knew was coming now shows as the crunch day it may cause
```

### 2.17 · Asking a question — AI-CHAT (issue 10.5)

**The model never chooses a number.** It is handed what the tools returned and asked for words, and
those words are checked against the same figures before anyone reads them.

```
DashboardScreen → "Ask your CFO" → ChatScreen
└─ Ask(text) | AskChip(intent)                          a chip sends the words a person would type
   → ChatRepository.ask()                               data/repository — ARC-005
     ├─ ChatEngine.plan()                domain/engines/chat — pure (AI-CHAT)
     │     out-of-scope keywords FIRST → refuse, read nothing        (CHT-002)
     │     else best keyword match → <= max_tools_per_turn calls     (CHT-ROUTE)
     │       AFFORD, EMERGENCY_FUND, SUBSCRIPTIONS, PAYDAY, CALCULATE are exclusive: only their own tool runs
     │       the last four yield when one of their yields_to intents matched too (AFFORD, DEBT, …)
     │       PurchaseQuestion reads item + price (paise); no price → NEEDS_PRICE, read nothing
     │       CalculatorQuestion reads the kind, amount, rate and time for `calculate` (ADR-0099)
     ├─ ChatToolExecutor.run(call)       the complete list of what chat may see (§19.2)
     │     get_balance → AI-STS · query_spend → AI-STS's SPENT line
     │     get_forecast → AI-FCT (the window too, because the sentence says it)
     │     get_goals → AI-GOAL · get_health_score → AI-FHS (the scale too, same reason)
     │     review_buylist → AI-PA-INT · get_vehicle_status → AI-VEH
     │     purchase_check → PurchaseAdvisorRepository.advise() (AI-PA; the card is kept) + ToolVerdict
     │     get_emergency_fund, get_subscriptions → EmergencyFundRepository · get_payday → PaydayRepository
     │       no bill confirmed → BillRepository.observeUnconfirmedCount(), so the reply says what waits
     │     calculate → ChatCalculator → CalculatorEngine.open() → compute()   AI-CALC, reads no user data
     │     get_budget_status → BudgetRepository · simulate → SimulatorRepository.observeOverview()
     ├─ LlmEngine.verbalise(intent + results)              :ml:llm — ADR-0079, ADR-0088 pick the model
     │     ⇡ §19.4's context pack: no ledger, no merchant list, not even the question
     │   SelectingLlmEngine
     │     LlmRouting.route(draft, app language)  RULE-CHT-ROUTE, ai/chat/llm-routing.json
     │       AFFORD, EMERGENCY_FUND, SUBSCRIPTIONS, CALCULATE → TEMPLATE, always (ADR-0089, ADR-0094, ADR-0099)
     │       1 figure, English/other → TEMPLATE   (no model is built or called)
     │       ≥ 2 figures, or hi/kn/ta → MODEL, tried in order, first accepted sentence wins:
     │     ├─ 1 · cloud, if CloudAssistGate.consented        (ADR-0088; P-01 consent, off by default)
     │     │      OnDeviceLlmEngine(CloudLlmRuntime)         same prompt + "Write the sentence in <language>"
     │     │      SarvamCloudCompletion → CloudAssistRepository.complete()   app/cloud → data/repository
     │     │        no saved key → FeatureDisabled, nothing sent
     │     │        CloudKeyStore.read()                     Tink AES-256-GCM, Keystore master key
     │     │        SarvamChatClient.complete()              :core:network, pinned api.sarvam.ai, 20s cap
     │     │          POST /v1/chat/completions  sarvam-105b-conversations, max_tokens 200, reasoning off
     │     │        the call is counted → flushed by ChatRepository as AuditEvent.CLOUD_LLM_CALL (CHT-005)
     │     │      DraftSanitiser → as below; any Err → next slot. Never gives up for the session.
     │     ├─ 2 · on-device, English only, weights installed, < 3 failures in a row
     │     │      OnDeviceLlmEngine           id = on-device:qwen2.5-0.5b-instruct-q8
     │     │          VerbalisationPrompt.of()  intent + ALREADY-FORMATTED figures (pure, P-03)
     │     │          MediaPipeLlmRuntime       local file, no network, 12s cap (P-01, P-04)
     │     │          DraftSanitiser            is it prose? one sentence? only its own figures?
     │     │            ⇡ FigureRenderings.of(ChatEvidence.of(figures))  — the GUARDRAIL's own
     │     │              allowlist (ADR-0080), so this check is never stricter than the gate
     │     │              that follows it: ₹61,427 and ₹1.5 lakh pass, "about ₹61,000" does not
     │     │            Err → the template answers this turn instead
     │     └─ 3 · TemplateLlmEngine           strings.xml, translated, offline (P-04) — id = template
     │              ⇡ LlmModelStore.status(): Absent | Rejected(length/digest) | Ready
     │                the weights are installed by scripts/install_llm_model.py, never fetched
     └─ ChatEngine.compose()
           GuardrailEngine.verify(draft, allowlist built from the tool figures)   (AI-ARC-004)
             Pass → the words, their figures and citations
             else → GUARDRAIL_BLOCKED: no words, **and no figures** for a screen to reassemble
   → chat_message                                       kept, never backed up, hard deleted (CHT-004)
                                                        ⇡ measured by ai/eval/guardrail-eval.json
                                                          (issue 10.6: 28 frozen cases, 100% of
                                                           fabricated ones must be blocked)
  ⇣ the answer, who worded it (ReplyAuthor.of(modelId)), the rules behind its figures — or which refusal it was
```

**Cards under an answer (ADR-0094).** Built from the tools that ran, kept only while the screen is open.

```
ChatViewModel → ChatReply.calls
├─ ChatLink.behind(tool) → "Open …" button → CfoNavHost.openFromChat      also on a refusal
└─ ChatCardRepository.cardsFor(calls)          not on a refusal; a failed read loses its own card
MoveCard(key, change) → ChatCardDesk
├─ card.moved(change)                          the control moves at once
└─ ChatCardRepository.answered(card)           the engine answers; a newer move beats an older answer
     EmergencyFund → EmergencyFundRepository.tryOut · Bills → List<MonthlyBill>.totals()
     Purchase → PurchaseAdvisorRepository.preview()   judged, never kept
     Calculator → ChatCalculator.answer() → CalculatorEngine.compute()   not asked while an amount is unusable
ChatCardRepository.observeSaved()              fund + unconfirmed bills · payday, while such a card is open
├─ card.withSaved(saved) → answered(card)      what the user moved stays; the rest follows the store
└─ a changed fund → answered(open purchases)   once it is quiet for 300 ms; the old verdict is hidden
SaveCard(key) → ChatCardRepository.save        the only write, and only two cards have it
     EmergencyFund → EmergencyFundRepository.saveChoice → SettingsStore.setEmergencyCover
     PaydayPick → PaydayRepository.setPayday → recurring_rule (declared + confirmed salary)
```

### 2.18 · Is today unusual? — AI-MKT (issue 10.7)

**The history is the app's own.** Every price refresh leaves a close behind, and months later those
closes are what the score is made of — which is why this screen works with the network off.

```
MarketPriceRepository.refresh()            (issue 6.5, consented, throttled)
└─ per quote → investment_holding.price     the value the accounts screen shows
            → market_close                  one row per instrument per day (unique) — issue 10.7

DashboardScreen → "Good day to invest?" → OpportunityScreen
└─ MarketSignalRepository.observeOpportunities()        data/repository — ARC-005
   ├─ held instruments with a price key   +   their cached closes
   ├─ capacityFlow(AI-STS, AI-EMF, AI-FCT) → idle cash · runway met · crunch days
   └─ MarketSignalEngine.assess()    domain/engines/marketsignal — pure (AI-MKT)
         score  = Σ ladders over drawdown · MA200 · RSI · rarity · streak      (MKT-SIGNALS v1.1)
                  valuation and VIX: no feed → **not evaluated**, possible score shrinks
         band   = KB's verdict bands, capped at 100
         rate   = walk-forward over the same history, withheld below 20 samples   (MKT-HITRATE)
         plan   = GOOD_DAY 1 · STRONG_BUY_DAY 2 tranches, zero if any gate closed (§30.4)
  ⇣ the verdict · the score out of what was measurable · every signal and its number ·
    how often this verdict has been followed by a higher price · what blocked the suggestion ·
    how old the price is · and that the screen never buys anything
```

### 2.31 · How a release is cut (issue 12.5)

**A build path, and the one that found two drifts already in the history.**

```
python3 scripts/release.py <patch|minor|major>
├─ VERSION                      patch +1 · minor resets patch to 0 (a new epic) · major resets both
├─ app/build.gradle.kts         versionCode = one above the ledger's HIGHEST
│                               ⇣ highest, not last: ten historical rows share a code with the
│                                 row before them, so the two are genuinely different numbers
├─ docs/releases.md             the ledger row
└─ prints what is left — it does NOT write the changelog entry (those are the release notes)
   and does NOT tag (tags belong to a promotion)

./gradlew verifyReleaseMetadata          runs FIRST in CI; costs seconds
├─ VERSION parses as SemVer
├─ exactly one `### [VERSION]` entry in CHANGELOG.md
├─ the entry's **Issue N.x** must have N == the version's minor
│  ⇣ NOT "the heading's minor" — that rule was written first and, measured against this repo's
│    own history, called `### [0.10.11] — Issue 11.4` consistent, because both say 10
└─ versionCode positive · monotonic vs the ledger · unchanged for an already-released version
```

**The full gate set**, all blocking, is tabulated in `docs/releases-process.md` §1:
`verifyReleaseMetadata` · `:convention:test` · `ktlintCheck detekt lintDebug` · `unitTests koverVerify`
· `aiEval` · `guardrailEval` · `verifyPaparazziDebug` · `scanDependencies` ·
`verifyReleaseLogStripping` · and on the release path `offlineSmoke` + `restoreDrill`.

### 2.30 · The offline gate, on a real device (issue 12.4)

**Until this issue nothing in the repository had ever turned airplane mode on.** P-04 lived in three
source comments and in trackers where a human toggled a setting by hand.

```
./gradlew offlineSmoke                   on the release path only; needs an emulator
├─ :app:connectedDebugAndroidTest        ← ran in NO CI job before 12.4
│  └─ OfflineEndToEndTest
│     ├─ @Before  executeShellCommand → airplane ON   (shell holds WRITE_SECURE_SETTINGS; the app
│     │                                                never gets it)
│     ├─ assert isAirplaneModeOn()        the test checks its own precondition
│     ├─ launch → demo seed → dashboard renders ₹ figures → transactions
│     ├─ assert isAirplaneModeOn()        still off at the end
│     └─ @After   airplane RESTORED       even on failure, or every later suite fails
└─ :data:repository:connectedDebugAndroidTest
   └─ ArchiveRoundTripDeviceTest
      ├─ seed → export → delete the DB **and its key** → reopen clean → import
      │  ⇣ every row back, amounts exact to the paise (₹1,23,456.79, deliberately not round)
      └─ an archive from an incompatible schema ⇒ REFUSED, and existing data untouched
```

**What the gate rests on.** A mutation showed the UI flow passes with the radio *on* — the demo path
never touches the network — so the strength is the toggle plus the two assertions, proven by making
the toggle a no-op and watching the test fail. A socket-reachability check was built to strengthen it
and then **deleted**: on the CI emulator it can never fail, because that image has no route to the
internet even with the radio on (ADR-0067).

### 2.29 · What the UI actually looks like (issue 12.3, then ADR-0082)

**There is no emulator in this project**, so this path is the only one that produces a picture of the
app before it ships.

```
./gradlew verifyPaparazziDebug          inside unitTests ⇒ a visual diff BLOCKS a merge
├─ :app                    4  ← 0082    the lock screen · locked out
├─ :core:designsystem      8            every component + both charts, as one gallery
├─ :feature:dashboard     17  ← 0082    dashboard loaded·empty·blurred·hi/kn/ta + order of operations
├─ :feature:transactions  20  ← 0082    add-txn + ledger + receipt review + bank-alert drafts
├─ :feature:accounts      17  ← 0082    accounts · editor · holdings · allocation
├─ :feature:settings      12  ← 0082    settings · consents · erase
├─ :feature:advisor       14  ← 0082    three verdicts + both simulators
├─ :feature:goals          8  ← 0082    goals + one goal's evidenced progress
├─ :feature:budgets        5  ← 0082    planned · suggested · empty
├─ :feature:chat           5  ← 0082    answered · refused · opening
├─ :feature:emergencyfund  5  ← 0082    part-funded · evidence open · essentials unknown
├─ :feature:onboarding     5            welcome (the privacy pledge) · quick setup
├─ :feature:categories     4  ← 0082    the taxonomy · the editor sheet
├─ :feature:market         4  ← 0082    a scored instrument · nothing to assess
├─ :feature:tax            4  ← 0084    both regimes
├─ :feature:owned          6  ← 0090    loaded · empty · a repair answered · the add form
└─ :feature:vehicle        5  ← 0082    predictions · empty
                         ───
                         143 baselines, 17 modules, every screen in the app

each test renders the STATELESS *Content:
   no wrapping Column, no padding of its own   ⇣ the content already applies both; wrapping it
                                                 renders a screen the app never draws (issue 5.1)
   theme pinned                                ⇣ or baselines move under an unrelated SDK update
   light · dark · fontScale = 2.0f

:app forks a JVM per test class (forkEvery = 1)
   ⇣ Robolectric and layoutlib each bring an android.* runtime; in a shared JVM the first one in
     wins, and with 148 tests that was never Paparazzi — "Failed to init Bridge" (ADR-0082)

the same 115 PNGs are what docs/screens/SCREENS.md embeds
   ⇣ so the screens document cannot go stale without this gate going red

./gradlew :feature:<m>:recordPaparazziDebug     deliberately MANUAL, never in CI
   ⇣ it makes ANY diff disappear, including one nobody intended — a flag that refreshed baselines
     would make every screenshot test agree with whatever the UI became (ADR-0066)
```

**What the 200% case found on its first run:** the advisor's "Urgent" chip breaking mid-word across
three lines, because a fixed `Row` squeezed it instead of wrapping. Fixed with `FlowRow`. No unit test
could have seen it — the text and the semantics were both correct.

### 2.28 · How the AI accuracy gates report themselves (issue 12.2)

**A test path.** The gates existed before this issue; what they could not do was say what they measured.

```
./gradlew aiEval                      names the gate; `unitTests` is what blocks the merge
├─ :domain:engines:classification:test
├─ :domain:engines:receipt:test
├─ :domain:engines:sms:test
├─ :domain:engines:forecast:test
└─ :domain:engines:chat:test          the guardrail set (issue 10.6)

each runner:
├─ EvalDataset.versionFrom(this, "/eval/x.txt")
│  ├─ no `# dataset-version:` in the header  ⇒ ERROR (an unattributable score is worse than none)
│  ├─ declared twice, or after the first record ⇒ ERROR
│  └─ the revision every figure below is reported against
├─ MIN_FIXTURES floor                        already present before 12.2 — a set cannot be gutted
└─ EvalReport.line(metric, correct, total)
   ├─ truncates, never rounds                91.9% must not print as 92% beside a 92% floor
   ├─ floor is INCLUSIVE                     §21.5 says "at least"
   ├─ 0/0 ⇒ ERROR                            not 100%; a set that was never loaded
   └─ println + assert
      ⇣ categorisation v1.0 — accuracy 96.3% (53/55), floor 92% — ok

:domain:engines:forecast deliberately uses its OWN bps reporter, not EvalReport:
   a median error and a mean coverage are not a share of correct cases (ADR-0065)
      ⇣ forecast-ledgers v1.0 — mean P10-P90 band coverage 7027 bps (min 7000) — ok
```

That last line is why reporting was worth building: **0.27% of margin**, invisible until the run said so.

### 2.27 · How an engine's frozen expectations are read (issue 12.1)

**A test path, not a runtime one.** It is here because twenty-four engines depend on it and because the
interesting decisions are all about refusing to do something.

```
any engine's :test
└─ testImplementation(testFixtures(project(":core:common")))     test-only, so ARC-002 is untouched
   ├─ GoldenFixture.load(this, "/golden/x.txt")
   │  ├─ resource missing            ⇒ ERROR   (an empty list would pass vacuously)
   │  ├─ no `===` records            ⇒ ERROR
   │  ├─ a line that is not # k=v    ⇒ ERROR   (a dropped expectation, not a skip)
   │  └─ GoldenRecord
   │     ├─ required(k) absent       ⇒ ERROR, naming the key AND the record
   │     ├─ longOrNull(k) absent     ⇒ null, NEVER 0        (zero is a real amount)
   │     └─ boolean(k) not true/false ⇒ ERROR               (`toBoolean()` maps `ture` to false)
   ├─ SeededCases(seed, count).forEach { random -> … }
   │  ├─ each case gets its OWN Random          ⇒ count = index + 1 reproduces a failure
   │  ├─ failure message carries the seed       ⇒ a property failure is re-runnable
   │  └─ count == 0                             ⇒ ERROR
   ├─ assertDeterministic(seed) { … }            runs the subject TWICE and compares (P-08)
   └─ GoldenSnapshot.propose(…)
      ├─ writes the candidate under build/
      ├─ FAILS the test with a `cp` command
      └─ never touches src/test/resources        ⇣ a switch that did would make every golden
                                                   test in the project self-approve for ever
```

The record marker is a **line** beginning `===`, not the substring: the harness's own sample fixture
mentions `===` in its prose, and a substring split turned two paragraphs into records.

`:domain:engines:card` is the reference adoption. The other twenty-three engines keep their own readers
deliberately — see ADR-0064.

### 2.26 · What stops cryptography being invented here (issue 11.7)

**A build-time path, like §2.25.** It has no runtime call chain at all, which is the point: the only
moment a hand-rolled construction can be caught is the moment it is written.

```
any module's :lintDebug
└─ lintChecks(project(":lint"))            applied by BOTH convention plugins, so no module opts out
   └─ CfoIssueRegistry                     ← lint discovers checks through this ALONE
      └─ CfoHandRolledCrypto  (ERROR)
         ├─ getApplicableMethodNames = ["getInstance"]
         │  └─ resolve the DECLARING class, not the identifier
         │     ⇣ `import javax.crypto.Cipher as Box` cannot slip past a resolved type
         ├─ getApplicableConstructorTypes = [SecretKeySpec, IvParameterSpec, GCMParameterSpec, PBEKeySpec]
         ├─ exempt: KeyGenerator IF the file also mentions KeyGenParameterSpec   (ADR-0057)
         └─ exempt: /src/test/, /src/androidTest/, /src/sharedTest/              (independent oracles)

:core:common:test → Sec003AuditDriftTest
└─ walks every src/main *.kt for a crypto import
   ├─ a file touching crypto and absent from the audit table  ⇒ fail
   └─ a table row naming a file that no longer does            ⇒ fail

:lint:test → CfoHandRolledCryptoDetectorTest
└─ the registry itself: all six issues published, every one at ERROR
   ⇣ found by a mutation — dropping a detector from the registry left 25 tests green
```

**Unflagged on purpose:** `SecureRandom` (P-08 wants it injected, and every one here is) and
`KeyStore` (it stores keys rather than implementing anything, and the erase must delete from it).

**The one place SEC-003 is stretched** is Argon2id, which comes from BouncyCastle because Tink has no
password-based KDF — argued in ADR-0039, re-read by this audit, and checked against OpenSSL's
implementation rather than trusted.

### 2.32 · What the whole repository looks like at once (ADR-0081)

**Not a runtime path — a build one**, and the only analysis in this project with a cross-module view.
It is here for the reason §2.25 is: it decides what somebody reads as the state of the code, and no
runtime diagram would show it.

```
SONAR_TOKEN=… SONAR_HOST_URL=… ./gradlew sonar
└─ :sonar                                        root only; `isSkipProject` when SONAR_TOKEN is unset
   ├─ :<module>:sonarResolver                     ×74 — resolves each module's compile classpath
   ├─ sonar.sources / sonar.tests  per module
   │  ├─ pure-Kotlin (:core:model, :core:common, :domain:*, :lint)
   │  │     ⇣ read from the module's own SourceSets           155 main + 171 test files
   │  └─ AGP modules (:app, :data:*, :feature:*, :core:*, :ml:*, :widget, :sync:*)
   │        ⇣ DECLARED EXPLICITLY in build.gradle.kts         src/main/kotlin, res, AndroidManifest
   │        ⚠ the scanner's own default is src/main/java — absent here, so the default
   │          indexed ZERO lines for 26 modules and the dashboard was green over all of them
   ├─ imports lint-results-debug.xml               ⇒ external_android-lint:* issues
   │     ⇣ so `./gradlew lintDebug` must have run, or these are stale
   ├─ sonar.exclusions                             build/, generated/, Hilt_*, snapshots/, spike/
   └─ sonar.issue.ignore.multicriteria             9 rules off per file — table in ADR-0081
      ⇣ POST /api/ce/submit → background task on the server → dashboard
```

**It reports; it does not gate.** `ktlintCheck`, `detekt`, `lintDebug` and `:lint`'s own tests stay
the things that fail a build, because they are the ones that run with no server, no container and no
network (P-04 applied to the tooling, not just the app).

**The standing warning, and it is the same one as everywhere else in this file.** A clean Sonar
dashboard is not evidence until you have checked *what it read*. Compare `ncloc` and `files` against
the repository before believing a number: the honest figures are **578 files / 51,241 lines**. If an
analysis reports roughly 293 files or 17,677 lines, the Android modules have dropped out again.

### 2.25 · How a release is hardened, and how that is checked (issue 11.6)

**Not a runtime path — a build one.** It is here because §10 asks for call paths and this one decides
what is in the shipped binary, which no runtime diagram would show.

```
./gradlew :app:assembleRelease
└─ minifyReleaseWithR8                     proguard-android-optimize.txt + app/proguard-rules.pro
   ├─ assumenosideeffects Log.v/d/i/w/isLoggable  → the call AND its argument construction removed
   ├─ assumenosideeffects PrintStream.println
   ├─ keep com.aicfo.core.datastore.proto.**      ← without this, a clean install opens LOCKED
   ├─ keep com.aicfo.** serializer()              the archive's field names are a file-format contract
   └─ shrinkResources                             84.5 MB → 66.6 MB

./gradlew verifyReleaseLogStripping
└─ scripts/verify_release_log_stripping.py <apk>
   ├─ parses every classes*.dex method_id table    standard library only, no build-tools path
   └─ fails on any reference to a stripped method  Log.e / Log.wtf are allowed by design
      ⇣ proven non-vacuous: run against the DEBUG apk it finds all six and exits 1

./gradlew scanDependencies
├─ writeDependencyCoordinates               every module's RESOLVED releaseRuntimeClasspath (278)
└─ scripts/osv_scan.py <coords> <allowlist>
   ├─ OSV querybatch → full record per id → worst CVSS band
   ├─ HIGH/CRITICAL and not allowlisted      ⇒ exit 1
   ├─ an allowlist entry past review_by      ⇒ exit 1, even with no findings
   └─ cannot reach OSV                       ⇒ exit 2, which is NOT a pass
```

Both run in CI (`.github/workflows/ci.yml`), neither with `|| true`. `scanDependencies` is
deliberately **not** in `unitTests`: it needs the network and is expected to fail locally.

**The standing warning.** R8 can break this app in ways the 5,100 JVM tests cannot see, because they
all run against unminified code. A clean install of the minified release once opened on the lock
screen with no PIN set — no crash, nothing in logcat, just a reflective proto read failing and the
app lock correctly refusing to open over data it could not trust (ADR-0062). The release APK gets
installed on a device, every time.

### 2.24 · What you were allowed to do, in a file you keep (issue 11.5)

**One list in the archive comes from outside the database, and one direction is deliberately
missing.** DPDP's right of access covers what the app was *allowed* to do, not only what it holds.

```
DashboardScreen → "Export a copy" → ArchiveRepository.export()
├─ consentRecord()                          ConsentStore.observeAll() — NOT a DAO read
│  ├─ Err ⇒ the whole export fails          a file reading "granted nothing" would be the quiet lie
│  └─ toConsentRecords()                    one row per ConsentFeature, including never-answered
├─ dao.<40 tables>(profileId)
└─ withAdvisor(...).withConsentRecord(record)
   ⇣ JSON the user owns: every row, plus what was permitted and since when

ArchiveRepository.import(json)
├─ decode → schema gate → withTransaction → replace every table
└─ archive.consents                         **read and ignored, on purpose**
   ⇣ a file is not a person: restoring would re-grant a withdrawn consent, and a hand-edited
     archive would become a way to grant consents nobody ever gave (ADR-0061)
```

**The matrix that documents this is itself checked.** `docs/compliance/dpdp-2023.md` maps each DPDP
obligation to its implementation, and `DpdpComplianceDriftTest` fails the build when a cited class
disappears, when a `ConsentFeature` has no row, or when the four open obligations stop being listed
as open. That test could not fail until this issue also fixed how it is scheduled — see below.

**`ai/` and `docs/compliance/` are declared test inputs** (`configureCheckedDataAsTestInput`, in both
convention plugins). Before issue 11.5, a file read at runtime was not a task input, so Gradle held
every drift test UP-TO-DATE on exactly the edit it existed to catch — 29 of them. Issue 7.2 fixed
this for `ai/rules/rules-kb.json` alone; directories are declared now so a new knowledge base is
covered without anyone remembering.

### 2.23 · The end (issue 11.4)

**The one irreversible path in the app, and the only one whose order is a safety property.** The data
is encrypted at rest, so the erase is a key destruction; the deletion that follows is tidying.

```
SettingsScreen → "Erase everything" → EraseScreen
└─ EraseViewModel
   ├─ PinVerifier.isPinSet()                   Err ⇒ a PIN *is* required: a storage error is not a way in
   ├─ onEvent(ConfirmationTyped / PinTyped)    the word compared is the **translated** one
   └─ onEvent(Confirmed) → canErase re-checked here, not trusted from the button
      ├─ PinVerifier.verify(pin)               refused ⇒ "erase.pin", nothing destroyed
      └─ EraseRepository.eraseEverything()
         └─ DefaultEraseRepository                      ← the order is the whole design
            ├─ SecureEraser.destroyKeys()               Err ⇒ **nothing is deleted**
            │  ├─ KeyStore.deleteEntry × 3              cfo_db / cfo_pin / cfo_receipt master keys
            │  ├─ contains(alias) × 3                   a survivor ⇒ Err("erase.key_survived")
            │  └─ deleteSharedPreferences × 3           the wrapped Tink keysets
            ├─ SecureEraser.deleteDataFiles()           a failure here is **tolerated**: no key exists
            │  ├─ filesDir: passphrase(+.pending) · cfo-pin.bin · receipts/ · cfo_settings.pb(+.tmp)
            │  │             · datastore/ — the widget's **plaintext** cached figures (WidgetSecrets)
            │  ├─ cfo.db + -wal + -shm + -journal
            │  └─ cacheDir · codeCacheDir · externalCacheDir, whole
            └─ AuditLogRepository.record(DATA_ERASED)   last, and with no method and no detail
      └─ WorkManager.cancelAllWork()                on success only (P-01, see below)
   ⇣ isErased → "Close the app" → finishAndRemoveTask + exitProcess(0)
```

The erase repository is **wrapped in `:app`** by `WorkCancellingEraseRepository`. Nine periodic
workers live in WorkManager's own database, outside everything the inventory covers, and a device run
showed them surviving: minutes later `MarketPriceWorker` fetches prices, `SmsScanWorker` reads the
inbox and `WidgetRefreshWorker` repopulates the widget — the app collecting data again about someone
who just asked it to stop. The cancel runs only after a *successful* erase, and can never turn one
into a reported failure.

The work list is not written here. Each module declares what it keeps —
`DatabaseSecrets.inventory` + `CryptoSecrets.inventory` + `DataStoreSecrets.inventory` — and the
factories read those same constants, so an alias and its shred cannot drift apart. An **empty**
composed inventory is an error, not a no-op. `:widget`'s inventory is added by **`:app`** through
`RepositoryFactory.erase(alsoErase = …)`, because `:data:repository` depending on `:widget` would
point the wrong way through the architecture (ARC-001).

**What this path cannot reach, and says so on screen:** a backup the user exported is sealed with
their own Argon2id passphrase (§2.17) and the bytes went straight to the file picker's URI, never
into app storage. No key this app holds opens it (ADR-0060).

### 2.22 · What the app may use, and since when (issue 11.3)

**A record, not a control panel.** The ledger has held both timestamps since issue 1.9; this is the
path that finally reads them out.

```
SettingsScreen → "What the app may use" → ConsentsScreen
└─ ConsentsViewModel
   ├─ ConsentStore.observeAll()                every ConsentFeature, absent ones as NOT_GRANTED
   ├─ Clock.toProfileDate(grantedAt/revokedAt) the profile's day, never UTC's (TIM-001)
   └─ onEvent → ConsentStore.revoke / grant
      ⇣ the rows are **not** touched here: they re-arrive from the store's own flow, so a failed
        write leaves the screen showing what is still true

Enforcement lives where the data path lives, and is unchanged by this screen:
  SMS_PARSING   → SmsRepository + SmsConsentWatcher   (drafts erased, cursor reset)
  MARKET_DATA   → MarketPriceRepository               (no fetch; cached prices keep their staleness)
  CLOUD_BACKUP  → BackupRepository + settings         (no write off device; a sealed backup dropped)
  CLOUD_LLM     → nothing — there is no transport yet
```

### 2.21 · Why a screenshot of this app is blank (issue 11.2)

**One line, before anything is composed.** The first frame is the lock screen, and a flag applied
from inside a composition would miss it.

```
MainActivity.onCreate
└─ SecureWindow.applyTo(activity)             before super.onCreate and setContent
   ├─ window.addFlags(FLAG_SECURE)            screenshot · screen record · cast · share = blank
   └─ API 33+ setRecentsScreenshotEnabled(false)   the app-switcher takes no thumbnail at all
      ⇣ never cleared: every screen in this app is financial, so there is no allowlist to forget
```

The privacy blur (§2.9) is a separate control and stays one: it masks the text on screen for the
person standing behind you. It no longer touches `FLAG_SECURE`, because the flag is now always on.

### 2.20 · The key that opens the database (issue 11.1)

**Below everything.** Nothing in the app reads a row until this path has produced a passphrase, and
it is the one path whose failure must never look like an empty database.

```
CfoDatabaseFactory.open(context)
└─ KeystoreAeadFactory.create
│  └─ KeystoreMasterKey.ensure(alias)          MasterKeyPolicy: keep existing · StrongBox · Keystore
│     └─ AndroidKeysetManager                  the keyset, encrypted by a key that never leaves the TEE
└─ SqlCipherPassphraseManager.candidates()     current + (pending, only mid-rotation)
   ├─ try current → Room + SQLCipher           forced open: a wrong key must surface here
   ├─ else try pending                         the crash window of an interrupted rotation
   └─ confirm(whichever opened)                promote the staged key, or discard it
      ⇣ the losing candidate is zeroed

CfoDatabaseFactory.rotateKey(context)          no CfoDatabase may be open
└─ SqlCipherPassphraseManager.rotate { change ->
   │   DatabaseRekeyer.rekey(file, change)     SQLCipher changePassword — PRAGMA rekey, done properly
   │ }
   ⇣ stage → re-key → promote, in that order, so both keys are on disk throughout
```

### 2.19 · Which language the app speaks (issue 10.8)

**Above everything, including the lock.** The language wraps the whole composition, so the PIN
prompt is already in the user's language — and it is its own state holder, so nothing that opens the
encrypted database is composed before the PIN (SEC-002).

```
MainActivity.setContent
└─ AppLanguageViewModel.language        SettingsStore → proto field 18 (a BCP-47 tag, "" = the phone's)
   └─ LocalisedContent(language)
      ├─ API 33+ → LocaleManager.applicationLocales = tag     the system picker agrees; the widget
      │                                                        and notifications follow it too
      └─ CompositionLocalProvider(LocalContext, LocalConfiguration, LocalLayoutDirection)
         └─ CfoTheme → AppLockGate → CfoNavHost               every stringResource below resolves in `tag`

SettingsScreen → "Language" → SettingsPageScreen(LANGUAGE) → SettingsEvent.LanguageChosen → SettingsStore.setLanguage
  ⇣ read back from the store, never set optimistically: the picker cannot show a choice that
    never reached disk
```

Amounts do **not** travel this path: `MoneyFormatter` writes the 2,2,3 grouping and ASCII digits
itself in every locale (ADR-0056 §4). Dates do: `DateFormatter` asks the platform, which is the half
of §3.5 that is meant to change.

### 2.33 · How the app is coloured, and how the tabs move (ADR-0083)

**Above the lock, like the language.** The light/dark choice and the user's accent hex are read
from settings alone, so the lock screen is drawn in the user's colours and nothing that opens the
encrypted database is composed first.

```
MainActivity.setContent
└─ AppThemeViewModel.appearance          SettingsStore → theme (field 4) + accent_hex (field 19, "" = mint)
   └─ AppAppearance.from(snapshot)       a damaged hex falls back to mint on its own; a read failure → defaults
      └─ CfoTheme(darkTheme, accent)
         └─ cfoLight/DarkColorScheme(accent)
            └─ AccentPalette.derive(accent, RekhonPalette.*Pages, INK|WHITE)
                 fill → primaryContainer · onFill → onPrimaryContainer
                 readable → primary · soft → secondaryContainer      every pair ≥ 4.5:1

SettingsScreen → "Appearance" → SettingsPageScreen(APPEARANCE) → AppearanceSection
├─ ThemeChosen          → AppearanceActions → SettingsStore.setTheme
├─ AccentInputChanged   → the field only — typing never recolours the app
├─ ApplyAccent          → HexColor.parse ─ Valid → setAccentHex("#RRGGBB") ─┐
│                                        └ Invalid → accentError (words)    │ mint stores null
├─ AccentPresetChosen   → setAccentHex(...)                                  │
└─ ResetAccent          → setAccentHex(null)                                 ┘
   ⇣ AppThemeViewModel observes the same store: the whole app redraws on Apply

AppContent
├─ TopLevelTab.of(currentDestination)   Dashboard · Accounts · Budgets · Reports   (four tabs, UI audit 2026-12-03)
├─ headerActionFor(entry) → LocalHeaderAction
│     Dashboard → Row { CfoYouButton → navigate(CfoRoute.Settings) ; CfoPrivacyBlurToggle }
│     other     → CfoPrivacyBlurToggle         Onboarding / AddTransaction → null
│   (2026-12-25) Settings is a list; onOpenPage(SettingsPage) → one route per page, each with its own
│   SettingsViewModel over the same stores: lock, monthly money, appearance, language, backup.
│   Settings is pushed on top of Home and leaves by CfoTopBar's back arrow (onDone → popBackStack).
├─ CfoAddTransactionFab only when tab == null && showsFloatingAdd(): Transactions, Holdings
│   (an allow-list since the 2026-12-03 flow review; elsewhere it covered the screen's own controls —
│    every tab root has the bar's round add, so FR-TXN-002's one tap holds from any tab)
├─ bottom inset: tab != null → CfoBottomBar's NavigationBar fills the gesture area itself
│                tab == null → AppContent's Column pads WindowInsets.navigationBars (bottom)
│                locked      → AppLockGate pads the LockScreen the same way
│   (UI audit 2026-12-03: the activity Scaffold now pads top and sides only; padding the bottom
│    there as well inset the bar twice and left a grey strip under it.)
└─ CfoTabChrome(tab)                    nothing off the five roots (the FAB stays there)
   ├─ tab tap      → navigateToTab: popUpTo<Dashboard>{saveState} · singleTop · restoreState
   ├─ + tap        → CfoRoute.AddTransaction           FR-TXN-002: one tap
   └─ + long-press → QuickActionsSheet → AddTransaction | ReceiptReview | AccountEditor() | Goals | Chat
                     (also a TalkBack custom action — a long-press is invisible by ear)
```

### 2.1 · The dashboard's headline figure (issue 5.2)

Shape C again, but it is the **first read in the app assembled from other repositories** rather than
straight from DAOs — and the first that can answer "there is no figure":

```
DashboardViewModel.observeSafeToSpend()             the collector that ended the last placeholder
└─ SafeToSpendRepository.observeSafeToSpend()       data/repository — ARC-005
    └─ activeProfileId.flatMapLatest { profileId ->
        ├─ MonthWindow.current(clock.today())        injected Clock (TIM-001), inside the lambda
        └─ combine(
             QuickSetupRepository.observeLatestEnvelopes(profileId)   income basis + savings target
             TransactionRepository.observeMonthCashFlow()             income fallback
             TransactionRepository.observeNatureBreakdown()           §8.3 trueSpend + invested (4.3)
             MonthCommitmentsSource.observe(profile)                  → bills, SIPs, EMIs (ADR-0097, below)
             GoalRepository.observeGoals()                            → requiredMonthly
           ) { … }
             ├─ incomeBasis(envelopes, cashFlow.income)  ?: → emits null   ← no basis, no figure
             ├─ planned savings = max(envelope, goals, SIPs paid or due)   a SIP carries out the plan
             └─ engine.compute(SafeToSpendInput(...))          → shape C
                 └─ SafeToSpend(amount, lines, provenance[RULE-STS v1.1])
       }.flowOn(dispatchers.io)
    ⇣
_uiState.update { copy(safeToSpend = figure, isLoading = false) }
    ⇣
DashboardScreen.SafeToSpendSection(figure)
    ├─ CfoAmountText(figure.amount, showSign = true)     negative is a real answer
    ├─ figure.lines.forEach { … line.signedAmount }      the breakdown IS the result (P-02)
    ├─ dashboard_reason_rule(RULE-STS, 1.1)
    └─ RentCardRoute() → RentCardViewModel → RentRepository.observeUncounted() · count(kind, day)
```

**What the month has claimed** (ADR-0097). One place gives each payment one term:

```
MonthCommitmentsSource.observe()                     three months of ledger · rules · categories · loans
├─ rules.withOneRent().withoutReplaced(rows)         one rent; only a bill's newest price
├─ MonthBills.of(rules)                              payee first, then the typed rent
│   ├─ RecurringRuleEntity.dueDates() → DueDates     :core:model, the forecast engine uses it too
│   └─ BillClaims.unpaid(payments)                   which dates are still open, early and late payments
├─ LoanRepository.observeInstalmentsThisMonth()      from the loans' terms, paid or not
└─ MonthClaims → scheduled · billsDue · investments · LoanMonth.total
```

**Three things this path does that no earlier one did.**

*A repository reads other repositories.* `observeNatureBreakdown()` is a five-way join plus a
per-transaction engine call; re-deriving it here would be a second definition of "what this month's
money became". The seam is not new — `RoomReceiptRepository` (3.8) and `RoomSmsRepository` (3.9) both
take a `TransactionRepository` — and ARC-005 holds either way: every DAO touch is still in a
repository.

*The absence is computed, not defaulted.* `incomeBasis` returns `null` when the profile has neither
envelopes nor posted income, and the flow emits `null` rather than calling the engine with a zero.
`SafeToSpendInput` would happily accept `Money.ZERO`, so this rule lives in the repository and its
test, not in a `require`.

*`isLoading` is turned off by this stream and no other.* It clears in the same `update` as the figure,
and in the `.catch` too — `DashboardContent` returns early while loading, so an error behind a raised
flag renders as a permanent "Working out your position…" with no banner underneath it. `Refresh` no
longer re-raises the flag: the collectors are live, and a cold Flow does not re-emit for a button.

---

### 2.2 · A loan's EMI split — the only figure with no row behind it (issue 6.2)

Shape A with one difference worth drawing: **nothing on this path is stored**. The five columns in
`loan` are the terms; every instalment the user ever sees is derived from them at read time
([ADR-0026](docs/adr/0026-amortisation-schedule-is-derived-not-stored.md)).

```
AccountsScreen()                                    feature/accounts/AccountsScreen.kt
└─ hiltViewModel<AccountsViewModel>()
    └─ init { observeAccounts(); observeCards(); observeLoans() }   THREE collectors, no combine()
        └─ observeLoans()
            └─ LoanRepository.observeNextInstalments()      data/repository — ARC-005
                └─ activeProfileId.flatMapLatest { profileId ->
                     database.loanDao().observeForProfile(profileId).map { rows ->
                     │   ┌── the ONE clock read on this path (TIM-001)
                     ├─  today = clock.today()
                     ├─  rows.mapNotNull { entity ->
                     │     ├─ nextInstalmentNumber(loan, today)
                     │     │    first k in 1..tenure where firstEmi.plusMonths(k-1) !isBefore today
                     │     │    └─ null → the loan is repaid → ABSENT from the map, not zeroed
                     │     └─ engine.instalment(LoanInstalmentInput(loan, k, now))   → shape C
                     │         └─ AmortisationRow(number, dueIsoDate, amount,
                     │                            principal, interest, opening, closing)
                     │             └─ init { require(principal + interest == amount) }   ← P-02
                     └─  }.toMap()
                   }.flowOn(dispatchers.io)
        ⇣
    _uiState.update { copy(loans = instalments) }   →  AccountsUiState.loans: Map<id, Row>
        │   .catch { copy(loans = emptyMap()) }     a loan read that fails does NOT blank the list
        ▼
    AccountRow(account, card, instalment = uiState.loans[account.id])
    └─ if (account.type == LOAN) NextInstalment(instalment)
        ├─ instalment == null  → "Add this loan's amount, rate and tenure"   never a ₹0 EMI (P-03)
        └─ else → "Next EMI ₹26,034.70 on 5 Nov 2026"
                  "₹4,784.70 principal · ₹21,250.00 interest"     both halves, they sum (P-02)
                  └─ maskedAmount(...)                            the 5.3 blur reaches this row
```

The write side is the same account-then-terms order issue 6.1 established, with the engine consulted
**before** anything is stored:

```
AccountEditorScreen  ⇡ onEvent(AccountEditorEvent.Save)
└─ AccountEditorViewModel.save()
    ├─ state.findProblems()                               every field checked BEFORE any write
    │   └─ not empty → problems + saveAttempts            the form scrolls to the first; nothing stored
    ├─ repository.create(draft) / .update(id, draft)      the account row first — loan is keyed by it
    ├─ savedState[accountId] = saved.id                   so a second Save updates, never duplicates
    └─ saveTypeTerms(savedId, state)                      the two sections are mutually exclusive
        ├─ saveCardTerms(...)      6.1, unchanged
        └─ saveLoanTerms(...)
            ├─ !showsLoanFields || !hasLoanInput → Ok(Unit)     a wholly blank section is supported
            ├─ state.toLoan(id)                                 parsed ONCE, here (MNY-001)
            │   ├─ MoneyFormatter.parse(principalText)          → Money paise
            │   ├─ parseRateBps(annualRateText)                 "8.5" → 850 bps (MNY-002)
            │   └─ runCatching { Loan(...) }.getOrNull()        Loan's requires, caught not thrown
            └─ LoanRepository.save(loan)
                ├─ accountDao().findWithBalance(...) == null      → Err(NotFound)
                ├─ type != LOAN                                   → Err(Validation("account.notALoan"))
                ├─ engine.emi(LoanTermsInput(loan)) is Err        → that Err, NOTHING WRITTEN
                │   └─ EMI ≤ first month's interest ⇒ never amortises → shown on the EMI field
                └─ loanDao().upsert(LoanEntity(...))              createdAt preserved across an edit
                    └─ Room invalidates → observeNextInstalments() re-emits → the row updates
```

**The guard runs before the write, not after.** Terms that produce no schedule are terms the user has
to fix while the form is still open; a row saved first would show an empty schedule with nothing on
screen explaining it.

**No worker, no notifier, no channel.** 6.2 ships the arithmetic, not an EMI reminder — the worker
count is still seven.


### 2.3 · A holding's return — the first figure with no clock behind it (issue 6.3)

Shape A again, with the difference that makes it worth drawing: **this path reads no clock at all**.
A holding's closing cash flow is dated by the day its price was observed, so the same rows give the
same return tomorrow ([ADR-0028](docs/adr/0028-xirr-by-bisection-over-the-daily-growth-factor.md)).
The clock is still read in the repository — for row stamps and provenance — but nothing it returns
reaches the arithmetic.

```
HoldingsScreen(onDone)                              feature/accounts/HoldingsScreen.kt
└─ hiltViewModel<HoldingsViewModel>()
    └─ savedState["accountId"]                      the typed route's one argument (ARC-001)
    └─ init { observeHoldings() }
        └─ InvestmentRepository.observeForAccount(accountId)     data/repository — ARC-005
            └─ activeProfileId.flatMapLatest { profileId ->
                 combine(                                   TWO streams, one engine pass
                   investmentHoldingDao().observeForAccount(accountId),
                   investmentLotDao().observeForProfile(profileId),
                 ) { holdings, lots ->
                 │   ┌── clock read here, and it reaches provenance ONLY (TIM-001)
                 ├─  now = clock.nowUtcMillis()
                 ├─  byHolding = lots.groupBy { it.holdingId }        one pass, not N filters
                 └─  holdings.mapNotNull { entity ->
                       ├─ entity.toHolding()                unknown asset_class → null → dropped
                       ├─ its = byHolding[entity.id].mapNotNull { it.toLot() }
                       │                                     unknown kind → dropped, NEVER defaulted
                       └─ engine.holding(HoldingInput(holding, its, now))          → shape C
                           ├─ CashFlows.netQuantity(lots)    Σ BUY − Σ SELL; INCOME moves no units
                           ├─ CashFlows.currentValue(...)    units x price, ONE HALF_EVEN rounding
                           │   └─ price == null && units > 0 → null    absent, never ₹0 (P-03)
                           ├─ CashFlows.of(holding, lots, value)
                           │   BUY → (date, −amount) · SELL/INCOME → (date, +amount)
                           │   └─ + (pricedOn, +value)       the terminal flow, when there is one
                           └─ Xirr.solve(flows)              ADR-0028
                               ├─ groupBy(day).sum()         same-day flows coalesced FIRST
                               ├─ < 2 distinct days          → TOO_FEW_FLOWS
                               ├─ all one sign               → SAME_SIGN
                               ├─ sign(F(0.98)) == sign(F(1.02)) → NOT_BRACKETED
                               └─ 128 bisections, no early exit → r = x^365 − 1 → bps
                     }
               }.flowOn(dispatchers.io)
        ⇣
    _uiState.update { copy(holdings = priced, isLoading = false) }
        │   .catch { copy(holdings = emptyList(), errorCode = ...) }   stale figures are worse than none
        ▼
    HoldingsList → HoldingRow(holding)
    ├─ HoldingValue   value == null → "Not valued yet"        never ₹0.00 (P-03)
    ├─ HoldingCost    "₹11,500.00 invested" · "₹531.60 gain"  the inputs beside the answer (P-02)
    ├─ HoldingReturn  xirrUnavailable → its own sentence      never an empty cell (P-02)
    │                 else → "15.6% a year"                   built from Int bps, never a Double
    └─ maskedAmount(...)                                      the 5.3 blur reaches every amount
    ▼
    Text(holdings_disclaimer)     §11.1's wording, ALWAYS rendered, editor open or not (P-07)
```

The accounts list consumes the same repository through its sibling read, as a **fourth** collector
beside cards and loans — never a `combine`, for the reason 2.2 gives:

```
AccountsViewModel.init { observeAccounts(); observeCards(); observeLoans(); observeInvestments() }
└─ InvestmentRepository.observeByAccount()   → Map<accountId, List<HoldingPerformance>>
    └─ AccountsUiState.investments           an account with nothing is ABSENT, not zeroed (P-03)
        └─ AccountRow → if (type in INVESTABLE_TYPES) InvestmentSummary(figures.holdings)
            ├─ null/empty → "Add what this account holds"
            └─ else → "₹9,411.60 across 2 holdings"   only PRICED holdings are summed
```

The write side mints ids in the repository and writes the holding **before** its lots:

```
HoldingsScreen  ⇡ onEvent(HoldingsEvent.SaveEditor)
└─ HoldingsViewModel.save()
    ├─ editor.toDraft(accountId)                     parsed ONCE, here (MNY-001)
    │   ├─ MoneyFormatter.parse(unitPrice)           → Money paise
    │   ├─ price XOR date present                    → null → fieldError, NOTHING WRITTEN
    │   └─ HoldingDraft(...)                         a draft, because a saved holding needs an id
    ├─ editor.lots.map { it.toDraftOrNull() }
    │   └─ units via BigDecimal x 10⁹, HALF_EVEN     never toDouble() — a fund quotes 3 decimals
    └─ InvestmentRepository.saveHolding(draft, id)
        ├─ accountDao().findWithBalance(...) == null → Err(NotFound)
        ├─ type !in {INVESTMENT, GOLD, CRYPTO}       → Err(Validation("account.notInvestable"))
        └─ ids.newId("holding") when id == null      injected, never UUID.randomUUID() (P-08)
            └─ upsert → then saveLot(draft.copy(holdingId = written), lotId) per lot
                └─ Room invalidates → both observers re-emit → every figure re-derives
```

**Nothing on this path is cached.** The value, the cost, the gain and the return are recomputed from
the lots and the price on every emission ([ADR-0027](docs/adr/0027-asset-class-is-a-column-on-the-holding.md)),
so correcting a mistyped lot corrects all four with nothing to invalidate.

**No worker, no notifier, no channel.** 6.3 ships the arithmetic and a screen, not a rebalancing
alert — the worker count is still seven. A money-weighted return has no threshold to tune, so *this*
path still cites no rule; §2.4's does, and the `RulebookDriftTest` arrived with it. `_meta.version`
stays `1.13.0` either way — 6.4 reads three rows that already existed and authored none.

---

### 2.4 · How the portfolio is spread — the first figure that cites a rule to accuse something (issue 6.4)

`FR-INV-002` asks a question no single account can answer, so this is the first read path that
combines **three** streams rather than two: an account's balance is part of the answer, because a
gold account tracked as one number has no holdings to price and would otherwise vanish from the
split.

```
AccountsScreen  → actions.onOpenAllocation
  → CfoNavHost: navigate(CfoRoute.Allocation)          data object — no id; it is every account at once
    → AllocationScreen → AllocationViewModel
      → InvestmentRepository.observeAllocation()
        └─ activeProfileId.flatMapLatest
           ├─ clock.today() read ONCE, outside the combine   so one emission describes one day (TIM-001)
           └─ combine(
              │   accountDao.observeWithBalances(profileId, includeArchived = false, asOf)
              │   investmentHoldingDao.observeForProfile(profileId)
              │   investmentLotDao.observeForProfile(profileId))
              ├─ price(holdings, lots) → InvestmentEngine.holding(..)   §2.3's figures, reused
              ├─ positions(accounts, performances)              ADR-0029 — WHAT THE PORTFOLIO IS
              │   ├─ type in INVESTABLE && includeInNetWorth    savings and property are outside it
              │   ├─ account HAS holdings  → one position per holding
              │   ├─ account has NONE      → one position, valued at its balance,
              │   │                          classed by AssetClass.defaultFor(type)
              │   └─ balance <= 0 or no class → dropped         empty is not unpriced
              └─ InvestmentEngine.allocation(AllocationInput(positions, now, rules))
                 → Allocation.compute
                   ├─ priced = positions with a value           unpriced excluded, never ₹0 (P-03)
                   ├─ total <= 0 → NOTHING_PRICED               a reason on an Ok, not an Err
                   ├─ slices: group by class, drop empties, sort by value desc
                   │   └─ distribute: floors + largest remainder → sums to exactly 10 000 bps
                   └─ flags: narrowest rule first
                       ├─ classCapFlags   RULE-GOLD-CAP / RULE-CRYPTO-CAP   cites ITS OWN row
                       ├─ singleClassFlags   RULE-CONC-15-70 single_class_pct
                       └─ holdingFlags       RULE-CONC-15-70 single_holding_pct
      → AllocationUiState(allocation, isLoading = false)
        → AllocationScreen renders
           ├─ CfoProportionBar + legend         one list, so bar and legend cannot disagree
           ├─ coverage line when unvaluedCount > 0            "Based on 8 of 11 holdings" (P-02)
           ├─ one card per flag: measured, threshold, amount, and "Rule RULE-X v1.0"
           └─ §11.1 disclaimer                  analyses and flags; never recommends (P-07)
```

**This is the first path in the app where a rulebook row accuses something.** Every earlier citation
explained a figure the app *proposed* — a suggested budget, a Safe-to-Spend line. Here the citation
is attached to a warning about what the user already owns, so it is rendered on the card rather than
behind a tap: a warning nobody can trace is one they cannot argue with, and P-07 makes arguing with
it the user's prerogative.

**Each flag cites exactly one row; the result cites all three.** The result names every rule that was
*checked*, so a clean portfolio can say what it was found clean of; a flag names only the rule that
decided it, because pointing "why am I seeing this?" at a rule that had no part in the decision is
worse than citing nothing.

**Nothing here is cached and no clock reaches the arithmetic.** `nowUtcMillis` is stamped into
provenance and never read as a date, so the same portfolio splits the same way tomorrow (P-08). The
engine version moved 1.0 → 1.1 and `AI-INV` in `engine-registry.yaml` with it.

---

### 2.6 · How long the money would last — the runway and the target (issue 7.2)

```
EmergencyFundScreen → EmergencyFundViewModel.uiState        :feature:emergencyfund
└─ EmergencyFundRepository.observeEmergencyFund()           :data:repository (ARC-005)
    ├─ CoverLedgerSource → CoverLedger(bills, besidesBills, withoutEnded)  confirmed rules + their payments (ADR-0094)
    │                 a bill's payments leave the month they were made in; a stopped bill's leave needs and
    │                 wants up to the day of the stop, with bills switched on or off
    ├─ SettingsStore → EmergencyCoverChoice                 which parts count; the demo's own while it is on
    └─ combine(
        TransactionRepository.observeMonthlyLedger(6),      ← NEW read, issue 7.2
        AccountRepository.observeAccounts(),
        QuickSetupRepository.observeLatestEnvelopes(),
       )
        ├─ clock.today()  READ ONCE PER EMISSION (TIM-001); the engine reads no clock
        ├─ essentials = median(closed months' NEED) if >= min_months_observed
        │               else the quick-setup NEED envelope
        │               else null  → UNKNOWN, never a zero target (a zero reads as "funded")
        ├─ liquid     = accounts where type ∈ {BANK, CASH} ∧ inNetWorth ∧ balance > 0
        │               └─ an FD or a liquid fund is NOT counted — no liquidity tier exists
        │                  (ADR-0034). Understates the runway, which errs safely.
        └─ EmergencyFundEngine.assess(...)          :domain:engines:emergencyfund
            incomeCvBps     = integerSqrt(population variance) ÷ mean × 10 000
                              └─ Newton's method on Long: NO Math.sqrt, so no Double and no
                                 platform-dependent rounding (MNY-002, P-08)
                              └─ null below min_months_observed → bump 0, NOT the maximum
            M               = (base_months + RULE-EMF-MULT.bumpFor(cv))
                                .coerceIn(RULE-RUNWAY-M.clamp_months)
                              └─ with the shipped params the clamp NEVER fires (6+3 = 9 ∈ [3,12])
            cover           = needs + bills per month [+ wants] [+ investments]   RULE-EMF-COVER
            target          = cover × M
            shortfall       = max(0, target − liquid)
            topUpMonthly    = shortfall.split(M).max()
                              └─ Money owns the division; the odd paise go to the earliest
                                 parts, so the LARGEST is the one quoted
            runwayMonthsBps = liquid ÷ cover × 10 000     10 000 bps = ONE MONTH
            status          = UNKNOWN → SURPLUS → FUNDED → BUILDING → URGENT
                              (order matters: unknown first, or a zero target makes an empty
                               fund read as funded; surplus before funded, because a surplus
                               is also funded and the specific verdict is the useful one)
        └─ provenance.evidence = [ RULE-EMF-MULT, RULE-EMF-COACH, RULE-EMF-COVER ] + RULE-RUNWAY-M iff clamped
            └─ init { require(evidence.isNotEmpty()) }   ← P-02, enforced in the type

EmergencyFundViewModel also (ADR-0094)
├─ BillRepository.observeUnconfirmedCount() → "N payments look recurring" → CfoRoute.Transactions
├─ StopBill(bill) → BillRepository.stop(id)  → soft delete  → fund, forecast, streams, chat re-emit
├─ BillRepository.observeStopped() → "Stopped bills", kept across visits, opened by a stop
└─ ResumeBill(id) → BillRepository.resume(id) → restore     one change at a time, in the order tapped
```

**`observeMonthlyLedger` is new, and it lives on `TransactionRepository` on purpose.** The nature of
a row is decided by a precedence — stored override, then category, then account type — that class
already owns. A second copy in `EmergencyFundRepository` would be a second answer to "is this rupee a
need?", and the two would disagree the first time either changed.

**Nothing derived is stored.** The target is recomputed on every read, because a figure written to
the database would outlive the spending that produced it — and would go stale simply because a month
closed, which is the one input the user never edits.

**§10.1's coach behaviour is a *wording* step, not an engine step.** The engine returns an
`EmergencyStatus`; `EmergencyFundLabels` turns it into "it is usually worth pausing non-essential
goals until this has some depth". Nothing on the screen acts on any of it (P-07).

### 2.5 · What a goal takes each month — and the figure it moves elsewhere (issue 7.1)

```
GoalsScreen → GoalsViewModel.uiState                       :feature:goals
└─ GoalRepository.observeGoals()                           :data:repository (ARC-005)
    └─ activeProfileId.flatMapLatest { goalDao.observeForProfile(it) }
        └─ project(rows)
            ├─ clock.today()  READ ONCE PER EMISSION, not per goal, so every figure in one
            │                 emission describes the same day (TIM-001)
            ├─ a row whose stored date will not parse is DROPPED, not thrown on — only reachable
            │  from a hand-edited database, and losing one goal beats a screen that cannot
            │  render at all (P-04)
            └─ GoalEngine.plan(GoalPlanInput(goals, today))     :domain:engines:goals
                └─ per goal:
                    remaining       = max(0, target − saved)          never negative
                    monthsRemaining = max(0, MONTHS.between(...))     contributions, not duration
                    requiredMonthly = remaining.split(max(1, months)).max()
                                      └─ Money owns the division; the odd paise go to the
                                         earliest parts, so the LARGEST is the one quoted
                    etaIsoDate      = today + ceil(remaining ÷ planned) months, or null
                    horizon         = RULE-HORIZON.bucketFor(months)
                    status          = NO_TARGET → OVER_FUNDED → PAST_DUE → ON_TRACK → BEHIND
                                      (order matters: a funded goal is finished whatever its
                                       date said; "short by ₹0" against a zero target is not
                                       a shortfall)
                └─ GoalPlan.provenance.evidence = [ RuleCitation("RULE-HORIZON", "1.0") ]
                    └─ init { require(evidence.isNotEmpty()) }   ← P-02, enforced in the type
```

**Nothing derived is stored.** The required monthly is recomputed on every read, because a figure
written to the table would outlive the goal that produced it — and would go stale simply because a
day passed, which is the one input the user never edits.

**Issue 7.1 mints no rulebook row.** `RULE-HORIZON` already named `AI-GOAL.funding_buckets` before
this engine existed, and everything else here is arithmetic. `RulebookDriftTest` asserts the absence
as well as the presence, so a future threshold has to arrive deliberately (ADR-0033).

**The one figure this moves elsewhere** is the Safe-to-Spend goal term (§2.1). Since issue 5.2 it
substituted the whole quick-setup INVEST envelope (ADR-0021); it is now:

```
SafeToSpendRepository.observeSafeToSpend()
└─ combine(                                    nested: combine's typed overloads stop at five
    ├─ combine(envelopes, cashFlow, nature) → MonthTerms
    ├─ commitments.observe()
    └─ goals.observeGoals()
   ) { terms, claimed, goalProjections →
       goalContributionsRemaining = maxOf(envelopes.savingsPlanned(),
                                          goalProjections.requiredMonthly(),
                                          claimed.investments)      (ADR-0097)
                                    └─ the GREATER, not a replacement. Replacing outright makes
                                       the headline jump UPWARDS for every user without a goal —
                                       and fails four tests, two older than issue 7.1.
   }
```

### 2.6 · Whether the goals fit, and who gets the surplus first (issue 7.3; rewired 2026-09-18)

§2.5 answers each goal as though it were the only claim on the month. This is the path that shares
**what §36 leaves** between all of them. Until 2026-09-18 it derived the month's surplus itself and
poured all of it — which is why this screen and the dashboard disagreed past the emergency gate
(ADR-0038). §2.8's ranking is now the base; this is the per-goal split of its remainder.

```
GoalsScreen → GoalsViewModel.uiState                       :feature:goals
├─ GoalRepository.observeGoals()          §2.5, unchanged — the list half of the state
└─ GoalWaterfallRepository.observeWaterfall()              :data:repository (ARC-005)
    │   TWO FLOWS INTO ONE STATE, NOT ONE COMBINED FLOW. The list is a plain table read; the
    │   plan needs the whole household ranked. Combining them would let a surplus problem blank
    │   a list that is perfectly readable.
    └─ combine(
        ├─ goals.observeGoals()                            → List<GoalProjection>, in sort_order
        ├─ ranking.observe()                               → §2.8's eight stages (AI-FOO)
        └─ emergencyFund.observeEmergencyFund()            → §2.4's runway (for the gate wording)
       ) {
        ├─ clock.today()  READ ONCE PER EMISSION (TIM-001)
        ├─ forGoals = max(surplus, 0) − Σ amount of every stage ABOVE GOAL_INVESTING
        │   │   the starter buffer, high-interest debt and the emergency fund, already filled.
        │   │   NULL STAYS NULL: an unknown surplus keeps feasibility UNKNOWN rather than
        │   │   becoming INFEASIBLE (7.2's lesson, unchanged).
        │   └─ claimedBeforeGoals + grossSurplus travel with it, as ECHOES the card reads —
        │      without them a smaller figure here looks like money lost between two screens
        ├─ emergencyTopUpMonthly = ZERO
        │   └─ Stage 3 already claimed AI-EMF's pace; claiming it again here would hide a
        │      month of it from the goals (ADR-0038)
        ├─ emergencyGateMonths = QuickSetupRules().emergencyRunwayMonths
        │   └─ the repository's ONE mirror of RULE-EMERG-FIRST. The engine holds the citation,
        │      not the number — a second mirror is ADR-0017 trigger 2 (ADR-0035).
        └─ GoalWaterfallEngine.allocate(...)               :domain:engines:goals
            ├─ gateHolds = runwayBps == null || runwayBps < gateMonths × 10 000
            │              └─ UNKNOWN HOLDS THE GATE: no evidence of a buffer is not evidence.
            │                 Below the gate §2.8 has already left nothing, so this decides the
            │                 WORDING — blockedByEmergencyFund — rather than the amount
            ├─ emergencyAllocated = gateHolds ? min(distributable, topUp) : 0   → now always 0
            ├─ per goal, IN THE CALLER'S ORDER:
            │      allocated = gateHolds ? 0 : min(remaining, requiredMonthly)
            │      └─ strict priority, never pro rata. Money.allocate is a SPLITTER and would
            │         be the wrong tool; min() in a fold cannot create or lose a paise, so no
            │         rounding rule appears anywhere in the engine.
            ├─ levers per under-funded goal, at the ALLOCATED rate (FR-GOAL-003)
            └─ init { require(emergencyAllocated + Σ allocated + unallocated == max(surplus,0)) }
                └─ the invariant lives on the TYPE; it now holds over the REMAINDER §2.8 left
   }
```

**The order is the only stored part of the plan**, because it is the only part the user decides:
`goal.sort_order` at schema 21, defaulted to zero so an upgraded profile's list does not move.

```
GoalsEvent.MoveUp / MoveDown / MoveGoal      ← drag, or the semantic custom actions TalkBack uses
└─ GoalsViewModel.reorder(from, to)
    │   out-of-range indices ignored here, so a drag released off the end is harmless
    └─ GoalRepository.reorder(everyGoalIdInOrder)
        └─ withTransaction { goalDao.setSortOrder(id, index, now) }   ONE clock stamp for the lot
            └─ sort_order is POSITIONAL, so the WHOLE list is written, never the moved pair —
               a partial write leaves the rest sharing a rank and the tie-break decides the plan
```

**`RULE-EMERG-FIRST` finally has a reader.** It has been in the rulebook since day one, `severity:
fail`, with `AI-GOAL` in its `consumed_by` and nothing consuming it. It is cited on **every** plan,
not only when it fires — a gate is evaluated every time and both outcomes decide whether goals are
funded, which is the one place this departs from 7.2's "cite only what fired" (ADR-0035).

### 2.7 · What a goal's progress is actually made of (issue 7.4)

§2.5 and §2.6 both read `goal.saved_minor` — a number the user typed. This is the path that derives
most of it from their own ledger instead, and the path that lets them point at a movement and say
*that one was for this*.

**The read.** `saved` stops being a column and becomes a column plus a query:

```
GoalsScreen → GoalsViewModel.uiState                       :feature:goals
└─ GoalRepository.observeGoals()                           :data:repository (ARC-005)
    └─ activeProfileId.flatMapLatest { profileId ->
        │   THREE FLOWS NOW, because progress has three moving sources. Linking a movement has to
        │   move the figure on this screen with nobody re-reading anything.
        combine(
        ├─ goalDao.observeForProfile(profileId)             → the rows, in sort_order
        ├─ goalDao.observeEvidenced(profileId, today)       → ONE `UNION ALL`, one `GROUP BY`
        │   ├─ goal_contribution ⋈ transactions            → ABS(amount_minor)
        │   │      the user pointed at ONE movement, so the act of linking asserts the direction:
        │   │      a ₹5,000 SIP debit is stored negative and still funds the goal
        │   ├─ goal_funding_account ⋈ transactions         → SIGNED amount_minor
        │   │      a claim about a POT, so an outflow reduces it and both legs of an internal
        │   │      transfer net to zero instead of counting twice
        │   │      bounded below by linked_from_iso_date — what stops a newly dedicated account
        │   │      crediting the goal with two years of history the instant it is linked
        │   ├─ AND NOT EXISTS (the same txn explicitly linked TO THIS GOAL)
        │   │      the dedupe. Per goal, because the same movement may evidence a different one —
        │   │      that is a separate claim
        │   └─ both halves bounded by booked_on_iso_date <= today
        │          a future-dated transaction (3.4) has not happened, so it cannot be progress
        └─ recurringRuleDao.observeIncomeDueDate(profileId) → RULE-PAY-FIRST's anchor day
               the quick-setup `income` seed (2.3) already carries it; null when there is none,
               and null is silence rather than an invented payday (P-03)
       ) { rows, evidence, incomeDue ->
        └─ per row:
            declared   = Money(row.saved_minor)             ← §15's ghost progress, UNCHANGED
            evidenced  = max(evidence[row.id] ?: 0, −declared)
            │              THE PAIR IS FLOORED TOGETHER, not the total at zero: clamping the total
            │              would make `saved − savedEvidenced` report a figure the user never typed
            saved      = declared + evidenced
            └─ GoalEngine.plan(GoalPlanInput(specs, today, contributionAnchorDay))
                └─ GoalProjection.savedEvidenced / .savedDeclared
                    require(evidenced + declared == saved)  ← the split reconciles, or nothing renders
       }
```

**The write.** A second repository, because it owns different tables — ARC-005 asks that exactly one
class touch a DAO, not that one class touch every DAO:

```
GoalDetailScreen → GoalDetailViewModel                     :feature:goals
│                  route CfoRoute.GoalDetail(goalId), typed (ARC-001)
├─ GoalRepository.observeGoals()  ── filtered to this id, so the two screens cannot disagree
├─ GoalContributionRepository.observeContributions(goalId)
│   └─ goalContributionDao.observeForGoal(goalId)
│       └─ flatMapLatest → transactionDao.observeByIds(linkedIds)
│              THE LINKS ARE THE INDEX; THE LEDGER IS THE TRUTH. Resolving through the rows on
│              every emission is what stops an edited amount leaving a stale contribution behind,
│              and what makes a soft-deleted transaction stop counting with nothing unlinked.
├─ GoalContributionRepository.observeLinkable(goalId)
│   └─ transactions.observeRecent(100) minus already-linked minus the transfer_out leg
│          a transfer is ONE movement stored as two rows (ADR-0008); offering both would invite
│          the user to link the same money twice
└─ GoalContributionRepository.link / unlink / linkAccount / unlinkAccount
    ├─ link:   findIncludingDeleted(goalId, txnId) → REVIVE that row, or mint one
    │            the unique index forbids a duplicate, so re-linking something once unlinked is
    │            an ordinary action rather than a failure — and the original created stamp stays
    └─ unlink: softDelete(goalId, txnId, now)
                 the progress reverses to the paise AND `when this was linked` survives. A hard
                 DELETE would do the first and destroy the second, and 7.4 asks for both.
```

**Clearing the ghost figure is an ordinary goal edit**, which is why it goes through `save` rather
than reaching for the DAO:

```
GoalDetailEvent.ClearGhostProgress
└─ GoalRepository.save(GoalDraft(…, saved = ZERO), id = goalId)
       the DECLARED half is what is zeroed; the evidenced half is not this screen's to touch and
       could not be zeroed without unlinking the movements that produced it
```

**One figure this moves elsewhere, and it was not obvious.** `GoalsViewModel.openEditor` filled the
editor's *Saved so far* field from `goal.saved` — correct until 7.4, and from 7.4 the **total**. It
now loads `goal.savedDeclared`; loading the total would have folded the evidenced half into
`saved_minor` on every edit and doubled it on the next read. Nothing in 7.1's code changed; what it
meant did.

Safe-to-Spend moves too, by design: `requiredMonthly` falls as `saved` rises, and `RULE-STS`
subtracts the total (§2.1). Linking a contribution now raises the headline figure.

### 2.8 · Where the next rupee should go — the whole household in one order (issue 7.5)

§2.5–§2.7 each answer one question — what a goal needs, how long the buffer lasts, who gets the
surplus. This is the path that ranks all of them, plus the user's debts, into §36's single order.

**The read.** A third repository built on the other two, adding only what nobody resolved before:

```
DashboardScreen → DashboardViewModel.uiState.orderOfOperations        :feature:dashboard
│                 NextBestRupeeCard — FOO-002's single top action
│                 "See the full order" → CfoRoute.OrderOfOperations (typed, ARC-001)
│                   → OrderOfOperationsScreen → OrderOfOperationsViewModel
└─ OrderOfOperationsRepository.observe()                               :data:repository (ARC-005)
    └─ combine(
        ├─ SurplusRepository.observeMonthlySurplus()                   extracted 2026-09-18
        │      the P50 of observed surplus, else the declared envelope, else unknown — ADR-0035's
        │      stand-in for the forecast 9.2 never built. Owned by neither screen, so §2.6 can
        │      consume THIS path's remainder without a cycle (ADR-0038)
        ├─ GoalRepository.observeGoals()                               §2.5
        │      Σ requiredMonthly and the count ← Stage 5's need, before anything decides who gets it
        ├─ EmergencyFundRepository.observeEmergencyFund()               §2.6 (7.2)
        │      essentials, liquid               ← Stage 0
        │      shortfall, topUp, runway         ← Stage 3 and the gate
        │      status == UNKNOWN → shortfall = null
        │             EMF reports ₹0 when it cannot size the fund; passed on, that would read "done"
        └─ observeDebts()                                               THE NEW READ
            └─ activeProfileId.flatMapLatest { profileId ->
                combine(
                ├─ accountDao.observeWithBalances(profileId, includeArchived = false, today)
                ├─ creditCardDao.observeForProfile(profileId)   → apr_bps (nullable)
                └─ loanDao.observeForProfile(profileId)         → annual_rate_bps
                ) → per account:
                    CREDIT_CARD → DebtPosition(CARD, −balance floored at 0, apr or null)
                    LOAN        → DebtPosition(LOAN, …) ONLY when a loan row exists
                                  no terms = no rate = no band that is not a guess (P-03)
                    anything else → not a debt this engine can place
            }
       ) { plan, fund, debts ->
        emergencyGateMonths = QuickSetupRules().emergencyRunwayMonths   RULE-EMERG-FIRST's ONE mirror
        └─ OrderOfOperationsEngine.rank(input)                         :domain:engines:orderofoperations
            │   eight stages, in §36's order, each min(remaining, claim)
            │   bands decided once: fire ≥ 1350 bps or unrated card · grey 1000..1349 · low < 1000
            │   gate = runway unknown || runway < gate × 10 000 bps → Stages 5–7 BLOCKED
            └─ Err (a sum past Long.MAX_VALUE) → rank again WITHOUT the surplus, debts and goals
                   a flow that stopped emitting would leave the card "working it out" for ever
       }
```

**Nothing is written.** The ranking is advice (P-07): no table, no worker, no stored insight yet.
Editing a card's APR in Accounts is what moves a debt between stages — the flow re-emits because
`credit_card` changed. The loop is closed on screen:

```
OrderOfOperationsScreen ─ "Add the card's rate in Accounts"   (only under a card with no rate)
└─ CfoRoute.Accounts → AccountEditorScreen → "Annual interest rate (%)"
    └─ AccountEditorViewModel.save
        ├─ hasPartialCardTerms → Err(validation)   a rate with no limit/days has nowhere to go —
        │                                          reported, never silently dropped
        └─ toCreditCard: parseRateBps("42") = 4200 → CreditCardRepository.save → credit_card.apr_bps
            └─ creditCardDao.observeForProfile re-emits → the ranking moves the card between stages
```

**Rules reach it two ways.** Stage thresholds come from `OrderOfOperationsRules`, a typed mirror of
`financial-order-of-operations.json` held by a drift test. `RULE-EMERG-FIRST`'s number comes from the
repository, never from the engine's own mirror (ADR-0035, ADR-0037).

**Known divergence, recorded.** Past the gate this path gives the emergency fund its monthly pace
before the goals; §2.6's waterfall gives it nothing. Re-pointing §2.6 at what this path leaves after
Stage 3 is ADR-0037's first follow-up.

---

### 2.34 · Debts, tax, and where each tab leads (ADR-0084, ADR-0085)

**Two new screens, each one repository away from an engine.** Neither writes anything (P-07).

```
CfoRoute.Debts → DebtOverviewScreen → DebtOverviewViewModel
└─ SimulatorRepository.observeOverview()       re-emits as loans/cards change
   ├─ observeDebts()                           loans' next instalment + cards with APR, statement, minimum
   ├─ DebtPayoffSimulator.simulate(extra = 0)  AI-SIM: months + interest at minimums only
   └─ DebtOverview.of(debts, plan, provenance) sort by rate, sum owed and minimums (paise)
   "Plan a faster payoff" → CfoRoute.Simulators

CfoRoute.Tax → TaxScreen → TaxViewModel        rupees typed → paise (TaxInputParser); any edit clears the estimate
└─ TaxRepository.estimate(salary, deductions)
   └─ TaxEngine.estimate(TaxInput(todayIsoDate = clock.today() in the profile zone, …))
      → verdict · limitations (above the working) · totals · break-even · both regimes' slabs
```

**Where each tab and screen is reached from (ADR-0085).**

```
Home (Dashboard)  SetupChecklist(SetupProgress.of(state)) → AddTransaction | Budgets
                  hero → PurchaseAdvisor | Chat;  empty hero → no button (the checklist's income
                  row is the action, 2026-12-04)
                  NextBestRupeeCard → OrderOfOperations;  InsightFeed
                  This month → Budgets ("See all") | Transactions ("See all"); each section hidden while
                  empty — the checklist row is the action (2026-12-09, ADR-0085 third pass)
                  Explore → Debts · Tax (only if TaxMode.IS_ENABLED) · Goals · EmergencyFund
                  pull down → DashboardEvent.Refresh
Money (Accounts)  → AccountEditor · Holdings · Allocation · Debts · Vehicles · Owned
Plan (Budgets)    PlanLinks → Goals · EmergencyFund · Tax (if on) · Simulators · Opportunity
                  empty state → onRecordSpend → AddTransaction (2026-12-04: budgets start from a
                  category being spent in, so the empty screen leads to a spend)
Reports           ReportsScreen (DashboardViewModel) → cash flow, plan vs outcome, streams,
                  forecast, health;  "Manage categories" → Categories (with back)
You (Settings)    … → Consents · Erase · DataExport (ArchiveHost + ArchiveSection, unchanged)
AddTransaction    save Ok → RecentSaves.announce(UndoableSave(rowId | null for a transfer)) → back
                  capture row → ReceiptReview | SmsDrafts
                  date chips: Today | Yesterday → ScheduleEvent.DateSelected (no dialog);
                              Other day → DatePickerOpened (2026-12-08)
                  "Add merchant, note or split" → OptionalDetails → SplitToggle/SplitEditor
SmsDrafts         consent off → "Turn it on" → Consents (never the system dialog directly)
```

**Saved · Undo (ADR-0085), across the screen boundary.**

```
AddTransactionViewModel.save ─ Ok ─→ RecentSaves.announce           (:data:repository, no replay)
MainActivity.AppContent → UndoSnackbar → UndoSaveViewModel.saved.collect
   └─ showSnackbar("Saved ₹…", action = "Undo" only when rowId != null)
        └─ ActionPerformed → UndoSaveViewModel.undo → TransactionRepository.delete(rowId)   soft, DB-002
             └─ "Removed. Nothing else changed." | "Could not undo — …"
```

**Deleted · Undo (ADR-0091), in the same snackbar host.**

```
Accounts | Goals | Holdings | Budgets ViewModel.delete ─ Ok ─→ RecentDeletes.announce(DeletedItem(kind, id))
SmsDraftsViewModel.dismiss | RecurringEvent.Dismiss ─ Ok ─→ the same announce
MainActivity.AppContent → UndoSnackbar → DeleteUndoEffect → UndoDeleteViewModel.deleted.collectLatest
   └─ showSnackbar("Account deleted", action = "Undo", Long)
        └─ ActionPerformed → UndoDeleteViewModel.undo → DeletedItemRepository.restore(item)
             ├─ TombstoneDao.restore…(activeProfileId, id)     a holding: its lots first, one transaction
             ├─ TombstoneDao.reopenSmsDraft | forgetDismissedRule     the two dismissals
             └─ "Put back as it was." | "Could not put it back."
Transactions, one row or many → TransactionRepository.deleteAll → UndoBatch → the list's own snackbar → restoreAll
GoalDetailEvent.ClearGhostProgress → clearedSaved in the state → RestoreGhostProgress → GoalRepository.save
ChatEvent.Clear → ChatRepository.clear → ForgottenChat (rows hard-deleted, held in memory) → UndoClear → restore
Receipt photo "Delete" → ReceiptDeleteDialog ─ confirmed ─→ ReceiptDeleted → deleteImage     no Undo: the file is gone
Holding ⋮ "Edit" → HoldingsEvent.EditHolding → openEditor (find + lotsOf)
HoldingsEvent.RemoveLot → removedLotIds ─ Save ─→ InvestmentRepository.deleteLot, then saveLot     Cancel keeps them
```

**Four reads added by the screen review (2026-12-24).**

```
AppLockViewModel ← ConsentStore      no consent that reaches outside → "Everything stays on this phone."
GoalDetailViewModel ← GoalWaterfallRepository.observeWaterfall → this goal's line → GoalPlanCard (levers, date)
OrderOfOperationsScreen, tax step → onOpenTax → CfoRoute for the regime comparison   null when tax is off
Account editor | Correct balance | Onboarding: typed amount → AccountType.signed(amount)   owed types store it negative
```

**The typed balance is today's (ADR-0092).**

```
create → account.opening_balance_minor + balance_stated_on_iso_date = the day chosen, never after today
onboarding Finish → findAccountProblems → refused on the field | persistFirstAccount;  Skip → no account
every balance read → MOVEMENT_AS_OF     rows dated before the stated day are already in the amount
edit → AccountRepository.update → writeAccountEdit
   ├─ amount untouched            → details only
   ├─ nothing recorded yet        → the amount and its day are corrected in place
   └─ otherwise                   → writeAdjustment, the same row "Correct balance" posts
```

### 2.35 · Editing a payee, and a new import learning the edit (ADR-0086)

**One edit, every row with that name.** The sheet sends only what changed; the repository writes it
in one Room transaction.

```
TransactionDetailContent "Edit name, category or type"
└─ TransactionsScreen.onEdit → TransactionsEvent.DetailDismissed
                             → EditTransactionViewModel.onEvent(Opened(row))
      └─ MerchantEditRepository.countSameName(id)    "Also changes 3 other transactions from …"
   Save → EditTransactionUiState.toEdit(row)          name always; category/type/amount/day only if changed
      └─ MerchantEditRepository.apply(MerchantEdit)   withTransaction:
         ├─ correctRow(amount, day)                   this row only; a new day leaves a deleted copy
         │                                            on the old one, so repairStaleHistory starts there
         ├─ MerchantEditDao.renameMerchant            merchant_raw = COALESCE(merchant_raw, merchant)
         ├─ MerchantEditDao.recategoriseMerchant      not transfers, not split parents
         ├─ MerchantEditDao.retypeMerchant            expense|income only; sign flips with the type
         └─ recurringRulesNamed(old) → delete + upsert under recurringRuleId(new name)
   list, recurring proposals, dashboard → re-emit from their Room flows
```

**A new SMS from a renamed payee.** Every caller of `create` (SMS accept, Add all, receipt, the add
screen) goes through the lookup.

```
TransactionRepository.create(draft)
└─ learnedEditFor(draft, account.profileId)
   ├─ MerchantEditDao.learnedEditFor(profile, LOWER(TRIM(draft.merchant)))   latest edited row
   └─ draft.withLearnedEdit(row)        name always; automatic source → category as learned;
                                        manual → own category, learned one fills a blank; sign never learned
   → rowFor(...).copy(merchantRaw = original spelling)
```

**Recurring series (detector 1.2, ADR-0087).**

```
RecurringRepository.observeSuggestions
├─ observeRecurringCandidates  (+ recurring_plan)      ┐
├─ observeDecidedRules         (name, amount)          │ combine
├─ observeStopped              ended bills             ┘   their payments up to the day of the stop go
└─ RecurringEngine.detect
   ├─ group by payee → seriesGroups: tagged plans | price tiers (sign, 5% of the tier's first)
   ├─ CadenceClassifier: steady N-day (≥2 gaps, ±1 of the midpoint, 5..400, not ~same day each
   │                     month; 7 → WEEKLY, 365 → YEARLY) → else calendar on the median gap
   └─ RecurringSeries(label = payee | "payee · plan", everyDays, cadenceCode = every_<n>_days)
   → filterNot { decided.any(series.isAnsweredBy(name, amount)) }      an ended bill is not an answer to later payments
confirm/dismiss → recurring_rule(id = recurringRuleId(label, tier amount | none), cadence = code)
ForecastRepository.commitmentOf → CadenceCode.decode → Commitment(EVERY_N_DAYS, everyDays) → plusDays(n·k)
PaydaySection | chat payday card → PaydayRepository.setPayday → cadence monthly | monthly_last_working_day (ADR-0094)
   └─ settings: the slider hands over one day per drag; PaydayViewModel writes one at a time, newest last
List<RecurringRuleEntity>.salary()               the one selector: Settings, forecast (withOneSalary), goals (paydayAnchor)
   └─ detected credit → PaydayStatus.salaryFrom → "Based on your monthly credit from …" (P-02)
BillRepository.stop → observeStopped → withoutStopped: payments up to the stop leave the forecast and the streams
MerchantEditRepository.apply(plan) → tagPlan(payee, exact amount) → tier rule → "payee · plan"
TransactionRepository.create → learnedEditFor → planFor(payee, amount) → recurring_plan
```

---

### 2.37 · The things you own, and what renews every year (ADR-0090)

```
AccountsScreen → "Things you own" → OwnedScreen → OwnedViewModel
├─ Save(Item | Renewal | Care)     → OwnershipRepository.save* / logCare     dates checked against today
├─ Save(Quote)                     → checkRepair()                            asked, never stored
├─ MarkRenewed(id)                 → due date moves to its next year
├─ PutOnBuyList(id)                → BuyListRepository.add(name, price paid)  §13.3; the user's tap (P-07)
└─ observeRegister()               → OwnershipReader: appliance + appliance_service + yearly_renewal
      → AI-OWN.assess()            life stage · set aside · warranty · renewal stage
      → AI-APP                     next service, only for the five kinds it knows

InsightRepository.inputOf → OwnershipSignals.household(register) → AI-ORCH 1.1
      RENEWAL_DUE · ITEM_SERVICE_DUE · ITEM_PAST_LIFE → dashboard card
      InsightNotifier → NotificationKind.MAINTENANCE                          a renewal is told again once overdue
```

---

### 2.36 · Sarvam, the opt-in cloud verbaliser — consent, key and call log (ADR-0088)

```
CfoApplication.onCreate()
└─ CloudAssistGate.start()                             app/cloud — consent only; no Keystore, no DB
     ConsentStore.observe(CLOUD_LLM) → @Volatile consented     unreadable → false (absence ≠ consent)

ConsentsScreen (Settings → What this app may use)      feature/settings
└─ the "Ask Sarvam" card: Allow/Withdraw + CloudKeySection
   ├─ CloudKeyChanged(text) → state only
   ├─ CloudKeySaved   → ConsentsViewModel.saveKey() → CloudAssistRepository.saveKey()
   │                      CloudKeyRules.cleaned()  blank / spaces / > 256 chars → field marked invalid
   │                      SarvamKeyApi.check()     fixed text, 5 tokens, none of the user's data (ADR-0089)
   │                        401/403 → REJECTED, not stored · 402 / no answer → stored, and said
   │                        counted as a CLOUD_LLM_CALL like any other
   │                      CloudKeyStore.write()    Tink AES-256-GCM → filesDir/cfo-cloud-llm-key.bin
   ├─ CloudKeyRemoved → CloudKeyStore.erase()
   └─ "Sent to Sarvam N times" ← AuditLogRepository.countSince(CLOUD_LLM_CALL)      (CHT-005)

EraseRepository → CryptoSecrets.inventory now includes the cloud key's alias, keyset and file
```

SettingsViewModel also follows `observeKeySaved()`: the Sarvam switch on with no key shows a warning.

The chat turn that uses it is §2.17's diagram (slot 1 of the model route).

### 2.38 · The Home tour, once for a new user (2026-12-31)

```
OnboardingWriter → SettingsStore.completeOnboarding → home_tour_pending = true
MainActivity.StartedApp → HomeTourHost → HomeTourViewModel.isDue  (pending, and not just closed)
  └─ due + Home on screen → TourOverlay → TourStep.entries, less those with no control on screen
       control → Modifier.cfoTourTarget(…) → CfoTourAnchors → the hole in the mask
Skip · Done · Back · Escape → HomeTourViewModel.finish → home_tour_pending = false
Settings → "Take the tour" → HomeTourViewModel.replay → pop to Home → the same path
```

Leaving Home or closing the app part-way writes nothing, so the tour is offered again. The search step
needs Recent activity's "See all", which is drawn only once there is a transaction.

---

## 3 · Shape B — a background worker

The app is usually not open when a band is crossed. Budget alerts, as the worked example:

```
CfoApplication.onCreate()
└─ BudgetAlertWorker.schedule(context)                        app/work/BudgetAlertWorker.kt
    └─ WorkManager.enqueueUniquePeriodicWork(
           "budget-threshold-alerts", KEEP, every 1 day)
           │  KEEP, not REPLACE: rescheduling on every launch would reset the period, so a
           │  user who opens the app daily would never reach the first run.
           ⋮  (up to a day later, app may be closed)
           ▼
HiltWorkerFactory → BudgetAlertWorker.doWork()
│
├─ sessionLock.isUnlocked.value == false  →  Result.retry()   ← BEFORE the repository injects
│                                            provideDatabase throws while locked (SEC-002).
│                                            retry, not failure: nothing is wrong, and the band
│                                            stays crossed, so no alert is lost.
│
├─ repository.get().pendingAlerts()                            Provider<T> — resolved only here
│   ├─ database.budgetDao().observeCategoryBudgets(...)
│   ├─ engine.alert(...)                                       → shape C
│   └─ minus rows already in budget_alert for this month
│
└─ for each pending alert:
    ├─ repository.get().markNotified(alert)      CLAIM FIRST
    │   └─ budgetAlertDao().insertIfNew(...)     OnConflictStrategy.IGNORE
    │       └─ UNIQUE(profile_id, budget_id, month_start_iso_date, band)
    │           returns false if another run already claimed it → stay silent
    │
    └─ notifier.notify(alert)                    ONLY IF THIS RUN CLAIMED IT
        ├─ POST_NOTIFICATIONS not granted (API 33+)      →  return false
        ├─ areNotificationsEnabled() == false            →  return false
        │   Both checks are inlined here rather than extracted into a helper: Android lint's
        │   MissingPermission only follows a permission check within a single method, so a
        │   helper would turn a build-blocking error into a suppression.
        ├─ compose(alert)                        strings.xml + MoneyFormatter
        ├─ NumericGuardrail.verify(text, allowedAmounts, allowedPercents)   AI-ARC-004
        │   └─ not Pass  →  return false, post nothing
        └─ NotificationManagerCompat.from(context).notify(...)
```

**Claim before notify, and the claim is a database constraint.** The unique index is the mechanism;
the `notify_once_per_band_per_month` flag in the rule row only documents the intent. A crash between
the two steps costs one notification, never a duplicate.

The other six workers are this same shape: lock check → read → act → `success`/`retry`.

### 3.1 · The card-payment reminder — the same shape, three differences (issue 6.1)

```
CfoApplication.onCreate()
└─ CardAlertWorker.schedule(context)                           app/work/CardAlertWorker.kt
    └─ enqueueUniquePeriodicWork("card-payment-alerts", KEEP, every 1 day)
           ▼
CardAlertWorker.doWork()
├─ sessionLock.isUnlocked.value == false  →  Result.retry()    same SEC-002 guard
├─ repository.get().pendingAlerts()                            CreditCardRepository
│   ├─ creditCardDao().forProfile(profile) + accountDao().findWithBalance(...)
│   ├─ balance is a liability → negated once here, so the engine sees a magnitude
│   ├─ engine.alert(CardAlertInput(card, today = clock.today(), outstanding, rules))   → shape C
│   └─ minus rows already in card_alert for this cycle
├─ settingsStore.observe().first()  →  privacyBlurEnabled      read ONCE per batch (ADR-0022)
└─ for each pending alert:
    ├─ repository.get().markNotified(alert)      CLAIM FIRST
    │   └─ UNIQUE(profile_id, account_id, cycle_start_iso_date, kind)
    └─ notifier.notify(alert, blurAmounts)       ONLY IF THIS RUN CLAIMED IT
        └─ NumericGuardrail.verify(...)          AI-ARC-004, on alert.usedPercent as posted
```

1. **The claim key is the statement date, not a month.** A card billing on the 25th has a cycle
   straddling two calendar months, so a month-keyed claim would let one statement's reminder fire
   twice — the one place this differs structurally from `budget_alert`.
2. **Two kinds can fire on the same day** (`DUE_SOON` and `UTILISATION`), so `pendingAlerts()`
   returns a list per card and the unique index carries `kind`.
3. **The blur flag is read here, not in the notifier**, once per batch: a DataStore read per
   notification would be work for nothing, and a failed read means "not blurred" exactly as it does
   in `MainViewModel`.

---

### 3.2 · The price refresh — the only *background* path that can open a socket (issue 6.5)

> Since ADR-0088 the chat's cloud model (§2.36) is the second path through `:core:network`; it is
> user-initiated, consent-gated and never runs in a worker.

```
CfoApplication.onCreate()
└─ MarketPriceWorker.schedule(context)                         app/work/MarketPriceWorker.kt
    └─ enqueueUniquePeriodicWork("market-price-refresh", KEEP, every 1 day,
                                 Constraints(NetworkType.CONNECTED))
                                 │  THE ONLY CONSTRAINT IN THE APP. The other seven workers are
                                 │  pure local computation; gating one of them on connectivity
                                 │  would break the app in airplane mode (P-04).

MainActivity.onCreate() → AppLockGate { LaunchedEffect(Unit) }
└─ MarketPriceWorker.refreshNow(context)                       API-002, once per unlock
    └─ enqueueUniqueWork("market-price-refresh-now", KEEP, one-time, same constraint)
           ▼
MarketPriceWorker.doWork()
├─ sessionLock.isUnlocked.value == false  →  Result.retry()     same SEC-002 guard
│
└─ repository.get().refresh()                                  MarketPriceRepository
    │
    ├─ GATE 1  consents.observe(MARKET_DATA).first()           P-01
    │          not Ok, or not granted  →  Ok(0)                 ← an unreadable store is NOT a grant
    │          NOTHING BELOW THIS LINE RUNS. No request is built, no socket is opened.
    │
    ├─ GATE 2  holdingDao.distinctPriceKeys(profile)            EXT-003
    │          empty  →  Ok(0)                                  a null price_key is the opt-in switch
    │          This query CANNOT RETURN ANYTHING BUT A PRICE KEY — the request payload is
    │          identifier-only by construction, not by review.
    │
    ├─ GATE 3  holdingDao.forProfile(profile)                    read stays on the device
    │          └─ engine.priceFreshness(...)                     → shape C, per row
    │              └─ PriceFreshnessRules.refreshMinutesFor(class)   RULE-PRICE-STALE (rulebook)
    │          nothing refreshDue  →  Ok(0)
    │
    ├─ api.quotes(keys ∩ due)                                    :core:network
    │   ├─ MarketDataFactory.create(NetworkConfig.UNCONFIGURED)
    │   │   └─ baseUrl blank → UnconfiguredMarketDataApi
    │   │       NO OkHttpClient IS CONSTRUCTED. No pool, no DNS, no socket.  ← the shipping build
    │   │       └─ Err(AppError.Network(retryable = false))
    │   └─ (configured build) Retrofit → pinned OkHttp → GET /v1/market/prices?ids=…
    │       └─ RetrofitMarketDataApi drops a quote that is unasked-for, non-positive, or malformed
    │   Err  →  Ok(0)                                            P-04: keep the cached price
    │
    └─ holdingDao.updatePriceByKey(profile, key, paise, asOf, fetchedAt)
        UPDATE of four named columns. `name` and `asset_class` DO NOT OCCUR IN THE STATEMENT,
        so a refresh landing during a rename cannot revert it — the guarantee is in the SQL.
```

**Every failure is `Ok(0)`, not `Err`.** No consent, no keys, nothing due, and no backend are all the
feature correctly doing nothing. `Err` is reserved for the database failing, which is the only thing
`retry()` can help with — reporting a missing proxy as a failure would have WorkManager backing off
for ever on every install, since today that is all of them.

The staleness the user sees comes from the same engine call on the read path (§2.3), so the label and
the refresh decision cannot disagree.

---

## 4 · Shape C — an engine

Pure Kotlin, no Android, no clock, no I/O. **Fixed input → fixed output** (P-08).

```
repository (owns the Clock, the DAO and the profile)
│
└─ assembles BudgetAlertInput(categoryId, categoryName, budgeted, spent, nowUtcMillis, rules)
    │   The repository is the only layer that may read a clock or a row. The engine is handed
    │   everything and reaches for nothing.
    │
    └─ BudgetEngine.alert(input) : Result<BudgetAlert?, AppError>       ← the one public interface
        └─ DefaultBudgetEngine.alert                                    internal impl (ARC-003)
            └─ BudgetAlertBands.evaluate(input)
                ├─ budgeted == ZERO      → null          a legitimate answer, not an error
                ├─ usedBps = spent.minor * 10_000 / budgeted.minor      integer only (MNY-002)
                ├─ usedBps >= exceededPct * 100 → EXCEEDED
                │  usedBps >=     warnPct * 100 → WARN
                │  else                          → null
                └─ BudgetAlert(band, usedBps, budgeted, spent, overspentBy, provenance)
                    └─ provenance.evidence = [ RuleCitation("RULE-BUD-ALERT", "1.0") ]
                        └─ init { require(evidence.isNotEmpty()) }   ← P-02, enforced in the type
```

**What happens when an engine returns `Err`** (issue 4.7). Every `BudgetEngine` method is
`runCatchingToResult`, so every one can. `RoomBudgetRepository` follows the line the engine's own
interface already draws — three of the four document `Ok(null)` as a legitimate answer, and `status`
does not:

```
engine.suggest / .alert / .review  → Err ──→ getOrNull() ──→ null
                                                             └─ no offer / no band / no card;
                                                                the figures beside them survive
engine.status                      → Err ──→ throw BudgetEngineFailure(appError)
                                              ├─ on a Flow path  → consumer's .catch{} → error banner
                                              └─ inside a suspend read (pendingAlerts,
                                                 acceptSuggestion, acceptReviewProposal)
                                                 → runCatchingToResult catches → Err   ← §21.6 holds
```

`BudgetEngineFailure` extends plain `Exception`, **not** `IllegalStateException`, precisely so the
second arm works: `runCatchingToResult` rethrows `ISE`/`IAE` as programmer errors, so `error(...)`
there — the shape `NetWorthRepository.computeFrom` uses — would escape into `viewModelScope` and
`CoroutineWorker` as a crash.

**Thresholds come from data, not code.** `BudgetRules` is a typed mirror of the row in
`ai/rules/rules-kb.json`; `RulebookDriftTest` reads the real JSON and fails the build when the two
disagree (see [ADR-0017](docs/adr/0017-budget-thresholds-stay-a-typed-mirror.md)).

**A result that cannot cite a rule cannot be constructed.** The `require` in `init` is why "show the
work" is not a convention someone can forget — it is a precondition on the type.

**The review is the same shape, one call further.** `BudgetEngine.review(input)` walks every
budgeted category, decides materiality the identical way `alert` decides a band (`varianceBps`
against `RULE-BUD-REVIEW.min_variance_pct`), and for each material row calls **its own `suggest`**
to price a proposal — the same `BudgetEngine.suggest` a plain suggestion card calls, so a reviewed
proposal is provably the same number. See `domain/engines/budget/ENGINE.md` for the full formula;
it is not re-drawn here because it is the alert diagram above with one more internal call.

---

## 4.5 · Shape D — the home-screen widget (issue 5.5)

The fourth shape this file reserved a slot for. It is the only surface that renders **outside the
app's process**, and the only one that must work while the app is **locked** — which is what makes
it a shape rather than another screen.

```
WRITE — two paths, deliberately separate                     :app is the only writer
│
├─ CfoApplication.onCreate()
│   ├─ WidgetRefreshWorker.schedule(this)      periodic 6h, KEEP, NO Constraints (P-04)
│   ├─ WidgetRefreshWorker.refreshNow(this)    one-shot REPLACE — this launch's figures
│   └─ widgetBlurWatcher.start()               beside smsConsentWatcher, same seam
│
├─ WidgetRefreshWorker.doWork()                            shape B — the FIGURES path
│   ├─ !sessionLock.isUnlocked.value → Result.retry()      BEFORE Provider<T>.get() (SEC-002)
│   ├─ settingsStore.observe().first()                     blur, same read BudgetAlertWorker does
│   ├─ safeToSpend.get().observeSafeToSpend().first()      null is an answer, never ₹0 (P-03)
│   ├─ netWorth.get().observeCurrent().first()
│   └─ CfoWidget.writeFigures(...)   →  null figure REMOVES its key, never writes 0
│
└─ WidgetBlurWatcher.start()                               the BLUR path — no database at all
    └─ settingsStore.observe().map{ blurEnabled }.distinctUntilChanged()
        └─ CfoWidget.writeBlurred(context, blurred)
                                       ⇣
                    files/datastore/appWidget-<id>.preferences_pb
                    safe_to_spend_minor · net_worth_minor · blurred     ← THE CACHE
                                       ⇣
READ — in the launcher's process, and it may not fail
CfoWidgetReceiver (plain, no Hilt)  →  CfoWidget.provideGlance()
└─ currentState<Preferences>().toWidgetSnapshot()      no DI, no DAO, no suspend that can throw
    └─ GlanceTheme { CfoWidgetContent(snapshot) }      light/dark from the system, not CfoTheme
        ├─ WidgetLayout, from LocalSize (Exact)        one row: safe-to-spend alone; taller: both figures
        ├─ amountText(amount, blurred, pending)        THE only place a digit can reach a launcher
        │   ├─ amount == null → "Not yet worked out"   absence is not zero
        │   ├─ blurred        → MoneyFormatter.mask()  "₹•••••••", fixed width (ADR-0022)
        │   └─ else           → MoneyFormatter.format()
        └─ clickable(actionStartActivity(launchIntent))   resolved from the package manager,
                                                          so :widget never depends on :app
```

**Why the two writers are split, and it is the whole design.** `writeFigures` needs the database
and therefore cannot run while the app is locked. `writeBlurred` needs nothing but a preference
file. A user taps the blur toggle because someone is looking *now* — often having just locked the
phone. Folding the flag into the refresh would make hiding depend on the database, and the amounts
would stay on the home screen at the exact moment they were asked to go.
[ADR-0024](docs/adr/0024-the-widget-renders-from-glance-state-not-the-database.md).

**Glance's state is the cache, not a copy of one.** Net worth had a snapshot table already;
Safe-to-Spend had none — `SafeToSpendRepository` recomputes it live from five Room reads. Either
way a cache had to exist outside SQLCipher, and putting it in Glance's own store means the value
read is the value the redraw was triggered for. There is no second store to drift.

**Nothing here is derived from the clock**, which is what makes the refresh idempotent by
construction: two runs with unchanged data write identical bytes. That is also why the widget shows
no "last updated" line — it would need the profile zone (TIM-001) on the render path.

---

## 5 · Where the layers are enforced

Not by review — by the build. Each of these fails compilation or the `:lint` task.

| Rule | What it stops | Enforced by |
|------|---------------|-------------|
| ARC-001 | `feature` → `feature` dependency | Gradle module graph; there is no dependency to import |
| ARC-002 | An Android import in `:core:model` / `:domain:*` | Those are pure-Kotlin JVM modules — `android.*` is not on the classpath |
| ARC-005 | A ViewModel touching a DAO | Room types are `internal` to `:core:database`; only `:data:repository` depends on it |
| MNY-001 | `Double totalAmount` | `CfoMoneyAsFloatingPoint` (`:lint`) |
| TIM-001 | `System.currentTimeMillis()` in domain code | `CfoWallClockInDomain` (`:lint`) |
| ARC-006 | `GlobalScope.launch` | `CfoGlobalScope` (`:lint`) |
| §21.6 | An amount or a name in a log line | `CfoPiiInLogs` (`:lint`) |
| §21.6 | A hardcoded user-facing string in `:feature:*`, `:core:designsystem` or `:widget` | `CfoHardcodedUiString` (`:lint`) |

---

## 6 · Keeping this file true

Update it **in the same commit** that changes a call path — a flow map that lags is worse than none,
because it is believed. In practice that means: a new entry point, a new worker, a new shape, or a
changed order of calls in the spine. Renaming a private helper inside one of these boxes does not.

Each session also records its own delta in `docs/sessions/`, so the history of *how* the flow got
here stays readable without this file growing a changelog.
