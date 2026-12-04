---
title: "01 — Project Overview and Scope"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner and sole maintainer
purpose: Why this app exists, who it is for, what it will and will not do, and the words it uses.
---

# 01 — Project Overview and Scope

[← Master Blueprint](00-master-blueprint.md) ·
Related: [02 Requirements](02-requirements-and-acceptance-criteria.md) ·
[05 Architecture](05-application-architecture.md) ·
[09 Risks & Open Questions](09-risks-decisions-and-open-questions.md)

> **Where these facts come from.** This blueprint is written *from* the project's own
> authored sources, not from an interview: `docs/init/AI_Personal_CFO_SRS_v1.7.pdf`
> (the binding blueprint), `README.md`, `CLAUDE.md`, the 82 records in `docs/adr/`,
> and the shipped code at `v0.13.10`. A statement traceable to one of those is
> **Confirmed** and cites its section. A statement that is mine — an inference, a
> reading, a filled gap — is marked `[ASSUMED]` and carries an `ASM-xxx` in
> [09](09-risks-decisions-and-open-questions.md).

---

## 1. Problem statement

Confirmed — SRS §1.2.

Most people in India manage money reactively. The salary arrives, spending happens,
and the month-end balance is a surprise. Five specific failures follow:

1. **No forward view.** Existing apps are ledgers. They render what already happened
   as charts, and answer neither "can I afford this bike?" nor "will I run out of
   money before the 28th?"
2. **A fragmented picture.** The real balance sheet is scattered across bank SMS, UPI
   apps, credit-card statements, paper receipts, gold, vehicles and cash. No single
   place holds all of it, so net worth is never actually known.
3. **Advice that is expensive, generic, or conflicted.** Personalised financial advice
   costs money or arrives commission-driven. What a user needs is advice *computed
   from their own data*, with the reasoning shown.
4. **Distrust of cloud finance apps.** Handing raw account credentials to a server is
   the objection that stops adoption. A local-first model removes it.
5. **Figures without working.** A number a user cannot check is a verdict. An app that
   issues verdicts is one they stop believing (README, "What it does").

### 1.1 Current state and its cost

Confirmed — SRS §1.2, §3.1–3.4.

| Today's workaround | What it costs |
|---|---|
| Mental arithmetic plus the bank's SMS balance | The month-end balance is a surprise; "how much is safe to spend today" has no answer |
| A spreadsheet reconciled monthly (persona 2) | One evening a month, and the figures are stale the day after |
| A ledger app that only records | Categorisation by hand; no forecast; no answer to a purchase question |
| "Save 20% of salary" advice (persona 3) | Useless on an income that ranges ₹40k–₹1.6L; the rule does not fit the person |
| Keeping a buffer "just in case" | Cash idles at 3% while a goal goes unfunded |

---

## 2. Business goals

Confirmed — SRS §2.1 (`BG-01`…`BG-06`), restated here with this blueprint's IDs. The
ID mapping is recorded in [10 §0](10-traceability-matrix.md#0-id-conventions-in-use).

| ID | Goal | Measure | Target | SRS |
|---|---|---|---|---|
| GOAL-001 | Be the user's single source of financial truth | Share of monthly spend captured in the app | ≥ 80% of active users capture ≥ 90% of monthly spend by month 3 | BG-01 |
| GOAL-002 | Deliver advice users act on | Recommendations marked "followed" or "helpful" | ≥ 40% | BG-02 |
| GOAL-003 | Form a habit | Day-30 retention; sessions per week | ≥ 35%; median ≥ 4 | BG-03 |
| GOAL-004 | Earn trust through transparency | Privacy/trust survey score; data-related complaints | ≥ 4.5 average; < 1% | BG-04 |
| GOAL-005 | Sustain the product after v1 | Freemium conversion to Pro | Not yet targeted — post-v1 (`OQ-006`) | BG-05 |
| GOAL-006 | Keep support cost low | Self-serve resolution via in-app help + assistant | ≥ 90% | BG-06 |
| GOAL-007 | Make the privacy claim checkable rather than marketed | Source published under a licence that permits inspection | AGPL-3.0 with a linking exception, public repository | README "Licence" |

**Product KPIs** (SRS §2.2, all computed on-device; only anonymised counters leave the
device, and only with analytics consent, which defaults OFF):

| KPI | Target |
|---|---|
| Activation — first AI insight viewed | within 10 minutes of install |
| 30-day cash-flow forecast error (MAPE) | ≤ 15% after 3 months of data |
| Auto-categorisation not corrected by the user | ≥ 92% |
| Receipt total read correctly | ≥ 95% |

---

## 3. Stakeholders

Confirmed — SRS §3 (personas), README, `LICENSE`, `TERMS.md`.

| ID | Stakeholder | Role | Interest | Influence | What they need from the system |
|---|---|---|---|---|---|
| STK-001 | The user (personas "Arjun", "Meera & Ravi", "Suresh", "Lakshmi") | Primary user, and the data principal under the DPDP Act 2023 | Knowing where the money goes, what is safe to spend, whether a purchase fits | Decisive — the app is for them and holds their data | A complete picture, a forward view, advice with its working shown, and total control of the data |
| STK-002 | A household member | Secondary profile on the same device | A shared picture without a shared diary | Medium | Aggregation that composes per-profile reads and leaks nothing between members (ADR-0069) |
| STK-003 | Project owner / sole maintainer (Harish G) | Author, architect, reviewer, release manager | Shipping a defensible product solo | Decisive on every technical decision | Gates that fail loudly, documents that cannot drift from the code, and a backlog that is honest |
| STK-004 | Google Play | Distribution channel and policy gatekeeper | Policy compliance, especially `READ_SMS` | Can block release | A justified, gated, declared SMS permission (ADR-0013) and a hardened release build |
| STK-005 | The Indian regulatory frame — DPDP Act 2023, and the SEBI boundary | Compliance context | Purpose-limited consent, data-principal rights; no unregistered investment advice | Can invalidate the product | Local export (access right), erase-all (erasure right), per-feature consent, and an education-not-advice boundary (SRS §44, `TERMS.md`) |
| STK-006 | Open-source contributors | Readers and possible contributors of the published source | Being able to verify the privacy claim, and to build on it | Low on direction, high on credibility | Readable architecture, a decision record, and a contribution path that keeps dual licensing possible |
| STK-007 | A future reviewer or auditor of this codebase | Verification | Whether what the documents promise is what the build enforces | Medium | Enforcement that is a task, not a sentence, and a traceability record that names its gaps |

### 3.1 Actors and roles

The app is **single-user and local**. There is no server-side role model, no login, and
no multi-tenancy (SRS §1.4, §22.1).

| Actor | Kind | What it does |
|---|---|---|
| User | Human | Everything: records, reviews, decides. There is one role and it is "the person holding the phone" |
| Household member | Human | A second profile on the device; every row is scoped by `profile_id` (ADR-0069) |
| Business book | Human, same person | A second profile holding business transactions (ADR-0073, issue 13.5) |
| App lock | System | Gates the encrypted database on cold start and after idle; refuses to build the database while locked (ADR-0003) |
| Background workers | System | Nine WorkManager jobs: net-worth snapshot, insight refresh, scheduled-transaction posting, budget alerts, card alerts, SMS scan, market prices, widget refresh, balance integrity |
| Market-data proxy | External, optional | The one network path, off by default and inert without a configured host and certificate pins (ADR-0030) |

---

## 4. System context

```
┌──────────────────────── THE DEVICE — the trust boundary (P-01) ─────────────────────┐
│                                                                                      │
│   Compose UI  →  ViewModels  →  Engines (pure Kotlin)  →  Repositories               │
│        ↑                              ↑                        ↓                     │
│   Glance widget            ai/ rulebook rows (data)      SQLCipher database           │
│        ↑                                                 + encrypted attachments      │
│   WorkManager jobs                                       + Proto DataStore (consents) │
│        ↑                                                       ↓                     │
│   BiometricPrompt ─ Android Keystore / StrongBox ─ the database key                   │
│                                                                                      │
│   ML Kit Text Recognition v2 (on-device)     On-device LLM — words only, never a figure │
│   Bank SMS inbox (opt-in, read on-device, never uploaded)                             │
└──────────────────────────────────────────┬───────────────────────────────────────────┘
                                           │  the only socket in the app, consent-gated
                                           ▼
                     Market-data proxy (specified in SRS §22, NOT BUILT — GAP-001)
                       prices · NAVs · macro · fuel · FX · tax tables · calendar
                                           │
                     E2EE backup blob store (specified, NOT BUILT — local SAF backup ships)
```

![Figure 1 — System context. Everything above the dashed line runs on the device; the two systems below it are specified and unbuilt.|full](diagrams/context.png)

Source: [diagrams/context.dot](diagrams/context.dot). The picture is generated from
it, so the two cannot disagree.

Neighbouring systems are enumerated as `INT-001`…`INT-011` in
[05 §4](05-application-architecture.md#4-integrations).

---

## 5. Scope — in

Confirmed — SRS §5, §7–§44; verified against the shipped modules at `v0.13.10`.

**Capture.** Manual entry in three taps · transfers as one logical record · split lines
across N categories · future-dated entries that post themselves · receipt OCR on-device ·
opt-in bank-SMS drafts · recurring-series proposal · CSV/JSON import batches.

**Ledger and taxonomy.** Eleven account types · a category editor · merchant→category
classification · nature classification (need / want / investment / asset / liability) ·
stream classification (fixed / semi-fixed / variable) · tags.

**Planning.** Per-category budgets with suggestions, pace and projection · 80% and 100%
alerts · a monthly review · goals with required-monthly maths, feasibility and a
prioritisation waterfall · an emergency-fund target and runway coach · the eight-stage
financial order of operations.

**Wealth.** Net worth snapshotted daily · credit-card cycle, utilisation and due dates ·
loan EMI split and amortisation · investment holdings with dated lots and XIRR ·
allocation and concentration against a published rulebook · gold, crypto and property ·
vehicles and appliances with service prediction and running cost.

**Intelligence.** 90-day cash-flow forecast with P10/P50/P90 and crunch days ·
seasonality · a 0–1000 financial health score · an insight orchestrator and ranked feed ·
a notification policy gate · the numeric guardrail · the purchase advisor with a kept
decision trace · prepay-vs-invest and debt-payoff simulators · a chat assistant that
plans tool calls and receives only words · market opportunity signals with measured hit
rates · tax estimation for both regimes · insurance adequacy.

**Platform.** App lock (biometric + PIN) · privacy blur · FLAG_SECURE on every screen ·
a consents dashboard with one-tap revoke · export/import · E2EE local backup and restore ·
crypto-shredding erase · a home-screen widget · four languages · household and business
profiles · demo mode.

## 6. Scope — out, and why

Confirmed — SRS §1.4, §2.3, §27; README "Status".

| Excluded | Reason |
|---|---|
| Moving money — payments, transfers, trades | `P-07`: the app advises and simulates; the user decides. No auto-executed financial action in v1, which also keeps the product outside payment regulation |
| Automatic bank aggregation by credentials or screen-scraping | `P-01`. Credential handling is precisely the trust objection the product exists to remove (SRS §1.2) |
| Account Aggregator (AA) integration | Designed for, not built. `transactions.source` reserves the `aa` value and `import_batches` carries statement-grade provenance, so the integration extends the schema rather than changing it (ADR-0074). Tracked as `OQ-001` |
| Regulated investment advice | The product is not SEBI-registered. Every output is informational and says so (SRS §44, FR-AI-005, `TERMS.md`) |
| A cloud service holding plaintext financial data | `P-01`. The backup blob is client-side encrypted and the server is blind to it (SEC-005) |
| Multi-tenant social features, leaderboards, ads, data resale | SRS §1.4. Each would need data to leave the device |
| iOS | Phase 5, and currently **blocked**: "Android-free" did not mean "KMP-portable", and the blocker is `Money` itself (ADR-0075). Tracked as `OQ-002` |
| Automated tax filing, insurance sales, loan origination | SRS §2.3 — each is a regulated distribution activity, and §44 draws the education/advice line deliberately |
| Children's data | DPDP Act 2023: 18+ self-declaration, no processing of children's data (SEC-008) |

---

## 7. Constraints

| ID | Constraint | Source | Consequence for the build |
|---|---|---|---|
| CON-001 | Android only, minimum API 26 | NFR-008 | No iOS target; platform APIs below 26 must be guarded |
| CON-002 | The device is the trust boundary; no server holds user financial data | `P-01`, SEC-005 | There is no backend to put logic in. Every engine runs on the phone |
| CON-003 | Every core feature must work in airplane mode, and the build and tests must pass with the backend absent | `P-04` | Network is an optional decoration. `offlineSmoke` is a gate |
| CON-004 | Money is `Long` minor units (paise) end to end; no floating point ever touches an amount | MNY-001, NFR-012 | `CfoMoneyAsFloatingPoint` fails the build. It also blocks the KMP port (ADR-0075) |
| CON-005 | Timestamps are UTC epoch millis; calendar logic resolves in the profile zone through an injected `Clock` | TIM-001 | `CfoWallClockInDomain` fails the build in `:domain:*` and `:core:model` |
| CON-006 | Date-only fields are ISO `LocalDate` strings, never midnight timestamps | TIM-002 | Schema columns are named `*_iso_date` |
| CON-007 | An LLM may never produce a figure | `P-03`, AI-ARC-004 | The model receives rendered words; the guardrail checks every output before display |
| CON-008 | One developer, no QA team | Project reality | Enforcement must be mechanical: gates, not checklists. 3,986 automated tests stand in for a test team |
| CON-009 | Base APK ≤ 40 MB | NFR-005 | The on-device model and ML assets are budgeted against this |
| CON-010 | `READ_SMS` carries a Play-policy risk | ADR-0013 | The permission ships gated behind an explicit, revocable consent, with the risk written down rather than discovered at submission |
| CON-011 | Dual licence: AGPL-3.0 with a narrow linking exception, plus a commercial option | `LICENSE`, `NOTICE` | Proprietary ML Kit / Play services may be linked; a contributor must grant a relicensing right |
| CON-012 | The SRS is the single source of truth; any deviation needs an ADR | SRS §28, CLAUDE.md | 80 ADRs exist because the deviations were recorded rather than absorbed |
| CON-013 | Engines must stay pure Kotlin with no Android imports | ARC-002 | Enforced by a convention-plugin TestKit guard in CI |
| CON-014 | SonarQube must be clean before a commit | CLAUDE.md §8.1, ADR-0081 | Agent-followed, not build-enforced — stated as such rather than implied |

Constraints are repeated as a register in
[09 §5](09-risks-decisions-and-open-questions.md#5-dependencies-and-constraints).

---

## 8. Glossary

| Term | Meaning |
|---|---|
| **Safe-to-Spend (STS)** | What is left to spend today after reserving upcoming fixed obligations, goal contributions and a 5% buffer (SRS §5.2; ADR-0021) |
| **Financial Health Score (FHS)** | A 0–1000 score over weighted pillars, with each pillar's contribution and the one lever that moves it most (SRS §14; ADR-0045) |
| **Engine** | A pure-Kotlin, deterministic module that turns typed inputs into a typed result with no Android dependency (SRS §4.3, ARC-002) |
| **Provenance** | The record attached to every engine result: `engineId`, `engineVersion`, `inputWindow`, `computedAt`, `confidence`, `evidence` (AI-ARC-003) |
| **Insight** | A generated, user-visible card carrying a finding, its evidence, a confidence and at most one action (FR-AI-002) |
| **Guardrail** | The check every LLM sentence passes before display: no figure may appear that an engine did not produce (AI-ARC-004; ADR-0048) |
| **Rulebook / `ai/`** | The versioned data rows holding every financial threshold. Changing a threshold is a data edit, never a code edit (CLAUDE.md §6) |
| **Money** | The `@JvmInline value class` wrapping `Long` paise. The only legal representation of an amount (MNY-001) |
| **bps** | Basis points — the integer representation of every rate and percentage inside an engine (MNY-002) |
| **Stream classification** | Whether an expense stream is FIXED, SEMI_FIXED or VARIABLE (SRS §8.2) |
| **Nature** | What a rupee became: NEED, WANT, INVESTMENT, ASSET or LIABILITY (SRS §8.3) |
| **Crunch day** | A day on which the forecast's P10 path crosses below zero (SRS §9) |
| **XIRR** | The money-weighted return of a holding, computed by bisection over the daily growth factor (ADR-0028) |
| **FOIR** | Fixed Obligations to Income Ratio — the Indian obligation metric used in place of a generic debt ratio (SRS §40.1) |
| **Order of operations** | The eight-stage waterfall that decides where the next surplus rupee goes (SRS §36) |
| **Snapshot** | An immutable daily record of balances and net worth, used for history and forecasting |
| **Soft delete** | Setting `deleted_at_utc_millis` instead of removing a row (DB-002) |
| **Crypto-shredding** | Destroying the wrapped database key so the ciphertext becomes unrecoverable — the first step of erase-all (SEC-006) |
| **Drift test** | A test that fails the build when a typed Kotlin mirror and the `ai/` row it claims to copy disagree |
| **Golden-file test** | A frozen input snapshot and its expected result JSON, which an engine must reproduce exactly (SRS §21.5) |
| **DoD** | Definition of Done — the eight-item gate every feature passes (SRS §4.2, CLAUDE.md §8) |
