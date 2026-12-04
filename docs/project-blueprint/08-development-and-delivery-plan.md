---
title: "08 — Development and Delivery Plan"
status: Draft — Epics 1–13 delivered; the remaining work is in §5
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: How the work was broken down, what has shipped, what is left, and how a release is cut.
---

# 08 — Development and Delivery Plan

[← Master Blueprint](00-master-blueprint.md) ·
Related: [02 Requirements](02-requirements-and-acceptance-criteria.md) ·
[07 Tests](07-test-strategy-and-cases.md) ·
[09 Risks & Open Questions](09-risks-decisions-and-open-questions.md)

> **This is a retrospective plan as much as a forward one.** The product is at
> `v0.13.10` with Epics 1–13 delivered, so the epics and stories below are read off
> `docs/issues/` (84 issue files, each with a tracker) and `CHANGELOG.md` rather than
> estimated in advance. The forward-looking half is §5: the 25 tasks that are actually
> open, each tied to the gap or question that opened it.

---

## 1. Delivery approach

| Aspect | How it works here |
|---|---|
| Shape | One epic at a time, one issue at a time, each issue closed only against the Definition of Done |
| Branching | GitFlow-lite: `feature/<id-dashes>-<slug>` → `dev` → `stage` → `main`. `main` and `stage` are protected |
| Commits | Conventional commits, and **every commit references its requirement id**. A plausible-looking id that does not exist is the failure mode this rule has to survive, which is why the ids in [02](02-requirements-and-acceptance-criteria.md) map to the SRS's |
| Issue documents | Every issue has a specification file **and** a tracker file in `docs/issues/`, checked by `scripts/check_issue_docs.py` |
| Decisions | A deviation from the SRS needs an ADR; a dependency change needs a `DECISIONS.md` row naming what it was chosen over; a changed call path needs `FLOW.md` updated in the same commit |
| Sessions | One file per working session in `docs/sessions/`, holding the reasoning that the index files only point at |
| Feature flags | Incomplete work ships behind a constant — household mode is off this way today (ADR-0069) |

---

## 2. Milestones

The SRS's six phases (§26), with what actually closed each one.

| MS | Phase | Scope | Exit criteria | Status |
|---|---|---|---|---|
| MS-001 | Phase 0 — Foundation | The module graph, `Money`, the injected `Clock`, `Result`, custom lint, the encrypted database, the migration harness, the design system, DataStore, the app shell | Add-transaction in three taps; an airplane-mode pass; the migration harness live | **Delivered** — EPIC-001, EPIC-002 |
| MS-002 | Phase 1 — Core finance | Categories, auto-categorisation, recurring detection, budgets and alerts, dashboard v1, search and filters, export/import, the widget | Classification clears its floor; budget alerts fire once per band; the export round-trips | **Delivered** — EPIC-003, EPIC-004, EPIC-005 |
| MS-003 | Phase 2 — Wealth and goals | All account types, loans and amortisation, investments and XIRR, valuation, goals, net-worth snapshots, E2EE backup | Net worth correct against fixtures; goal maths frozen in golden tests; restore on a fresh device | **Delivered** — EPIC-006, EPIC-007, EPIC-008 |
| MS-004 | Phase 3 — AI core | Stream and nature classification, forecasting and crunch alerts, seasonality, the emergency-fund coach, the health score, the orchestrator, notification policy, the guardrail | Forecast runs; OCR total ≥ 95%; the health score is explainable | **Delivered** — EPIC-009. One exit criterion is **not** met: forecast MAPE is not tracked (`GAP-003`) |
| MS-005 | Phase 4 — Advisor | The purchase advisor, simulators, vehicle prediction, investment intelligence, the chat assistant on an on-device model, four languages | Verdict traces stored; the chat guardrail eval green; localisation proved | **Delivered** — EPIC-010, EPIC-011, EPIC-012 |
| MS-006 | Phase 5 — Expansion | Household mode, appliances, the protection suite, the tax engine, business mode, Account Aggregator, iOS through KMP | Per-feature addenda | **Partly delivered** — EPIC-013. Five of seven shipped; AA is designed and unbuilt (`OQ-001`), iOS is blocked (`OQ-002`) |
| MS-007 | Public beta readiness | The open items in §5 that gate a public release: the proxy decision, the performance benchmark, Play submission for `READ_SMS`, crash reporting | A measured NFR-001…003; a Play submission decision on `READ_SMS`; `GAP-001` either closed or formally descoped | **Not started** |

---

## 3. Epics

| EPIC | Name | Issues | Requirements | Status |
|---|---|---|---|---|
| EPIC-001 | Foundations — the graph, the money, the clock, the gates | 1.1–1.10 | BR-001…BR-004, NFR-012…NFR-014, FR-085 | Delivered |
| EPIC-002 | Onboarding, the app lock, accounts, net worth | 2.1–2.9 | FR-001…FR-005, FR-039…FR-045, FR-084 | Delivered |
| EPIC-003 | Transactions and capture | 3.1–3.9 | FR-013…FR-028 | Delivered |
| EPIC-004 | Categorisation and budgets | 4.1–4.7 | FR-029…FR-033, FR-060…FR-062 | Delivered |
| EPIC-005 | The dashboard, privacy, export, the widget | 5.1–5.5 | FR-006…FR-012, FR-057, FR-083 | Delivered |
| EPIC-006 | Wealth — cards, loans, investments, valuation | 6.1–6.7 | FR-040…FR-043, FR-046, FR-047, FR-066 | Delivered, except 6.7 (the backend proxy) — `GAP-001` |
| EPIC-007 | Goals, the emergency fund, the waterfall | 7.1–7.5 | FR-034…FR-038, FR-065, FR-072, FR-079 | Delivered |
| EPIC-008 | Backup, restore, and the drill | 8.1–8.3 | FR-087, FR-088, NFR-017 | Delivered |
| EPIC-009 | The AI core | 9.1–9.7 | FR-061…FR-064, FR-071, FR-074…FR-076 | Delivered |
| EPIC-010 | The advisor, the simulators, chat, languages | 10.1–10.8 | FR-053, FR-054, FR-067…FR-070, FR-077, FR-078, FR-080, FR-090 | Delivered |
| EPIC-011 | Privacy and security hardening | 11.1–11.7 | FR-058, FR-059, FR-085, FR-086, FR-089, NFR-015, NFR-016 | Delivered |
| EPIC-012 | Release quality — harnesses, evals, renders, the train | 12.1–12.5 | NFR-009, NFR-013, NFR-019, NFR-020 | Delivered |
| EPIC-013 | Expansion — household, appliances, protection, tax, business, AA, iOS | 13.1–13.7 | FR-068, FR-081, FR-082, FR-091, FR-092, FR-093 | Partly delivered |

---

## 4. User stories

One per issue file, in issue order. The **AC** column points at the acceptance criteria
in [02 §5](02-requirements-and-acceptance-criteria.md).

| US | Issue | Epic | Story | AC |
|---|---|---|---|---|
| US-001 | 1.1 | EPIC-001 | As the maintainer, I want the §21.2 module graph buildable with a version catalog and CI, so that the dependency direction is a fact rather than an intention | AC-109 |
| US-002 | 1.2 | EPIC-001 | As the maintainer, I want `Money` as `Long` paise with `HALF_EVEN` and exact splits, so that no amount can ever drift | AC-016, AC-107 |
| US-003 | 1.3 | EPIC-001 | As the maintainer, I want an injected `Clock` and `DispatcherProvider`, so that calendar logic is testable and no engine reads a wall clock | AC-114 |
| US-004 | 1.4 | EPIC-001 | As the maintainer, I want `Result<T, AppError>`, so that no exception crosses a layer boundary | AC-009 |
| US-005 | 1.5 | EPIC-001 | As the maintainer, I want custom lint for money, `GlobalScope`, the clock and strings, so that the binding rules fail a build | AC-101, AC-106, AC-107, AC-113 |
| US-006 | 1.6 | EPIC-001 | As the user, I want my data in an encrypted database whose key lives in the Keystore, so that losing the phone does not lose the data | AC-085 |
| US-007 | 1.7 | EPIC-001 | As the maintainer, I want a migration-test harness, so that a schema change cannot silently lose a row | AC-102 |
| US-008 | 1.8 | EPIC-001 | As the user, I want one coherent design system with theme tokens and charts, so that every screen reads the same way | AC-105 |
| US-009 | 1.9 | EPIC-001 | As the user, I want settings and consents in Proto DataStore, so that a consent is a record rather than a boolean | AC-059 |
| US-010 | 1.10 | EPIC-001 | As the user, I want one app shell with typed navigation, so that every figure can route to its explanation | AC-007 |
| US-011 | 2.1 | EPIC-002 | As a new user, I want a four-step onboarding, so that the app is usable within minutes | AC-001, AC-003 |
| US-012 | 2.2 | EPIC-002 | As the user, I want a biometric and PIN app lock, so that an unlocked phone is not an open ledger | AC-084 |
| US-013 | 2.3 | EPIC-002 | As a new user, I want quick setup to seed my plan from three numbers, so that I do not start at an empty screen | AC-002 |
| US-014 | 2.4 | EPIC-002 | As a prospective user, I want a demo mode, so that I can see the app work before trusting it with my money | AC-004 |
| US-015 | 2.5 | EPIC-002 | As the user, I want all eleven account types, so that my whole balance sheet fits | AC-039 |
| US-016 | 2.6 | EPIC-002 | As the user, I want net worth as assets minus liabilities, snapshotted daily, so that I can see the trend | AC-043 |
| US-017 | 2.7 | EPIC-002 | As the user, I want to reconcile an account against reality, so that a difference is recorded rather than hidden | AC-044 |
| US-018 | 2.8 | EPIC-002 | As the user, I want the lock not to crash when I disable it mid-unlock, so that a security control is not a liability | AC-084 |
| US-019 | 2.9 | EPIC-002 | As the maintainer, I want repository errors to stay inside `Result`, so that a failed read renders an error state rather than a crash | AC-009 |
| US-020 | 3.1 | EPIC-003 | As the user, I want to add a transaction in three taps, so that recording is not a chore I abandon | AC-014 |
| US-021 | 3.2 | EPIC-003 | As the user, I want a transfer to be one record, so that two accounts cannot drift apart | AC-015 |
| US-022 | 3.3 | EPIC-003 | As the user, I want to split a bill across categories, so that one payment can be two kinds of spending | AC-016 |
| US-023 | 3.4 | EPIC-003 | As the user, I want to date something in the future, so that a known bill is in the forecast without being in this month's spend | AC-022 |
| US-024 | 3.5 | EPIC-003 | As the user, I want to see where each entry came from, so that I can trust an automated one | AC-021 |
| US-025 | 3.6 | EPIC-003 | As the user, I want search, filters and bulk edit, so that a year of history stays usable | AC-019, AC-020 |
| US-026 | 3.7 | EPIC-003 | As the user, I want recurring series proposed, so that I confirm rather than retype | AC-018 |
| US-027 | 3.8 | EPIC-003 | As the user, I want a receipt read by the phone, so that a paper bill becomes an entry without typing | AC-023, AC-025, AC-026 |
| US-028 | 3.9 | EPIC-003 | As the user, I want bank alerts parsed on-device, with my explicit permission, so that UPI spending is captured without a server | AC-024, AC-059 |
| US-029 | 4.1 | EPIC-004 | As the user, I want to edit my category taxonomy and merchant rules, so that the app learns my vocabulary | AC-017 |
| US-030 | 4.2 | EPIC-004 | As the user, I want transactions categorised automatically, so that "where did it go" has an answer I did not have to type | AC-060 |
| US-031 | 4.3 | EPIC-004 | As the user, I want each rupee labelled need, want, investment, asset or liability, so that the answer is better than a pie chart | AC-062 |
| US-032 | 4.4 | EPIC-004 | As the user, I want budgets with suggestions, so that the first budget is not a blank form | AC-029, AC-030 |
| US-033 | 4.5 | EPIC-004 | As the user, I want alerts at 80% and 100%, once each, so that I am warned without being nagged | AC-032 |
| US-034 | 4.6 | EPIC-004 | As the user, I want a monthly review, so that a closed month teaches the next one | AC-033 |
| US-035 | 4.7 | EPIC-004 | As the maintainer, I want the budget repository free of unchecked casts, so that an engine change cannot crash a screen | AC-009 |
| US-036 | 5.1 | EPIC-005 | As the user, I want one dashboard answering how I am doing, what I can spend and what needs attention | AC-006 |
| US-037 | 5.2 | EPIC-005 | As the user, I want a Safe-to-Spend figure with every withheld line shown, so that I can check it | AC-083 |
| US-038 | 5.3 | EPIC-005 | As the user, I want one tap to hide every amount, so that the app is usable in public | AC-008 |
| US-039 | 5.4 | EPIC-005 | As the user, I want a complete export that imports back losslessly, so that my data is actually mine | AC-057 |
| US-040 | 5.5 | EPIC-005 | As the user, I want a home-screen widget, so that the one figure I check daily needs no app launch | AC-011 |
| US-041 | 6.1 | EPIC-006 | As the user, I want my card's real cycle, utilisation and due date, so that I stop guessing the statement | AC-040 |
| US-042 | 6.2 | EPIC-006 | As the user, I want my EMI split into principal and interest, so that I can see what the loan actually costs | AC-041 |
| US-043 | 6.3 | EPIC-006 | As the user, I want holdings with dated lots and XIRR, so that my return is not understated by a cost-to-value ratio | AC-046 |
| US-044 | 6.4 | EPIC-006 | As the user, I want allocation and concentration against a published rulebook, so that a warning cites a rule rather than an opinion | AC-047 |
| US-045 | 6.5 | EPIC-006 | As the user, I want gold and crypto valued from market data when I allow it, so that net worth is current | AC-042 |
| US-046 | 6.6 | EPIC-006 | As the user, I want a net-worth history that survives a back-dated entry, so that the chart is not a lie | AC-043 |
| US-047 | 6.7 | EPIC-006 | As the maintainer, I want the §22 market proxy, so that prices come from one pinned host rather than from an exchange directly | AC-073 |
| US-048 | 7.1 | EPIC-007 | As the user, I want a goal's required monthly contribution, so that a target becomes a plan | AC-035 |
| US-049 | 7.2 | EPIC-007 | As the user, I want an emergency-fund target and runway, so that "am I safe" has a number | AC-065 |
| US-050 | 7.3 | EPIC-007 | As the user, I want to know when my goals do not fit, so that I choose rather than silently fail | AC-036, AC-038 |
| US-051 | 7.4 | EPIC-007 | As the user, I want progress evidenced by real transactions, so that it is not self-reported | AC-037 |
| US-052 | 7.5 | EPIC-007 | As the user, I want the next rupee's destination decided in one order, so that priorities are not re-argued monthly | AC-079 |
| US-053 | 8.1 | EPIC-008 | As the user, I want an end-to-end-encrypted backup, so that losing the phone does not lose the ledger | AC-087 |
| US-054 | 8.2 | EPIC-008 | As the user, I want restore to work on a fresh device, so that the backup is worth having | AC-087 |
| US-055 | 8.3 | EPIC-008 | As the maintainer, I want a restore drill gating every release, so that "it restores" is tested rather than believed | AC-088, AC-112 |
| US-056 | 9.1 | EPIC-009 | As the user, I want to know which spending is fixed and which is discretionary, so that advice fits my actual obligations | AC-061 |
| US-057 | 9.2 | EPIC-009 | As the user, I want a 90-day forecast with crunch days named, so that a shortfall is a warning rather than a surprise | AC-063 |
| US-058 | 9.3 | EPIC-009 | As the user, I want seasonality from my own history, so that a festival month is not read as overspending | AC-064 |
| US-059 | 9.4 | EPIC-009 | As the user, I want one score with its contributions and strongest lever, so that "am I doing well" is actionable | AC-071 |
| US-060 | 9.5 | EPIC-009 | As the user, I want one ranked feed rather than many engines shouting, so that attention goes to what matters | AC-075 |
| US-061 | 9.6 | EPIC-009 | As the user, I want a policy deciding what may interrupt me, so that I do not mute the app | AC-074 |
| US-062 | 9.7 | EPIC-009 | As the user, I want a guarantee that no figure reaches me unverified, so that I can trust what I read | AC-076 |
| US-063 | 10.1 | EPIC-010 | As the user, I want a purchase verdict with its whole trace, so that "not now" is checkable | AC-053 |
| US-064 | 10.2 | EPIC-010 | As the user, I want a buy list that interviews me, so that wanting something is separated from buying it | AC-070 |
| US-065 | 10.3 | EPIC-010 | As the user, I want prepay-versus-invest and debt-order simulators, so that a big decision is arithmetic rather than a feeling | AC-080 |
| US-066 | 10.4 | EPIC-010 | As the user, I want my vehicle's next service predicted from my own usage, so that a bill is not a surprise | AC-067 |
| US-067 | 10.5 | EPIC-010 | As the user, I want to ask about my money in words, so that I do not have to know which screen holds the answer | AC-077 |
| US-068 | 10.6 | EPIC-010 | As the maintainer, I want the guardrail measured against a frozen set, so that its promise is evidenced | AC-076 |
| US-069 | 10.7 | EPIC-010 | As the user, I want to know whether today is unusual, with a measured hit rate, so that a signal is not a claim | AC-078 |
| US-070 | 10.8 | EPIC-010 | As the user, I want the app in my language, so that money advice is not in a second language | AC-090 |
| US-071 | 11.1 | EPIC-011 | As the user, I want the database key in the strongest place the phone has, so that extracted storage is worthless | AC-085 |
| US-072 | 11.2 | EPIC-011 | As the user, I want screenshots blocked on every screen, so that another app cannot read my balance | AC-086 |
| US-073 | 11.3 | EPIC-011 | As the user, I want a consents dashboard with one-tap revoke, so that permission is mine to withdraw | AC-059 |
| US-074 | 11.4 | EPIC-011 | As the user, I want erase to destroy the key first, so that deletion is real rather than a filesystem gesture | AC-058 |
| US-075 | 11.5 | EPIC-011 | As the user, I want my DPDP rights served locally, so that exercising them needs nobody's cooperation | AC-057, AC-058 |
| US-076 | 11.6 | EPIC-011 | As the maintainer, I want dependencies scanned and the release minified, so that a known vulnerability does not ship | AC-110, AC-111 |
| US-077 | 11.7 | EPIC-011 | As the maintainer, I want hand-rolled crypto to fail the build, so that SEC-003 is enforced rather than remembered | AC-111 |
| US-078 | 12.1 | EPIC-012 | As the maintainer, I want a golden-file and property harness, so that an engine's answer cannot change unnoticed | AC-114 |
| US-079 | 12.2 | EPIC-012 | As the maintainer, I want frozen AI evaluation datasets with floors, so that accuracy is measured rather than asserted | AC-060 |
| US-080 | 12.3 | EPIC-012 | As the maintainer, I want every screen under a screenshot test, so that a UI regression is a red build | AC-115 |
| US-081 | 12.4 | EPIC-012 | As the maintainer, I want an airplane-mode end-to-end smoke on a device, so that "works offline" is proven | AC-104 |
| US-082 | 12.5 | EPIC-012 | As the maintainer, I want the release train checked, so that version, code and changelog cannot drift | AC-100 |
| US-083 | 13.1 | EPIC-013 | As a household, we want one app for two people without a shared diary, so that aggregation does not mean exposure | AC-091 |
| US-084 | 13.2 | EPIC-013 | As the user, I want appliances treated like vehicles, so that a service and a running cost are visible | AC-068 |
| US-085 | 13.3 | EPIC-013 | As the user, I want my cover gaps named, so that under-insurance is visible before it matters | AC-082 |
| US-086 | 13.4 | EPIC-013 | As the user, I want both tax regimes compared honestly, so that I can see what the estimate left out | AC-081 |
| US-087 | 13.5 | EPIC-013 | As a freelancer, I want a separate business book, so that business and personal do not mix | AC-092 |
| US-088 | 13.6 | EPIC-013 | As the user, I want Account Aggregator import, so that capture stops depending on SMS | AC-021 |
| US-089 | 13.7 | EPIC-013 | As the maintainer, I want the engines portable to iOS, so that the product is not Android-only forever | AC-107 |

---

## 5. Open tasks

Every row is tied to the gap, risk or question that opened it. **An unestimated task is
fine; an unestimated task with no stated reason is not** — so the estimate column either
holds a size or says why it cannot.

| TASK | Title | Epic | Covers | Depends on | Estimate | Opened by |
|---|---|---|---|---|---|---|
| TASK-001 | Decide the market-data proxy: build it, or formally descope it | EPIC-006 | FR-042, FR-073, API-001 | A hosting decision and a certificate-pinning story | **Unestimated** — the size depends entirely on the hosting decision, which is `OQ-003` | `GAP-001` |
| TASK-002 | Account Aggregator integration | EPIC-013 | FR-093, AC-021 | TASK-001's host, AA sandbox access | **Unestimated** — gated on an external onboarding process nobody has started | `OQ-001` |
| TASK-003 | Unblock the KMP port: make `Money` portable | EPIC-013 | NFR-012, AC-107 | A decision on whether exactness or portability yields | **Unestimated** — this is a design question, not a task | `OQ-002` |
| TASK-004 | Delete orphaned receipt blobs | EPIC-003 | FR-027, AC-027 | — | Small — a sweep plus a test | `RISK-009` |
| TASK-005 | A performance benchmark harness for NFR-001…003 | EPIC-012 | NFR-001, NFR-002, NFR-003 | A reference device or a macrobenchmark setup | Medium | `GAP-004` |
| TASK-006 | Forecast accuracy tracking (MAPE against actuals) | EPIC-009 | FR-063, AC-063 | A month of actuals per user; a storage shape | Medium | `GAP-003` |
| TASK-007 | The fuel log, and the mileage-anomaly insight on top of it | EPIC-010 | FR-048, FR-049, FR-050 | — | Medium — one table, one screen, one engine rule | `GAP-009` |
| TASK-008 | The seven-day trash compactor | EPIC-003 | FR-020, AC-020 | — | Small | `GAP-006` |
| TASK-009 | Budget rollover of the unused amount | EPIC-004 | FR-029, AC-029 | — | Small | `GAP-008` |
| TASK-010 | CSV export beside the JSON archive | EPIC-005 | FR-057, AC-057 | — | Small | `GAP-011` |
| TASK-011 | A recurring-rules manager screen | EPIC-003 | FR-056, AC-056 | — | Small | `GAP-010` |
| TASK-012 | "Apply to similar past transactions" after a correction | EPIC-004 | FR-017, AC-017 | — | Medium — the matching rule needs a frozen fixture | `GAP-005` |
| TASK-013 | Receipt line items | EPIC-003 | FR-025, AC-025 | — | Medium — accuracy on Indian receipt layouts is the risk | `GAP-007` |
| TASK-014 | A dashboard edit mode | EPIC-005 | FR-010, AC-010 | — | Small | `OQ-007` |
| TASK-015 | A TalkBack audit pass across every screen | EPIC-012 | NFR-010, AC-105 | — | Medium — manual by nature | `GAP-012` |
| TASK-016 | Health-score history, if it is wanted at all | EPIC-009 | FR-071, AC-071 | A decision: ADR-0045 chose live computation deliberately | Small, **but** it needs the ADR revisited first | `GAP-013` |
| TASK-017 | The notification digest | EPIC-009 | FR-074, AC-074 | — | Small | `GAP-014` |
| TASK-018 | Reconcile or supersede the SRS's promised `docs/traceability.csv` | EPIC-012 | NFR-019 | A decision: this blueprint's [10](10-traceability-matrix.md) may **be** the answer | Small | `GAP-002` |
| TASK-019 | The external-data tables, when and if a proxy lands | EPIC-006 | FR-073, API-003 | TASK-001 | Medium | `GAP-015` |
| TASK-020 | The third classification tier | EPIC-004 | FR-060, AC-060 | — | Medium — the two shipped tiers already clear the floor, so this is precision, not correctness | ADR-0015 |
| TASK-021 | Split `Entities.kt` and `Daos.kt` to one type per file | EPIC-001 | BR-017, NFR-013 | A mechanical refactor with a provable no-op | Medium — 40 entities and 34 DAOs, and the archive format must not move | The 500-line rule in `CLAUDE.md`; see the architecture and gap report |
| TASK-022 | Turn household mode on | EPIC-013 | FR-091, AC-091 | A household UX that does not imply shared visibility | Medium | ADR-0069 |
| TASK-023 | Multi-page receipt stitching | EPIC-003 | FR-023, AC-023 | — | Small — and it is a `MAY`, so it may stay unbuilt | SRS §5.4 |
| TASK-024 | Play submission readiness for `READ_SMS` | MS-007 | FR-003, AC-003 | A policy declaration and possibly a fallback capture path | **Unestimated** — the outcome is Google's, not ours | `CON-010`, ADR-0013 |
| TASK-025 | Crash reporting, so NFR-004 becomes measurable | MS-007 | NFR-004, AC-099 | A privacy decision: any reporter is a network path | **Unestimated** — it is a `P-01` question before it is a task | `OQ-005` |

### 5.1 Dependencies and the critical path

Three tasks gate the rest, and two of them are **decisions rather than work**:

```
OQ-003 (host the proxy?) ─► TASK-001 ─┬─► TASK-019 (external-data tables)
                                      ├─► TASK-002 (Account Aggregator)
                                      └─► FR-078's backtests become measurable
OQ-002 (exactness vs portability) ─► TASK-003 ─► iOS at all
CON-010 (Play policy on READ_SMS) ─► TASK-024 ─► a public release
```

Everything else in §5 is independent and small. The critical path to a **public beta** is
`TASK-024` and `TASK-005`, not any feature.

---

## 6. Definition of Ready and Definition of Done

**Ready** — an issue may start when it has: a requirement id that exists in
[02](02-requirements-and-acceptance-criteria.md); at least one `AC`; a planned `TC`; and
a specification file plus a tracker file in `docs/issues/`.

**Done** — all eight, every time (SRS §4.2, `CLAUDE.md` §8):

1. The requirement is implemented and traceable — the commit references its id.
2. Unit tests for the domain logic, run with `./gradlew unitTests`; ≥ 85% engine
   coverage and **100% on money maths**.
3. The UI state is covered by at least one Compose or screenshot test.
4. It works offline, verified by an airplane-mode case.
5. The accessibility scan passes, strings are externalised, dark mode is verified.
6. No new lint or detekt warning; CI green; reviewed, or self-reviewed against the
   checklist.
7. SonarQube is clean — run **before** the commit, with the denominator checked.
8. A session file is written in `docs/sessions/`, any new decision is indexed in
   `DECISIONS.md`, and any changed call path is reflected in `FLOW.md`.

Items 7 and 8 are **agent-followed, not build-enforced**, and are documented as such
rather than implying a gate that does not exist. This project has already shipped one
governance gate that nothing ever ran, which is why that distinction is written down.

---

## 7. Environments and CI/CD

| Stage | What runs |
|---|---|
| Local, before a commit | `./gradlew unitTests`, then SonarQube to zero findings |
| Local, before a PR | `/pre-merge` — the Definition of Done as a checklist |
| CI on every push (`verify` job, JDK 21) | AI data-file validation · release-metadata check · the convention-plugin ARC-002 guard · ktlint, detekt, Android lint · unit tests with coverage (money must be 100%) · frozen AI evaluation sets · the chat guardrail eval · the Paparazzi screenshot diff · the OSV dependency scan · assemble debug · release hardening and the DEX log strip |
| CI on a release candidate (`restore-drill` job) | The backup restore drill plus the offline end-to-end smoke, on an emulator with KVM |
| Promotion | `feature → dev → stage → main`, by reviewed PR only. `main` and `stage` are protected |

---

## 8. Release and rollback

| Step | Detail |
|---|---|
| Version | SemVer in `VERSION`, with `versionCode` and `CHANGELOG.md` checked against each other by a task that has already caught two historical drifts (ADR-0068) |
| Build | R8-minified release, debuggable and backup off, log calls stripped and **verified by reading the shipped DEX** |
| Gate | The restore drill is red or green. Red blocks the release — there is no override |
| Rollback | Reinstall the previous APK. Migrations are additive and non-destructive, so the schema survives; a downgrade is nonetheless **not** a supported user path, and the supported recovery is restore-from-backup |
| Data migration or backfill | None pending. Every schema change to date has been additive, by rule (BR-017) |

---

## 9. Post-launch support, maintenance and ownership

| Aspect | Reality |
|---|---|
| Owner | One maintainer (`STK-003`). This is the project's largest structural risk, recorded as `RISK-001` |
| Support model | Self-serve by design: in-app help, the chat assistant, and a published source tree. There is no server to operate and no on-call rotation to staff |
| Maintenance load | Dependency updates with an OSV gate; Android API-level updates; the `ai/` knowledge bases, which need a refresh every Union Budget (tax) and whenever a rulebook threshold is revisited |
| Data ownership | The user's, entirely. There is no copy anywhere else, which is why backup and the drill are treated as release-blocking rather than as a feature |
| Documentation upkeep | `DECISIONS.md`, `FLOW.md`, `docs/sessions/` and this blueprint. The first two are indexes; the session files hold the reasoning |

---

## 10. Data migration and backfill

**There is no predecessor system to migrate from.** This is greenfield: the first user of
a build is a fresh install with no profile. So the usual migration section — export,
transform, reconcile, cut over — has nothing to describe.

What it *does* have is three kinds of data movement that carry the same risk as a
migration and need the same discipline.

### 10.1 Schema migrations — 32 of them, and none destructive

| Fact | Figure | Where to check it |
|---|---|---|
| Declared schema version | 33 | `CfoDatabase.VERSION` |
| Migrations written | 32 — `MIGRATION_1_2` through `MIGRATION_32_33` | `core/database/.../migration/Migrations.kt` |
| Exported schema fixtures | 33, one per version, contiguous | `core/database/schemas/` |
| Destructive migrations | 0 — forbidden by `DB-003` and `BR-017` | `MigrationSafetyTest` |

Every schema change to date has been **additive**: a new table, a new nullable column, a
new index. The rule is not stylistic. A user's only copy of their data is on their phone,
so a migration that drops a column destroys the single copy, and there is no server-side
backup to restore from.

**The guard is in two halves, and the split is deliberate.** Room's own
`MigrationTestHelper` proves that *data* survives a migration, but it needs a device —
and a rule enforced only when somebody plugs in a phone is a rule enforced sometimes.

| Guard | Runs | Proves |
|---|---|---|
| `MigrationSafetyTest` | On the JVM, in `unitTests`, everywhere | The **structural** half: a fixture exists for the declared version, the fixtures are contiguous, no consecutive pair contains a dropped table, a dropped column or a changed type, and the schema-level money and time invariants hold |
| `MigrationRoundTripTest` | `androidTest`, on a device or emulator | The **data** half: a database written at version N opens and reads correctly at version N+1 |

The first of those is the one that cannot be skipped, because the exported schema JSON is
just data: the destructive-change check is a comparison between two files. It also fails
on a *missing* fixture, which matters more than it sounds — without that assertion every
other check in the file would pass vacuously against an empty directory, which is a
failure mode this repository has already been bitten by once (ADR-0081 §2).

**Adding a version is therefore a four-step procedure, and the tests enforce three of
them:** bump `CfoDatabase.VERSION`, write the `Migration`, build so KSP exports
`schemas/<version>.json` and **commit that file**, then add a round-trip case. Skip the
fixture and the build goes red; skip the round-trip case and only a device run notices,
which is the one soft edge in this gate and is worth knowing about.

### 10.2 The archive, which is a migration between devices

`FR-057`'s JSON archive is the user's own migration path: phone to phone, or version to
version. It carries its schema version, and an import refuses an archive written by a
**newer** build rather than applying part of it (`VAL-020`, `UC-035-E1`).

| Risk | Control |
|---|---|
| A renamed Kotlin property silently changes the archive format | `ArchiveFormatTest` pins every field name; a rename fails the build (ADR-0023) |
| An interrupted import leaves a half-merged profile | Replace is transactional: the profile is the old one or the new one (`BR-016`) |
| An archive is restored into the wrong profile | Refused (ADR-0040) |
| The audit log would leak events across profiles through the archive | It is export-excluded, deliberately (`UC-052-F1`) |

### 10.3 Seed data — three loads, all small, all checked

| Load | Source | Needed by | Note |
|---|---|---|---|
| The category taxonomy | `ai/` knowledge files | `MS-002` | An admin-typable set, not a migration; the user may edit it afterwards |
| Rulebook thresholds and the classification KB | `ai/rules`, `ai/knowledge` | `MS-004` | Versioned rows, each cited by id and version in evidence (`BR-018`). A typed mirror is checked against the data row by a drift test, so the two cannot diverge in a shipped binary |
| The demo dataset | Generated in code | `MS-002` | Realistic Indian data under its own `profile_id`, hard-deleted on exit (`UC-003`) |

**No backfill is pending.** Two were considered and both are no:

| Backfill | Status | Why |
|---|---|---|
| Recompute historical net-worth snapshots when the derivation changes | **No** | The series repairs the affected days on demand instead (ADR-0012), so a bulk backfill would do work the read path already does correctly |
| Re-run classification over every historical transaction when the KB version moves | **No** | A stored result carries the engine version that produced it (`AI-ARC-006`). Re-running would silently rewrite a figure the user has already seen, which is the opposite of reproducibility |

Both of those are decisions rather than omissions, and both would be visible to a user
if taken: one as a chart that changed shape overnight, the other as a category that
changed without their asking.

---

## 11. What this plan does not say

An honest delivery plan names its own silences.

| Not stated | Why, and what a reader should do instead |
|---|---|
| **Estimates in days or points** | There is one developer and no commitment to a date, so an estimate would be a number with no planning purpose. The sequence in §5.1 is the real constraint; `MS-007`'s exit conditions are the real gate |
| **Team structure, roles, onboarding** | `STK-003` is the whole team. `RISK-001` records what that costs, and the mitigation is mechanical enforcement rather than a second reviewer |
| **A release date** | `MS-007` depends on three open questions (`OQ-003`, `OQ-005`, `OQ-001`) and on `RISK-002`, which is Google's decision and not the project's |
| **Velocity or burn-down** | 89 issue files across 13 epics are the unit of work, each with its own documentation gate (`scripts/check_issue_docs.py`). Progress is read from closed issues, not from a chart |
| **A support SLA** | §9 says self-serve, which is a position rather than an omission. There is no server to be down and no on-call to staff |

---

## 12. The eight tasks that are not merely work

Seventeen of the twenty-five open tasks are ordinary: a known change, a known size, a
known gate. Eight are not, and listing them in a table alongside the others hides what is
actually true of them — **each one contains a decision that has to be made before the
work can be estimated at all.** Scheduling them would be pretending otherwise.

### TASK-001 — Decide the market-data proxy

- **The decision inside it:** `OQ-003`. Host the proxy, or formally descope it.
- **Why it cannot be estimated:** the two answers differ by an order of magnitude. "Build
  it" is a server, a hosting bill, certificate pinning and an operational story for a
  project that currently has no server at all. "Descope it" is a day of restating
  `FR-042`, `FR-073` and `FR-078` as cache-only and amending the SRS.
- **What it unblocks:** `GAP-001`, `GAP-015`, `TASK-019`, `MS-007`, and `UC-045`, which
  today has no data to work with at all.
- **How to tell it is done:** either six endpoints answer and the client has pins, or
  three requirements say "cache-only" and `GAP-001` is closed as descoped. Not answering
  is the one outcome with no upside.

### TASK-002 — Account Aggregator integration

- **The decision inside it:** `OQ-001`. Whether AA is in the roadmap, and when.
- **Why it cannot be estimated:** it is gated on an external onboarding process nobody
  has started, with a sandbox, a certification and a timeline that are not this project's
  to set.
- **What it unblocks:** it is the only capture path that would make `READ_SMS` optional,
  which defuses `RISK-002` — the risk that Google refuses the permission and a specified
  capture path disappears.
- **How to tell it is done:** a consented AA fetch produces transactions carrying the
  **already reserved** `aa` source value (ADR-0074), and `AccountAggregatorReadinessTest`
  stops being a guard against rot and becomes a test of a real path.

### TASK-003 — Unblock the KMP port

- **The decision inside it:** `OQ-002`. Does exactness yield to portability, or does iOS
  leave the roadmap?
- **Why it cannot be estimated:** it is a design question wearing a task's clothes. The
  engines are already Android-free, so the port looks close — and ADR-0075 is the record
  of discovering that "Android-free" is not "KMP-portable", with `Money` as the blocker
  and no multiplatform exact-decimal answer that `MNY-001` would accept.
- **What it unblocks:** `MS-006`, which is otherwise permanently incomplete.
- **How to tell it is done:** either `Money` compiles on a second target with its
  invariants intact and its property tests green, or iOS is out of scope in writing and
  `NFR-012` says so.

### TASK-016 — Health-score history

- **The decision inside it:** whether it is wanted at all. ADR-0045 chose live
  computation **deliberately**, and `GAP-013` records the consequence: a historical score
  is not re-derivable from storage.
- **Why it is not simply scheduled:** the table is small and the ADR is the obstacle.
  Adding a series without revisiting the decision would quietly contradict a recorded
  one, which is the failure mode `DECISIONS.md` exists to prevent.
- **What it unblocks:** a score trend, and an answer to "why did it move since March?"
  that is better than "it is computed live".
- **How to tell it is done:** ADR-0045 is superseded or amended, *then* the table exists.
  In that order.

### TASK-018 — Reconcile the promised `docs/traceability.csv`

- **The decision inside it:** `OQ-008`. Whether [10](10-traceability-matrix.md) **is** the
  artefact SRS §28 promised, or whether the CSV is still owed.
- **Why it is not simply work:** generating a CSV takes an hour. Deciding whether a
  generated, validator-checked matrix supersedes a promised file is a governance call,
  and the wrong answer leaves two traceability artefacts to keep in step — which is the
  problem, not the solution.
- **What it unblocks:** `GAP-002`, and C-17's claim that the documents agree.
- **How to tell it is done:** either §28 is amended to name this document, or a CSV is
  generated **from** this document so the two cannot diverge.

### TASK-021 — Split `Entities.kt` and `Daos.kt`

- **The decision inside it:** none, and that is why it is here. It is a pure refactor of
  4,723 and 2,666 lines, and the rule it satisfies is the project's own 500-line rule.
- **Why it is not routine:** the archive format must not move. `ArchiveFormatTest` pins
  every field name, so the refactor is **provable** rather than risky — but only if the
  proof is run, which makes this a task with a mandatory before-and-after rather than a
  tidy-up.
- **What it unblocks:** `RISK-013`, and the credibility of a project that enforces its
  rules mechanically everywhere except on its two largest files.
- **How to tell it is done:** 40 entities and 34 DAOs in their own files, every test
  green with no change but its imports, and `ArchiveFormatTest` untouched and passing.

### TASK-024 — Play submission readiness for `READ_SMS`

- **The decision inside it:** Google's, not this project's.
- **Why it cannot be estimated:** the outcome is a policy review. The work is a
  declaration and possibly a fallback capture path, and which of those is needed is known
  only after submission.
- **What it unblocks:** `MS-007`, and it is the live half of `RISK-002`.
- **How to tell it is done:** either the permission is granted, or `FR-003`'s step becomes
  a no-op and the OCR and import paths carry capture — which they already can, which is
  why this is a risk and not a blocker.

### TASK-025 — Crash reporting, so `NFR-004` becomes measurable

- **The decision inside it:** `OQ-005`. Any crash reporter is a network path, and `P-01`
  makes that a consent question before it is a tooling one.
- **Why it cannot be estimated:** an opt-in on-device reporter with a user-triggered
  upload is a different piece of work from an SDK that phones home, and the choice is a
  privacy decision.
- **What it unblocks:** `NFR-004`, which currently has a target and no measurement, and
  part of `GAP-017`.
- **How to tell it is done:** a crash-free rate exists, and the path that produced it is
  consented, revocable and recorded in the consents dashboard like every other optional
  path (`FR-059`).

**What the eight have in common.** Not one is blocked by engineering. Six are waiting on
an answer from the owner, one is waiting on Google, and one — `TASK-021` — is waiting on
nothing at all, which makes it the only item on this list that could start today.
