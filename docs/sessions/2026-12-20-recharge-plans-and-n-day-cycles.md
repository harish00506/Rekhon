# 2026-12-20 — One payee, many plans: price tiers, a plan tag, any N-day cycle

Requirements: FR-TXN-006 (recurring detection), FR-TXN-005 (the edit sheet), DB-003, P-02, P-07,
P-08, AI-ARC-006.
Decision record: [ADR-0087](../adr/0087-one-payee-many-plans-price-tiers-a-plan-tag-and-any-n-day-cycle.md),
amending ADR-0086 §6.

## 1. Decisions this session

- **What the owner asked.** "Give an option to separate the recharge costs — in Jio there are
  multiple costs and different tiers of recharges, and it is not able to track the recurring
  recharge for different patterns." Two questions: the owner chose **both** automatic splitting and
  a manual plan tag, and **any fixed N days** rather than a list of named validities.
- **Why nothing was tracked.** One group per payee, then every amount within 5% of one median: a
  single ₹19 add-on among ₹299 recharges rejected the whole payee. And only 7/28/30/365 days were
  known, so 56- and 84-day plans could never match.
- **Price tiers.** Each payee's untagged rows are sorted by sign then size and cut wherever the next
  amount is outside 5% of the tier's first. Anchoring on the first stops a tier creeping upward in
  5% steps; splitting by sign keeps a refund out of a plan. An add-on becomes its own tier and drops
  out. A side effect, kept on purpose: one bill a paisa outside its band no longer sinks the series
  (`RecurringEngineTest` updated to assert this).
- **The plan tag is the override, on the row** (`transactions.recurring_plan`, schema 35). Tagging
  one row tags every row of the payee at the **same exact amount**, so tagging a ₹299 recharge never
  touches the ₹719 plan or the add-ons. A tagged group skips the amount test, so a price rise inside
  a plan stays one series. The next import at that amount inherits the tag.
- **Any steady N-day cycle.** ≥ 2 gaps, every gap within 1 day of the cycle, 5–400 days, and not
  about the same day each month. The first version measured the wobble from the lower-median gap and
  rejected 27/29; it is now centred on the midpoint of the shortest and longest gap. "About the same
  day each month" (within a day of `plusMonths(1)`) is what keeps a bill on the 3rd/4th monthly. A
  steady 7 stays WEEKLY and 365 YEARLY. Stored as `every_<n>_days`, which also reads 1.1's
  `every_28_days`.
- **Decisions per series.** A rule answers a proposal when its name is the label and, for a tier,
  its amount is within the tier band (`isAnsweredBy`, one definition in the engine, `sameTierAs`
  for the band). Rule ids gain the tier amount for untagged series. Tagging a confirmed tier moves
  its rule onto "payee · plan", so the forecast never counts the plan twice; a rename keeps the plan
  suffix. A first draft compared amounts with a throwaway probe series in the repository; it was
  replaced by exposing `sameTierAs` from the engine.

## 2. Flow changed this session

Recorded in `FLOW.md` §2.35 ("Recurring series (detector 1.2)"):
`observeSuggestions` → candidates with `recurring_plan` + decided (name, amount) → `detect` →
`seriesGroups` → `CadenceClassifier` → `isAnsweredBy` filter. `confirm` → rule id by label and
tier, cadence code. `ForecastRepository` → `CadenceCode.decode` → `EVERY_N_DAYS`. Edit sheet plan →
`tagPlan` → tier rule moved. `create` → `planFor`.

## 3. Code changed this session

| Path | What it does now |
|---|---|
| `domain/engines/recurring/.../RecurringRules.kt` | `fixed_cycle` thresholds; `Cadence.EVERY_N_DAYS` replaces `EVERY_28_DAYS`; rule 1.2 |
| `domain/engines/recurring/.../RecurringEngine.kt` | `RecurringCandidate.plan`; `RecurringSeries.everyDays`, `plan`, `label`, `cadenceCode`; `PLAN_SEPARATOR`; `CadenceCode` |
| `domain/engines/recurring/.../SeriesGroup.kt` (new) | Splits a payee into tagged plans and price tiers |
| `domain/engines/recurring/.../CadenceClassifier.kt` (new) | Steady N-day cycle first, then calendar cadences |
| `domain/engines/recurring/.../SeriesMath.kt` (new) | `lowerMedian`, `representativeAmount`, `within`, moved out of the engine |
| `domain/engines/recurring/.../SeriesDecisions.kt` (new) | `isAnsweredBy` and `sameTierAs` |
| `domain/engines/recurring/.../DefaultRecurringEngine.kt` | Orchestrates the above; version 1.2 |
| `domain/engines/recurring/ENGINE.md` | 1.2 algorithm and version log |
| `domain/engines/forecast/...` | `Cadence.EVERY_N_DAYS` with `Commitment.everyDays`, projected `plusDays(n·k)` |
| `domain/engines/*/…Rules.kt` (15) | `RULEBOOK_VERSION` 1.27.0 |
| `ai/rules/rules-kb.json`, `rulebook.md`, `ai/orchestrator/engine-registry.yaml` | RULE-RECUR-DETECT 1.2, KB 1.27.0, detector 1.2 |
| `core/database/...` (`Entities`, `Migrations`, `CfoDatabase`, `schemas/35.json`) | `transactions.recurring_plan`, `MIGRATION_34_35`, version 35 |
| `core/database/.../dao/Daos.kt` | Candidate query reads the plan; `observeDecidedRules`; `DecidedRuleRow` |
| `core/database/.../dao/MerchantEditDao.kt` | `tagPlan`, `planFor`; rules matched by "payee · %" too |
| `core/model/.../Transaction.kt` | `Transaction.recurringPlan` |
| `data/repository/.../RecurringRepository.kt` | Plans in, decisions by name and amount, tier-keyed rule ids, cadence codes |
| `data/repository/.../MerchantEditRepository.kt` | `MerchantEdit.plan`; tags one price; moves the tier rule; renames keep the plan |
| `data/repository/.../LearnedDraft.kt`, `TransactionRepository.kt` | A new import inherits the plan at its amount |
| `data/repository/.../ForecastRepository.kt` | Reads `every_<n>_days` |
| `feature/transactions/...` (`EditTransaction*`, `TransactionsRecurringUi`, `TransactionLabels`) | Recharge plan field and its reach line; cards show the label and "Every N days" |
| `feature/transactions/src/main/res/values*/strings.xml` | +3 strings, +1 plural, −1 string, four locales (hi/kn/ta need a native reviewer) |
| Tests: `RecurringCycleTest` (replaces `RecurringCycle28Test`), `RecurringTiersTest`, `RecurringPlansRepositoryTest` (new); `RecurringEngineTest`, `RecurringPropertyTest`, `RulebookDriftTest`, `MerchantEditRepositoryTest`, `ForecastEngineTest`, `EditTransaction{ViewModel,Flow}Test` updated; three edit-sheet baselines re-recorded; `migrate34To35` | |
| `docs/adr/0087-…md` (new), `DECISIONS.md`, `FLOW.md` | The decision, the index line, the call paths |

## Verification

- Engine and repository failures on the way, each read before changing anything: 27/29 rejected
  (the classifier fixed, centred on the midpoint); the Water-bill test (behaviour change, test
  updated); a property test iterating every cadence (calendar only now); a plan label taken in input
  order (now the latest by date); a renamed rule's id (tier-keyed by design, test updated).
- `ktlintCheck`, `detekt`: clean after renaming `SeriesGroups.kt`, splitting `classify`, and moving a
  misplaced KDoc.
- `./gradlew unitTests koverVerify`: the first full run failed on one task,
  `:spike:kmp:jvmTest`. `PortabilityAuditTest` pins the number of `java.*`-importing files in the
  portable layer at 40 (ADR-0075), and the new `CadenceClassifier.kt` made it 41. The count was not
  raised: the "about the same day each month" check, the only use of `java.time` there, moved to
  `DefaultRecurringEngine` (already JVM-bound) and is passed in as a Boolean. The re-run exited 0.
- SonarQube (`sonarAnalysis`): the first run found one issue, Sonar S6619 — a needless `!!` in the
  tier loop. It was rewritten with a `joins` helper, and the engine's tests, ktlint, detekt and
  `koverVerify` re-run clean. Second run: **0 open issues over 708 files / 59,488 ncloc**, coverage
  77.5% (the previous commit's 704 files plus four new sources).
- Not done: `/run` and `/verify` on a device, and `migrate34To35` on a device (no emulator here).
