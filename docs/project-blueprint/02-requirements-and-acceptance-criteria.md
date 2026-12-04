---
title: "02 — Requirements and Acceptance Criteria"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: Every functional and non-functional requirement, the rules behind them, and the criterion each is accepted against.
---

# 02 — Requirements and Acceptance Criteria

[← Master Blueprint](00-master-blueprint.md) ·
Related: [01 Overview & Scope](01-project-overview-and-scope.md) ·
[03 Flows & Use Cases](03-business-flows-and-use-cases.md) ·
[07 Tests](07-test-strategy-and-cases.md) ·
[10 Traceability](10-traceability-matrix.md)

> **Two ID columns, on purpose.** The left column is this blueprint's handle
> (`FR-001`), which the traceability matrix and the validator use. The **SRS ID**
> column is the project's own requirement identifier (`FR-TXN-004`), which commits,
> code comments and tests already cite. Neither replaces the other; the mapping is
> the contract between them and is restated in
> [10 §0](10-traceability-matrix.md#0-id-conventions-in-use).
>
> **"As built" is measured, not claimed.** The column records what exists in the tree
> at `v0.13.10`: `Yes` = shipped with tests; `Partial` = shipped with a named
> limitation, which is linked; `No` = specified and not built, which always carries a
> `GAP` or `OQ`.

---

## 1. Functional requirements

Priority is the SRS's RFC-2119 keyword. A `MUST` blocks release.

### 1.1 Onboarding and setup — SRS §5.1

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-001 | FR-ONB-001 | The app MUST be usable after a four-step onboarding: welcome and privacy pledge, local profile with currency format, security setup (biometric/PIN), first account with opening balance | User | MUST | GOAL-001 | UC-001 | Yes — step order deviates by design (ADR-0002) | Confirmed |
| FR-002 | FR-ONB-002 | Onboarding MUST offer an optional quick setup — monthly income, rent/EMI, typical savings — used to seed budget envelopes and the emergency-fund target | User | MUST | GOAL-001 | UC-002 | Yes (ADR-0004) | Confirmed |
| FR-003 | FR-ONB-003 | SMS-parsing permission MUST be a separate, skippable, explained opt-in, with examples of what is read and the statement that parsing is on-device only | User | MUST | STK-005 | UC-001 | Yes — promoted to its own step (ADR-0002) | Confirmed |
| FR-004 | FR-ONB-004 | A demo mode with realistic sample data MUST be available without creating a profile | User | SHOULD | GOAL-003 | UC-003 | Yes — a second `profile_id`, hard-deleted on exit (ADR-0006) | Confirmed |
| FR-005 | FR-ONB-005 | Onboarding MUST complete in under three minutes on the default path | User | SHOULD | GOAL-003 | UC-001 | Partial — no analytics consent exists to measure it (`ASM-003`) | Confirmed |

### 1.2 Home dashboard — SRS §5.2

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-006 | FR-HOME-001 | The dashboard MUST show net worth with a 30-day sparkline, Safe-to-Spend today, month-to-date spend against budget, obligations due in the next 14 days, the top three insights, and goal progress chips | User | MUST | GOAL-001 | UC-004 | Yes | Confirmed |
| FR-007 | FR-HOME-002 | Every figure on the dashboard MUST be tappable and navigate to the screen that explains it | User | MUST | GOAL-004 | UC-004 | Yes — typed routes, one nav graph (ARC-001) | Confirmed |
| FR-008 | FR-HOME-003 | A privacy toggle MUST mask every amount instantly, and the state MUST persist for the session | User | MUST | STK-001 | UC-005 | Yes — fixed-width mask plus `FLAG_SECURE`, not a pixel blur (ADR-0022) | Confirmed |
| FR-009 | FR-HOME-004 | The dashboard MUST render fully from local data in under 500 ms on a mid-range device | User | MUST | NFR-001 | UC-004 | Partial — rendered from local data only; the 500 ms figure is not measured on a device (`GAP-004`) | Confirmed |
| FR-010 | FR-HOME-005 | Dashboard cards MUST be reorderable and hideable in an edit mode, stored per profile | User | SHOULD | STK-001 | UC-004 | No — not built (`OQ-007`) | Confirmed |
| FR-011 | FR-HOME-006 | A home-screen widget MUST show Safe-to-Spend and month spend without opening the app, respecting the privacy blur | User | SHOULD | GOAL-003 | UC-006 | Yes — renders from Glance state, never from Room (ADR-0024) | Confirmed |
| FR-012 | FR-HOME-007 | Pull-to-refresh MUST recompute insights and refresh external market data when online; stale external data MUST be labelled "as of <date>" | User | MUST | `P-04` | UC-004 | Yes | Confirmed |

### 1.3 Transactions — SRS §5.3

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-013 | FR-TXN-001 | A transaction MUST support amount, currency, date-time, account, category, subcategory, payee, note, many tags, many attachments, a type (expense / income / transfer), and split lines | User | MUST | GOAL-001 | UC-007 | Yes | Confirmed |
| FR-014 | FR-TXN-002 | Add-transaction MUST be one tap away and completable in three taps for a common expense | User | MUST | GOAL-003 | UC-007 | Yes — asserted by a Compose test | Confirmed |
| FR-015 | FR-TXN-003 | A transfer MUST be a single logical record affecting two accounts atomically; deleting one side MUST delete both | User | MUST | GOAL-001 | UC-008 | Yes — two legs sharing a `transfer_id`, type derived (ADR-0008) | Confirmed |
| FR-016 | FR-TXN-004 | A split MUST allow N lines with independent categories, and the lines MUST sum exactly to the parent amount with no rounding drift | User | MUST | BR-008 | UC-009 | Yes — child table, largest-remainder distribution (ADR-0009) | Confirmed |
| FR-017 | FR-TXN-005 | Auto-categorisation MUST run on every new transaction, and a user correction MUST improve future categorisation and offer to apply to similar past transactions | User | MUST | GOAL-002 | UC-010 | Partial — correction is stored and reused; "apply to similar past" is not built (`GAP-005`) | Confirmed |
| FR-018 | FR-TXN-006 | Recurring detection MUST propose a series when two or more similar transactions match on merchant, amount and cadence, with the user confirming | User | MUST | `P-05` | UC-011 | Yes | Confirmed |
| FR-019 | FR-TXN-007 | The list MUST support search, filters (date, account, category, type, amount range), day grouping with totals, and paged infinite scroll | User | MUST | GOAL-001 | UC-012 | Yes | Confirmed |
| FR-020 | FR-TXN-008 | Bulk edit MUST support multi-select recategorise, retag and delete, with an undo snackbar and a seven-day soft delete | User | SHOULD | STK-001 | UC-012 | Partial — soft delete and multi-select ship; the seven-day trash compactor does not (`GAP-006`) | Confirmed |
| FR-021 | FR-TXN-009 | Every transaction MUST record its source: manual, OCR, SMS, import or recurring-auto | User, System | MUST | GOAL-004 | UC-007 | Yes — plus a reserved `aa` value (ADR-0074) | Confirmed |
| FR-022 | FR-TXN-010 | Future-dated transactions MUST be supported, excluded from actuals and included in forecasts | User | MUST | FR-063 | UC-013 | Yes — excluded by date, not by posting stamp (ADR-0010) | Confirmed |

### 1.4 Receipt capture — SRS §5.4

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-023 | FR-OCR-001 | Camera capture and gallery import MUST both be supported; multi-page receipts MAY be stitched | User | MUST | `P-05` | UC-014 | Partial — capture and import ship; multi-page stitching does not (a `MAY`) | Confirmed |
| FR-024 | FR-OCR-002 | OCR MUST run entirely on-device, and no receipt image may leave the device unless the user explicitly shares it | User | MUST | `P-01` | UC-014 | Yes — ML Kit Text Recognition v2 | Confirmed |
| FR-025 | FR-OCR-003 | The parser MUST extract total, date, merchant and, best-effort, tax and line items, each with a confidence indicator and editable before save | User | MUST | `P-05` | UC-014 | Partial — total, date, merchant and GST ship (ADR-0077); line items do not (`GAP-007`) | Confirmed |
| FR-026 | FR-OCR-004 | The review screen MUST refuse to save without an amount and a date, and MUST flag low-confidence fields | User | MUST | VAL-010 | UC-014 | Yes | Confirmed |
| FR-027 | FR-OCR-005 | The original image MUST be stored encrypted and linked as an attachment; the user may delete the image and keep the transaction | User | MUST | `P-01` | UC-014 | Partial — stored encrypted and deletable; orphaned blobs are a known defect (ADR-0078, `RISK-009`) | Confirmed |
| FR-028 | FR-OCR-006 | A duplicate guard MUST offer a merge when an existing transaction matches on amount ±1% and date ±1 day, rather than creating a duplicate | User, System | MUST | GOAL-001 | UC-014 | Yes | Confirmed |

### 1.5 Budgets — SRS §5.5

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-029 | FR-BUD-001 | Budgets MUST be definable per category or category group, per month, with optional rollover of the unused amount | User | MUST | GOAL-001 | UC-015 | Partial — per category and per month ship; rollover does not (`GAP-008`) | Confirmed |
| FR-030 | FR-BUD-002 | Budget suggestions MUST be offered from three months of history using a median with a seasonality adjustment, accepted one tap per category | User | MUST | GOAL-002 | UC-015 | Yes | Confirmed |
| FR-031 | FR-BUD-003 | The budget screen MUST show spent, remaining, daily pace against safe pace, and the projected end-of-month figure per budget | User | MUST | `P-02` | UC-015 | Yes | Confirmed |
| FR-032 | FR-BUD-004 | Overspend alerts MUST fire at 80% and 100%, and a pace alert when the projected overshoot exceeds 10% before the 20th | System | MUST | GOAL-002 | UC-016 | Yes — bands mint `RULE-BUD-ALERT` v1.0, claimed once each (ADR-0019) | Confirmed |
| FR-033 | FR-BUD-005 | A monthly budget review flow MUST summarise wins and misses and propose next month's numbers | User | SHOULD | GOAL-002 | UC-017 | Yes — one card per closed month, keyed by month (ADR-0020) | Confirmed |

### 1.6 Goals — SRS §5.6

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-034 | FR-GOAL-001 | Goal types MUST include emergency fund (a system goal, always present), purchase, travel, home down-payment, education, retirement, debt payoff and custom | User | MUST | GOAL-002 | UC-018 | Yes | Confirmed |
| FR-035 | FR-GOAL-002 | Each goal MUST carry target amount, target date or open, priority, funding accounts, an expected-return assumption, and a computed required monthly contribution | User | MUST | GOAL-002 | UC-018 | Partial — every field but the expected return, which the app refuses to invent (ADR-0033) | Confirmed |
| FR-036 | FR-GOAL-003 | Goal feasibility MUST be checked against forecast surplus; an infeasible plan MUST show the gap and three levers — extend the date, reduce the target, increase the contribution | User | MUST | `P-02` | UC-019 | Yes | Confirmed |
| FR-037 | FR-GOAL-004 | Contributions MUST be linkable to real transactions and accounts, so progress is evidenced rather than self-declared | User | MUST | GOAL-004 | UC-020 | Yes — evidenced and declared progress are kept separate and never merged (ADR-0036) | Confirmed |
| FR-038 | FR-GOAL-005 | Goal conflicts — combined contributions exceeding surplus — MUST trigger a prioritisation assistant | User | SHOULD | GOAL-002 | UC-019 | Yes — the waterfall ranks and splits the surplus (ADR-0038) | Confirmed |

### 1.7 Accounts and net worth — SRS §5.7

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-039 | FR-ACC-001 | Account types MUST include bank, cash, credit card, loan, investment, gold, crypto, property, vehicle, receivable and payable | User | MUST | GOAL-001 | UC-021 | Yes — all eleven | Confirmed |
| FR-040 | FR-ACC-002 | A credit card MUST track limit, statement day, due day, current unbilled and last statement amount, and its utilisation MUST feed the health score | User | MUST | GOAL-001 | UC-022 | Yes | Confirmed |
| FR-041 | FR-ACC-003 | A loan MUST store principal, rate, EMI and tenure, and MUST expose an amortisation schedule, a payoff date and a prepayment simulator | User | MUST | GOAL-002 | UC-023 | Yes — the schedule is derived on read, never stored (ADR-0026) | Confirmed |
| FR-042 | FR-ACC-004 | Asset accounts MUST support a valuation history, and market-priced assets MUST revalue from external data when online | User, System | MUST | GOAL-001 | UC-024 | Partial — the price path and cache ship; the proxy that would serve them does not (`GAP-001`, ADR-0030) | Confirmed |
| FR-043 | FR-ACC-005 | Net worth MUST equal assets minus liabilities, be snapshotted daily, and be chartable over 1M / 6M / 1Y / All | User, System | MUST | GOAL-001 | UC-025 | Yes — the series repairs itself after a back-dated entry (ADR-0012) | Confirmed |
| FR-044 | FR-ACC-006 | A reconciliation flow MUST let the user enter the real balance, with the difference posted as an adjustment transaction and never silently mutated | User | MUST | BR-007 | UC-026 | Yes | Confirmed |
| FR-045 | FR-ACC-007 | Archived or closed accounts MUST retain their history and be excluded from active totals | User | MUST | GOAL-001 | UC-021 | Yes — `archived_at` is distinct from `deleted_at` | Confirmed |

### 1.8 Investments, vehicles and appliances — SRS §5.8, §12

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-046 | FR-INV-001 | A holding MUST record units, average cost and current price, and MUST show return as both absolute and XIRR | User | MUST | GOAL-001 | UC-027 | Yes — dated lots; XIRR by bisection over the daily growth factor (ADR-0028) | Confirmed |
| FR-047 | FR-INV-002 | The portfolio view MUST show allocation by asset class, a diversification analysis and concentration warnings | User | MUST | GOAL-002 | UC-028 | Yes — the denominator is the investable accounts, and unpriced holdings are reported as coverage rather than counted as zero (ADR-0029) | Confirmed |
| FR-048 | FR-VEH-001 | A vehicle profile MUST capture type, make, model, year, purchase price and date, an odometer log, a fuel log, insurance and PUC expiry, and a service history | User | MUST | GOAL-001 | UC-029 | Partial — profile, odometer, service and renewals ship; the fuel log does not (`GAP-009`) | Confirmed |
| FR-049 | FR-VEH-002 | The fuel log MUST compute mileage trends, and an anomalous mileage drop MUST raise a maintenance insight | System | MUST | GOAL-002 | UC-029 | No — depends on FR-048's fuel log (`GAP-009`) | Confirmed |
| FR-050 | FR-VEH-003 | The vehicle screen MUST show the true monthly cost of ownership — fuel, EMI, amortised insurance, service and depreciation | User | SHOULD | `P-02` | UC-029 | Partial — service, renewals and running cost ship; the fuel component is absent with FR-048 | Confirmed |

### 1.9 Advisor — SRS §5.9

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-051 | FR-AI-001 | The advisor hub MUST list the health score with a drill-down, the insight feed with act / snooze / dismiss, the purchase advisor, the simulators and chat | User | MUST | GOAL-002 | UC-030 | Yes | Confirmed |
| FR-052 | FR-AI-002 | Every insight card MUST carry a finding, its evidence, a confidence and at most one recommended action | User | MUST | `P-02` | UC-031 | Yes | Confirmed |
| FR-053 | FR-AI-003 | The purchase advisor MUST accept item, price, payment method and urgency, and MUST output a verdict — Comfortable, Stretch or Not now — with the full reasoning trace | User | MUST | GOAL-002 | UC-032 | Yes — the trace is stored per decision (ADR-0049) | Confirmed |
| FR-054 | FR-AI-004 | The chat assistant MUST answer questions about the user's own data through the tool registry, and MUST refuse to fabricate a number when a tool cannot answer | User | MUST | `P-03` | UC-033 | Yes — the model receives words only, never rows (ADR-0053) | Confirmed |
| FR-055 | FR-AI-005 | Every AI output MUST carry the disclaimer that it is informational and not regulated investment advice | System | MUST | STK-005 | UC-030 | Yes | Confirmed |

### 1.10 Settings, security and data — SRS §5.10

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-056 | FR-SET-001 | Settings MUST include profile and household, a categories editor, a recurring-rules manager, notification preferences with quiet hours, security (biometric, PIN, auto-lock), data (backup, restore, export, import, erase), a consents dashboard, and about/licences | User | MUST | STK-001 | UC-034 | Partial — all but the recurring-rules *manager* screen, which exists as engine plus repository without a dedicated editor (`GAP-010`) | Confirmed |
| FR-057 | FR-SET-002 | Export MUST produce a complete documented JSON archive plus CSVs, and import MUST round-trip losslessly | User | MUST | STK-005 | UC-035 | Partial — the JSON archive round-trips losslessly and is pinned by a format test; CSV export is not built (`GAP-011`, ADR-0023) | Confirmed |
| FR-058 | FR-SET-003 | "Erase all data" MUST require biometric plus a typed confirmation, and MUST cryptographically destroy the database key | User | MUST | STK-005 | UC-036 | Yes — keys first, then files, then a report of what it could not reach (ADR-0060) | Confirmed |
| FR-059 | FR-SET-004 | The consents dashboard MUST list every permission and consent with its status, a plain-language purpose and one-tap revoke | User | MUST | `P-01` | UC-037 | Yes — it shows the record, not just the switch (ADR-0059) | Confirmed |

### 1.11 The AI pipeline — SRS §7–§19, §30, §36–§40

Each engine is a `MUST` because the product's claim rests on it, and each is a pure
Kotlin module with a frozen golden-file fixture.

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-060 | AI-CLSN-001 | Stage 1 classification MUST map a merchant to a category with a confidence and the evidence that produced it | System | MUST | GOAL-002 | UC-010 | Partial — two of three tiers; the two shipped already clear the ≥ 92% gate (ADR-0015) | Confirmed |
| FR-061 | — | Stage 2 MUST classify each expense stream FIXED, SEMI_FIXED or VARIABLE from its own history | System | MUST | GOAL-002 | UC-038 | Yes (ADR-0042) | Confirmed |
| FR-062 | — | Nature classification MUST label every rupee NEED, WANT, INVESTMENT, ASSET or LIABILITY | System | MUST | `P-02` | UC-038 | Partial — fires on account type; only the override is stored, and true spend ships understated by design (ADR-0016) | Confirmed |
| FR-063 | AI-FCT-001 | The forecast MUST project the liquid balance 90 days ahead as P10 / P50 / P90 and MUST name every crunch day | System | MUST | GOAL-002 | UC-039 | Yes — schedules the confirmed and the fixed (ADR-0043) | Confirmed |
| FR-064 | — | Seasonality MUST derive a per-category monthly index from the user's own history before any shared prior | System | MUST | `P-08` | UC-039 | Yes — own history first, lookback divided out (ADR-0044) | Confirmed |
| FR-065 | — | The emergency fund MUST compute a target from essential spend times a multiplier, a runway in months, and a coaching line | System | MUST | GOAL-002 | UC-040 | Partial — two of §10.1's five multiplier terms; the other three have no field anywhere in the app, and their absence is asserted by a test (ADR-0034) | Confirmed |
| FR-066 | — | Investment intelligence MUST report allocation, diversification and concentration against the published rulebook | System | MUST | GOAL-002 | UC-028 | Yes | Confirmed |
| FR-067 | — | Vehicle prediction MUST estimate the next service date and its cost range from the personal usage trend | System | MUST | GOAL-002 | UC-029 | Yes — Theil–Sen on a personal index; it never invents a price (ADR-0052) | Confirmed |
| FR-068 | — | Appliances MUST carry a next service, their consumables, a warranty and a running cost | User, System | SHOULD | GOAL-001 | UC-041 | Yes — a sibling of the vehicle engine; running cost is the new figure (ADR-0070) | Confirmed |
| FR-069 | — | The purchase advisor MUST run its gates in order, produce one verdict, and keep the trace that produced it | System | MUST | `P-02` | UC-032 | Yes (ADR-0049) | Confirmed |
| FR-070 | — | A buy list MUST hold wishes rather than purchases, with an adaptive interview and a ladder that removes nothing automatically | User | SHOULD | GOAL-002 | UC-042 | Yes (ADR-0050) | Confirmed |
| FR-071 | — | The health score MUST be 0–1000 over weighted pillars, showing each pillar's contribution and the single strongest lever | System | MUST | `P-02` | UC-043 | Partial — six live signals reweighted on what is present, with no snapshots table; the SRS's five fixed pillars were not the shape that survived (ADR-0045) | Confirmed |
| FR-072 | — | Goal planning MUST compute the required monthly contribution, the ETA and the horizon class from the target and date | System | MUST | GOAL-002 | UC-018 | Yes — and it assumes no rate of return (ADR-0033) | Confirmed |
| FR-073 | — | External data MUST degrade to cache with a staleness label, never to a blank or a guess | System | MUST | `P-04` | UC-024 | Partial — the degradation path ships and is the only path, because the proxy does not exist (`GAP-001`) | Confirmed |
| FR-074 | — | A notification policy MUST decide what may interrupt the user and when, honouring quiet hours and per-type caps | System | MUST | STK-001 | UC-044 | Partial — one gate with caps and quiet hours; the digest is deferred (ADR-0047) | Confirmed |
| FR-075 | — | The orchestrator MUST deduplicate and rank published engine results into one insight feed | System | MUST | GOAL-002 | UC-031 | Yes (ADR-0046) | Confirmed |
| FR-076 | AI-ARC-004 | Every LLM sentence MUST pass a numeric guardrail before display: a figure the engines did not produce MUST never reach the user | System | MUST | `P-03` | UC-033 | Yes — one engine, a rendering allowlist, rounding stops at the rupee (ADR-0048), measured against a frozen set with an absolute threshold (ADR-0054) | Confirmed |
| FR-077 | — | Chat MUST plan tool calls from the question, call only the registry, and pass the model words rather than rows | System | MUST | `P-03` | UC-033 | Yes (ADR-0053, ADR-0079) | Confirmed |
| FR-078 | — | Market signals MUST score only what can be measured, state what cannot, and publish a measured hit rate rather than a claim | System | MUST | `P-02` | UC-045 | Yes (ADR-0055) | Confirmed |
| FR-079 | — | The order of operations MUST send the surplus down the eight-stage waterfall and show where each rupee went | System | MUST | GOAL-002 | UC-046 | Yes — reads the `ai/` FOO file and composes goals (ADR-0037) | Confirmed |
| FR-080 | — | Simulators MUST answer prepay-versus-invest and which-debt-first using the loan engine's own arithmetic | User | MUST | GOAL-002 | UC-047 | Yes — shared arithmetic, minting nothing (ADR-0051) | Confirmed |
| FR-081 | — | The tax engine MUST compare both regimes and compute capital gains under the post-23-July-2024 rules, and MUST state what it will not estimate | System | MUST | `P-02` | UC-048 | Partial — the KB had no slabs when the engine landed, so the estimate names what it left out (ADR-0072) | Confirmed |
| FR-082 | — | Protection MUST report term and health cover gaps and detect an endowment policy sold as insurance | System | MUST | GOAL-002 | UC-049 | Yes — the gap is the larger of two readings, and the engine never says surrender (ADR-0071) | Confirmed |
| FR-083 | — | Safe-to-Spend MUST compute what is left to spend this month and name every line it withheld | System | MUST | `P-02` | UC-004 | Yes — income from the declared budget, a labelled 5% buffer (ADR-0021) | Confirmed |

### 1.12 Platform, security and data rights — SRS §21, §23, §27, §34.4

| ID | SRS ID | Requirement | Actor | Priority | Source | UC | As built | Status |
|---|---|---|---|---|---|---|---|---|
| FR-084 | SEC-002 | The app MUST lock behind BiometricPrompt class 3 with a PIN fallback, auto-lock on idle, and a doubling lockout after five failed attempts | User | MUST | STK-001 | UC-050 | Yes — the lock gates a session flag and the database provider refuses to build while locked (ADR-0003) | Confirmed |
| FR-085 | SEC-001 | The database key MUST be 256-bit, generated on first run, wrapped by a hardware-backed Keystore key, never written unwrapped, and rotatable without losing the database | System | MUST | `P-01` | UC-050 | Yes — StrongBox where available (ADR-0057) | Confirmed |
| FR-086 | — | Every screen MUST be capture-guarded, because every screen is financial | System | MUST | STK-001 | UC-005 | Yes — `FLAG_SECURE` app-wide (ADR-0058) | Confirmed |
| FR-087 | SEC-005 | Backup MUST be AES-256-GCM under a key derived from a user passphrase by Argon2id, restorable on a fresh device, with irrecoverability made explicit | User | MUST | STK-001 | UC-051 | Yes — local SAF backup; the blob endpoint is not built (ADR-0039, ADR-0040, `GAP-001`) | Confirmed |
| FR-088 | DRL-001 | A backup restore drill MUST run on a real device before any promotion to `stage` or `main`, and a red drill MUST block the release | Maintainer | MUST | GOAL-004 | UC-051 | Yes — a release gate; the in-app drill waits (ADR-0041) | Confirmed |
| FR-089 | — | Security-relevant events MUST be recorded in an audit log that the export deliberately does not carry | System | MUST | STK-005 | UC-052 | Yes — `audit_log` has no `profile_id` to scope by, so it is export-excluded by design (ADR-0023) | Confirmed |
| FR-090 | NFR-011 | The app MUST speak English, Hindi, Kannada and Tamil, and MUST prove it rather than assert it | User | SHOULD | STK-001 | UC-053 | Yes — four languages with a test that fails on a missing string (ADR-0056) | Confirmed |
| FR-091 | — | Household mode MUST aggregate from per-profile reads and leak nothing between members | User | SHOULD | STK-002 | UC-054 | Partial — the row and the composition ship; the mode is off by a constant (ADR-0069) | Confirmed |
| FR-092 | — | A business book MUST be a second profile, not a flag on a transaction | User | SHOULD | STK-001 | UC-054 | Yes (ADR-0073) | Confirmed |
| FR-093 | — | An import MUST be a batch with statement-grade provenance that a later wipe can verify it removed | User, System | MUST | GOAL-004 | UC-055 | Yes — `import_batches`, and the wipe is checked rather than trusted (ADR-0078) | Confirmed |
| FR-094 | — | A future-dated transaction MUST post itself when its day arrives, without correctness depending on the worker having run | System | MUST | BR-010 | UC-013 | Yes (ADR-0010) | Confirmed |
| FR-095 | DB-001 | A nightly integrity job MUST verify that every account balance still equals its opening balance plus its transactions, and MUST raise an adjustment prompt on a discrepancy | System | MUST | BR-007 | UC-026 | Yes | Confirmed |

---

## 2. Non-functional requirements

`NFR-001`…`NFR-012` are the SRS's own numbers, unchanged. `NFR-013`…`NFR-020` are
requirements this project enforces beyond the SRS; each is traceable to the gate that
enforces it.

| ID | Category | Requirement, with its number | How it is measured | Priority | As built | Status |
|---|---|---|---|---|---|---|
| NFR-001 | Performance | Cold start to an interactive dashboard under 2.0 s at P90 on a mid-range device | Device timing run; not yet automated | MUST | Partial — no automated measurement (`GAP-004`) | Confirmed |
| NFR-002 | Performance | Add-transaction local commit under 100 ms | Instrumented timing of the write path | MUST | Partial — same gap as NFR-001 | Confirmed |
| NFR-003 | Performance | A full insight recompute over 5 years / 50,000 transactions under 3 s in the background, never blocking the UI | Benchmark over a generated fixture | MUST | Partial — the work is off the main thread by construction; the 50k benchmark is not written (`GAP-004`) | Confirmed |
| NFR-004 | Reliability | Crash-free sessions at or above 99.8% | Play vitals, post-launch | MUST | Not measurable pre-launch (`OQ-005`) | Confirmed |
| NFR-005 | Footprint | Base APK at or below 40 MB | `assembleRelease` artefact size in CI | MUST | Yes — measured by the release job | Confirmed |
| NFR-006 | Battery | Background work only through WorkManager, batched and network-aware, with no wakelocks | Code review plus the nine declared workers | MUST | Yes | Confirmed |
| NFR-007 | Durability | Zero data loss on process death; WAL mode; every write transactional | Room in-memory tests plus the multi-row transaction rule (BR-016) | MUST | Yes | Confirmed |
| NFR-008 | Compatibility | Minimum Android API 26, targeting the latest stable API | `minSdk` in the build | MUST | Yes | Confirmed |
| NFR-009 | Offline | 100% of core flows function offline; external data is cached with a TTL and a staleness label | `offlineSmoke` on an emulator in airplane mode (ADR-0067) | MUST | Yes — a gate, on a device | Confirmed |
| NFR-010 | Accessibility | WCAG 2.1 AA equivalent, TalkBack complete, dynamic type to 200%, 48 dp targets, never colour alone | Accessibility scan plus Paparazzi renders at 200% font in light and dark | MUST | Partial — renders and tokens ship; a full TalkBack pass is manual (`GAP-012`) | Confirmed |
| NFR-011 | Localisation | No hardcoded user-facing strings; ICU plurals; four languages | `CfoHardcodedUiString` fails the build; a drift test fails on a missing translation | MUST | Yes | Confirmed |
| NFR-012 | Correctness | Every amount stored as integer minor units; no floating point in money maths, ever | `CfoMoneyAsFloatingPoint` fails the build; `:core:model` holds 100% line coverage | MUST | Yes — and it is the KMP blocker (ADR-0075) | Confirmed |
| NFR-013 | Maintainability | Line coverage at or above 85% on every pure-Kotlin module, and 100% on the money module | `koverVerify` with a real `minBound`, after the vacuous version was found (audit G-01) | MUST | Yes | Confirmed |
| NFR-014 | Maintainability | No new ktlint, detekt or Android lint warning, and six custom detectors that fail the build | `./gradlew unitTests` plus `lintDebug` in CI | MUST | Yes | Confirmed |
| NFR-015 | Security | Every dependency scanned for known vulnerabilities on the versions that actually ship | OSV scan in CI, querying resolved coordinates (SEC-007) | MUST | Yes | Confirmed |
| NFR-016 | Security | Release builds minified, with debuggable and backup flags off, and the log strip verified in the shipped DEX | `verifyReleaseLogStripping` reads the dex rather than trusting the config (ADR-0062) | MUST | Yes | Confirmed |
| NFR-017 | Recoverability | A backup must restore on a fresh device, proven by a drill on real hardware before every promotion | `restoreDrill` on an emulator in CI (ADR-0041) | MUST | Yes | Confirmed |
| NFR-018 | Privacy | No amount and no personal datum may appear in a log line | `CfoPiiInLogs` fails the build | MUST | Yes | Confirmed |
| NFR-019 | Reproducibility | Every engine result carries its engine version, so an insight produced six months ago still renders and still reproduces | `engine_version` stored with every result (AI-ARC-006); golden files frozen per version (ADR-0064) | MUST | Yes | Confirmed |
| NFR-020 | Verifiability | Every screen in the app has a committed render that the build compares against | `verifyPaparazziDebug` inside `unitTests`; 115 committed renders (ADR-0082) | MUST | Yes | Confirmed |

### 2.1 Requirements without acceptance criteria

None. Every `FR-001`…`FR-095` and `NFR-001`…`NFR-020` has at least one `AC` in §5.
The coverage is recomputed in [10 §4](10-traceability-matrix.md#4-coverage-summary).

---

## 3. Business rules

A business rule is a rule about the money or the user, not about a screen. The right-hand
column names who may change it — and for every financial threshold the answer is a data
row in `ai/`, never a developer (CLAUDE.md §6).

| ID | Rule | Applies to | Owner | Changeable by |
|---|---|---|---|---|
| BR-001 | An amount is `Long` minor units (paise). No `Double` or `Float` may touch a monetary value | Every entity, engine and screen | MNY-001 | Nobody — a lint rule fails the build |
| BR-002 | A rate or percentage inside an engine is integer basis points | Every engine | MNY-002 | Nobody |
| BR-003 | An instant is UTC epoch millis; calendar logic resolves in the profile's time zone through an injected `Clock` | Every entity and engine | TIM-001 | Nobody — a lint rule fails the build in `:domain:*` |
| BR-004 | A date the user picked is an ISO `LocalDate` string, never a midnight timestamp | Every entity | TIM-002 | Nobody |
| BR-005 | A user-data row is soft-deleted by setting `deleted_at_utc_millis`; hard purge happens only through erase-all | Every profile-scoped entity | DB-002 | Nobody |
| BR-006 | Every row carries `profile_id` and no query may span profiles | Every profile-scoped entity | ADR-0069 | Nobody — `ProfileScopingTest` |
| BR-007 | An account balance is derived from its opening balance plus its transactions; it is never mutated ad hoc | ENT-003, FR-044, FR-095 | ADR-0007, DB-001 | Nobody |
| BR-008 | Split lines sum exactly to the parent amount; the remainder is distributed largest-remainder, not `HALF_EVEN` per line | ENT-005, FR-016 | ADR-0009 | Nobody |
| BR-009 | A transfer is two legs sharing a `transfer_id`; the type is derived from the leg, never supplied | ENT-004, FR-015 | ADR-0008 | Nobody |
| BR-010 | A transaction counts as actual by its **date**, not by whether a worker posted it | ENT-004, FR-022, FR-094 | ADR-0010 | Nobody |
| BR-011 | An LLM never computes. Every figure comes from a deterministic engine; the model only puts figures into sentences | FR-054, FR-076, FR-077 | `P-03` | Nobody — a golden guardrail set |
| BR-012 | A figure may be spoken only if it is on the guardrail's rendering allowlist, and rounding stops at the rupee | FR-076 | ADR-0048 | Maintainer, via an ADR |
| BR-013 | Every engine result carries `engineId`, `engineVersion`, `inputWindow`, `computedAt`, `confidence` and `evidence` | Every engine | AI-ARC-003 | Nobody |
| BR-014 | A consent is per-feature, defaults OFF, is revocable in one tap, and records both grant and revoke times | ENT via DataStore, FR-059 | `P-01`, ADR-0059 | Nobody |
| BR-015 | Erase destroys the wrapped key first, then the files, then reports what it could not reach | FR-058 | SEC-006, ADR-0060 | Nobody |
| BR-016 | Every multi-row operation — transfer, split, import batch — runs in one transaction | FR-015, FR-016, FR-093 | DB-004 | Nobody |
| BR-017 | A schema change ships with a Room migration and a migration test against a real pre-change fixture. Destructive migrations are forbidden | ENT-001…ENT-040 | DB-003 | Nobody |
| BR-018 | Every financial threshold is a versioned row in `ai/`, cited by id and version in the evidence. A hardcoded financial number in an engine is a defect | Every engine | CLAUDE.md §6 | Maintainer, by editing the data row |
| BR-019 | A budget alert fires once per band per month: 80% warning, 100% exceeded | FR-032 | `RULE-BUD-ALERT` v1.0, ADR-0019 | Data row |
| BR-020 | A card reminder is claimed per statement cycle, not per calendar month, because a cycle can straddle two months | FR-040 | `RULE-CC-DUE` v1.0, ADR-0025 | Data row |
| BR-021 | Portfolio concentration is measured against the investable accounts, and an unpriced holding is reported as missing coverage rather than counted as zero | FR-047 | `RULE-CONC-15-70`, ADR-0029 | Data row |
| BR-022 | The emergency-fund target is essential spend times a multiplier; essentials are the median of closed months' NEED spend, with the quick-setup envelope as fallback | FR-065 | `RULE-EMF-MULT`, ADR-0034 | Data row |
| BR-023 | Surplus flows down the eight-stage order of operations, and the stage that consumed each rupee is shown | FR-079 | `ai/rules/financial-order-of-operations.json` | Data row |
| BR-024 | The app never moves money and never executes a financial action | Every feature | `P-07` | Nobody |
| BR-025 | Every advisor output states that it is informational and not regulated investment advice | FR-055 | STK-005, SRS §44 | Nobody |
| BR-026 | A loan's amortisation is derived on every read from its five terms; no schedule rows are stored | FR-041 | ADR-0026 | Nobody |
| BR-027 | Goal progress keeps evidenced and declared contributions separate and never merges them | FR-037 | ADR-0036 | Nobody |
| BR-028 | Revoking MARKET_DATA stops fetching but keeps the cached public price; revoking SMS deletes the drafts | FR-059 | ADR-0030 | Maintainer, via an ADR |

---

## 4. Validation rules

| ID | Field or input | Rule | Message | Enforced where |
|---|---|---|---|---|
| VAL-001 | Transaction amount | Required; greater than zero; parsed to paise with no floating point | "Enter an amount" | UI, then the repository |
| VAL-002 | Transaction date | Required; a future date is allowed and marks the row future-dated | "Pick a date" | UI |
| VAL-003 | Transaction account | Required; must be an active, non-archived account of this profile | "Choose an account" | UI, DB (FK) |
| VAL-004 | Split lines | At least two lines; every line greater than zero; the sum equals the parent exactly | "Lines must add up to the total" | UI, engine, DB transaction |
| VAL-005 | Transfer | Source and destination must differ, and both must belong to this profile | "Pick two different accounts" | UI, repository |
| VAL-006 | Account opening balance | Required; may be negative for a credit card or a loan | "Enter the balance" | UI |
| VAL-007 | Account type | One of the eleven `AccountType` values | — (not user-enterable) | `:core:model` enum |
| VAL-008 | Account name | Required, non-blank, unique per profile | "Name this account" | UI, unique index |
| VAL-009 | Category name | Required, non-blank, unique per profile | "Name this category" | UI, unique index |
| VAL-010 | Receipt review | Amount and date both required before save; low-confidence fields flagged | "Check the amount and date" | UI |
| VAL-011 | Budget amount | Greater than zero; one budget per category per month | "This category already has a budget this month" | UI, unique index |
| VAL-012 | Goal target | Greater than zero; target date, if given, must be in the future | "Pick a date in the future" | UI, engine |
| VAL-013 | Credit-card statement and due day | 1–31; the cycle is derived, not entered | "Pick a day of the month" | UI |
| VAL-014 | Loan terms | Principal greater than zero; rate in bps ≥ 0; tenure 1–600 months | "Check the loan terms" | UI, engine bound |
| VAL-015 | Holding units and price | Units greater than zero; a price must carry the date it was observed | "Enter the units" | UI, engine |
| VAL-016 | Odometer reading | Monotonic per vehicle — a reading may not be lower than an earlier dated one | "That reading is lower than the last one" | UI, repository |
| VAL-017 | PIN | 4–8 digits; not a repeated or sequential run | "Choose a stronger PIN" | UI |
| VAL-018 | Backup passphrase | Minimum length enforced, and the recovery screen requires an explicit acknowledgement of irrecoverability | "Confirm you have saved the phrase" | UI |
| VAL-019 | Erase confirmation | Biometric success plus a typed confirmation string | "Type ERASE to confirm" | UI |
| VAL-020 | Import file | Must declare an archive schema version the app can read; an unknown version is refused, not guessed | "This archive was made by a newer version" | Repository |
| VAL-021 | Purchase advisor input | Item name required; price greater than zero; a method from the enum | "Enter a price" | UI |
| VAL-022 | Chat question | Non-empty; a question the registry cannot answer is refused rather than answered | "I can't answer that from your data" | Engine |

---

## 5. Acceptance criteria

Given / When / Then. One row minimum per `FR` and per `NFR`.

| ID | Parent | Given | When | Then |
|---|---|---|---|---|
| AC-001 | FR-001 | A fresh install | The user completes onboarding | A profile, a security method and one account with an opening balance exist, and the dashboard opens |
| AC-002 | FR-002 | Onboarding, at quick setup | The user enters income, rent and typical savings | Budget envelopes and an emergency-fund target are written as real rows, not held in memory |
| AC-003 | FR-003 | Onboarding, at the SMS step | The user skips it | Onboarding completes, no SMS permission is requested, and the app works fully |
| AC-004 | FR-004 | No profile exists | The user opens demo mode | Realistic sample data appears under a separate `profile_id`, and leaving demo mode removes every demo row |
| AC-005 | FR-005 | The default onboarding path | A user completes it without pausing | Every step is reachable without waiting on I/O; elapsed time is not asserted, because nothing measures it |
| AC-006 | FR-006 | A profile with transactions, budgets and goals | The dashboard loads | Net worth, Safe-to-Spend, month-to-date against budget, the next 14 days, three insights and goal chips are all present |
| AC-007 | FR-007 | The dashboard | The user taps any figure | The screen that explains that figure opens, by a typed route |
| AC-008 | FR-008 | The dashboard with the blur off | The user taps the privacy toggle | Every amount on every screen is replaced by a fixed-width mask, `FLAG_SECURE` is set, and the state survives navigation |
| AC-009 | FR-009 | A populated profile, offline | The dashboard loads | It renders from local data with no network call on the path |
| AC-010 | FR-010 | The dashboard | The user looks for an edit mode | None exists — this requirement is not built (`OQ-007`) |
| AC-011 | FR-011 | The widget on the home screen | The app is locked | The widget still shows its last Safe-to-Spend and net worth from Glance state, touching no database |
| AC-012 | FR-012 | Cached market data older than its TTL | The user pulls to refresh while offline | Insights recompute, the market figure keeps its "as of <date>" label, and nothing blanks |
| AC-013 | FR-013 | The add-transaction screen | The user fills every field | Amount, currency, date, account, category, payee, note, tags, attachments, type and splits all persist and reload |
| AC-014 | FR-014 | The dashboard | The user records a common expense | It takes three taps: amount, suggested category, save |
| AC-015 | FR-015 | Two accounts | The user records a transfer and then deletes one leg | Both legs disappear together and both balances return to their prior values |
| AC-016 | FR-016 | A ₹1,000 bill split three ways | The user saves it | The three lines sum to exactly ₹1,000 with no paise lost, and the parent amount is unchanged |
| AC-017 | FR-017 | A new transaction at a known merchant | It is saved | A category is suggested with a confidence and the evidence behind it, and a correction is remembered for next time |
| AC-018 | FR-018 | Two similar transactions at one merchant | The detector runs | A recurring series is proposed, and nothing is created until the user confirms |
| AC-019 | FR-019 | 10,000 transactions | The user searches, filters and scrolls | Results page in, day groups carry daily totals, and filters combine |
| AC-020 | FR-020 | A multi-selection of transactions | The user deletes them | They disappear from every view, an undo appears, and the rows are soft-deleted rather than removed |
| AC-021 | FR-021 | A transaction from each source | The row is read | `source` is one of manual, ocr, sms, import, recurring — and `aa` exists but is unused |
| AC-022 | FR-022 | A transaction dated next week | Month-to-date spend and the forecast are computed | It is absent from actuals and present in the forecast |
| AC-023 | FR-023 | The scan flow | The user picks the camera or the gallery | Either produces an image the parser receives |
| AC-024 | FR-024 | Airplane mode | A receipt is scanned | Text is recognised on-device and no socket is opened |
| AC-025 | FR-025 | A photographed receipt | Parsing completes | Total, date, merchant and GST appear with per-field confidence, each editable |
| AC-026 | FR-026 | A parse that found no amount | The user tries to save | Saving is refused and the missing field is flagged |
| AC-027 | FR-027 | A saved receipt transaction | The user deletes the image | The transaction survives, and the encrypted blob is removed |
| AC-028 | FR-028 | A manual transaction for ₹500 today | A scanned receipt for ₹502 dated yesterday arrives | A merge is offered instead of a second row |
| AC-029 | FR-029 | A category and a month | The user sets a budget | One budget exists for that category and month, and a second attempt is refused |
| AC-030 | FR-030 | Three months of history | The user asks for suggestions | A median-with-seasonality figure is offered per category and accepted one tap at a time |
| AC-031 | FR-031 | A budget mid-month | The screen loads | Spent, remaining, pace against safe pace, and the projected end-of-month figure are all shown |
| AC-032 | FR-032 | A budget crossing 80% and later 100% | The alert worker runs twice | Exactly one alert fires per band per month |
| AC-033 | FR-033 | A closed month | The review opens | Wins and misses are summarised once for the whole month and next month's numbers are proposed |
| AC-034 | FR-034 | A new profile | Goals are listed | The emergency fund is present as a system goal, and the other seven types are offered |
| AC-035 | FR-035 | A goal with a target and a date | It is saved | Required monthly is computed; no return rate is assumed, and the screen says so |
| AC-036 | FR-036 | A goal needing more than the forecast surplus | Feasibility runs | The gap and three levers are shown |
| AC-037 | FR-037 | A transaction into a funding account | It is linked to a goal | Progress rises by that amount, and evidenced progress stays distinguishable from declared progress |
| AC-038 | FR-038 | Three goals whose contributions exceed the surplus | The waterfall runs | The surplus is split by priority, and the shortfall is named per goal |
| AC-039 | FR-039 | The account editor | The user creates one of each type | All eleven types are creatable and appear under the right section |
| AC-040 | FR-040 | A card with a statement day of 25 | The cycle is computed | Utilisation, unbilled, the statement amount and the due date are right across the month boundary |
| AC-041 | FR-041 | A loan's five terms | The schedule is read twice | Both reads are identical to the paise, and the payoff date matches the schedule's last row |
| AC-042 | FR-042 | A gold holding and a cached price | The valuation is read | The value uses the cached price with its observation date; with no price, coverage is reported rather than zero |
| AC-043 | FR-043 | Assets and liabilities | The daily snapshot runs | Net worth equals assets minus liabilities, and a back-dated entry repairs the series rather than corrupting it |
| AC-044 | FR-044 | A real balance that differs from the derived one | The user reconciles | An adjustment transaction is posted, and no stored balance is edited |
| AC-045 | FR-045 | An archived account with history | Totals are computed | Its history remains readable and its balance is excluded from active totals |
| AC-046 | FR-046 | A holding with dated lots | XIRR is computed | The same lots always produce the same rate, and the result is money-weighted rather than a cost-to-value ratio |
| AC-047 | FR-047 | A portfolio over-weight in one asset class | Allocation runs | The concentration warning cites the rule id and version that fired |
| AC-048 | FR-048 | A vehicle | The user records odometer, service and renewals | Each persists; there is no fuel log to record into |
| AC-049 | FR-049 | A vehicle with a mileage trend | Mileage is analysed | Nothing happens — the fuel log this depends on is not built (`GAP-009`) |
| AC-050 | FR-050 | A vehicle with service and renewal history | Monthly cost is shown | Service, amortised renewals and depreciation are included; fuel is absent and the screen does not imply otherwise |
| AC-051 | FR-051 | The advisor hub | It opens | Health score, insight feed, purchase advisor, simulators and chat are all reachable |
| AC-052 | FR-052 | Any insight | It is rendered | Finding, evidence, confidence and at most one action are present |
| AC-053 | FR-053 | An item, a price, a method and an urgency | The advisor runs | One verdict is produced with a gate-by-gate trace, and the trace is stored |
| AC-054 | FR-054 | A question the registry cannot answer | Chat answers | It refuses rather than inventing a figure |
| AC-055 | FR-055 | Any advisor screen | It is rendered | The informational-not-advice disclaimer is visible |
| AC-056 | FR-056 | Settings | It opens | Every listed group is present except a recurring-rules manager screen (`GAP-010`) |
| AC-057 | FR-057 | A populated profile | Export then import into a fresh install | Every row returns identical, asserted field by field by the archive format test |
| AC-058 | FR-058 | A populated profile | The user erases everything | Biometric and typed confirmation are required, the key is destroyed first, and the report names what could not be reached |
| AC-059 | FR-059 | Two granted consents | The user revokes one | The dependent data path stops immediately, and both grant and revoke times are on the record |
| AC-060 | FR-060 | A merchant in the knowledge base | Classification runs | A category, a confidence and the tier that fired are returned |
| AC-061 | FR-061 | Six months of a rent payment | Stream classification runs | The stream is FIXED, with the variance that decided it |
| AC-062 | FR-062 | A transaction on an investment account | Nature classification runs | It is INVESTMENT, and a user override is stored while the inference is not |
| AC-063 | FR-063 | 90 days of schedules and history | The forecast runs | P10, P50 and P90 paths are produced and every crunch day is listed with its cause |
| AC-064 | FR-064 | Two years of one category | Seasonality runs | A monthly index is derived from the user's own history, with the lookback divided out |
| AC-065 | FR-065 | Six closed months of NEED spend | The emergency fund runs | A target, a runway in months and a coaching line are produced from the median, not the mean |
| AC-066 | FR-066 | A priced portfolio | Intelligence runs | Allocation, diversification and concentration are reported with their rule citations |
| AC-067 | FR-067 | An odometer trend and a service history | Prediction runs | A next-service date and a cost range are produced, and no price is invented |
| AC-068 | FR-068 | An appliance with a service interval | The engine runs | Next service, consumables, warranty state and a running cost are produced |
| AC-069 | FR-069 | A purchase under consideration | The gates run | Each gate reports pass, warn or fail in order, and one verdict follows from them |
| AC-070 | FR-070 | A wish on the buy list | The ladder updates | Nothing is removed automatically, and the interview adapts to the answers given |
| AC-071 | FR-071 | A profile with partial data | The score runs | A 0–1000 score, a band, every signal's contribution and the strongest lever are returned, reweighted over what is actually present |
| AC-072 | FR-072 | A target and a date | Goal maths runs | Required monthly, ETA and horizon class are returned, with no assumed return |
| AC-073 | FR-073 | Cached market data and no network | A priced screen loads | The cache renders with its staleness label, and nothing blanks or guesses |
| AC-074 | FR-074 | Several candidate notifications inside quiet hours | The gate runs | Nothing is delivered until quiet hours end, and per-type caps hold |
| AC-075 | FR-075 | Results from several engines, some duplicated | The orchestrator runs | The feed is deduplicated by fingerprint and ranked, and the ranking is reproducible |
| AC-076 | FR-076 | An LLM sentence containing a figure no engine produced | The guardrail runs | The sentence is refused, and the refusal is measured against the frozen set |
| AC-077 | FR-077 | A question about the user's own data | Chat plans | Only registry tools are called, and the model receives rendered words rather than rows |
| AC-078 | FR-078 | Five years of cached closes | Signals run | A score and a measured hit rate are produced, and what cannot be measured is stated |
| AC-079 | FR-079 | A monthly surplus | The waterfall runs | Each of the eight stages reports what it consumed, and the total equals the surplus |
| AC-080 | FR-080 | A loan and an investment assumption | The simulator runs | Both branches use the loan engine's own arithmetic, and the comparison states its assumptions |
| AC-081 | FR-081 | A year's income and deductions | The tax engine runs | Both regimes are compared, capital gains follow the post-July-2024 rules, and the output names what it left out |
| AC-082 | FR-082 | Declared cover and dependants | Protection runs | Term and health gaps are the larger of the two readings, and no surrender is recommended |
| AC-083 | FR-083 | Income, obligations and the month to date | Safe-to-Spend runs | A figure is produced with every withheld line labelled, including the 5% buffer |
| AC-084 | FR-084 | A locked app | Five wrong PINs are entered | The lockout starts at 30 s and doubles, and no data path opens |
| AC-085 | FR-085 | A first run | The key is created | It is 256-bit, wrapped by a hardware-backed Keystore key, never written unwrapped, and rotatable without data loss |
| AC-086 | FR-086 | Any screen | A screenshot is attempted | The system refuses it, and the recents thumbnail shows nothing financial |
| AC-087 | FR-087 | A backup and its passphrase | Restore on a fresh device | Every row returns; a wrong passphrase fails closed; restoring into another profile is refused |
| AC-088 | FR-088 | A release candidate | The drill runs on a device | A failed restore blocks the promotion |
| AC-089 | FR-089 | A security event | It occurs | A row lands in `audit_log`, and the export does not carry it |
| AC-090 | FR-090 | Each of the four locales | The app is rendered | Every user-facing string is translated, and a missing one fails the build |
| AC-091 | FR-091 | Two profiles in one household | An aggregate is read | It is composed from per-profile reads, and no member's rows reach another's screen |
| AC-092 | FR-092 | A business book | It is used | It is a second profile, and no transaction carries a business flag |
| AC-093 | FR-093 | An import batch | It is later wiped | Every row it created is gone, and the check proves it rather than assuming it |
| AC-094 | FR-094 | A future-dated transaction whose day has arrived | The worker has not run | It still counts as actual, because the date decides |
| AC-095 | FR-095 | A tampered balance | The nightly job runs | The discrepancy is detected and an adjustment is proposed, not applied silently |
| AC-096 | NFR-001 | A mid-range device | Cold start is timed | A measurement exists — today it does not, which is `GAP-004` |
| AC-097 | NFR-002 | The add-transaction path | A save is timed | The commit is local and transactional; the 100 ms figure is unmeasured (`GAP-004`) |
| AC-098 | NFR-003 | 50,000 transactions | A full recompute runs | It happens off the main thread; the 3 s bound is unmeasured (`GAP-004`) |
| AC-099 | NFR-004 | A released build | Sessions are observed | Crash-free rate is read from Play vitals — not available before launch (`OQ-005`) |
| AC-100 | NFR-005 | A release build | The APK is measured | It is at or below 40 MB |
| AC-101 | NFR-006 | Any background need | Work is scheduled | It goes through WorkManager, batched and network-aware, and `GlobalScope` fails the build |
| AC-102 | NFR-007 | A write in flight | The process is killed | No data is lost, and the database reopens consistent |
| AC-103 | NFR-008 | An API 26 device | The app runs | It installs and every core flow works |
| AC-104 | NFR-009 | Airplane mode on a real device | The end-to-end smoke runs | Every core flow completes, proven by a test that fails if the network is reachable |
| AC-105 | NFR-010 | 200% font, dark mode | Every screen is rendered | No layout breaks, and colour is never the only signal |
| AC-106 | NFR-011 | A new user-facing string | It is hardcoded | The build fails |
| AC-107 | NFR-012 | A `Double` named like money | It is declared | The build fails |
| AC-108 | NFR-013 | A money test is deleted | Coverage is verified | The build fails below 100% on `:core:model`, and below 85% elsewhere |
| AC-109 | NFR-014 | A new lint, ktlint or detekt warning | `unitTests` runs | The build fails |
| AC-110 | NFR-015 | A dependency with a known advisory | The scan runs | It fails on the version that actually ships, not on one nobody has |
| AC-111 | NFR-016 | A release build | The dex is read | No log call survives, and debuggable and backup flags are off |
| AC-112 | NFR-017 | A backup | The drill restores it on a device | A failure blocks the promotion |
| AC-113 | NFR-018 | A log line naming an amount | It is written | The build fails |
| AC-114 | NFR-019 | An insight produced by an older engine version | It is re-read | It renders, and its stored engine version explains it |
| AC-115 | NFR-020 | A screen changes | `unitTests` runs | The committed render no longer matches and the build fails until it is re-recorded deliberately |
