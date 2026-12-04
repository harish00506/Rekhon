# 2026-11-28/29 — debts, tax, and the laws-of-UX pass

The owner asked for research (seed round, global and developed markets, market gaps), then for the
two strongest gaps to be built — a debt overview and an old-vs-new tax screen — and then for the app
to be checked against the 30 Laws of UX and every finding fixed. Research reports are in
`docs/report/2026-11-28-*.md` and `docs/report/2026-11-29-laws-of-ux-review.md`. The owner chose:
turn the tax screen **on** (not build behind the flag), put debts on a **new screen**, and build on
top of the uncommitted redesign in the working tree.

## Decisions this session

Full arguments in [ADR-0084](../adr/0084-the-tax-screen-ships-salary-only-with-its-limits-above-the-working.md)
and [ADR-0085](../adr/0085-the-home-screen-keeps-five-blocks-and-every-tab-holds-what-its-name-says.md).

- **The gap report was corrected by the code.** It said the debt payoff plan was missing; the
  avalanche/snowball comparison already existed on the Simulators screen. What was missing was the
  question before it — *how much do I owe, and what do the minimums cost?* — so that is what the
  debt screen answers, and it links to the simulators for the plan.
- **No new interest arithmetic.** The minimums-only months and interest are AI-SIM run with
  `extraMonthly = 0`; the only sums are total owed and total minimums, done in `DebtOverview.of`
  in paise (P-03, MNY-001).
- **Tax ships salary-only.** No capital gains are entered, so ADR-0072's FIFO condition does not
  apply to this screen. The limitations card sits under the verdict and above the slab working, and
  a test asserts that order. The cess label names the cess, not "4%" — the rate is KB data.
- **The tax repository reads the profile clock.** A test fixes 20:00 UTC on 31 March, which is
  already 1 April in India, to prove the engine gets the user's date and so the right financial year.
- **Dashboard: five blocks.** Checklist (only while setup is open), one-figure hero with its working
  behind a tap, Needs you, This month, Explore. The analysis moved to a real Reports tab that reads
  the same `DashboardViewModel`; nothing is computed twice.
- **The plain-data archive is named "Export or import your data"** and moved under Settings, because
  Settings already has an *Encrypted backup* and "Backup and restore" would have been two things
  with one name.
- **FR-TXN-002 still holds.** Capture shortcuts moved to the top of Add transaction, but the amount
  field still takes focus on entry, so the typed path's tap count is unchanged.
- **"Can I afford this?" is hidden until safe-to-spend exists.** The first render of the empty hero
  showed three buttons; the advisor has nothing to answer against before income is recorded.
- **Not done, deliberately:** paise on hero figures (needs a rounding formatter with money-math
  tests), Undo after save (needs a delete path), deferring SMS consent to first use (ADR-0013 / P-01).

### Second pass (2026-12-03)

- **Whole rupees on headline figures only**, half-even, display-only; the working keeps paise.
- **Undo goes through a data-layer channel, not a cross-feature call.** Features cannot depend on
  `:app` or each other (ARC-001), and the add screen is gone by the time the offer matters.
- **Transfers get no Undo.** Their save result names the transfer pair; `delete` takes a row id.
- **The onboarding SMS step stays** (FR-ONB-003 requires it); the bank-SMS screen gained a way to the
  consents screen instead, and its stale "no settings screen" sentence was replaced.
- **`RepositoryModule` split by domain into five modules.** The old in-file note argued only against
  splitting by epoch.
- **`ml/llm`'s `ModelTrialTest.scoreModel`** split for detekt; the report's JSON shape is unchanged.

## Flow changed this session

```
CfoRoute.Debts → DebtOverviewScreen → DebtOverviewViewModel
└─ SimulatorRepository.observeOverview() → observeDebts() → DebtPayoffSimulator(extra = 0) → DebtOverview.of

CfoRoute.Tax → TaxScreen → TaxViewModel → TaxRepository.estimate → TaxEngine.estimate(today in profile zone)

TopLevelTab.REPORTS → CfoRoute.Reports → ReportsScreen (DashboardViewModel) → "Manage categories" → Categories
Settings → "Export or import your data" → CfoRoute.DataExport → DataExportScreen (ArchiveHost, unchanged)
Accounts → Debts · Vehicles          Budgets → PlanLinks → Goals · EmergencyFund · Tax · Simulators · Opportunity
Dashboard → SetupChecklist → AddTransaction | Budgets;  pull-to-refresh → DashboardEvent.Refresh
AddTransaction save → Toast "Saved ₹…" → back
```

`FLOW.md` §2.34 holds the full version.

## Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/.../DebtOverview.kt` | New. Debts by rate, total owed, total minimums, the minimums-only plan |
| `data/repository/.../SimulatorRepository.kt` | `observeOverview()`; `payoff` and the overview share `simulatePayoff` |
| `data/repository/.../TaxRepository.kt`, `RepositoryFactory.kt`, `build.gradle.kts` | New tax repository over AI-TAX and the profile clock |
| `domain/engines/tax/.../Tax.kt` | `TaxMode.IS_ENABLED = true` (ADR-0084) |
| `feature/advisor/.../DebtOverview*.kt`, `DebtRates.kt` | New debt overview screen, state, ViewModel, rate formatting |
| `feature/advisor/.../SimulatorsViewModel.kt` | An edit clears the result it no longer matches |
| `feature/tax/` | New module: form, verdict, limitations, totals, break-even, both regimes' slabs |
| `feature/dashboard/.../DashboardScreen.kt`, `SafeToSpendHero.kt`, `DashboardDestinations.kt` | Five blocks; working collapsed; empty states with actions; pull-to-refresh; new `DashboardActions` |
| `feature/dashboard/.../SetupProgress.kt`, `SetupChecklist.kt` | New. Setup steps derived from loaded state, and the card |
| `feature/dashboard/.../ReportsScreen.kt`, `ReportsSections.kt` | New Reports tab; three sections moved unchanged |
| `feature/dashboard/.../DataExportScreen.kt` | New home for the archive flow |
| `feature/budgets/.../PlanLinks.kt`, `BudgetsScreen.kt` | "More planning" card on the Plan tab |
| `feature/accounts/.../AccountsActions.kt`, `AccountsScreen.kt` | Debts and vehicles rows; no "+" on net worth |
| `feature/settings/.../SettingsScreen.kt`, `SettingsActions.kt`, `AppearanceSection.kt` | Reordered by use; export row; hex field behind "Custom colour…" |
| `feature/transactions/.../AddTransactionScreen.kt`, `AddTransactionCapture.kt` | Capture row first, details folded, Save pinned, Cancel removed, saved toast |
| `feature/categories/.../CategoriesScreen.kt` | Row tap edits, ⋮ menu for Edit/Delete, back arrow when opened from Reports |
| `feature/onboarding/.../OnboardingScreen.kt` | Drawn progress bar, full-width Next, Skip as a text link; shorter welcome copy |
| `core/designsystem/.../CfoHeroCard.kt`, `CfoIcons.kt` | Outlined hero secondary button; `More` icon |
| `app/.../CfoRoute.kt`, `CfoNavHost.kt`, `TopLevelTab.kt`, `di/RepositoryModule.kt`, `build.gradle.kts` | Debts, Tax, Reports, DataExport routes; tax DI; Reports tab target |
| `settings.gradle.kts` | `:feature:tax` |
| `core/model/.../MoneyFormatter.kt` | `formatWhole` — half-even to the rupee, display only (+ `MoneyWholeFormatTest`) |
| `core/designsystem/.../CfoAmountText.kt` | `wholeRupees` parameter |
| `data/repository/.../RecentSaves.kt` | New. The Saved · Undo channel (+ `RecentSavesTest`) |
| `feature/transactions/.../AddTransactionViewModel.kt` | Announces each save; toast removed from the screen |
| `feature/transactions/.../SmsDraftsScreen.kt` | Consent-off card opens the consents screen |
| `app/.../undo/UndoSaveViewModel.kt`, `UndoSnackbar.kt` | New. The snackbar and the undo (+ `UndoSaveViewModelTest`) |
| `app/.../di/*RepositoryModule.kt` | `RepositoryModule` split into five domain modules, each < 500 lines |
| `ml/llm/src/test/.../ModelTrialTest.kt` | `rowsArray` extracted for detekt |
| `*/src/main/res/values*/strings.xml` | New and renamed strings in English, Hindi, Kannada and Tamil |
| `*/src/test/...` | New: Debt*, Tax*, SetupProgress, DashboardFlowLaws, Reports*, PlanLinks; updated for renames |
| `*/src/test/snapshots/images/` | Baselines re-recorded for every changed screen |

## Verification

Run on JDK 21 (`~/.gradle/jdks/jdk-21.0.12.1+1`), 2026-12-03:

- **`./gradlew unitTests lintDebug`** — BUILD SUCCESSFUL. 6,039 test cases in the result files, 0
  failed. Includes the new suites: `SimulatorRepositoryTest` (4 new), `TaxRepositoryTest` (4),
  `DebtOverview*`/`DebtRates` (20), `:feature:tax` (27), `SetupProgressTest`, `DashboardFlowLawsTest`,
  `ReportsScreenTest`, `PlanLinksTest`, and `TaxEngineTest` with `TaxMode` on.
- **`ktlintCheck`** — clean.
- **`detekt`** — clean for every module this session touched. One finding remains, **pre-existing
  and not touched here**: `ml/llm/src/test/.../ModelTrialTest.kt:101` `scoreModel` is 40 lines.
- **Screenshots** — baselines re-recorded for dashboard, advisor, tax, accounts, budgets, categories,
  settings, transactions, onboarding and the design system. Inspected by eye: the first-run home
  (checklist, one-action hero), the loaded home, Add transaction, the tax result. The first render of
  the empty hero showed three buttons and was fixed (see Decisions).
- **Release-variant tests** — five Compose suites were running on the release variant, where
  Robolectric cannot resolve a launcher activity: the three new ones and two from the uncommitted
  redesign (`AppearanceSectionTest`, `CfoBottomBarTest`). All five are now excluded there, as every
  other Compose suite already was.
- **Not run:** SonarQube (`sonarAnalysis`) — it is a pre-commit gate and nothing was committed; run
  it before committing. No device run (`/run`, `/verify`) and no airplane-mode check on a device.
- **Pre-existing, noted not fixed:** `app/.../di/RepositoryModule.kt` is 1,230 lines, over the
  500-line rule before this session; it grew by 18.
