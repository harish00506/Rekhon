---
title: "AI Personal CFO (Rekhon) — Master Blueprint"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner and sole maintainer
readiness: READY WITH RISKS     # copied verbatim from 11-completeness-checklist.md
purpose: The one page that explains the whole project and links to every detailed document.
---

# AI Personal CFO (Rekhon) — Master Blueprint

> Summaries only. Every detail lives in a linked document, and a fact lives in exactly
> one place.
>
> **What this blueprint is.** An as-built specification of a product that already exists,
> written from the project's own sources — the SRS, 80 ADRs, `README.md`, `CLAUDE.md` and
> the shipped code at `v0.13.10` — rather than from an interview. Where the SRS and the
> code disagree, the code plus its ADR is recorded as the current truth and the
> disagreement is named (`ASM-002`).

---

## 1. In one paragraph

An Android app that acts as a full-time CFO for one person or household in India, and
runs **entirely on the phone**. It records money in three taps, reads receipts and
(with explicit permission) bank alerts on-device, classifies every rupee, and then does
the work a ledger does not: forecasts the next 90 days and names the days the money runs
short, sizes an emergency fund from real essential spend, computes what a goal needs each
month, splits an EMI to the paise, measures a holding's money-weighted return, decides
where the next surplus rupee should go, and answers "can I afford this?" with the
gate-by-gate trace that produced the verdict. Thirty deterministic engines compute every
figure; a language model may only put those figures into sentences, and a guardrail
refuses any sentence containing a number the engines did not produce. There is no account,
no sign-up and no server holding user data: the database is SQLCipher-encrypted under a
key in the Android Keystore, consent is per-feature and revocable, and the source is
public so the privacy claim can be checked rather than believed.

## 2. Problem and users

- **Problem.** Money is managed reactively: the month-end balance is a surprise, the
  picture is fragmented across SMS, UPI, cards, receipts, gold and cash, advice is
  expensive or conflicted, and users will not hand bank credentials to a server.
  Detail: [01 §1](01-project-overview-and-scope.md#1-problem-statement).
- **Users.** One person, on one device — the four SRS personas, from a first-salary
  professional to a cash-heavy shop owner — plus an optional household member or business
  book as a second profile. `STK-001`…`STK-007` in
  [01 §3](01-project-overview-and-scope.md#3-stakeholders).
- **Today's workaround and its cost.** Mental arithmetic and the bank's SMS balance; a
  spreadsheet reconciled monthly; a ledger app that records but cannot answer a question.

## 3. Success measures

| ID | Goal | Measure | Target |
|---|---|---|---|
| GOAL-001 | Be the single source of financial truth | Share of monthly spend captured | ≥ 90% of spend for ≥ 80% of active users by month 3 |
| GOAL-002 | Deliver advice users act on | Recommendations followed or marked helpful | ≥ 40% |
| GOAL-003 | Form a habit | Day-30 retention; sessions per week | ≥ 35%; median ≥ 4 |
| GOAL-004 | Earn trust through transparency | Trust score; data complaints | ≥ 4.5; < 1% |
| GOAL-005 | Sustain the product after v1 | Freemium conversion | **No target yet — `OQ-006`** |
| GOAL-006 | Keep support cost low | Self-serve resolution | ≥ 90% |
| GOAL-007 | Make the privacy claim checkable | Source published under an inspectable licence | AGPL-3.0 with a linking exception |

Detail, with the SRS mapping: [01 §2](01-project-overview-and-scope.md#2-business-goals).

## 4. Scope

**In.** Capture (manual, OCR, opt-in SMS, import, recurring) · eleven account types and
daily net worth · categorisation by merchant, by nature and by stream · budgets with
pace, projection and alerts · goals, an emergency fund and an eight-stage surplus
waterfall · cards, loans, holdings with XIRR, allocation and concentration · vehicles and
appliances with service prediction · a 90-day forecast with crunch days · a health score,
a ranked insight feed and a notification policy · a purchase advisor with a kept trace ·
simulators, tax, insurance and market signals · a chat assistant behind a numeric
guardrail · app lock, privacy blur, consents, export/import, E2EE backup,
crypto-shredding erase, a widget, four languages, household and business profiles.

**Out.** Moving money (`P-07`) · bank aggregation by credentials (`P-01`) · Account
Aggregator (designed, unbuilt — `OQ-001`) · regulated investment advice (not
SEBI-registered) · a cloud service holding plaintext data · social features, ads or data
resale · iOS (blocked on `Money` — `OQ-002`) · tax filing, insurance sales, loan
origination · children's data. Reasons for each:
[01 §6](01-project-overview-and-scope.md#6-scope--out-and-why).

## 5. Architecture in three sentences

A single Android APK holds 60 Gradle modules whose dependencies run one way —
`feature → domain → data/core` — with every engine in pure Kotlin and no Android imports,
so each is testable without a device. Inside it the AI is a six-layer pipeline
(`data → analytics → rules → predictions → decisions → language`) in which determinism
increases downward and fluency upward: nothing above the decision layer may produce a
figure, and nothing below the language layer may produce a sentence. There is no
server-side runtime in the product's path at all — the one specified network endpoint
ships with a blank base URL — which is `P-01` and `P-04` expressed as an architectural
property rather than an intention.

Detail: [05 Architecture](05-application-architecture.md).

## 6. Data store, and why

**Room over SQLCipher (AES-256) in WAL mode, with the key wrapped in the Android
Keystore (StrongBox where available).** The figures the app computes are relational
aggregates — a derived balance, category spend, a forecast window — so a document store
was rejected; and the storage must be unreadable to anyone holding the device, so plain
SQLite was rejected. Room was preferred over Realm and ObjectBox because its migration
story is explicit and testable, which the "destructive migrations are forbidden" rule
depends on. Forty tables, 435 columns, schema version 33, 32 non-destructive migrations,
each with a test against a real pre-change fixture.

Detail: [04 §13](04-data-dictionary-and-database-design.md#13-the-engine-choice).

## 7. Delivery shape

Six SRS phases, delivered as thirteen epics and 89 issues, each closed against an
eight-item Definition of Done. `MS-001`…`MS-005` are delivered; `MS-006` is partly
delivered (five of seven expansion features); `MS-007` — public-beta readiness — has not
started. 25 tasks are open, each tied to the gap or question that opened it, and the
critical path to a public beta is two of them: Play submission for `READ_SMS`, and a
performance benchmark.

Detail: [08 Delivery](08-development-and-delivery-plan.md).

## 8. Top five risks

| RISK | Risk | Exposure | Mitigation in one line |
|---|---|---|---|
| RISK-001 | One maintainer — no second reviewer, no succession | 25 | Mechanical enforcement instead of human review, and a public source tree |
| RISK-003 | The device is the only copy of the data | 15 | E2EE backup, a restore drilled on real hardware before every release, and a UI that states irrecoverability in advance |
| RISK-002 | `READ_SMS` may be refused at Play submission | 12 | Gated behind an explicit consent, argued in an ADR, and nothing depends on it |
| RISK-008 | Three performance targets that nothing measures | 12 | Architecturally sound and architecturally tested — but unmeasured, and recorded as such |
| RISK-010 | Knowledge bases go stale — tax changes every Budget | 12 | Versioned data rows, cited by id and version; an engine states what it could not estimate |

Full register, with `RISK-001`…`RISK-015`:
[09 §1](09-risks-decisions-and-open-questions.md#1-risks).

## 9. Readiness verdict

**READY WITH RISKS** — copied verbatim from
[11 Completeness Checklist](11-completeness-checklist.md).

Thirteen checks `PASS`, five `PARTIAL`, none `FAIL`. **0 blocking open questions** and
**0 Critical gaps** of 19. Two gaps are High: the specified backend is not built
(`GAP-001`) and three performance targets are unmeasured (`GAP-004`). The verdict is not
`READY` because test traceability is `PARTIAL` — two requirements have no test and four
non-functional targets have no measurement, and each is listed rather than omitted.

The nine questions that must be answered first are in
[11 §Answer these](11-completeness-checklist.md#answer-these-before-readiness-can-be-approved).

## 10. Counts

Computed from the detailed documents, not typed.

| Family | Count | Declared in |
|---|---|---|
| Business goals `GOAL` | 7 | [01](01-project-overview-and-scope.md) |
| Stakeholders `STK` | 7 | [01](01-project-overview-and-scope.md) |
| Constraints `CON` | 14 | [01](01-project-overview-and-scope.md) |
| Functional requirements `FR` | 95 | [02](02-requirements-and-acceptance-criteria.md) |
| Non-functional requirements `NFR` | 20 | [02](02-requirements-and-acceptance-criteria.md) |
| Business rules `BR` | 28 | [02](02-requirements-and-acceptance-criteria.md) |
| Validation rules `VAL` | 22 | [02](02-requirements-and-acceptance-criteria.md) |
| Acceptance criteria `AC` | 115 | [02](02-requirements-and-acceptance-criteria.md) |
| Business flows `FLOW` | 10 | [03](03-business-flows-and-use-cases.md) |
| Use cases `UC` | 55 (117 alternate · 107 exception · 100 failure paths) | [03](03-business-flows-and-use-cases.md) |
| Data entities `ENT` | 40 (435 columns) | [04](04-data-dictionary-and-database-design.md) |
| Components `CMP` | 60 | [05](05-application-architecture.md) |
| Integrations `INT` | 11 | [05](05-application-architecture.md) |
| API operations `API` | 12 (1 implemented client-side) | [06](06-api-specification.md) |
| Test cases `TC` | 124 | [07](07-test-strategy-and-cases.md) |
| Milestones `MS` | 7 | [08](08-development-and-delivery-plan.md) |
| Epics `EPIC` | 13 | [08](08-development-and-delivery-plan.md) |
| User stories `US` | 89 | [08](08-development-and-delivery-plan.md) |
| Open tasks `TASK` | 25 | [08](08-development-and-delivery-plan.md) |
| Risks `RISK` | 15 | [09](09-risks-decisions-and-open-questions.md) |
| Assumptions `ASM` | 12 | [09](09-risks-decisions-and-open-questions.md) |
| Dependencies `DEP` | 13 | [09](09-risks-decisions-and-open-questions.md) |
| Open questions `OQ` | 8 (**0 blocking**) | [09](09-risks-decisions-and-open-questions.md) |
| Traceability gaps `GAP` | 19 (**0 Critical**, 1 closed) | [10](10-traceability-matrix.md) |
| Decision records digested | 33 in full, 80 indexed — **generated from `docs/adr/`** | [05 §10](05-application-architecture.md#10-architecture-decisions) |

**From the code, for comparison:** 60 Gradle modules · 885 Kotlin files · 40 Room
entities at schema version 33 · 34 DAOs · 32 migrations · 30 engines · 13 feature modules
with 25 screens · 21 typed routes · 9 background workers · 6 custom lint detectors ·
80 ADRs · 3,986 tests in 386 test classes · 115 committed screenshot renders.

**One of those counts was wrong until this blueprint checked it.** The repository had
said "82 ADRs" in several places, read off the highest id rather than counted: the
numbers 0031 and 0032 were never written, and nothing references them. There are 80
records, and `ADR-0082` is the newest.

## 11. Document index

| Doc | Covers | Status |
|---|---|---|
| [01 — Project Overview and Scope](01-project-overview-and-scope.md) | The problem and its cost, the goals, the stakeholders, the system context, what is in and out with a reason each, the constraints, and the glossary | Complete |
| [02 — Requirements and Acceptance Criteria](02-requirements-and-acceptance-criteria.md) | 95 `FR` and 20 `NFR` with their SRS ids and **as-built status**, 28 `BR`, 22 `VAL`, 115 `AC` | Complete |
| [03 — Business Flows and Use Cases](03-business-flows-and-use-cases.md) | 10 flows as step tables with the actor, the system and the ids per step; 55 use cases, each with pre- and postconditions, the entities it touches, and alternate, exception and failure paths as tables — 324 paths in all | Complete |
| [04 — Data Dictionary and Database Design](04-data-dictionary-and-database-design.md) | 40 entities and 435 columns generated from the schema, relationships, keys, indexes, transactions, retention, migrations, and the 35 SRS tables that do not exist | Complete |
| [05 — Application Architecture](05-application-architecture.md) | The style and why, the AI pipeline's six layers, 60 components, where each rule is **enforced**, 11 integrations, security, deployment, observability, reliability, and §10's decision digest — 33 records in full plus all 80 indexed, generated from `docs/adr/` | Complete |
| [06 — API Specification](06-api-specification.md) | The client-side HTTP contract: 12 operations, each with its request table, response body, field semantics, status codes and the client's behaviour on every failure; the error envelope, caching, idempotency, versioning, an OpenAPI skeleton — and what ships instead | **Specification complete, backend not built (`GAP-001`)** |
| [07 — Test Strategy and Cases](07-test-strategy-and-cases.md) | Twelve test levels, the one command that runs them, and 124 test cases naming the real test classes | Complete, with 5 requirements untested and listed |
| [08 — Development and Delivery Plan](08-development-and-delivery-plan.md) | 7 milestones, 13 epics, 89 stories, 25 open tasks, the critical path, the Definition of Done, CI, release and rollback, the 32 schema migrations and what guards them, and what the plan deliberately does not say | Complete |
| [09 — Risks, Decisions, Assumptions and Open Questions](09-risks-decisions-and-open-questions.md) | 15 risks with exposure, how the register sorts and which three decide the verdict, what would reopen each decision, 12 assumptions with their cost if wrong, 13 dependencies, 8 open questions, and the eight findings writing this blueprint produced | Complete |
| [10 — Traceability Matrix](10-traceability-matrix.md) | The ID graph forward and backward, the two ID conventions and why both exist, coverage computed, SRS coverage, and 19 named gaps of which one is now closed | Complete |
| [11 — Completeness Checklist](11-completeness-checklist.md) | 18 checks with evidence by ID, the verdict, and the nine questions that gate `READY` | Complete |

**Five figures** are embedded in the documents and in the PDF: the system context
(01 §4), capture-to-insight and the insight lifecycle (03), the schema's spine (04 §2),
and the module graph with the AI pipeline (05 §1.1). Each is generated from the `.dot`
source beside it, never hand-drawn.

**Alongside this set.** [`../architecture-and-gap-report.md`](../architecture-and-gap-report.md)
compares the SRS against what was built, including findings against the project's own
rules. [`../blueprint-summary.md`](../blueprint-summary.md) is the short edition.
The diagrams are in [`diagrams/`](diagrams/), and
`python3 scripts/build_blueprint_pdf.py` renders the whole set as one PDF.

**Upstream sources this blueprint is written from.**
[`../init/AI_Personal_CFO_SRS_v1.7.pdf`](../init/AI_Personal_CFO_SRS_v1.7.pdf) (the
binding blueprint) · [`../../CLAUDE.md`](../../CLAUDE.md) (the binding rules) ·
[`../adr/`](../adr/) (80 decisions) · [`../../DECISIONS.md`](../../DECISIONS.md) (the
index) · [`../../FLOW.md`](../../FLOW.md) (traced call paths) ·
[`../issues/`](../issues/) (89 work items) · [`../../CHANGELOG.md`](../../CHANGELOG.md)
(what shipped when).
