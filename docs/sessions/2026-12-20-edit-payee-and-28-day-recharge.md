# 2026-12-20 — Edit a payee once; the 28-day recharge cycle

Requirements: FR-TXN-005 (user correction, "apply to similar past transactions"), FR-TXN-006
(recurring detection), FR-TXN-009, DB-003, P-02, P-07, AI-ARC-006.
Decision record: [ADR-0086](../adr/0086-a-payee-edit-renames-the-ledger-and-the-bank-spelling-stays-on-the-row.md).

## 1. Decisions this session

- **What the owner asked.** "Edit the name of the transaction and add the type … playstore@… is a
  recurring expense on the 25th of the month; if I change it to Claude, the rest should all change to
  Claude, and there is a recharge cycle of 28 days, it should also update." Two questions settled the
  ambiguity: *type* means both the category and Expense/Income; the scope is every past row with
  that name plus every future import, without a per-edit switch.
- **An edit means the payee.** Every live row on the profile with the same `LOWER(TRIM(merchant))`
  is renamed in one Room transaction. Category and type are sent only when changed, so a rename
  alone never flattens a payee's categories into the tapped row's. The sheet says how many other
  rows will change before Save (P-02).
- **The bank's spelling stays on the row, not in an alias table.** `transactions.merchant_raw`
  (schema 34, nullable, no default) is stamped once with `COALESCE(merchant_raw, merchant)`, so a
  second rename keeps the spelling the next SMS carries. `create()` reads the latest edited row for
  that spelling. SRS §20.1's `merchant_aliases` table was not built: on the row, wipe, archive and
  the demo exit need no change, and the last new table (ADR-0078) found sixteen missed paths of that
  kind. Recorded as a deviation in ADR-0086.
- **Automatic vs typed.** An SMS, import or receipt takes the learned name, category and sign: the
  user's edit beats a parser's guess. A hand-typed entry takes the name only; its category and sign
  stand, and the learned category fills a blank.
- **Type is expense or income.** Changing it flips the sign in the same statement, because type and
  sign must agree. Transfer legs, split parents and adjustments keep type, sign and category, and
  are still renamed. The sheet warns that the balance moves.
- **Recurring rules follow.** A rule's id is derived from its name, so renamed rules are re-keyed:
  delete the old id, upsert under the new one (`REPLACE` merges onto an existing rule). Dismissed
  rules move too, or the series would be proposed again.
- **`Cadence.EVERY_28_DAYS`.** 28 is inside the monthly tolerance (30 ± 4), so a recharge was
  "monthly" and drifted. The rule: every gap 28 ± 1, at least two gaps, and the dates not one
  calendar month apart. The month test keeps a bill on the 25th monthly across February; the
  two-gap minimum came from the golden test going red on its first run — Netflix on 5 Jun and 4 Jul
  (29 days, two payments) was called 28-day. RULE-RECUR-DETECT 1.1 (`every_28_days: 1`), detector
  1.1, `rules-kb.json` 1.26.0 with every `RULEBOOK_VERSION` raised, as the 1.25.0 change did. The
  forecast projects it with `plusDays(28·k)`.
- **A separate ViewModel.** `TransactionsViewModel` is already past 500 lines; the edit has its own
  state and repository, so `EditTransactionViewModel` drives a sheet hosted by `TransactionsScreen`.
  The category tiles were extracted (`CategoryTileGrid`) and shared with the add screen.
- **The detail sheet's Edit is its one filled button**; Close stays secondary.

## 2. Flow changed this session

Recorded in `FLOW.md` §2.35:

`TransactionDetailContent` Edit → `TransactionsScreen.onEdit` → `EditTransactionViewModel.Opened`
→ `MerchantEditRepository.countSameName`; Save → `MerchantEditRepository.apply` →
`withTransaction { renameMerchant → recategoriseMerchant? → retypeMerchant? → recurring rules re-keyed }`.

`TransactionRepository.create` → `learnedEditFor` → `MerchantEditDao.learnedEditFor` →
`withLearnedEdit` → `rowFor(...).copy(merchantRaw = …)`.

`DefaultRecurringEngine.classify` → 28-day test first → calendar cadences as before.

## 3. Code changed this session

| Path | What it does now |
|---|---|
| `core/database/.../entity/Entities.kt` | `TransactionEntity.merchantRaw` (`merchant_raw`) |
| `core/database/.../migration/Migrations.kt` | `MIGRATION_33_34` adds the column; registered in `ALL` |
| `core/database/.../CfoDatabase.kt` | Version 34; `merchantEditDao()`; history line |
| `core/database/.../dao/MerchantEditDao.kt` (new) | Count, rename, recategorise, retype, learned edit, recurring rules by name |
| `core/database/schemas/.../34.json` (new) | Room's exported schema 34 |
| `core/database/src/androidTest/.../MigrationRoundTripTest.kt` | `migrate33To34` (compiles; not run — no device) |
| `data/repository/.../MerchantEditRepository.kt` (new) | The interface, `MerchantEdit`, the Room implementation, `merchantKey`, `renamedTo` |
| `data/repository/.../LearnedDraft.kt` (new) | `withLearnedEdit` and `signedFor`: what a new draft takes from an earlier edit |
| `data/repository/.../TransactionRepository.kt` | `create` applies the learned edit and stores `merchant_raw` |
| `data/repository/.../RepositoryFactory.kt`, `app/.../di/CaptureRepositoryModule.kt` | Build and provide `MerchantEditRepository` |
| `domain/engines/recurring/...` (`RecurringRules`, `DefaultRecurringEngine`, `ENGINE.md`) | `EVERY_28_DAYS`, its tolerance, the classifier, the projection; 1.1 |
| `domain/engines/forecast/...` (`ForecastEngine`, `HeuristicForecastEngine`) | The forecast's `Cadence.EVERY_28_DAYS`, projected every 28 days |
| `domain/engines/*/…Rules.kt` (15 files) | `RULEBOOK_VERSION` 1.26.0; no mirrored row changed |
| `ai/rules/rules-kb.json`, `ai/rules/rulebook.md`, `ai/orchestrator/engine-registry.yaml` | RULE-RECUR-DETECT 1.1; KB 1.26.0; detector 1.1 |
| `feature/transactions/.../EditTransactionUiState.kt`, `EditTransactionViewModel.kt`, `EditTransactionSheet.kt` (new) | The edit sheet: state and events, ViewModel, composables |
| `feature/transactions/.../TransactionSourceUi.kt`, `TransactionsScreen.kt` | Edit button on the detail sheet; the screen hosts the edit sheet |
| `feature/transactions/.../AddTransactionCategoryPicker.kt` | `CategoryTileGrid` extracted, shared with the edit sheet |
| `feature/transactions/.../TransactionLabels.kt` | "Every 28 days" |
| `feature/transactions/src/main/res/values*/strings.xml` | +8 strings and 1 plural, four locales (hi/kn/ta need a native reviewer) |
| `data/repository/src/test/.../MerchantEditRepositoryTest.kt`, `LearnedDraftTest.kt` (new) | 15 + 7 tests over a real in-memory Room database |
| `domain/engines/recurring/src/test/.../RecurringCycle28Test.kt` (new); `RecurringEngineTest`, `RulebookDriftTest` | 12 cadence tests; version 1.1; the new tolerance pinned to the KB |
| `domain/engines/forecast/src/test/.../ForecastEngineTest.kt` | The 28-day projection |
| `feature/transactions/src/test/.../EditTransaction{ViewModel,Flow,Screenshot}Test.kt`, `FakeMerchantEditRepository.kt` (new) | ViewModel, Compose and three Paparazzi baselines (light, dark, 200%) |
| `docs/adr/0086-…md` (new), `DECISIONS.md`, `FLOW.md` §2.35 | The decision, the index line, the call paths |

## Verification

- Module totals after the change, all passing: `:feature:transactions` 347, `:data:repository` 829,
  `:domain:engines:recurring` 43, `:domain:engines:forecast` 49, `:core:database` 58.
- Found by the tests on the way: the golden Netflix case (above), which changed the rule; a test that
  expected an untrimmed raw spelling (validation trims it — the test was wrong); a scroll assertion
  on the detail sheet, which does not scroll.
- `ktlintCheck`, `detekt`: clean after splitting `EditTransactionContent` at 40 lines, a validation
  helper for `ReturnCount`, renaming `LearnedMerchantEdit.kt` to match its declaration, and import
  order.
- `./gradlew unitTests koverVerify` (`--max-workers=2`): exit 0, Paparazzi verification included.
- SonarQube (`sonarAnalysis`): the first run found one issue, Sonar S107 — the new `onEdit` gave
  `TransactionDetailContent` eight parameters. The receipt and nature callbacks were folded into the
  screen's `onEvent` (`TransactionNatureFlowTest` updated to match), and the transactions module's
  tests, ktlint, detekt and Paparazzi re-run clean. Second run: **0 open issues over 704 files /
  59,220 ncloc**, coverage 77.4% — the previous commit's 698 files plus the six new source files.
- Not done: `/run` and `/verify` on a device, and `migrate33To34` on a device (no emulator here).
