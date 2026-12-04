---
title: "09 — Risks, Decisions, Assumptions and Open Questions"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: Four registers — what could go wrong, what was decided, what is assumed, and what nobody has answered yet.
---

# 09 — Risks, Decisions, Assumptions and Open Questions

[← Master Blueprint](00-master-blueprint.md) ·
Related: [01 Overview & Scope](01-project-overview-and-scope.md) ·
[08 Delivery](08-development-and-delivery-plan.md) ·
[11 Completeness](11-completeness-checklist.md)

---

## 1. Risks

Exposure is likelihood × impact, on a 1–5 scale each.

| RISK | Description | Category | Likelihood | Impact | Exposure | Mitigation | Contingency | Owner | Affects | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| RISK-001 | **One maintainer.** Every decision, review and release depends on one person. There is no second reader and no succession | Project | 5 | 5 | 25 | Mechanical enforcement instead of human review: six lint detectors, 3,986 tests, 36 drift-test classes, golden fixtures, a published decision record, and a session log that explains the reasoning rather than only the result | The source is public under AGPL, so the work is recoverable by someone else even if the author stops | STK-003 | Everything | Open — accepted |
| RISK-002 | **`READ_SMS` is refused at Play submission.** The permission is policy-sensitive, and a rejection removes a specified capture path | Compliance | 3 | 4 | 12 | The permission is gated behind an explicit consent, declared and argued in ADR-0013, and nothing depends on it: manual, OCR and import all work without it | Ship without SMS capture; `FR-003`'s step becomes a no-op and the OCR path carries capture | STK-004 | FR-003, FR-021, INT-008 | Open — `TASK-024` |
| RISK-003 | **The device is the only copy.** No server holds the data, so a lost phone with no backup is total loss for that user | Reliability | 3 | 5 | 15 | E2EE local backup, a restore that is drilled on real hardware before every promotion, and a recovery screen that states irrecoverability in advance | None exists, by design. The mitigation is honesty: the UI says the passphrase cannot be recovered | STK-001 | FR-087, FR-088, NFR-017 | Open — mitigated |
| RISK-004 | **Categorisation accuracy on Indian merchants.** A classifier that is wrong often enough stops being used | Product | 3 | 4 | 12 | A versioned merchant knowledge base, correction learning, a frozen eval set with a ≥ 92% floor, and a drift test that stops the KB and its mirror diverging | Lower the automation claim and lean on the correction loop | STK-001 | FR-017, FR-060 | Open — measured |
| RISK-005 | **The on-device model's footprint and speed.** A model that is too big breaks NFR-005, and one that is too slow makes chat useless | Technical | 3 | 3 | 9 | A strict tool-call design so the model only writes prose; Apache-2.0 weights behind a swappable interface; and a fallback that returns rendered figures without prose | Drop to figures-only replies, which still answer the question | STK-003 | FR-077, NFR-005 | Open — mitigated |
| RISK-006 | **An unverified figure reaches a user.** The product's central claim is that every number is checkable; one hallucinated figure undoes it | Product | 2 | 5 | 10 | The guardrail: one engine, a rendering allowlist, rounding that stops at the rupee, and a measured refusal rate against a frozen set with an absolute threshold | A model is disabled rather than loosened. The engines' figures still render | STK-003 | FR-076, BR-011, BR-012 | Open — gated |
| RISK-007 | **The unbuilt backend becomes load-bearing by accident.** A feature that quietly needs the proxy would break `P-04` | Architecture | 2 | 4 | 8 | The client ships with a blank base URL, so no HTTP stack is even constructed; `offlineSmoke` runs on a device with airplane mode on | Remove the feature rather than the offline guarantee | STK-003 | `GAP-001`, NFR-009 | Open — gated |
| RISK-008 | **Performance claims are unmeasured.** NFR-001…003 carry numbers that nothing checks, so a regression would be invisible | Quality | 4 | 3 | 12 | Architecturally the work is off the main thread and reads are local, both of which are tested — but that is not a measurement | Measure before a public beta (`TASK-005`), or restate the NFRs as untargeted | STK-003 | NFR-001, NFR-002, NFR-003, `GAP-004` | Open |
| RISK-009 | **Orphaned receipt blobs.** A deleted transaction can leave an encrypted image behind — a finding opened while closing an earlier one | Privacy | 4 | 2 | 8 | The blob is encrypted and unreadable without the key, so an erase still destroys it; the defect is a storage leak, not a confidentiality one | `TASK-004` sweeps them | STK-003 | FR-027, ADR-0078 | Open — recorded |
| RISK-010 | **Knowledge bases go stale.** Tax parameters change every Union Budget; rulebook thresholds age | Operational | 4 | 3 | 12 | Every threshold is a versioned data row, every engine result cites the row id and version, and drift tests stop a mirror diverging | An engine states what it could not estimate rather than using last year's figures (ADR-0072) | STK-003 | FR-081, BR-018 | Open — by design |
| RISK-011 | **An honest product is harder to sell.** "It shows its working" competes against apps that simply assert | Commercial | 3 | 3 | 9 | The transparency is the differentiator, and the source is public so the privacy claim is verifiable rather than marketed | `GOAL-005` is deliberately post-v1, so no revenue decision is urgent | STK-003 | GOAL-004, GOAL-007 | Open |
| RISK-012 | **The education/advice boundary is crossed by a plausible-sounding engine.** The product is not SEBI-registered | Compliance | 2 | 5 | 10 | Every advisor output carries the informational disclaimer; the protection engine never recommends surrendering a policy; the app never moves money | Remove or reword the offending output; the boundary is documented in SRS §44 | STK-005 | FR-055, BR-024, BR-025 | Open — gated |
| RISK-013 | **Two large source files violate the project's own 500-line rule.** `Entities.kt` is 2,666 lines and `Daos.kt` is 4,723 | Maintainability | 5 | 2 | 10 | Both are mechanically regular and heavily documented, and the archive format is pinned by a test, so a split is provable rather than risky | `TASK-021` splits them to one type per file | STK-003 | BR-017, NFR-013 | Open — see the architecture and gap report |
| RISK-014 | **A governance gate that nobody runs.** Two items in the Definition of Done — SonarQube and the session record — are agent-followed, not build-enforced | Process | 4 | 2 | 8 | Both are documented **as** unenforced rather than implied to be gates, which is the lesson of the vacuous coverage gate | Add a pre-commit hook or a CI job with a server, and record that decision | STK-003 | `OQ-004`, NFR-014 | Open — stated |
| RISK-015 | **iOS stays out of reach.** The blocker is `Money` itself, which is the one type that cannot yield | Technical | 4 | 3 | 12 | The engines are already Android-free, so the port is narrower than it would otherwise be | Accept Android-only, or accept a portability layer around exact money | STK-003 | `OQ-002`, NFR-012 | Open |

---

## 2. Decisions

The project's decision records are **four-digit** and live in [`docs/adr/`](../adr/) —
80 ADRs (numbered to `ADR-0082`; 0031 and 0032 were never written, and nothing references them).
[05 §10](05-application-architecture.md#10-architecture-decisions) carries a digest of
each one, generated from the files themselves. [`DECISIONS.md`](../../DECISIONS.md) is the one-line index, and
each ADR owns its own argument. This register points rather than restates — a second copy
of an argument is a copy that loses.

| Group | Records | What they settle |
|---|---|---|
| Enforcement and tooling | 0001, 0063, 0064, 0065, 0066, 0067, 0068, 0076, 0081, 0082 | Custom lint, the golden harness, eval datasets, screenshot coverage, the offline gate, the release train, the engine registry, static analysis, every-screen renders |
| Money and time | 0007, 0008, 0009, 0010, 0011, 0012, 0026, 0028 | Derived balances, transfers as legs, splits as a child table, future-dated posting, back-dating, amortisation, XIRR |
| Capture | 0013, 0014, 0015, 0016, 0074, 0077, 0078 | `READ_SMS`, the classification KB, Stage-1 tiers, nature by account type, the reserved `aa` source, GST storage, import batches |
| Planning | 0004, 0005, 0017, 0019, 0020, 0021, 0033, 0034, 0035, 0036, 0037, 0038 | Quick setup, deferred rulebook loaders, budget thresholds and bands, reviews, Safe-to-Spend, goals, the emergency fund, the waterfall |
| Wealth | 0025, 0027, 0029, 0030 | Card claims per cycle, asset class on the holding, the portfolio denominator, the unconfigured market client |
| AI | 0042…0055, 0079, 0080 | Stream classification, the forecast, seasonality, the health score, the orchestrator, notifications, the guardrail, the advisor, the buy list, simulators, vehicle prediction, chat, market signals, the on-device model, the verbaliser |
| Privacy and security | 0003, 0022, 0023, 0024, 0039, 0040, 0041, 0057, 0058, 0059, 0060, 0061, 0062 | The lock gate, the blur, the archive, the widget, backup crypto, restore, the drill, key management, capture guarding, consents, erase, DPDP, release hardening |
| Expansion | 0069, 0070, 0071, 0072, 0073, 0075 | Household, appliances, protection, tax, business mode, and why KMP is blocked |

Two superseded records are worth naming, because a withdrawn decision is still a
decision: **ADR-0011** (only a scanned receipt may be back-dated) was superseded by
**ADR-0012** once the net-worth series could repair itself, and the SRS's
`loan_amortization_rows` table named in ADR-0016 was refused by **ADR-0026**.

---

## 3. Assumptions

Every row is something **I** concluded rather than something the sources state. Each
carries what it would cost to be wrong.

| ASM | Assumption | Why assumed | Impact if wrong | Validated by / when | Status |
|---|---|---|---|---|---|
| ASM-001 | The SRS, `README.md`, `CLAUDE.md`, the 80 ADRs and the shipped code together constitute "what the user said", so facts drawn from them are Confirmed rather than assumed | The project's own `CLAUDE.md` declares the SRS binding and the ADRs authoritative; there was no interview to draw on | The whole blueprint's Confirmed/Assumed split would need re-marking | The owner, on reading this blueprint | Open |
| ASM-002 | Where the SRS and the shipped code disagree, the **code plus its ADR** is the current truth and the SRS is the older statement | SRS §28 says the code is a bug or an ADR is missing — and in every case examined, the ADR exists | A requirement recorded here as satisfied would be unsatisfied | Spot-checked against 12 ADRs while writing [02](02-requirements-and-acceptance-criteria.md) | Confirmed by inspection |
| ASM-003 | FR-005's three-minute onboarding target is unmeasured because the analytics consent that would measure it does not exist | The SRS conditions the measurement on consent ("measured in analytics if consented"), and no analytics path ships | A `SHOULD` requirement is unverified rather than unmet | `TASK-005`, if onboarding timing is added | Open |
| ASM-004 | The SRS's `FR-TXN-012` is a **formatting example**, not a requirement | It appears only in §4.1 as "e.g., FR-TXN-012", and §5.3 stops at FR-TXN-010 | A requirement would be missing from this blueprint | Grepped the SRS and the whole repository: the id appears nowhere else | Confirmed by inspection |
| ASM-005 | The 35 SRS tables that do not exist are design evolution, not omissions, except the two named as gaps | Each absence has an ADR or an obvious substitute, and 11 of them moved into `ai/` data files | Doc 04 §14 would understate the data-model debt | Entity-by-entity against SRS §20.1 | Confirmed by inspection |
| ASM-006 | The blueprint's `FR-001`…`FR-095` cover the whole shipped surface | Derived by walking the 60 modules, the 21 routes, the 9 workers and the 89 issues | A shipped capability would have no requirement, which is the reverse of the usual gap | Cross-checked against `settings.gradle.kts` and `CfoRoute` | Confirmed by inspection |
| ASM-007 | `NFR-013`…`NFR-020` are requirements rather than merely practices | Each is enforced by a task that fails a build, which is the test of a requirement | They would belong in a process document instead | The owner | Open |
| ASM-008 | A public release is intended at some point, which is what makes `MS-007` meaningful | `README.md` describes a product with a licence, terms and a store-facing posture | `MS-007` and `TASK-024` would be moot | The owner | Open |
| ASM-009 | "Rekhon" (the name in `README.md`) and "AI Personal CFO" (the name in the SRS) are the same product, product name and project name respectively | The README describes exactly the SRS's product | Nothing material; the naming would need one line of clarification | The owner | Open |
| ASM-010 | The eleven account types, 40 tables and 30 engines in the tree are complete as of `v0.13.10` and not mid-refactor | The working tree is clean of structural changes; the uncommitted files are documentation and screenshot baselines | Component counts here would be stale | `git status` and `settings.gradle.kts` at the time of writing | Confirmed by inspection |
| ASM-011 | The 500-line and one-class-per-file rules in the global `CLAUDE.md` apply to this Kotlin tree, not only to Python and React | They are stated as global, for "ANY language" | `RISK-013` and `TASK-021` would be inapplicable | The owner | Open |
| ASM-012 | This blueprint's [10](10-traceability-matrix.md) may stand in for the SRS's promised `docs/traceability.csv` | It holds the same mapping, in a form that a validator checks | `GAP-002` stays open as a missing artefact rather than a satisfied one | The owner — `OQ-008` | Open |

---

## 4. Dependencies

| DEP | Dependency | Type | Owner | Needed by | Risk if it moves |
|---|---|---|---|---|---|
| DEP-001 | Android platform APIs 26+ — Keystore, StrongBox, BiometricPrompt, WorkManager, SAF | Platform | Google | FR-084, FR-085, FR-087 | A behaviour change in key invalidation is the one that would hurt; ADR-0057's rotation is the hedge |
| DEP-002 | Jetpack Compose and Material 3 | Library | Google | Every `:feature:*` | A breaking release is absorbed by 115 screenshot baselines catching it |
| DEP-003 | Room and SQLCipher | Library | Google, Zetetic | ENT-001…ENT-040 | A SQLCipher major change would need a key-handling review; migrations are the safety net |
| DEP-004 | ML Kit Text Recognition v2 | Library, proprietary | Google | FR-024, FR-025 | It is behind an interface precisely so a free recogniser is a contained swap |
| DEP-005 | The on-device model's weights, Apache-2.0 | Model | Upstream publisher | FR-077 | Licence-clean and pinned by a manifest drift test |
| DEP-006 | Google Tink, and BouncyCastle for Argon2id | Library | Google, BC | SEC-003, FR-087 | SEC-003 forbids replacing them with anything hand-rolled |
| DEP-007 | Hilt | Library | Google | ARC-003 | A DI change is wide but mechanical |
| DEP-008 | Paparazzi | Test library | Square | NFR-020 | A rendering change invalidates baselines; re-recording is deliberate (ADR-0066) |
| DEP-009 | Kover, detekt, ktlint, Android Lint | Build tooling | Various | NFR-013, NFR-014 | A gate's own correctness is itself tested |
| DEP-010 | GitHub Actions, JDK 21, an emulator with KVM | CI | GitHub | NFR-009, NFR-017 | Robolectric needs JDK 21; CI is pinned to it |
| DEP-011 | SonarQube, self-hosted | Tooling | STK-003 | `CLAUDE.md` §8.1 | Not a build gate, by design — `sonar.skipProject` is true without a token, so offline builds still work (`P-04`) |
| DEP-012 | An external market-data source, through our own proxy | Service | **Nobody yet** | API-001…API-006 | This is `GAP-001`. Pointing the client at an exchange or AMFI directly is forbidden, and is very hard to unpick once it works |
| DEP-013 | Google Play | Distribution | Google | MS-007 | `RISK-002` |

### 4.1 Constraints

The constraint register is declared in
[01 §7](01-project-overview-and-scope.md#7-constraints) as `CON-001`…`CON-014` and is not
duplicated here. The three that bind hardest: `CON-002` (no server for user data) rules
out whole categories of design; `CON-004` (exact money) is both the correctness guarantee
and the iOS blocker; `CON-008` (one developer) is why every rule is a gate.

---

## 5. Open questions

| OQ | Question | Why it matters | Blocks | Who must answer | Blocking this blueprint? | Asked | Answer |
|---|---|---|---|---|---|---|---|
| OQ-001 | Will the Account Aggregator integration be built, and on what timeline? | It is the only capture path that would make `READ_SMS` optional, which defuses `RISK-002` | TASK-002, US-088 | Owner | no — blocks MS-006's completion | 2026-10-23 | — |
| OQ-002 | Does exactness yield to portability, or does iOS stay out of scope? | `Money` is the blocker. One of the two has to give, and neither is obviously right | TASK-003, US-089 | Owner | no — blocks iOS only | 2026-10-23 | — |
| OQ-003 | Will the market-data proxy be hosted at all, and by whom? | Six endpoints, the backtest feature and the external-data tables all hang off it. A "no" is a perfectly good answer — but it should be a decision, not a drift | TASK-001, TASK-019, `GAP-001`, `GAP-015` | Owner | no — blocks MS-007 | 2026-10-23 | — |
| OQ-004 | Which deferred thresholds should move from typed Kotlin mirrors into a runtime `ai/` loader, and what finally triggers that build? | ADR-0005's trigger list was narrowed once already (ADR-0017) because a trigger had not fired. A third deferral needs the question answered rather than re-argued | BR-018 | Owner | no | 2026-10-23 | — |
| OQ-005 | How is `NFR-004`'s crash-free rate to be measured without a network reporter? | Any crash reporter is a network path, which `P-01` makes a consent question before it is a tooling one | TASK-025, NFR-004 | Owner | no — blocks MS-007 | 2026-10-23 | — |
| OQ-006 | What is `GOAL-005`'s actual target? | The SRS names a freemium shape with no number, so the goal currently has a measure and no target | GOAL-005 | Owner | no — post-v1 | 2026-10-23 | — |
| OQ-007 | Is `FR-010`'s dashboard edit mode wanted, or should the requirement be withdrawn? | It is a `SHOULD` that is unbuilt and untested. Either is fine; both being true silently is not | FR-010, TASK-014 | Owner | no | 2026-10-23 | — |
| OQ-008 | Does this blueprint's [10](10-traceability-matrix.md) satisfy SRS §28's promised `docs/traceability.csv`, or is the CSV still owed? | §28 promises a file that does not exist. This document holds the same mapping in a checked form | `GAP-002`, TASK-018 | Owner | no | 2026-10-23 | — |

**Blocking count: 0.** Every open question gates a *future* increment — a milestone, a
platform, an integration — and none of them blocks building from, or maintaining, what
this blueprint describes. That is the basis for the verdict in
[11](11-completeness-checklist.md), and it is the one claim in this document that a reader
should check first.

---

## 6. How the register sorts, and what the top of it means

Exposure is likelihood × impact on a 1–5 scale each, so the figure runs 1–25 and is the
single column to sort by. Reading the register that way produces four tiers, and the
tiers matter more than the individual scores.

| Tier | Exposure | Risks | What they have in common |
|---|---|---|---|
| Structural | 25 | `RISK-001` | One maintainer. Not reducible by any technical control, only by mechanical enforcement and a public source tree |
| High | 12–15 | `RISK-003`, `RISK-002`, `RISK-004`, `RISK-008`, `RISK-010`, `RISK-015` | Each is a consequence of a deliberate choice — no server, a policy-sensitive permission, on-device inference, no analytics, versioned knowledge, exact money |
| Moderate | 8–10 | `RISK-006`, `RISK-007`, `RISK-009`, `RISK-011`, `RISK-012`, `RISK-013`, `RISK-014` | All gated or recorded. Three of them (`RISK-009`, `RISK-013`, `RISK-014`) are findings this blueprint opened rather than inherited |
| Low | below 8 | — | None. A register with no low-exposure rows is a register that has not been padded |

**The three that decide the verdict.** `RISK-001` (one maintainer) is why every rule in
this project is a build gate rather than a review convention — a convention needs a second
person. `RISK-003` (the device is the only copy) is why the restore drill blocks a release
and nothing else in the plan does. `RISK-008` (performance claims are unmeasured) is the
one that stops `11-completeness-checklist.md` reading READY rather than READY WITH RISKS,
because an unmeasured `NFR` is a requirement with no evidence behind it.

**What is deliberately unmitigated.** `RISK-001` and `RISK-003` have no contingency that
restores the loss; they have honesty instead. The app tells the user in advance that a
lost passphrase cannot be recovered, and the licence makes the work recoverable by someone
else. A plan that claimed more than that would be claiming a server, a team or a backup
that does not exist.

---

## 7. What would reopen a decision

A decision register is only useful if it says what would change its mind. These are the
triggers that are already written into the records, gathered here so a reader does not
have to read 80 ADRs to find them.

| Trigger | Watching | Would reopen |
|---|---|---|
| The per-account balance subquery stops being cheap enough | Read latency on the accounts and dashboard screens | ADR-0007 — the cached column is kept, unused, precisely so the read can switch to it |
| A third deferral of the runtime rulebook loader | `OQ-004` | ADR-0005, narrowed once already by ADR-0017 |
| `READ_SMS` is refused at Play submission | `RISK-002`, `TASK-024` | ADR-0013 — the capture path, not the consent model |
| The market-data proxy is funded, or formally descoped | `OQ-003` | ADR-0030, and `GAP-001` closes either way |
| Exactness yields to portability, or iOS is dropped | `OQ-002` | ADR-0075 — `Money` is the blocker, and it is the one type that cannot bend |
| A crash reporter becomes acceptable under `P-01` | `OQ-005` | `NFR-004` gains a measurement; nothing architectural changes |
| Forecast accuracy is measured against actuals | `GAP-003` | ADR-0043, which deferred the measurement and said so |
| A mirror and its `ai/` data row diverge | 36 drift-test classes | ADR-0017 — the mirror strategy itself, not the single row |

**The pattern worth noticing.** Six of the eight triggers are *questions awaiting an
answer* rather than conditions awaiting an event. That is the honest shape of a solo
project: the decisions that will change are the ones nobody has had to decide yet.

---

## 8. What writing this blueprint found

Eight findings came out of reading the code against its own documentation. They are listed
here because a register that only inherits risks from a plan is a register that has not
been checked against reality. Each is recorded in full in
[`docs/architecture-and-gap-report.md`](../architecture-and-gap-report.md).

| Finding | Where it landed |
|---|---|
| 19 files exceed the project's own 500-line rule, led by `Daos.kt` at 4,723 lines and `Entities.kt` at 2,666 | `RISK-013`, `TASK-021` |
| A deleted transaction can leave an orphaned encrypted blob behind | `RISK-009`, `TASK-004` |
| Two Definition-of-Done items are agent-followed, not build-enforced, and the repository now says so plainly | `RISK-014`, `OQ-004` |
| The SRS has not been amended for 14 recorded deviations; each has an ADR, but §28's own rule asks for both | The gap report §4, `GAP-002` |
| `docs/traceability.csv`, promised by SRS §28, does not exist | `GAP-002`, `OQ-008`, and [10](10-traceability-matrix.md) stands in for it |
| `FR-TXN-012` is cited nowhere but a formatting example, and was nearly carried here as a requirement | `ASM-004` — recorded as an assumption rather than a requirement |
| The repository said "82 ADRs" in several places, read off the highest id rather than counted. There are **80**: 0031 and 0032 were never written, and nothing references them | Corrected in this blueprint and in the gap report; the digest in [05 §10](05-application-architecture.md#10-architecture-decisions) now counts the files |
| The repository said "29 drift tests", the figure ADR-0061 recorded on 2026-10-01. There are now **36 classes and 252 cases** | Corrected in [05](05-application-architecture.md), [07](07-test-strategy-and-cases.md) and here; the ADR keeps its historical figure |

Four of the eight were defects in the documentation rather than in the code, which is
the result a documentation pass should expect to produce — and two of those four were
**counts anybody could have checked**, which is the more uncomfortable kind. The other
four are in the code, and three of them now have a task.
