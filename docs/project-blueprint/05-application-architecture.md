---
title: "05 — Application Architecture"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: The components, the direction the dependencies run, what the app integrates with, and the decisions behind each.
---

# 05 — Application Architecture

[← Master Blueprint](00-master-blueprint.md) ·
Related: [04 Data](04-data-dictionary-and-database-design.md) ·
[06 API](06-api-specification.md) ·
[09 Risks & Decisions](09-risks-decisions-and-open-questions.md)

---

## 1. Architecture style, and why

**A feature-based, one-way modular monolith on the device, with a layered AI pipeline
inside it.** 60 Gradle modules, no server in the product's path.

Three forces picked this shape, and each one rules out the obvious alternative:

1. **Privacy first (`P-01`) removes the server.** If no financial data may leave the
   device, there is nowhere else to put the logic. A client-server split would have to
   either send the data or duplicate every engine — so the engines live on the phone.
2. **Offline first (`P-04`) makes the network a decoration.** Every core feature must
   work in airplane mode, and the build and the tests must pass with the backend absent.
   That forbids an architecture in which anything important is a remote call.
3. **"Numbers from math, words from AI" (`P-03`) forces the layering.** If a language
   model may never compute, then computation and language have to be separable
   components with a checkable boundary between them. That boundary is the guardrail.

The module graph runs **`feature → domain → data/core`** and never backwards (ARC-001).
Feature modules never depend on each other; cross-feature navigation goes through typed
routes in a single nav graph assembled in `:app`. `:core:model`, `:core:common` and every
`:domain:*` module are **pure Kotlin with no Android imports** (ARC-002), enforced by a
convention-plugin TestKit guard that runs in CI — which is what keeps the engines
unit-testable without a device, and is the only reason a KMP port was even attemptable
(ADR-0075).

![Figure 4 — The module graph and the AI pipeline. Arrows run one way only; the panel on the right is the six-layer pipeline, in which nothing above L5 may produce a figure.|full](diagrams/architecture.png)

Source: [diagrams/architecture.dot](diagrams/architecture.dot).

### 1.1 The AI pipeline

Layer N depends only on the layers below it (SRS §7; `ai/architecture/ai-architecture.md`):

| Layer | What it does | Where it lives |
|---|---|---|
| L1 — data | The ledger and its derived reads | `:data:repository`, `:core:database` |
| L2 — analytics | Windows, medians, variances, streams, seasonality | `:domain:engines:stream`, `:seasonality` |
| L3 — rules | Versioned thresholds, applied and cited | `ai/rules/*`, read by every engine |
| L4 — predictions | Forecast, service prediction, market signals | `:domain:engines:forecast`, `:vehicle`, `:marketsignal` |
| L5 — decisions | Verdicts, rankings, scores, waterfalls | `:domain:engines:purchase`, `:insight`, `:healthscore`, `:orderofoperations` |
| L6 — language | Turning finished figures into sentences | `:ml:llm`, `:domain:engines:chat`, gated by `:domain:engines:guardrail` |

Determinism increases downward; fluency increases upward. **Nothing above L5 may produce
a figure, and nothing below L6 may produce a sentence.**

---

## 2. Components

60 Gradle modules. One responsibility each; the dependency column names what it is
allowed to see.

### 2.1 Application shell

| CMP | Module | Responsibility | Owns | Depends on |
|---|---|---|---|---|
| CMP-001 | `:app` | Single-activity Compose host: the nav graph, the Hilt graph, the nine workers, the notification channels, the app lock gate, the SMS consent watcher | No entities | Everything — it is the composition root and nothing depends on it |

`:app` also holds the one module-level exception worth naming: the app **lock gate**
(`AppLockGate`) is the single source of truth for lock state, and the Hilt provider for
the database refuses to build while it says locked (ADR-0003). That is a wiring
responsibility, so it belongs here rather than in a feature.

### 2.2 Core — portable primitives and Android infrastructure

| CMP | Module | Responsibility | Owns | Depends on |
|---|---|---|---|---|
| CMP-002 | `:core:model` | `Money` (Long paise), `Result<T, AppError>`, `EngineProvenance`, the account/category/asset-class enums, `MoneyFormatter` with Indian grouping | ENT-free; the types every layer shares | Nothing. Pure Kotlin, 100% line coverage |
| CMP-003 | `:core:common` | The injected `Clock`, `DispatcherProvider`, and `SystemClock` — the one sanctioned wall-clock read in the whole tree | — | `:core:model` |
| CMP-004 | `:core:database` | Room + SQLCipher: the 40 entities, 34 DAOs, 32 migrations, the key management and rekeying | ENT-001…ENT-040 | `:core:model`, `:core:crypto` |
| CMP-005 | `:core:datastore` | Proto DataStore: settings and the per-feature consent ledger with grant and revoke timestamps | The consent ledger | `:core:model` |
| CMP-006 | `:core:network` | The Retrofit/OkHttp edge. Ships **unconfigured** — a blank base URL, so no HTTP stack is ever constructed | — | `:core:model` |
| CMP-007 | `:core:crypto` | Tink and Keystore: the database key, StrongBox placement, rotation, Argon2id derivation for backups | — | `:core:model` |
| CMP-008 | `:core:designsystem` | Material 3 theme tokens and the Compose canvas charts. No heavyweight chart library | — | `:core:model` |

### 2.3 Domain — the engines

Every engine is pure Kotlin, exposes exactly one public interface plus its result types,
has an `internal` implementation injected by constructor (ARC-003), carries provenance
(AI-ARC-003), and owns a frozen golden-file fixture.

| CMP | Module | Public interface | What it decides | SRS |
|---|---|---|---|---|
| CMP-009 | `:domain:engines:quicksetup` | `QuickSetupEngine` | Income, rent and savings → budget envelopes and an emergency-fund target | FR-002 |
| CMP-010 | `:domain:engines:classification` | `ClassificationEngine` | Merchant → category, with confidence and evidence | §8.1 |
| CMP-011 | `:domain:engines:stream` | `StreamEngine` | Each expense stream → FIXED / SEMI_FIXED / VARIABLE | §8.2 |
| CMP-012 | `:domain:engines:nature` | `NatureEngine` | What a rupee became: NEED / WANT / INVESTMENT / ASSET / LIABILITY | §8.3 |
| CMP-013 | `:domain:engines:recurring` | `RecurringEngine` | Which repeated transactions are a series worth proposing | FR-018 |
| CMP-014 | `:domain:engines:receipt` | `ReceiptEngine` | Total, date, merchant and GST off recognised text | FR-025 |
| CMP-015 | `:domain:engines:sms` | `SmsEngine` | Amount, direction and payee off an opt-in bank alert | §18, §23 |
| CMP-016 | `:domain:engines:budget` | `BudgetEngine` | Suggested budgets, and spent / pace / projection | §5.5 |
| CMP-017 | `:domain:engines:safetospend` | `SafeToSpendEngine` | What is left to spend this month, and every line withheld | §5.2 |
| CMP-018 | `:domain:engines:networth` | `NetWorthEngine` | Assets − liabilities, and the daily snapshot | FR-043 |
| CMP-019 | `:domain:engines:card` | `CardEngine` | A card's billing cycle, utilisation and reminder dates | FR-040 |
| CMP-020 | `:domain:engines:loan` | `LoanEngine` | An EMI's principal/interest split, and the schedule | FR-041 |
| CMP-021 | `:domain:engines:investment` | `InvestmentEngine` | A holding's value, gain and money-weighted return | §11 |
| CMP-022 | `:domain:engines:goals` | `GoalEngine`, `GoalWaterfallEngine` | Required monthly, ETA, horizon; and who gets the surplus first | §15 |
| CMP-023 | `:domain:engines:emergencyfund` | `EmergencyFundEngine` | Essentials × multiplier → target, runway, coaching line | §10.1 |
| CMP-024 | `:domain:engines:orderofoperations` | `OrderOfOperationsEngine` | The surplus down the eight-stage waterfall | §36 |
| CMP-025 | `:domain:engines:forecast` | `ForecastEngine` | The 90-day liquid-balance forecast, P10/P50/P90, and crunch days | §9 |
| CMP-026 | `:domain:engines:seasonality` | `SeasonalityEngine` | A seasonal index per category and month | §9.3 |
| CMP-027 | `:domain:engines:healthscore` | `HealthScoreEngine` | Weighted signals → a 0–1000 score, a band, contributions, the lever | §14 |
| CMP-028 | `:domain:engines:insight` | `InsightEngine` | Engine results → a deduplicated, ranked feed | §7.2 |
| CMP-029 | `:domain:engines:notification` | `NotificationPolicyEngine` | What may interrupt the user, and when | §17.2 |
| CMP-030 | `:domain:engines:guardrail` | `GuardrailEngine` | Whether a figure may be said at all | AI-ARC-004 |
| CMP-031 | `:domain:engines:purchase` | `PurchaseAdvisorEngine`, `PurchaseInterviewEngine` | Can I afford this, and the trace that says why | §13 |
| CMP-032 | `:domain:engines:simulator` | `PrepayVsInvestSimulator`, `DebtPayoffSimulator` | Prepay versus invest, and which debt first | §36, §40.2 |
| CMP-033 | `:domain:engines:vehicle` | `VehicleEngine` | When the next service falls due, and what it will cost | §12 |
| CMP-034 | `:domain:engines:appliance` | `ApplianceEngine` | An appliance's service, consumables, warranty and running cost | §12 |
| CMP-035 | `:domain:engines:insurance` | `ProtectionEngine` | Term and health cover gaps, and the endowment detector | §39.1 |
| CMP-036 | `:domain:engines:tax` | `TaxEngine` | The two regimes, capital gains, and what it will not estimate | §38 |
| CMP-037 | `:domain:engines:chat` | `ChatEngine`, `LlmEngine` | Intent → registry tools → a guardrailed reply | §19 |
| CMP-038 | `:domain:engines:marketsignal` | `MarketSignalEngine` | Cached closes → an opportunity score and its measured hit rate | §30 |
| CMP-039 | `:domain:usecase` | Use-case types shared by features | — | `:core:model` |

### 2.4 Data — the only DAO and network touchers (ARC-005)

| CMP | Module | Responsibility | Owns | Depends on |
|---|---|---|---|---|
| CMP-040 | `:data:repository` | 49 repository and support types: the only classes that touch DAOs. Returns `Result<T, AppError>` and domain models — never Room or Retrofit types | Every entity's read and write path | `:core:database`, `:core:model`, `:domain:*` |
| CMP-041 | `:data:sms` | The phone's inbox, behind `READ_SMS` and an explicit consent | ENT-016 | `:core:model`, `:core:datastore` |

### 2.5 ML — on-device models behind interfaces

| CMP | Module | Responsibility | Depends on |
|---|---|---|---|
| CMP-042 | `:ml:ocr` | ML Kit Text Recognition v2 behind an interface, so the recogniser is replaceable — which is what makes a fully free build a contained change | `:core:model` |
| CMP-043 | `:ml:llm` | The on-device LLM behind `LlmEngine`, with Apache-2.0 weights (ADR-0079). Swappable; a cloud implementation would be opt-in and is not built | `:core:model` |

### 2.6 Features — Compose screens and ViewModels

Each feature owns its screens and ViewModels, exposes one immutable `UiState` per screen
as a `StateFlow`, and takes events up through a sealed interface (ARC-004). **No feature
depends on another.**

| CMP | Module | Screens | Requirements |
|---|---|---|---|
| CMP-044 | `:feature:onboarding` | `OnboardingScreen` | FR-001…FR-005 |
| CMP-045 | `:feature:dashboard` | `DashboardScreen`, `OrderOfOperationsScreen` | FR-006…FR-012, FR-079, FR-083 |
| CMP-046 | `:feature:transactions` | `TransactionsScreen`, `AddTransactionScreen`, `ReceiptReviewScreen`, `SmsDraftsScreen` | FR-013…FR-028 |
| CMP-047 | `:feature:categories` | `CategoriesScreen` | FR-056, FR-060 |
| CMP-048 | `:feature:budgets` | `BudgetsScreen` | FR-029…FR-033 |
| CMP-049 | `:feature:goals` | `GoalsScreen`, `GoalDetailScreen` | FR-034…FR-038, FR-072 |
| CMP-050 | `:feature:emergencyfund` | `EmergencyFundScreen` | FR-065 |
| CMP-051 | `:feature:accounts` | `AccountsScreen`, `AccountEditorScreen`, `HoldingsScreen`, `AllocationScreen` | FR-039…FR-047 |
| CMP-052 | `:feature:vehicle` | `VehiclesScreen` | FR-048…FR-050, FR-067, FR-068 |
| CMP-053 | `:feature:advisor` | `AdvisorScreen`, `SimulatorsScreen` | FR-051…FR-053, FR-069…FR-071, FR-080…FR-082 |
| CMP-054 | `:feature:chat` | `ChatScreen` | FR-054, FR-076, FR-077 |
| CMP-055 | `:feature:market` | `OpportunityScreen` | FR-078 |
| CMP-056 | `:feature:settings` | `SettingsScreen`, `ConsentsScreen`, `EraseScreen` | FR-056…FR-059, FR-087…FR-090 |

### 2.7 Platform edges and build tooling

| CMP | Module | Responsibility |
|---|---|---|
| CMP-057 | `:sync:backup` | End-to-end-encrypted backup and restore: Argon2id → AES-256-GCM, to user-chosen storage through SAF |
| CMP-058 | `:widget` | The Glance home-screen widget. Renders from Glance preference state **only**, never from Room, because the database throws while the app is locked (ADR-0024) |
| CMP-059 | `:lint` | Six custom Android Lint detectors that make the binding rules fail the build. Build tooling, in no APK, and deliberately outside the §21.2 graph (ADR-0001) |
| CMP-060 | `:spike:kmp` | A time-boxed feasibility spike: can the money maths run on Kotlin/Native? Answer: not yet, and `Money` is the blocker (ADR-0075). Never shipped |

### 2.8 How a request travels

Three shapes cover the whole app, and `FLOW.md` holds the traced call chains:

- **A screen.** `Screen → ViewModel → UseCase/Repository → Engine → Repository → DAO → SQLCipher`,
  with state coming back as one immutable `UiState` on a `StateFlow`.
- **A background worker.** `WorkManager → Worker → Repository → Engine → Repository → DAO`,
  each worker idempotent through a claim key.
- **An engine.** Pure function: typed input → typed result + provenance. No I/O, no clock
  read, no randomness except through an injected seedable source (`P-08`).

---

## 3. Where the layers are enforced

A rule that is only written down is a rule that drifts. Each of these fails a build:

| Rule | Enforcement | Mechanism |
|---|---|---|
| ARC-002 — engines have no Android imports | CI | A TestKit test over the convention plugins |
| ARC-006 — no `GlobalScope` | `:lint` | `CfoGlobalScope` |
| MNY-001 — no floating-point money | `:lint` | `CfoMoneyAsFloatingPoint`, by **name** heuristic (ADR-0001) |
| TIM-001 — no wall-clock read in domain | `:lint` | `CfoWallClockInDomain` |
| NFR-018 — no PII or amounts in logs | `:lint` | `CfoPiiInLogs` |
| NFR-011 — no hardcoded UI strings | `:lint` | `CfoHardcodedUiString`, with `@Preview` data exempt |
| SEC-003 — no hand-rolled crypto | `:lint` | `CfoHandRolledCrypto`, with two argued exemptions (ADR-0063) |
| BR-006 — no query spans profiles | `unitTests` | `ProfileScopingTest` reads every DAO query |
| BR-018 — a typed mirror may not drift from its `ai/` row | `unitTests` | 36 drift-test classes / 252 cases, with the data files declared as task inputs so the gate cannot be skipped |
| NFR-013 — coverage floors | `koverVerify` | A real `minBound`: 85%, and 100% on `:core:model` |
| NFR-020 — every screen has a current render | `unitTests` | `verifyPaparazziDebug`, 115 committed renders |
| NFR-009 — it works offline | `offlineSmoke` | An end-to-end test on an emulator in airplane mode (ADR-0067) |
| NFR-017 — a backup restores | `restoreDrill` | On a device, before every promotion (ADR-0041) |

---

## 4. Integrations

| INT | System | Direction | Protocol | Auth | Failure behaviour | Owner |
|---|---|---|---|---|---|---|
| INT-001 | Market-data proxy (SRS §22) | Outbound, optional | HTTPS/REST, TLS 1.3 with certificate pinning | An anonymous device token | **Ships inert.** A blank base URL means no HTTP stack is constructed; a configured host cannot be expressed without pins. Every priced screen runs off cache or reports coverage (ADR-0030) | Would be the maintainer's; **not built** (`GAP-001`) |
| INT-002 | ML Kit Text Recognition v2 | On-device library | In-process | — | A failed parse degrades to manual entry; every field is editable | Google, linked under the AGPL linking exception |
| INT-003 | On-device LLM (`LlmEngine`, Apache-2.0 weights) | On-device library | In-process | — | Unavailable or slow → the reply falls back to rendered figures without prose | ADR-0079 |
| INT-004 | Android Keystore / StrongBox | Platform | In-process | Device credential | Key generation failure stops onboarding at the security step; no profile is written | Platform |
| INT-005 | BiometricPrompt (class 3) | Platform | In-process | Biometric | No hardware or no enrolment → PIN. Five failures → a doubling lockout | Platform |
| INT-006 | WorkManager | Platform | In-process | — | A skipped run makes an alert late, never duplicated: every job is claim-keyed | Platform |
| INT-007 | Storage Access Framework | Platform | In-process | User-granted document URI | A revoked URI fails the backup with a message, and the previous backup is untouched | Platform |
| INT-008 | The SMS inbox (`READ_SMS`) | Inbound, opt-in | Content provider | Runtime permission **plus** an in-app consent | Revoking either stops reading and deletes the drafts | Platform; policy risk recorded in ADR-0013 |
| INT-009 | CameraX | Platform | In-process | Camera permission | Denied → gallery import remains | Platform |
| INT-010 | Account Aggregator | Inbound, future | Would be HTTPS/REST | AA consent artefact | Not built. `transactions.source` reserves `aa`, and `import_batches` carries statement-grade provenance so the integration extends the schema (ADR-0074) | `OQ-001` |
| INT-011 | Play Integrity | Platform, release builds | In-process | — | A failed check is reported, not enforced as a kill switch | Platform |

**No integration is on a core path.** That is `P-04` stated as an architectural property
rather than an intention: remove every row of this table and the app still records
transactions, computes a forecast, and answers a purchase question.

---

## 5. Security architecture

### 5.1 Trust boundaries

1. **The device is the boundary** (`P-01`). Inside it, the app trusts itself; nothing
   crosses outward without an explicit, per-feature, revocable consent.
2. **The encrypted store is a boundary inside the device.** SQLCipher AES-256 under a key
   wrapped by a hardware-backed Keystore key. Extracted storage is ciphertext.
3. **The lock is a boundary in time.** While locked, the database provider will not build,
   so no code path reaches data without an unlock (ADR-0003).
4. **The guardrail is a boundary on language.** Figures cross into sentences only through
   a check (AI-ARC-004).

### 5.2 Controls

| Concern | Control | Requirement |
|---|---|---|
| Authentication | There is no account to authenticate to. Local authentication is biometric class 3 with a PIN fallback | FR-084, SEC-002 |
| Authorisation | One user, one role, per-profile data scoping | BR-006 |
| Data at rest | SQLCipher AES-256; attachments on the encrypted filesystem, referenced by content hash | SEC-001, DB-006 |
| Data in transit | TLS 1.3 with certificate pinning, no cleartext traffic (manifest-enforced). Today there is no configured host, so there is no traffic | SEC-001 |
| Key management | 256-bit key generated on first run, wrapped in Keystore/StrongBox, never written unwrapped, rotatable without data loss | SEC-001, ADR-0057 |
| Secret management | There are no app secrets to manage — no API keys ship, because no host is configured | ADR-0030 |
| Screen capture | `FLAG_SECURE` on every screen, with a user-controlled override | FR-086, ADR-0058 |
| Shoulder surfing | A fixed-width amount mask that refuses to leak even the order of magnitude | FR-008, ADR-0022 |
| Deletion | Crypto-shredding: the key dies first, then the files, then a report of what could not be reached | FR-058, SEC-006 |
| Supply chain | OSV scan over the **resolved** coordinates that actually ship, after an earlier version queried versions nobody had | NFR-015, SEC-007 |
| Release hardening | R8 minification, debuggable and backup off, and the log strip verified by reading the shipped DEX | NFR-016, ADR-0062 |
| Cryptography discipline | Tink and platform APIs only; a lint rule makes hand-rolled crypto fail the build | SEC-003, ADR-0063 |
| Compliance | DPDP Act 2023 alignment held as a checked document, with the consent record export-only | SEC-008, ADR-0061 |

### 5.3 Threat model

| Threat | Mitigation |
|---|---|
| Lost or stolen **unlocked** phone | App lock with an idle timeout, the privacy blur, amount-free notifications |
| Lost or stolen **locked** phone, storage extracted | SQLCipher AES-256 with the key in hardware-backed Keystore |
| A malicious app, or a screen recorder | `FLAG_SECURE` everywhere; nothing financial in the recents thumbnail |
| Server breach | There is nothing to breach: no user data is held anywhere but the device, and a backup blob is client-side encrypted |
| Network attacker | TLS 1.3, certificate pinning, no cleartext — and no configured host at all today |
| A data-hungry vendor, meaning us | Analytics default off, aggregate only, one-tap revoke, and a full export |
| An AI that invents a figure | The guardrail, measured against a frozen set with an absolute threshold (ADR-0054) |

---

## 6. Technology choices

Every row is pinned by SRS §21.3 and recorded in `DECISIONS.md`. A dependency added,
removed or swapped needs a row there naming what it was chosen over — no exceptions,
test-only libraries included.

| Concern | Choice | Rule, and where the argument lives |
|---|---|---|
| Language | Kotlin only, JDK 17 toolchain (built and tested on JDK 21) | No Java sources |
| UI | Jetpack Compose + Material 3 | No XML layouts except widget and notification remote views |
| Navigation | Navigation-Compose with typed routes | One nav graph, assembled in `:app` (ARC-001) |
| DI | Hilt | Constructor injection only; no service locators (ARC-003) |
| Persistence | Room + SQLCipher | [04 §13](04-data-dictionary-and-database-design.md#13-the-engine-choice) |
| Preferences | Proto DataStore | SharedPreferences is banned |
| Background | WorkManager | Every periodic job; expedited only for backup-on-demand |
| Network | Retrofit + OkHttp + kotlinx.serialization | Certificate pinning to our own backend — and it ships unconfigured (ADR-0030) |
| OCR | CameraX + ML Kit Text Recognition v2 | On-device only (FR-024) |
| On-device LLM | A Gemma-class model behind `LlmEngine`, Apache-2.0 weights | Swappable (ADR-0079); judged by the app's own renderings (ADR-0080) |
| Charts | Compose canvas charts in `:core:designsystem` | No heavyweight chart library |
| Crypto | Google Tink, BouncyCastle for Argon2id | SEC-003; the library row is in `DECISIONS.md` (ADR-0039) |
| Testing | JUnit, Turbine, MockK, Robolectric, Compose UI tests, Paparazzi | [07 Tests](07-test-strategy-and-cases.md) |
| Static analysis | ktlint, detekt, Android lint, six custom detectors, SonarQube | ADR-0001, ADR-0081 |
| CI/CD | GitHub Actions on JDK 21: build, test, lint, AI evals, screenshot diff, OSV, release hardening, restore drill | `main` is always releasable |

---

## 7. Deployment architecture

| Aspect | Reality |
|---|---|
| Environments | `dev` (integration) → `stage` (live testing) → `main` (releases). `main` and `stage` are protected; changes land only by reviewed, CI-passing PR |
| Runtime | One Android APK. There is no server-side runtime to deploy, operate, or pay for |
| Scaling unit | The user's phone. The product scales by installation, not by capacity |
| State | Entirely on the device: SQLCipher database, Proto DataStore, encrypted attachment files, Glance widget state |
| Release | `restoreDrill` on a device plus the offline smoke before any promotion into `stage` or `main`; a red drill blocks the release (DRL-001) |
| Rollback | A previous APK version. Because migrations are non-destructive and additive, a downgrade is survivable for the schema but is not a supported user path — the supported recovery is restore-from-backup |
| Versioning | SemVer in `VERSION`, with `versionCode`, `CHANGELOG.md` and the release metadata checked against each other by a task that has already caught two drifts in the history (ADR-0068) |

---

## 8. Observability

The constraint that shapes this section: **the app may not phone home, and may not log an
amount.** So observability is local, and it is mostly about the *integrity* of what the
app computed rather than about traffic.

| Signal | Approach |
|---|---|
| Logs | A structured logger. Amounts and personal data are banned, enforced by `CfoPiiInLogs`, and release builds have their log calls stripped — verified by reading the shipped DEX |
| Audit | Security-relevant events to `audit_log`, readable in the app and deliberately export-excluded |
| Metrics | Computed on-device. Nothing is uploaded unless analytics consent is on, which defaults off |
| Traces | The product's own answer to tracing is the **decision trace**: `purchase_trace` and `purchase_trace_gate` keep why a verdict was reached, and `insight.evidence_json` keeps what a finding was based on |
| Job health | `notification_log` and the claim tables make it visible whether a worker ran and what it claimed |
| Integrity | The nightly balance-integrity job is the closest thing to an alert: a drift between the derived and cached balance raises a prompt |
| Crash reporting | Not built. Crash-free rate (NFR-004) will come from Play vitals after launch (`OQ-005`) |

---

## 9. Reliability

| Failure mode | Behaviour | Recovery |
|---|---|---|
| Process death mid-write | Room + WAL: the write either landed or did not | None needed |
| The device is off for days | Workers are claim-keyed, so alerts are late rather than duplicated, and correctness never depends on a worker having run (ADR-0010) | Next run |
| An engine throws | A typed `Result` at the repository boundary; one card errors and the rest of the screen draws | Retry on the next read |
| The database cannot be opened while locked | The gate routes to the lock screen | Unlock |
| A key is invalidated by biometric re-enrolment | The key rotates without losing the database | Automatic (ADR-0057) |
| Storage lost — the phone is gone | **This is the real risk.** There is no server copy by design | The E2EE backup, which is why `restoreDrill` is a release gate (FR-088) |
| A lost backup passphrase | Unrecoverable, stated in advance on the recovery screen | None — and the UI says so rather than discovering it later |
| **RPO** | Since the last backup the user took. The app does not manage a schedule for them | — |
| **RTO** | One restore on a fresh device: minutes, proven by the drill on real hardware | — |

---

## 10. Architecture decisions

The project's decision records are **four-digit** and live in
[`docs/adr/`](../adr/) — 80 of them, indexed in [`DECISIONS.md`](../../DECISIONS.md). Each one is
the single source for its own argument, and this document does not restate one by hand: a
hand-written second copy drifts from the first, and the copy is the one that loses.

What follows instead is **generated from the ADR files themselves** by
[`scripts/gen_adr_digest.py`](../../scripts/gen_adr_digest.py). For each record it reads the
status and date, the SRS clauses it binds, the problem it opens with, the claims its Decision
section makes, the alternatives it turned down, and what it cost or what followed — all in the
ADR's own words. Regenerate it and the digest moves with the records; it cannot say something
the repository does not.

- **§10.1** is the 33 records that shape *this* document — the module graph, the storage
  decisions, the AI pipeline, the security boundary and the gates.
- **§10.2** is the complete index of all 80, so a reader can see the whole decision history
  and go to the record that interests them.

### 10.1 The decisions that shape this architecture

#### ADR-0001 — A `:lint` module outside the §21.2 graph, and name-based money detection

| | |
|---|---|
| **Status** | accepted, 2026-07-25 |
| **Binds** | §21.2 (module graph), §21.3 (custom lint in the pinned stack), §21.4 (MNY-001, TIM-001), §21.6 (strings, style), ARC-006, P-01 |
| **Record** | [`docs/adr/0001-custom-lint-module-and-money-heuristic.md`](../adr/0001-custom-lint-module-and-money-heuristic.md) |

**The problem.** `CLAUDE.md` §3 and §5 state four bans in the present tense — `Double` on money, wall-clock reads in domain code, `GlobalScope`, and hardcoded user-visible strings — plus a ban on logging PII or amounts.

**What was decided.**

- Put the detectors in a new top-level `:lint` module.
- Detect money by name, not by type.
- Scope by package as well as path.
- `:core:common` is exempt from TIM-001.

**What was turned down.**

- Put the detectors in `build-logic`.
- Detect money by type only (flag every `Double`).
- Detect money by annotation (`@MonetaryAmount`).
- Use a third-party rule set.

**What followed.**

- Positive: five rules that were honour-system now fail `./gradlew lint`.
- Negative / cost: the name heuristic will miss money in a badly named variable, and can flag a `Double` that merely sounds monetary.
- Negative / cost: `lintVersion` in the catalog must move in lockstep with `agp` (lint version = AGP version + 23) or the detectors compile against a different API than the one running them.

#### ADR-0003 — The app lock gates the session, not the Keystore key

| | |
|---|---|
| **Status** | accepted, 2026-07-26 |
| **Binds** | §23.1, §23.2 (SEC-001, SEC-002, SEC-003), §21.2, §21.6, P-01, TIM-001 |
| **Record** | [`docs/adr/0003-app-lock-gate-and-deferred-user-auth-key.md`](../adr/0003-app-lock-gate-and-deferred-user-auth-key.md) |

**The problem.** Issue 2.2 builds SEC-002: *"Biometric unlock via BiometricPrompt (class 3) with PIN fallback; 5 failed PIN attempts → 30 s lockout doubling."* The issue's own description adds that the lock "gates access to the encrypted store on cold start and after an idle timeout".

**What was decided.**

- The lock gates a session flag, and the Keystore key stays as issue 1.6 built it.
- SEC-001's user-authentication clause is deliberately left open.
- This is an accepted, open deviation from SEC-001, not a completed requirement.
- The lock screen lives in `:app`, not a new `:feature:*` module.
- The gate is a composable **wrapper**, not a `CfoRoute`.
- The PIN is verified against a Keystore-bound Tink MAC.

**What was turned down.**

- Bind the Tink master key to user authentication now — Rejected for the data-loss reason in decision 1: a user who removes their device lock screen would lose everything, with no server copy and .
- A UI-only lock, with no database guard — Rejected: "gates access to the encrypted store" would then be aspirational, and this project has already been bitten once by a gate that cou.
- Give the audit log its own unencrypted store, so no exemption is needed — Rejected: a security log outside the encrypted database is a security log an attacker can read and edit, which is worse than the narrow, typ.

#### ADR-0007 — Account balances are derived on read, and `wallet` is not an account type

| | |
|---|---|
| **Status** | accepted, 2026-07-28 |
| **Binds** | §5.7 (FR-ACC-001, FR-ACC-006, FR-ACC-007), §20.2 (`accounts` DDL), §20.3 (DB-001, DB-002), MNY-001, P-03 |
| **Record** | [`docs/adr/0007-account-balances-derived-not-stored.md`](../adr/0007-account-balances-derived-not-stored.md) |

**The problem.** Issue 2.5 builds the first CRUD a user has over accounts.

**What was decided.**

- Every balance the app reads is derived: `opening_balance_minor + SUM(live transactions)`.
- `AccountDraft` cannot express a balance.
- The account type vocabulary is `AccountType` in `:core:model`, with FR-ACC-001's eleven values and §20.2's exact stored strings.

**What was turned down.**

- Maintain `current_balance_minor` on every transaction write — Rejected for now.
- Drop `current_balance_minor` entirely — Rejected: DB-003 forbids destructive migrations, and the column is the thing FR-ACC-006's reconciliation compares against.
- Keep `wallet` as a synonym for `cash` — Rejected: a type that is in no requirement is a type no engine will ever handle, and "which of these two do I pick?" is a question no user s.

**What it costs.**

- A read now costs a subquery per account.
- The two figures can disagree.

#### ADR-0008 — A transfer is two linked legs, not a parent row; `type` is derived, never supplied

| | |
|---|---|
| **Status** | accepted, 2026-08-02 |
| **Binds** | §5.3 (FR-TXN-003, FR-TXN-001, FR-TXN-009), §20.1 (table inventory), §20.2 (`transactions` DDL), §20.3 (DB-001, DB-002, DB-003, DB-004), MNY-001, P-03 |
| **Record** | [`docs/adr/0008-transfers-as-linked-legs.md`](../adr/0008-transfers-as-linked-legs.md) |

**The problem.** Two things in the SRS's own schema bear on how to build that, and the codebase matched neither before this issue.

**What was decided.**

- A transfer is two rows in `transactions` sharing a `transfer_id`. There is no `transfers` table.
- `transactions.type` is adopted from §20.2 — all five values.
- No caller ever supplies a `type`.
- The 5 → 6 migration backfills `type` for existing rows.

**What was turned down.**

- `transfer_id` alone, with no `type` column.
- A `transfers` parent table, per §20.1 — Rejected as above: no facts to hold.
- One row with two account columns.

**What followed.**

- "Money the user actually spent or received" is `type IN ('expense','income')` — a filter that cannot be got wrong the way a `transfer_id IS NULL AND amount < 0` convention can.
- Each account's balance stays a plain `SUM` over its own rows, so DB-001's derivation and ADR-0007's "the balance is derived, the column is a cache" survive untouched.
- Deleting either leg is one `UPDATE … WHERE transfer_id = ?`, so there is no window in which one leg is gone and the other is not — FR-TXN-003's second clause is structural rather than sequenced.

#### ADR-0009 — Split lines are a child table that moves no money; the remainder rule is largest-remainder, not HALF_EVEN

| | |
|---|---|
| **Status** | accepted, 2026-08-02 |
| **Binds** | §5.3 (FR-TXN-004, FR-TXN-001), §20.1 (table inventory), §20.2 (`transactions` DDL), §20.3 (DB-001, DB-002, DB-003, DB-004), MNY-001, P-03 |
| **Record** | [`docs/adr/0009-splits-as-a-child-table.md`](../adr/0009-splits-as-a-child-table.md) |

**The problem.** Issue 3.2 had just answered a structurally similar question for transfers and answered it the *other* way — [ADR-0008](../adr/0008-transfers-as-linked-legs.md) chose two linked sibling rows in `transactions` over a `transfers` parent table.

**What was decided.**

- Split lines live in their own table, `transaction_splits`, keyed by `transaction_id`.
- The parent is an ordinary transaction and the lines are weightless.
- Lines are signed like their parent.
- The exact-sum rule is enforced by refusal, never by adjustment.
- "Split evenly" is `Money.split`, and largest-remainder is the correct rule.
- `profile_id` is denormalised onto every line.

**What was turned down.**

- N child rows in `transactions`, linked by a `split_id`.
- Lines replacing the parent.
- HALF_EVEN on each line.
- Storing a percentage per line.

**What followed.**

- No balance code was written or changed for this feature.
- Deleting a parent takes its lines in the same database transaction (DB-004), so no line can outlive the amount it attributes.
- Budgets (4.4) and Need/Want/Invest (4.3) inherit the right shape: they will sum split *lines* where a transaction is split and the parent where it is not, rather than being stuck with one category per purchase.

#### ADR-0010 — A future-dated transaction is excluded from actuals by its date, not by its posting stamp

| | |
|---|---|
| **Status** | accepted, 2026-08-03 |
| **Binds** | §5.3 (FR-TXN-010, FR-TXN-001), §5.2 (FR-HOME-001), §20.2 (`transactions` DDL), §20.3 (DB-001, DB-003), §21.4 (TIM-001, TIM-002), P-04, P-08 |
| **Record** | [`docs/adr/0010-future-dated-posting.md`](../adr/0010-future-dated-posting.md) |

**The problem.** FR-TXN-010 is a MUST, and it is one sentence.

**What was decided.**

- `transactions.posted_at_utc_millis` (nullable) is added at schema v8, and `ScheduledTransactionWorker` stamps it daily.
- The column does not gate a single balance, and nothing may make it.
- Both account-balance queries gain the same bound.
- "Is this scheduled?" is `bookedOn > today` everywhere — money and UI alike.
- What the stamp is actually for:.
- The 7 → 8 migration backfills every existing row.

**What was turned down.**

- Derive posted-ness from the date and add no column or worker at all.
- Gate balances on `posted_at IS NOT NULL`.
- A separate `scheduled_transactions` table.
- Widen `observeRecent` to include future rows and filter in the UI.

**What followed.**

- Posting is correct in every zone and on every DST boundary, and is correct on a device that has been switched off for a week, because it is a property of the date rather than of a job having run.
- The accounts screen and net worth can no longer disagree about the same money.
- `postDueTransactions()` returning `0` is a success, so the overwhelmingly common case — a user who has scheduled nothing — never makes WorkManager back off.

#### ADR-0014 — The classification KB is mirrored in Kotlin, and its merchant rules ship without a consumer

| | |
|---|---|
| **Status** | accepted, with a named trigger to revisit, 2026-08-08 |
| **Binds** | — |
| **Record** | [`docs/adr/0014-classification-kb-seed-mirror-and-unconsumed-merchant-rules.md`](../adr/0014-classification-kb-seed-mirror-and-unconsumed-merchant-rules.md) |

**The problem.** Issue 4.1 is "categories editor + merchant-rule KB".

**What was decided.**

- `CategorySeed` is a typed Kotlin mirror of `category_defaults`,.
- The merchant rules ship as data with no runtime consumer,.
- Two vocabularies for one nature, translated in one place.

**What was turned down.**

- Build the loader now — Rejected on scope, for the reason ADR-0005 gave and this issue does not change: it is a new module, an asset pipeline and a parser, designed.
- Ship the merchant matcher in 4.1 too.
- Leave the merchant rows without ids until 4.2 needs them — Rejected: see decision 2.
- Seed the categories from Kotlin without referencing `ai/` at all — Rejected — it is the version of this decision that rots.

#### ADR-0016 — Nature fires on account *type*, only the override is stored, and true spend ships understated

| | |
|---|---|
| **Status** | accepted, with named triggers to revisit, 2026-08-10 |
| **Binds** | — |
| **Record** | [`docs/adr/0016-nature-classification-by-account-type.md`](../adr/0016-nature-classification-by-account-type.md) |

**The problem.** §8.3.1 is a six-step decision order, and **three of its steps name data this codebase does not have**.

**What was decided.**

- Steps 1–3 fire on the account's *type*.
- Step 1 checks both sides of the movement; steps 2–3 check both sides of a transfer.
- What this gives up, written down:.
- Only the user's override is stored; everything else is derived on read.
- `trueSpend` ships understated, and says so on screen.
- Step 6 is a flag, not a prompt.

**What was turned down.**

- Wait for the tables §8.3.1 names — Rejected: it would leave nature unimplemented across all of Epic 4, and every engine in Epics 5 and 6 is specified in terms of it.
- Store the resolved nature — Rejected — see decision 2.
- Include LIABILITY in true spend — Rejected: it counts debt principal as consumption, which is the exact confusion §8.3 introduces the LIABILITY nature to remove.
- Infer an asset purchase from the category rather than the account — Rejected: "Shopping" is where a gold purchase and a pair of shoes both land, and treating the category as an asset signal would exclude ordi.

#### ADR-0020 — `budget_review`'s claim is keyed by (profile, month), not (profile, month, category)

| | |
|---|---|
| **Status** | accepted, 2026-08-15 |
| **Binds** | — |
| **Record** | [`docs/adr/0020-budget-review-keyed-by-month-not-category.md`](../adr/0020-budget-review-keyed-by-month-not-category.md) |

**The problem.** `RULE-BUD-REVIEW`'s `review_once_per_month` param, like `RULE-BUD-ALERT`'s `notify_once_per_band_per_month` before it, is documentation rather than enforcement — the rule row records the intent, and a schema constraint has to be the mechanism, exactly as ADR-0019 and `RulebookDriftTest`'s citation of `budget_alert`'s unique index already establish for the alert path.

**What was decided.**

- `budget_review` is keyed `UNIQUE(profile_id, month_start_iso_date)` — no `band`, no `category_id`, no `budget_id`.

**What was turned down.**

- Key by `(profile_id, month_start_iso_date, category_id)`, one row per material finding — Rejected: it answers a question this issue was not asked — "which findings has the user seen?" — and it would let the card empty out one row.
- No claim table at all — recompute the review every time and never hide it — Rejected outright. `RULE-BUD-REVIEW.review_once_per_month` is an explicit rule param, and the rulebook's whole discipline (§6, `RulebookDrif.
- Reuse `budget_alert` and give it a nullable `band` — Rejected: it would make one table answer two different questions — "was this band's notification sent?" and "was this month's review shown?".

#### ADR-0022 — The privacy blur masks text rather than blurring pixels, and sets FLAG_SECURE while it is on

| | |
|---|---|
| **Status** | accepted, 2026-08-16 |
| **Binds** | — |
| **Record** | [`docs/adr/0022-privacy-blur-masks-text-and-sets-flag-secure.md`](../adr/0022-privacy-blur-masks-text-and-sets-flag-secure.md) |

**The problem.** FR-PRIV-* asks for "a one-tap privacy blur that hides all amounts on screen (and in the widget/screenshots) for shoulder-surfing and screen-sharing safety".

**What was decided.**

- The blur replaces the text.
- 3 sets `FLAG_SECURE` while the blur is on.
- Editable amount fields are exempt.

**What was turned down.**

- `Modifier.blur` over the content.
- Masking inside `MoneyFormatter`.
- Replacing amounts in the ViewModel.
- Pulling all of 11.2 forward.

**What followed.**

- Positive: works on every supported API level, defeats screenshots and screen-sharing, and leaves the app fully navigable while blurred — labels, dates, categories and the rule citations stay readable, so the user can still see *what* the screen is telling them, only not how much.
- Positive: testable as an assertion rather than an eyeball.
- Negative / cost: it is not automatic.

#### ADR-0023 — The export archive is the schema, replaces on import, and carries no receipts or audit log

| | |
|---|---|
| **Status** | accepted, 2026-08-16 |
| **Binds** | §5.10, §34; P-01, P-07, DB-003; issue 5.4, and Epic 8 which this deliberately is not |
| **Record** | [`docs/adr/0023-archive-replaces-and-carries-no-blobs.md`](../adr/0023-archive-replaces-and-carries-no-blobs.md) |

**The problem.** §5.10 asks for "a full local JSON export/import archive" — the user-owned copy of their own data.

**What was decided.**

- The Room entities *are* the archive format.
- Receipts do not travel.
- `audit_log` does not travel.
- One schema version is accepted.

**What was turned down.**

- DTOs with hand-written mappers.
- Merge on import (upsert by id).
- Import only into an empty profile.
- Base64 the receipt images inline.

**What followed.**

- Positive (format): a column added to a table is in the archive the moment it is in the table.
- Negative / cost (format): a Kotlin property rename now changes the on-disk format, because kotlinx serialises by property name.
- Negative / cost (format): `:core:database` gains kotlinx.serialization in `main`, where it was previously test-only.

#### ADR-0024 — The home-screen widget renders from Glance state, not the database — and is not screenshot-tested

| | |
|---|---|
| **Status** | accepted, 2026-08-17 |
| **Binds** | §5.2, §35; P-01, P-03, P-04, SEC-002, ARC-001; issues 5.5 and 5.3 |
| **Record** | [`docs/adr/0024-the-widget-renders-from-glance-state-not-the-database.md`](../adr/0024-the-widget-renders-from-glance-state-not-the-database.md) |

**The problem.** §35 asks for a home-screen widget showing Safe-to-Spend and net worth, honouring the privacy blur and updating from cached engine output.

**What was decided.**

- Glance's own preference state *is* the cache.
- `:app` is the only writer, through two deliberately separate calls.
- A `null` figure removes its key rather than writing zero.
- `maskOf` moved from `:core:designsystem` down to `MoneyFormatter.mask` in `:core:model`.
- The widget is not screenshot-tested, and the tracker says so rather than shipping a baseline that checks nothing.

**What was turned down.**

- Read repositories in `provideGlance` via a Hilt entry point.
- A new `widget_snapshot` Room table.
- New fields on `CfoSettingsProto`.
- Read the blur live in `provideGlance`.

**What followed.**

- Positive (state as cache): the value the widget reads is the value it was redrawn for.
- Positive (state as cache): the render path cannot throw.
- Negative / cost (state as cache): two amounts now sit in an unencrypted app-private file, outside SQLCipher.

#### ADR-0026 — The amortisation schedule is derived, never stored

| | |
|---|---|
| **Status** | accepted, 2026-08-20 |
| **Binds** | — |
| **Record** | [`docs/adr/0026-amortisation-schedule-is-derived-not-stored.md`](../adr/0026-amortisation-schedule-is-derived-not-stored.md) |

**The problem.** Issue 6.2 gives a loan its terms — principal, rate, tenure, first EMI date — and the schedule those terms imply: for each of up to 600 instalments, how much is interest and how much repays the loan.

**What was decided.**

- Store the terms. Derive the schedule on every read. No `loan_amortization_rows` table.
- The engine is exact, not approximate.
- The common read does not build a schedule at all.

**What was turned down.**

- Store `loan_amortization_rows`, as ADR-0016 named — Rejected above: it is a cache of a pure function, and a cache with no invalidation is a bug with a schema.
- Store only the current instalment's split on the `loan` row.
- Store the derived EMI but not the rows — Rejected as unnecessary: the EMI is one `BigDecimal` expression, and the user-entered override — the one figure the app genuinely cannot com.

**What followed.**

- A loan's terms are always self-consistent.
- ADR-0016's gap is half closed, and the remaining half is named.
- Issue 10.3's prepay-vs-invest simulator gets what it needs for free.

#### ADR-0028 — XIRR is solved by bisection over the daily growth factor, not Newton-Raphson over a rate

| | |
|---|---|
| **Status** | accepted, 2026-08-24 |
| **Binds** | — |
| **Record** | [`docs/adr/0028-xirr-by-bisection-over-the-daily-growth-factor.md`](../adr/0028-xirr-by-bisection-over-the-daily-growth-factor.md) |

**The problem.** §11.2 names XIRR — money-weighted return per holding — and it is the figure that makes an investment screen worth building.

**What was decided.**

- Reparametrise, then bisect a fixed bracket a fixed number of times, with no early exit.
- Three refusals, not a fallback number:.

**What was turned down.**

- Newton-Raphson over `r` with `Double`.
- Newton-Raphson over `r` with `BigDecimal`.
- Bisection over `r` directly, with `BigDecimal` exp/ln for the fractional exponent.
- A shipped numerics library.

**What it costs.**

- It is slower than Newton by a constant factor.
- Multiple sign changes admit multiple roots.

#### ADR-0029 — The portfolio is the investable accounts, and unpriced holdings are excluded from it

| | |
|---|---|
| **Status** | accepted, 2026-08-28 |
| **Binds** | — |
| **Record** | [`docs/adr/0029-the-portfolio-is-the-investable-accounts.md`](../adr/0029-the-portfolio-is-the-investable-accounts.md) |

**The problem.** FR-INV-002 (MUST) says "Portfolio view MUST show allocation by asset class, diversification analysis, and concentration warnings".

**What was decided.**

- The portfolio is the investment, gold and crypto accounts.
- Allocation is computed over the priced positions only.

**What was turned down.**

- Every asset account, matching net worth.
- Holdings only, the issue's literal wording.
- Refuse to report until every holding is priced.
- Suppress the flags below a coverage floor.

**What followed.**

- `RULE-CONC-15-70`'s 70% single-class line stays meaningful.
- `RULE-GOLD-CAP` fires for the users most likely to trip it.
- A user's house is not in this screen.

#### ADR-0030 — The market-data client ships unconfigured, and revoking consent keeps the cached price

| | |
|---|---|
| **Status** | accepted · 2026-08-29 · issue 6.5 (gold/crypto valuation via market api), — |
| **Binds** | — |
| **Record** | [`docs/adr/0030-the-market-data-client-ships-unconfigured.md`](../adr/0030-the-market-data-client-ships-unconfigured.md) |

**The problem.** Issue 6.3 gave a holding a per-unit price and the day it was observed.

**What was decided.**

- The client ships unconfigured, and that is a supported state.
- A configured host cannot be expressed without certificate pins.
- Revoking MARKET_DATA stops fetching and keeps the cached price.
- So there is no `MarketDataConsentWatcher`,.
- Staleness and refresh cadence are two rulebook numbers, not one.
- The price columns have a second, narrower writer.

**What followed.**

- AC-1 of issue 6.5 — "prices come through our backend proxy" — cannot be demonstrated.
- TLS and certificate pinning are untested, and are the only part of `:core:network` that is.
- A real airplane-mode test is structurally unmeetable here.

#### ADR-0034 — The emergency fund mints two rows, defers three of §10.1's terms, and counts only cash

| | |
|---|---|
| **Status** | accepted, 2026-09-02 |
| **Binds** | §10.1 (AI-EMF), §15, §29 (AI-ARC-006), §8.3, MNY-001, MNY-002, TIM-001, P-02, P-03, P-07 |
| **Record** | [`docs/adr/0034-emergency-fund-mints-two-rows-and-defers-three-terms.md`](../adr/0034-emergency-fund-mints-two-rows-and-defers-three-terms.md) |

**The problem.** SRS §10.1 specifies `AI-EMF` precisely, and it is worth quoting because four separate decisions below all come from reading it against what this codebase actually holds.

**What was decided.**

- Two rulebook rows, and only the params the engine applies.
- Two rather than one.
- Neither extends `RULE-RUNWAY-M`.
- Three of §10.1's five multiplier terms are deferred, and their absence is asserted.
- A consequence worth stating: with the shipped params the clamp never fires.
- Liquid funds are `BANK` and `CASH` with a positive balance.

**What was turned down.**

- Mint one row instead of two — Rejected on ADR-0019's precedent and on the merits: the coach bands would then share a version with the sizing params, so retuning the urgen.
- Mint the three deferred params now, applied as zero — Rejected: a param the engine reads and always finds zero is indistinguishable from one that works, and the drift test could not tell the dif.
- Add the three profile fields in this issue — Rejected as scope: three settings fields, a screen to capture them, and a privacy review for each, bolted onto an engine issue. §10.1's own .
- Add the liquidity tier column in this issue — Rejected for the same reason — a schema 20 → 21 migration, an account-editor field and a screenshot re-record, inside an issue whose accepta.

#### ADR-0036 — Goal progress is evidenced *and* declared, and the two never merge

| | |
|---|---|
| **Status** | accepted, 2026-09-06 |
| **Binds** | — |
| **Record** | [`docs/adr/0036-progress-is-evidenced-and-declared-and-the-two-never-merge.md`](../adr/0036-progress-is-evidenced-and-declared-and-the-two-never-merge.md) |

**The problem.** Issue 7.1 shipped `goal.saved_minor` as a number the user types, and said so in three places — the entity's own KDoc, [ADR-0033](../adr/0033-goals-mint-no-rulebook-row.md) (*"Until 7.4, a user who saves towards a goal must tell the app"*) and the 0.7.1 changelog.

**What was decided.**

- Two join tables, and neither holds an amount.
- The two link kinds sum differently, on purpose.
- Progress becomes two numbers that never merge.
- The pair is floored together.
- Reversal is a soft delete, because the criterion asks for two things at once.
- `RULE-PAY-FIRST` is consumed, and mirrors nothing.

**What followed.**

- A goal's progress is now the sum of movements in the user's own ledger, and the part that is not is labelled as such and clearable in one tap.
- The editor now loads the declared half.

#### ADR-0038 — AI-FOO is the base; the goal waterfall splits what it leaves

| | |
|---|---|
| **Status** | accepted, 2026-09-18 |
| **Binds** | §36 (AI-FOO), §15.1 (FR-GOAL-003, FR-GOAL-005), §10.1, AI-ARC-003, P-02, P-03; supersedes the divergence recorded in ADR-0037, builds on ADR-0035 |
| **Record** | [`docs/adr/0038-the-ranking-is-the-base-and-the-goal-split-consumes-it.md`](../adr/0038-the-ranking-is-the-base-and-the-goal-split-consumes-it.md) |

**The problem.** §36 says AI-FOO "supersedes the simple waterfall in §15".

**What was decided.**

- The surplus derivation moves out of both into `SurplusRepository`.
- AI-FOO is the base.
- The goal waterfall consumes the ranking.
- The plan carries two echoes so the smaller figure explains itself.

**What was turned down.**

- Make AI-FOO match 7.3 instead.
- Let the goals screen call the ranking directly from its ViewModel — Rejected: the split would.
- Keep both and label them.
- Have AI-FOO read the waterfall's remainder.

**What followed.**

- Positive: the two screens cannot disagree; the goals' share is now a single figure computed once.
- Positive: §36's supersession is real rather than asserted.
- Negative / cost: `GoalWaterfall.monthlySurplus` changed meaning — it is what the goals may have, not the month's surplus.

#### ADR-0043 — The forecast schedules confirmed rules and FIXED streams, forecasts one consolidated balance, and defers on-device accuracy tracking

| | |
|---|---|
| **Status** | accepted, 2026-09-19 |
| **Binds** | §9.1 (AI-FCT-001..004), §9.2, §9.3, §17/§18, §21.5, P-01, P-02, P-03, P-08; issue 9.2. Builds on ADR-0007 (derived balances), ADR-0010 (future-dated rows), ADR-0017 (typed mirrors), ADR-0034 (liquid accounts), ADR-0042 (streams) |
| **Record** | [`docs/adr/0043-forecast-schedules-confirmed-and-fixed-and-defers-accuracy-tracking.md`](../adr/0043-forecast-schedules-confirmed-and-fixed-and-defers-accuracy-tracking.md) |

**The problem.** §9.2 gives the method: opening balance plus scheduled items, less predicted variable spend, with bands from seeded resampling.

**What was decided.**

- Scheduled = confirmed recurring rules + FIXED streams + future-dated rows.
- Everyday spend is liquid outflow with the scheduled rows removed.
- The method is §9.2's own words, with the gaps closed simply.
- The numbers are rulebook rows.
- Accuracy is gated offline on a frozen synthetic set.

**What was turned down.**

- Schedule all FIXED streams, obligations included — Rejected: it counts a confirmed rent twice.
- Deduct card purchases from the liquid balance — Rejected: the money leaves the bank on the bill.
- Measure crunch on P10 — Rejected: one day in ten would read as a crisis.
- Build AI-FCT-004's snapshot table now.

**What followed.**

- The dashboard gains "The next 90 days": the lowest point with its range, crunch days, the three components, the next scheduled items with their source, the history note and the rules.
- `StreamMetrics` gains `modalDayOfMonth` (additive; AI-CLS.stream stays 1.0).

#### ADR-0045 — The health score scores six signals the app can measure, re-weights what it cannot, and defers the weekly cadence

| | |
|---|---|
| **Status** | accepted, 2026-09-19 |
| **Binds** | §14 (AI-FHS), FR-AI-001, P-02, P-03, P-08, MNY-002, AI-ARC-003/006, CLAUDE.md §6; issue 9.4. Builds on ADR-0007 (derived figures from their owners), ADR-0017 (typed mirrors), ADR-0034 (no insurance or dependant fields), ADR-0042 (streams) |
| **Record** | [`docs/adr/0045-health-score-six-signals-reweighted-live-no-snapshots.md`](../adr/0045-health-score-six-signals-reweighted-live-no-snapshots.md) |

**The problem.** The issue asks for a deterministic, weighted composite with the weights as rule rows, every component shown, provenance, and a golden file.

**What was decided.**

- v1.0 scores the six signals the app measures, each on a straight line between stated anchors.
- Missing is never zero.
- The score is exact, and its parts add up.
- The engine is L3 and pure; the repository composes owners.

**What was turned down.**

- Score a missing pillar as 0.
- Invent curves for the unstated signals.
- Read the database directly.

**What followed.**

- A young profile sees fewer pillars, and says so: the demo reads "Based on 2 of 5 pillars" until a repeat is confirmed, then three.
- The dashboard gains a "Financial health" card: the total and its band; each pillar's points, contribution and share; "—" with the weight it gave away; each signal against its full-marks anchor; the lever; "Based on N of 5 pillars"; and the rules.
- A profile with data in one pillar gets a score from that pillar alone, and the card says it rests on 1 of 5 pillars.

#### ADR-0046 — The orchestrator ranks what the engines already published, persists the feed, and leaves notifying to 9.6

| | |
|---|---|
| **Status** | accepted, 2026-09-20 |
| **Binds** | §7.1 (AI-ARC-001/003/005/006), §7.2, §20.2 (`insights`), DB-003, DB-005, FR-AI-001/002, FR-HOME-001, P-02, P-03, P-08, CLAUDE.md §6; issue 9.5. Builds on ADR-0006 (the demo leaves nothing behind), ADR-0017 (typed mirrors), ADR-0043/0044/0045 (the engines it reads) |
| **Record** | [`docs/adr/0046-orchestrator-ranks-published-results-and-persists-the-feed.md`](../adr/0046-orchestrator-ranks-published-results-and-persists-the-feed.md) |

**The problem.** §7.2 defines the Insight Orchestrator.

**What was decided.**

- The orchestrator ranks published results; it computes nothing.
- Six insight types in v1.0.
- The order is a rule, and the tie-breaks are total.
- The feed is persisted, with typed columns rather than a JSON blob.
- Triggers: the daily job and opening the dashboard.

**What was turned down.**

- Compute the feed on every read, without a table.
- One row per recomputation, deduplicated at read time.
- Let the orchestrator read the DAOs directly.
- `evidence_json` as §20.2 sketches it.

**What followed.**

- The dashboard gains "What needs attention": up to three cards, each with its finding, one recommended action, the engine and rules behind it, and two ways to put it away.
- The demo wipe and the archive wipe both clear `insight`, and `countRowsFor` counts it, so the residue ADR-0006 forbids cannot accumulate.
- rules-kb moves to 1.18.0, and eight mirrors restate it.

#### ADR-0048 — One guardrail engine: an allowlist of renderings, rounding that stops at the rupee, and the minimal subset retired

| | |
|---|---|
| **Status** | accepted, 2026-09-23 |
| **Binds** | AI-ARC-004, AI-ARC-003, P-02, P-03, P-08, §19.1, §19.3 (CHT-001), MNY-001/002, TIM-002, CLAUDE.md §6; `ai/chat/guardrail.md` (GRD-001 … GRD-006); issue 9.7. Builds on ADR-0017 (typed mirrors), ADR-0019 (which wrote down the subset's limits) |
| **Record** | [`docs/adr/0048-one-guardrail-engine-rendering-allowlist-rounding-stops-at-the-rupee.md`](../adr/0048-one-guardrail-engine-rendering-allowlist-rounding-stops-at-the-rupee.md) |

**The problem.** AI-ARC-004: LLM output must pass a rules-engine guardrail before display; numeric claims are verified against engine results, and unverifiable numbers are stripped and the response regenerated or refused.

**What was decided.**

- One engine, `:domain:engines:guardrail` (AI-GRD 1.0, L3), and the subset is retired.
- Verification is an allowlist of renderings, not a tolerance.
- Rounding stops at the rupee.
- Grouping is not normalised; whitespace and case are.
- The ladder is data, and the engine hands back spans rather than a sentence.
- Names are declared, and that hole is stated.

**What followed.**

- No figure reaches a user that an engine did not produce, and the rule holds for the notifications that exist today as well as for the chat that does not.
- The gate's settings are a data edit.
- A false refusal is now the likelier failure than a false pass, which is the correct direction: the property tests pin both — anything the app itself formatted always survives, and anything no engine produced never does.

#### ADR-0049 — The Purchase Advisor: seven gates, a worst-of verdict urgency may only soften so far, and a trace kept in typed columns

| | |
|---|---|
| **Status** | accepted, 2026-09-25 |
| **Binds** | §13 (§13.1 pipeline, §13.2 output contract), FR-AI-003, §19.2 (`purchase_check`), AI-ARC-001/003/006, P-02, P-03, P-07, P-08, MNY-001/002, TIM-002, DB-003, DB-005, CLAUDE.md §6; issue 10.1. Builds on ADR-0017 (typed mirrors), ADR-0046 (an L5 engine imports no other engine), ADR-0006 (the demo leaves nothing behind) |
| **Record** | [`docs/adr/0049-purchase-advisor-gates-verdict-and-the-kept-trace.md`](../adr/0049-purchase-advisor-gates-verdict-and-the-kept-trace.md) |

**The problem.** §13.1 gives the pipeline: affordability, cash-flow impact, obligation ratio, goal impact, budget fit, opportunity cost, timing — and then "VERDICT = worst severity across gates, softened by urgency flag".

**What was decided.**

- One pure engine, `:domain:engines:purchase` (AI-PA 1.0, L5).
- Every gate states its figures as typed values with stable keys, never as sentences.
- Affordability warns where §13 says it warns, and fails only where nothing else can.
- The cash-flow gate reports the crunch days it *adds*, and says how many were already there.
- A goal delay is the price divided by everything going to goals each month.
- Urgency softens one step, never onto a hard fail, and never to a lie.

**What followed.**

- The flagship question has a deterministic answer with its working attached, and the working survives: a card read in December reproduces what AI-PA 1.0 decided in September.
- Every threshold that decides a verdict is a rulebook row — the lender's lines, the assumed return, the softening policy — and a drift test fails the build when a mirror lags.
- The engine is proven at each gate, against an independent Python oracle on five households, and by properties that caught two real bugs before release.

#### ADR-0053 — The assistant plans with data, reads through tools, and the model only ever gets words to write

| | |
|---|---|
| **Status** | accepted, 2026-09-27 |
| **Binds** | §19 (§19.1 pipeline, §19.2 tool registry, §19.3 behaviour rules CHT-001..005, §19.4 context pack), §7.1 (AI-ARC-004, AI-ARC-007), §6 (data, not code), P-01, P-03, P-04, P-07, P-08, MNY-001, §21.6, ADR-0017 (mirrors and drift tests), ADR-0048 (AI-GRD, which this layer exists behind); issue 10.5. |
| **Record** | [`docs/adr/0053-chat-plans-tools-and-the-model-only-gets-words.md`](../adr/0053-chat-plans-tools-and-the-model-only-gets-words.md) |

**The problem.** §19 asks for a chat assistant that is "a narrow financial copilot over the user's own, on-device financial data" — not a general chatbot.

**What was decided.**

- The pipeline is plan → execute → verbalise → verify, and the engine owns the first and last.
- Routing is keyword matching over the registry, and the routing table is data.
- The out-of-scope check runs *before* the intent match.
- A turn may call at most two tools.
- The model the app ships with is a deterministic template verbaliser, and that is the offline path rather than a stand-in.
- The sentences are string resources, so the assistant can be translated.

**What followed.**

- The assistant can answer seven kinds of question about the household's own data, and every figure it states was computed by an engine that publishes the same figure elsewhere in the app.
- A fabricated figure cannot reach the user: six deliberate mutations of the engine were each watched go red, including removing the guardrail call and collapsing the figure kinds.
- What the assistant can ever see is one type in one file — the executor — which is the surface a reviewer reads to answer "what does chat have access to?".

#### ADR-0057 — The database key lives in the strongest place the phone has, and rotates without losing the database

| | |
|---|---|
| **Status** | accepted, 2026-09-28 |
| **Binds** | §23 (security), SEC-003 (Tink/Keystore only, no hand-rolled crypto), DB-003, P-01, P-04; issue 11.1. Supersedes the StrongBox note written into `KeystoreAeadFactory` at issue 1.6. |
| **Record** | [`docs/adr/0057-the-database-key-lives-in-the-strongest-place-the-phone-has-and-rotates-without-losing-the-database.md`](../adr/0057-the-database-key-lives-in-the-strongest-place-the-phone-has-and-rotates-without-losing-the-database.md) |

**The problem.** Issue 1.6 built the key path: a random SQLCipher passphrase, wrapped by a Tink AEAD whose master key lives in the Android Keystore, with only ciphertext on disk.

**What was decided.**

- The master key is generated by the platform, StrongBox first, before Tink looks for it.
- This is not hand-rolled crypto, and the 1.6 note that said it was has been corrected.
- An existing alias is never replaced.
- A refusal is not a failure.
- Rotation is a two-slot protocol, and the file is re-keyed in the middle of it.
- The promotion is a rename.

**What followed.**

- On a fresh install with StrongBox, the key that wraps everything else lives in a separate chip; everywhere else it is TEE-backed exactly as before; and no existing installation's key is touched.
- The database key can be rotated, and the file is re-keyed with it — proved on a device, with every row still readable afterwards and the old key no longer opening the file.
- No sequence of crashes during a rotation leaves the database unopenable.

#### ADR-0060 — An erase destroys keys first, and says what it cannot reach

| | |
|---|---|
| **Status** | accepted, 2026-10-01 |
| **Binds** | §23, §34, SEC-003, P-01, P-07 |
| **Record** | [`docs/adr/0060-an-erase-destroys-keys-first-and-says-what-it-cannot-reach.md`](../adr/0060-an-erase-destroys-keys-first-and-says-what-it-cannot-reach.md) |

**The problem.** §34 and SEC-003 ask for an erase-all that is *cryptographically* unrecoverable, requires explicit confirmation and authentication, records an audit event with no PII, and is proven by an instrumented test that no readable data remains.

**What was decided.**

- Destroy the keys, then delete the files — in that order.
- The deletion is verified, not assumed.
- Each module declares its own secrets; the eraser knows no names.
- Two gates: a typed word in the user's own language, then authentication.
- What the erase cannot reach, said on the screen.
- Two things only the device run found.

**What followed.**

- The data on the device is unrecoverable by anyone once `destroyKeys` reports `Ok` — verified, not assumed.
- Adding a key chain without declaring it in its module's `SecretInventory` leaves it undestroyed.
- The erase is not reachable by accident: a typed word, a PIN, and a page the user navigated to.

#### ADR-0063 — SEC-003 is enforced by a lint rule, with two argued exemptions

| | |
|---|---|
| **Status** | accepted, 2026-10-02 |
| **Binds** | SEC-003 |
| **Record** | [`docs/adr/0063-sec-003-is-enforced-by-a-lint-rule-with-two-argued-exemptions.md`](../adr/0063-sec-003-is-enforced-by-a-lint-rule-with-two-argued-exemptions.md) |

**The problem.** SEC-003 says all cryptography goes through Tink or the Android Keystore — no hand-rolled crypto, review-blocking.

**What was decided.**

- A lint rule, because this failure mode is silent.
- Resolved types, not identifier names.
- `KeyGenerator` is allowed only alongside a `KeyGenParameterSpec`.
- File-scoped rather than call-scoped.
- Test sources are exempt.
- The audit's inventory is checked too.

**What followed.**

- SEC-003 is enforced at compile time in every module, proven by a seeded `Cipher.getInstance` failing a real `lintDebug` — not only the test harness.
- The rule cannot be bypassed by an import alias.
- Adding a crypto-touching file without listing it in the audit fails the build.

#### ADR-0069 — A household is a row above the profile, and aggregation composes scoped reads

| | |
|---|---|
| **Status** | accepted, 2026-10-03 |
| **Binds** | §27, §33 |
| **Record** | [`docs/adr/0069-household-is-a-row-above-the-profile-and-aggregation-composes-scoped-reads.md`](../adr/0069-household-is-a-row-above-the-profile-and-aggregation-composes-scoped-reads.md) |

**The problem.** Household mode is an Epic 13 *design-for* item: v1 ships the foundation, not the feature.

**What was decided.**

- A household is one row above the profile, not a column inside it.
- Strict scoping is a test over the DAO, not a convention in a doc.
- Aggregation composes scoped reads; cross-profile SQL stays banned.
- The flag holds back the views, not the foundation.
- The fourteen id-keyed queries are the residual risk, and this is the precondition.
- Before `HouseholdMode.isEnabled` is allowed to become `true`, every id-keyed query must also constrain `profile_id`.

**What was turned down.**

- A `household_member` join table.
- One cross-profile SQL view per aggregate.
- Scoping enforced by a custom lint rule rather than a test.
- Adding `profile_id` to all 14 id-keyed queries now.

**What followed.**

- Adding a query that crosses profiles fails `:core:database`'s tests, with the three categories and the marker convention named in the failure message.
- Adding a database version remains the five-step checklist in `Migrations.kt`; schema 30 follows it.
- The 14 id-keyed queries are recorded here as a precondition rather than a TODO in code, so turning the flag on starts by reading this ADR.

#### ADR-0075 — "Android-free" is not "KMP-portable", and `Money` is the blocker

| | |
|---|---|
| **Status** | accepted, 2026-10-10 |
| **Binds** | §27, §33, ARC-002 |
| **Record** | [`docs/adr/0075-android-free-is-not-kmp-portable-and-money-is-the-blocker.md`](../adr/0075-android-free-is-not-kmp-portable-and-money-is-the-blocker.md) |

**The problem.** §33's forward-compatibility table closes with.

**What was decided.**

- The two claims are not the same, and the difference is 40 files.
- The spike ports `Money`, not an engine — because every engine sits behind it.
- `linuxX64`, not an iOS target, and that is stated rather than glossed.
- What losing `BigDecimal` costs: a bounded range.
- The audit is pinned, so it cannot rot.

**What was turned down.**

- Nominate one of the six clean engines and call it shared — Rejected, §2: it would satisfy the.
- Target an iOS simulator.
- Keep `BigDecimal` via a multiplatform big-decimal library.

**What followed.**

- `:spike:kmp` exists and nothing depends on it.
- The Kotlin Multiplatform plugin is applied without a version and without a catalog alias: it is already on the build classpath via `build-logic`'s `kotlin-gradle-plugin`, and asking for it by alias fails with "already on the classpath with an unknown version".
- Building `linuxX64` downloads the Kotlin/Native toolchain (LLVM, libffi, lldb) into `~/.konan` — about a gigabyte, once.

#### ADR-0078 — `import_batches` exists, and the wipe is checked rather than trusted

| | |
|---|---|
| **Status** | accepted, 2026-10-10 |
| **Binds** | §20.1, §33, §16 |
| **Record** | [`docs/adr/0078-import-batches-exists-and-the-wipe-is-checked-not-trusted.md`](../adr/0078-import-batches-exists-and-the-wipe-is-checked-not-trusted.md) |

**The problem.** §20.1 lists `import_batches` among the system tables.

**What was decided.**

- One table, and "statement-grade" is the demanding word.
- It holds no account number, no bank name and no file name.
- The refusal is the foreign key.
- Both halves of that scoping matter.
- Building it uncovered a larger defect: sixteen missing deletes.
- The fix is the check; the sixteen deletes are its first output.

**What was turned down.**

- A `DEFAULT ''` on the new column — Rejected, §3: a dangling pointer in every historical row.
- Real foreign keys for this one table — Rejected: issue 1.6 chose application-level integrity.
- Derive `accepted_count` from `transactions` — Rejected, §1: evidence that moves is not evidence.
- Put the tax/provenance on `attachments` instead — Rejected for the reason ADR-0077 gives: a.

**What followed.**

- Schema 33; `MIGRATION_32_33` is one `CREATE TABLE` and one `ALTER TABLE … ADD COLUMN`, so DB-003 holds.
- The archive gains `importBatches` (keys 41 → 42) and restores them before the transactions that name them.
- The restore drill's fixture seeds a truncated batch, so the round trip proves `complete = false` survives rather than merely that the column compiles.

#### ADR-0081 — Static analysis gets a server, and the first run was vacuous

| | |
|---|---|
| **Status** | accepted, 2026-10-15 |
| **Binds** | §21.6, §21.5 |
| **Record** | [`docs/adr/0081-static-analysis-gets-a-server-and-the-first-run-was-vacuous.md`](../adr/0081-static-analysis-gets-a-server-and-the-first-run-was-vacuous.md) |

**The problem.** The repository already fails a build on four analysers: ktlint, detekt, Android Lint, and the five custom detectors in `:lint`.

**What was decided.**

- SonarQube reports; it does not gate.
- The first run covered a third of the repository and nothing said so.
- Nine rules are off, per file, with the argument next to the path.
- 3b · The 49 `fun interface` conversions, and the two that came back.
- One issue is accepted on the server, deliberately visible.
- It gates the commit, not the build.

**What followed.**

- The dashboard covers the whole repository, so a clean result means something.
- `sonarAnalysis` is a pre-commit gate by convention (§5), not a build gate.
- `./gradlew build` on a machine with no server is unchanged.

#### ADR-0082 — Every screen gets a render, and the app module needed its own JVM

| | |
|---|---|
| **Status** | accepted, 2026-10-17 |
| **Binds** | §21.5 |
| **Record** | [`docs/adr/0082-every-screen-gets-a-render-and-the-app-module-needed-its-own-jvm.md`](../adr/0082-every-screen-gets-a-render-and-the-app-module-needed-its-own-jvm.md) |

**The problem.** [ADR-0066](../adr/0066-screenshot-coverage-reaches-the-critical-screens-and-recording-is-never-automatic.md) took screenshot coverage to 26 baselines across five modules — the design-system gallery, the dashboard, and the three flows `CLAUDE.md` §4 calls critical.

**What was decided.**

- Every screen gets a render, in the three configurations.
- Fixtures come from the real engines wherever a figure appears.
- The renders are also the screens document.
- Paparazzi stays per-module, and now applies to ten more.
- `:app` forks a JVM per test class.

**What followed.**

- 115 committed baselines across 15 modules; a visual diff in any of them blocks a merge.
- Every screen in the app is visible to a reviewer without a device, from the repository.
- `docs/screens/SCREENS.md` is current by construction, and says so with the command that counts the renders.

### 10.2 The complete decision index

All 80 records, oldest first. The ones digested above are the subset §10.1 names.

| ADR | Date | Decision | Status |
|---|---|---|---|
| [ADR-0001](../adr/0001-custom-lint-module-and-money-heuristic.md) | 2026-07-25 | A `:lint` module outside the §21.2 graph, and name-based money detection | accepted |
| [ADR-0002](../adr/0002-onboarding-step-order.md) | 2026-07-25 | Onboarding's four steps are not FR-ONB-001's four steps | accepted |
| [ADR-0003](../adr/0003-app-lock-gate-and-deferred-user-auth-key.md) | 2026-07-26 | The app lock gates the session, not the Keystore key | accepted |
| [ADR-0004](../adr/0004-quick-setup-persists-budgets-and-recurring-rules.md) | 2026-07-27 | Quick setup defines `budget` and `recurring_rule` at schema v3 | accepted |
| [ADR-0005](../adr/0005-quick-setup-thresholds-deferred-rulebook-loader.md) | 2026-07-27 | Quick-setup thresholds are typed Kotlin defaults, not `ai/` rows (for now) | accepted, with a named trigger to revisit |
| [ADR-0006](../adr/0006-demo-mode-profile-isolation-and-hard-delete.md) | 2026-07-28 | Demo mode is a second profile in the same database, wiped by hard delete | accepted |
| [ADR-0007](../adr/0007-account-balances-derived-not-stored.md) | 2026-07-28 | Account balances are derived on read, and `wallet` is not an account type | accepted |
| [ADR-0008](../adr/0008-transfers-as-linked-legs.md) | 2026-08-02 | A transfer is two linked legs, not a parent row; `type` is derived, never supplied | accepted |
| [ADR-0009](../adr/0009-splits-as-a-child-table.md) | 2026-08-02 | Split lines are a child table that moves no money; the remainder rule is largest-remainder, not HALF_EVEN | accepted |
| [ADR-0010](../adr/0010-future-dated-posting.md) | 2026-08-03 | A future-dated transaction is excluded from actuals by its date, not by its posting stamp | accepted |
| [ADR-0011](../adr/0011-back-dating-a-scanned-receipt.md) | 2026-08-06 | A scanned receipt may be back-dated; the daily net-worth series does not follow it | superseded by [adr-0012](../adr/0012-back-dating-and-the-repairable-net-worth-series.md) (2026-08-06) |
| [ADR-0012](../adr/0012-back-dating-and-the-repairable-net-worth-series.md) | 2026-08-06 | Any transaction may be back-dated, because the net-worth series can repair itself | accepted |
| [ADR-0013](../adr/0013-read-sms-play-policy-and-the-gated-inbox.md) | 2026-08-07 | READ_SMS is a Play-policy risk we take with our eyes open | accepted |
| [ADR-0014](../adr/0014-classification-kb-seed-mirror-and-unconsumed-merchant-rules.md) | 2026-08-08 | The classification KB is mirrored in Kotlin, and its merchant rules ship without a consumer | accepted, with a named trigger to revisit |
| [ADR-0015](../adr/0015-stage-1-classification-tiers-and-the-kb-mirror.md) | 2026-08-10 | Stage 1 ships two of its three tiers, and the knowledge base is still a Kotlin mirror | accepted, with named triggers to revisit |
| [ADR-0016](../adr/0016-nature-classification-by-account-type.md) | 2026-08-10 | Nature fires on account *type*, only the override is stored, and true spend ships understated | accepted, with named triggers to revisit |
| [ADR-0017](../adr/0017-budget-thresholds-stay-a-typed-mirror.md) | 2026-08-11 | Budget thresholds stay a typed mirror; the `ai/` loader is deferred again | accepted, with the trigger list narrowed |
| [ADR-0018](../adr/0018-split-aware-category-spend.md) | 2026-08-11 | Spending is summed from split lines, which moves figures already shipped | accepted |
| [ADR-0019](../adr/0019-budget-alert-bands-mint-a-new-rule-row.md) | 2026-08-13 | FR-BUD-004's alert bands mint a new rule row rather than bump a shipped one | accepted |
| [ADR-0020](../adr/0020-budget-review-keyed-by-month-not-category.md) | 2026-08-15 | `budget_review`'s claim is keyed by (profile, month), not (profile, month, category) | accepted |
| [ADR-0021](../adr/0021-safe-to-spend-buffer-and-goal-stand-in.md) | 2026-08-16 | Safe-to-Spend withholds a buffer §5.2 does not name, and stands in for goal contributions until issue 7.1 | accepted |
| [ADR-0022](../adr/0022-privacy-blur-masks-text-and-sets-flag-secure.md) | 2026-08-16 | The privacy blur masks text rather than blurring pixels, and sets FLAG_SECURE while it is on | accepted |
| [ADR-0023](../adr/0023-archive-replaces-and-carries-no-blobs.md) | 2026-08-16 | The export archive is the schema, replaces on import, and carries no receipts or audit log | accepted |
| [ADR-0024](../adr/0024-the-widget-renders-from-glance-state-not-the-database.md) | 2026-08-17 | The home-screen widget renders from Glance state, not the database — and is not screenshot-tested | accepted |
| [ADR-0025](../adr/0025-card-alerts-mint-rule-cc-due-and-claim-per-statement-cycle.md) | 2026-08-17 | Card alerts mint `RULE-CC-DUE`, and claim once per **statement cycle**, not per month | accepted |
| [ADR-0026](../adr/0026-amortisation-schedule-is-derived-not-stored.md) | 2026-08-20 | The amortisation schedule is derived, never stored | accepted |
| [ADR-0027](../adr/0027-asset-class-is-a-column-on-the-holding.md) | 2026-08-24 | Asset class is a column on the holding, and the unit price is the one observation we store | accepted |
| [ADR-0028](../adr/0028-xirr-by-bisection-over-the-daily-growth-factor.md) | 2026-08-24 | XIRR is solved by bisection over the daily growth factor, not Newton-Raphson over a rate | accepted |
| [ADR-0029](../adr/0029-the-portfolio-is-the-investable-accounts.md) | 2026-08-28 | The portfolio is the investable accounts, and unpriced holdings are excluded from it | accepted |
| [ADR-0030](../adr/0030-the-market-data-client-ships-unconfigured.md) | — | The market-data client ships unconfigured, and revoking consent keeps the cached price | accepted · 2026-08-29 · issue 6.5 (gold/crypto valuation via market api) |
| [ADR-0033](../adr/0033-goals-mint-no-rulebook-row.md) | — | Goals mint no rulebook row, assume no growth, and take the *greater* of two savings terms | accepted · 2026-08-30 · issue 7.1 (goals engine, ai-goal) |
| [ADR-0034](../adr/0034-emergency-fund-mints-two-rows-and-defers-three-terms.md) | 2026-09-02 | The emergency fund mints two rows, defers three of §10.1's terms, and counts only cash | accepted |
| [ADR-0035](../adr/0035-the-waterfall-substitutes-an-observed-p50-and-mirrors-nothing.md) | 2026-09-03 | The waterfall substitutes an observed P50, mirrors nothing, and stores only the order | accepted |
| [ADR-0036](../adr/0036-progress-is-evidenced-and-declared-and-the-two-never-merge.md) | 2026-09-06 | Goal progress is evidenced *and* declared, and the two never merge | accepted |
| [ADR-0037](../adr/0037-order-of-operations-reads-the-foo-file-and-composes-goals.md) | 2026-09-17 | The order of operations reads the FOO file, mints nothing, and composes the goal waterfall rather than replacing it | accepted |
| [ADR-0038](../adr/0038-the-ranking-is-the-base-and-the-goal-split-consumes-it.md) | 2026-09-18 | AI-FOO is the base; the goal waterfall splits what it leaves | accepted |
| [ADR-0039](../adr/0039-argon2id-from-bouncycastle-and-the-backup-consent-gates-saf.md) | 2026-09-18 | Argon2id comes from BouncyCastle; the backup consent gates the file-picker backup | accepted |
| [ADR-0040](../adr/0040-restore-replaces-through-the-archive-and-refuses-another-profile.md) | 2026-09-18 | Restore goes through the archive import, asks no consent, and refuses another profile's data | accepted |
| [ADR-0041](../adr/0041-the-restore-drill-is-a-release-gate-and-the-in-app-drill-waits.md) | 2026-09-19 | The restore drill is a release gate that reads the schema itself; DRL-001's in-app drill waits | accepted |
| [ADR-0042](../adr/0042-stream-classification-by-category-exact-score-no-pin-store.md) | 2026-09-19 | Stage 2 classifies by category, scores exactly, and ships without a pin store | accepted |
| [ADR-0043](../adr/0043-forecast-schedules-confirmed-and-fixed-and-defers-accuracy-tracking.md) | 2026-09-19 | The forecast schedules confirmed rules and FIXED streams, forecasts one consolidated balance, and defers on-device accuracy tracking | accepted |
| [ADR-0044](../adr/0044-seasonality-own-history-first-lookback-divided-out.md) | 2026-09-19 | Seasonality reads the user's own months first, divides the lookback's season out of the forecast, and owns the calendar mirror | accepted |
| [ADR-0045](../adr/0045-health-score-six-signals-reweighted-live-no-snapshots.md) | 2026-09-19 | The health score scores six signals the app can measure, re-weights what it cannot, and defers the weekly cadence | accepted |
| [ADR-0046](../adr/0046-orchestrator-ranks-published-results-and-persists-the-feed.md) | 2026-09-20 | The orchestrator ranks what the engines already published, persists the feed, and leaves notifying to 9.6 | accepted |
| [ADR-0047](../adr/0047-one-notification-gate-caps-and-quiet-hours-as-rules-digest-deferred.md) | 2026-09-20 | One notification gate: §17.2's caps and quiet hours as rules, claim after the gate, the digest deferred | accepted |
| [ADR-0048](../adr/0048-one-guardrail-engine-rendering-allowlist-rounding-stops-at-the-rupee.md) | 2026-09-23 | One guardrail engine: an allowlist of renderings, rounding that stops at the rupee, and the minimal subset retired | accepted |
| [ADR-0049](../adr/0049-purchase-advisor-gates-verdict-and-the-kept-trace.md) | 2026-09-25 | The Purchase Advisor: seven gates, a worst-of verdict urgency may only soften so far, and a trace kept in typed columns | accepted |
| [ADR-0050](../adr/0050-buy-list-ladder-minted-deltas-and-nothing-auto-removed.md) | 2026-09-26 | The buy list: a ladder in basis points of income, minted score deltas no single answer can decide, and nothing ever removed by the app | accepted |
| [ADR-0051](../adr/0051-simulators-share-the-loan-engines-arithmetic-and-mint-nothing.md) | 2026-09-26 | The simulators reuse the loan engine's arithmetic, mint no rule, and treat a rounding residue as rounding | accepted |
| [ADR-0052](../adr/0052-vehicle-prediction-theil-sen-personal-index-and-no-invented-price.md) | 2026-09-26 | AI-VEH predicts with a median slope, prices with the household's own bills, and invents nothing | accepted |
| [ADR-0053](../adr/0053-chat-plans-tools-and-the-model-only-gets-words.md) | 2026-09-27 | The assistant plans with data, reads through tools, and the model only ever gets words to write | accepted |
| [ADR-0054](../adr/0054-the-guardrail-is-measured-against-a-frozen-set-with-an-absolute-threshold.md) | 2026-09-27 | The guardrail is measured against a frozen set, and one of its two thresholds is absolute | accepted |
| [ADR-0055](../adr/0055-market-signals-score-what-can-be-measured-and-say-what-cannot.md) | 2026-09-27 | AI-MKT scores what it can measure, says what it cannot, and builds its own history | accepted |
| [ADR-0056](../adr/0056-the-app-speaks-three-more-languages-and-proves-it.md) | 2026-09-28 | The app speaks Hindi, Kannada and Tamil, and the build proves it | accepted |
| [ADR-0057](../adr/0057-the-database-key-lives-in-the-strongest-place-the-phone-has-and-rotates-without-losing-the-database.md) | 2026-09-28 | The database key lives in the strongest place the phone has, and rotates without losing the database | accepted |
| [ADR-0058](../adr/0058-every-screen-is-capture-guarded-because-every-screen-is-financial.md) | 2026-09-28 | Every screen is capture-guarded, because every screen is financial | accepted |
| [ADR-0059](../adr/0059-the-consents-dashboard-shows-the-record-not-just-the-switch.md) | 2026-10-01 | The consents dashboard shows the record, not just the switch | accepted |
| [ADR-0060](../adr/0060-an-erase-destroys-keys-first-and-says-what-it-cannot-reach.md) | 2026-10-01 | An erase destroys keys first, and says what it cannot reach | accepted |
| [ADR-0061](../adr/0061-dpdp-alignment-is-a-checked-document-and-the-consent-record-is-export-only.md) | 2026-10-01 | DPDP alignment is a checked document, and the consent record is export-only | accepted |
| [ADR-0062](../adr/0062-the-release-is-minified-and-the-log-strip-is-read-out-of-the-shipped-dex.md) | 2026-10-02 | The release is minified, and the log strip is read out of the shipped DEX | accepted |
| [ADR-0063](../adr/0063-sec-003-is-enforced-by-a-lint-rule-with-two-argued-exemptions.md) | 2026-10-02 | SEC-003 is enforced by a lint rule, with two argued exemptions | accepted |
| [ADR-0064](../adr/0064-the-golden-harness-refuses-to-be-vacuous-and-never-rewrites-its-own-fixture.md) | 2026-10-02 | The golden harness refuses to be vacuous, and never rewrites its own fixture | accepted |
| [ADR-0065](../adr/0065-eval-datasets-are-versioned-and-every-run-reports-what-it-measured.md) | 2026-10-02 | Evaluation datasets are versioned, and every run reports what it measured | accepted |
| [ADR-0066](../adr/0066-screenshot-coverage-reaches-the-critical-screens-and-recording-is-never-automatic.md) | 2026-10-02 | Screenshot coverage reaches the critical screens, and recording is never automatic | accepted |
| [ADR-0067](../adr/0067-airplane-mode-is-turned-on-by-a-test-and-a-check-that-cannot-fail-was-removed.md) | 2026-10-02 | Airplane mode is turned on by a test, and a check that could not fail was removed | accepted |
| [ADR-0068](../adr/0068-the-release-train-checks-four-files-and-found-two-drifts-already-in-the-history.md) | 2026-10-03 | The release train checks four files, and found two drifts already in the history | accepted |
| [ADR-0069](../adr/0069-household-is-a-row-above-the-profile-and-aggregation-composes-scoped-reads.md) | 2026-10-03 | A household is a row above the profile, and aggregation composes scoped reads | accepted |
| [ADR-0070](../adr/0070-appliances-are-a-sibling-of-ai-veh-and-the-running-cost-is-the-new-number.md) | 2026-10-03 | Appliances are a sibling of AI-VEH, and the running cost is the new number | accepted |
| [ADR-0071](../adr/0071-the-cover-gap-is-the-larger-of-two-readings-and-the-engine-never-says-surrender.md) | 2026-10-03 | The cover gap is the larger of two readings, and the engine never says "surrender" | accepted |
| [ADR-0072](../adr/0072-the-tax-kb-had-no-slabs-and-an-estimate-must-say-what-it-left-out.md) | 2026-10-09 | The tax KB had no slabs, and an estimate must say what it left out | accepted |
| [ADR-0073](../adr/0073-the-business-book-is-a-second-profile-and-two-promises-were-broken.md) | 2026-10-09 | The business book is a second profile, and two forward-compatibility promises were broken | accepted |
| [ADR-0074](../adr/0074-aa-is-designed-and-the-reserved-source-value-had-to-ship-now.md) | 2026-10-09 | AA is designed, and the reserved `source` value had to ship now | accepted |
| [ADR-0075](../adr/0075-android-free-is-not-kmp-portable-and-money-is-the-blocker.md) | 2026-10-10 | "Android-free" is not "KMP-portable", and `Money` is the blocker | accepted |
| [ADR-0076](../adr/0076-the-engine-registry-is-reconciled-and-now-checked.md) | 2026-10-10 | The engine registry is reconciled, and now checked | accepted |
| [ADR-0077](../adr/0077-the-gst-figure-is-stored-and-null-is-not-zero.md) | 2026-10-10 | The GST figure is stored, and `null` is not zero | accepted |
| [ADR-0078](../adr/0078-import-batches-exists-and-the-wipe-is-checked-not-trusted.md) | 2026-10-10 | `import_batches` exists, and the wipe is checked rather than trusted | accepted |
| [ADR-0079](../adr/0079-the-on-device-model-is-real-and-its-weights-are-apache-2-0.md) | 2026-10-10 | The on-device model is real, and its weights are Apache-2.0 | accepted |
| [ADR-0080](../adr/0080-the-verbaliser-is-judged-by-the-apps-own-renderings-and-measured-by-a-frozen-set.md) | 2026-10-10 | The verbaliser is judged by the app's own renderings, and measured by a frozen set | accepted |
| [ADR-0081](../adr/0081-static-analysis-gets-a-server-and-the-first-run-was-vacuous.md) | 2026-10-15 | Static analysis gets a server, and the first run was vacuous | accepted |
| [ADR-0082](../adr/0082-every-screen-gets-a-render-and-the-app-module-needed-its-own-jvm.md) | 2026-10-17 | Every screen gets a render, and the app module needed its own JVM | accepted |

---

## 11. Where this document is thin, and why

Three things a reader might expect in an architecture document are deliberately not here.

| Expected | Why it is not here |
|---|---|
| Server capacity planning, scaling, load balancing | There is no server. §7's deployment section is one paragraph because a Play Store release is the whole deployment, and `06-api-specification.md` §8 records what the app does instead of calling one |
| A service decomposition diagram | The app is a single process with 60 Gradle modules. The module graph *is* the decomposition, and it is enforced by `enforceNoAndroidPlugins()` and the `:lint` detectors rather than by a diagram |
| Runtime observability dashboards | Nothing phones home (`P-01`). §8's observability is on-device and user-visible by necessity, which is a weaker position than a server's and is stated as such rather than dressed up |
