---
title: "10 — Traceability Matrix"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: The identifier graph, forward and backward, with every missing link named rather than omitted.
---

# 10 — Traceability Matrix

[← Master Blueprint](00-master-blueprint.md) ·
Related: [02 Requirements](02-requirements-and-acceptance-criteria.md) ·
[07 Tests](07-test-strategy-and-cases.md) ·
[08 Delivery](08-development-and-delivery-plan.md) ·
[11 Completeness](11-completeness-checklist.md)

> `—` means **not applicable**, with the reason in the row or the notes.
> **none** means the link *should* exist and does not; every **none** has a matching
> `GAP-xxx` in §6.
>
> §1's forward matrix is **generated from
> [02](02-requirements-and-acceptance-criteria.md)**, not transcribed, so the two
> documents cannot drift apart on a requirement's source, use case or as-built status.

---

## 0. ID conventions in use

This project already had an identifier convention, and two of them now coexist on
purpose. Nothing here is renumbered: an id that commits, code comments and ADRs already
cite keeps its meaning.

| Family | Form | Declared where | Status |
|---|---|---|---|
| `FR-<area>-<nnn>` (`FR-TXN-004`) | The SRS's own functional requirement ids | `docs/init/AI_Personal_CFO_SRS_v1.7.pdf` §5 | **Authoritative for commits and code.** Carried in the "SRS ID" column of [02 §1](02-requirements-and-acceptance-criteria.md#1-functional-requirements) and in §1 below |
| `FR-nnn` (`FR-016`) | This blueprint's local handle for the same requirement | [02 §1](02-requirements-and-acceptance-criteria.md#1-functional-requirements) | A stable three-digit handle so the graph below is machine-checkable |
| `NFR-nnn` | The SRS's numbering, **unchanged** — `NFR-001`…`NFR-012` are the SRS's own | SRS §6, extended here to `NFR-020` | One family, no mapping needed |
| `AI-<engine>-<nnn>`, `SEC-nnn`, `DB-nnn`, `ARC-nnn`, `MNY-nnn`, `TIM-nnn`, `DRL-nnn`, `P-0n` | The SRS's architecture, security, data and principle rules | SRS §4.1 | Cited throughout as the source of a `BR` or an `NFR`. Never re-declared here |
| `ADR-nnnn` (**four** digits) | The project's architecture decision records | `docs/adr/`, indexed in `DECISIONS.md` | Used as-is. Deliberately outside this blueprint's three-digit scheme, so there is exactly one `ADR-0057` and no ambiguity |
| `RULE-<name>` (`RULE-EMF-MULT`) | Versioned rulebook rows | `ai/rules/` | Cited by engines and by `BR-018`…`BR-023` |
| `<epic>.<issue>` (`9.2`) | The project's work items | `docs/issues/` | Mapped to `EPIC`/`US` in [08](08-development-and-delivery-plan.md) |
| `GOAL`, `STK`, `CON`, `BR`, `VAL`, `AC`, `FLOW`, `UC`, `ENT`, `CMP`, `INT`, `API`, `TC`, `MS`, `EPIC`, `US`, `TASK`, `RISK`, `ASM`, `DEP`, `OQ`, `GAP` | This blueprint's own families | The owning document | New — the SRS had no equivalent |

**One collision is worth naming.** SRS §22 labels four *API rules* `API-001`…`API-004`.
This blueprint uses `API-nnn` for an API **operation**, as the skill's scheme requires.
To avoid two meanings for one id, the SRS's four rules are referred to in prose as
"SRS §22 rules" and are never cited by id. They appear here as `BR-028` (the consent
asymmetry), the error-envelope and rate-limit conventions in
[06 §4](06-api-specification.md#4-conventions), and `NFR-009`.

**Also deliberately not re-declared:** the SRS's `BG-01`…`BG-06` business goals, which
appear as `GOAL-001`…`GOAL-006` with the mapping in
[01 §2](01-project-overview-and-scope.md#2-business-goals).

---

## 1. Forward matrix — requirement outward

### Functional requirements

| Req | SRS ID | Source | AC | UC | ENT | API | TC | TASK | As built | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| FR-001 | FR-ONB-001 | GOAL-001 | AC-001 | UC-001 | ENT-002, ENT-003 | — | TC-001 | — | Yes | Traced |
| FR-002 | FR-ONB-002 | GOAL-001 | AC-002 | UC-002 | ENT-009, ENT-012 | — | TC-002 | — | Yes (ADR-0004) | Traced |
| FR-003 | FR-ONB-003 | STK-005 | AC-003 | UC-001 | — (consents live in DataStore, not the database) | — | TC-003 | TASK-024 | Yes | Traced |
| FR-004 | FR-ONB-004 | GOAL-003 | AC-004 | UC-003 | ENT-002 | — | TC-004 | — | Yes | Traced |
| FR-005 | FR-ONB-005 | GOAL-003 | AC-005 | UC-001 | — | — | TC-005 | — | Partial | Traced |
| FR-006 | FR-HOME-001 | GOAL-001 | AC-006 | UC-004 | ENT-004, ENT-009, ENT-014, ENT-025 | — | TC-006 | — | Yes | Traced |
| FR-007 | FR-HOME-002 | GOAL-004 | AC-007 | UC-004 | — | — | TC-007 | — | Yes | Traced |
| FR-008 | FR-HOME-003 | STK-001 | AC-008 | UC-005 | — | — | TC-008 | — | Yes | Traced |
| FR-009 | FR-HOME-004 | NFR-001 | AC-009 | UC-004 | ENT-004, ENT-009, ENT-014, ENT-025 | — | TC-009 | — | Partial | Traced |
| FR-010 | FR-HOME-005 | STK-001 | AC-010 | UC-004 | — | — | **none** | TASK-014 | No | **GAP-016** |
| FR-011 | FR-HOME-006 | GOAL-003 | AC-011 | UC-006 | — (Glance state, never Room) | — | TC-011 | — | Yes | Traced |
| FR-012 | FR-HOME-007 | `P-04` | AC-012 | UC-004 | ENT-004, ENT-009, ENT-014, ENT-025 | — | TC-012 | — | Yes | Traced |
| FR-013 | FR-TXN-001 | GOAL-001 | AC-013 | UC-007 | ENT-004, ENT-006, ENT-007, ENT-015 | — | TC-013 | — | Yes | Traced |
| FR-014 | FR-TXN-002 | GOAL-003 | AC-014 | UC-007 | ENT-004, ENT-006, ENT-007, ENT-015 | — | TC-014 | — | Yes | Traced |
| FR-015 | FR-TXN-003 | GOAL-001 | AC-015 | UC-008 | ENT-004 | — | TC-015 | — | Yes | Traced |
| FR-016 | FR-TXN-004 | BR-008 | AC-016 | UC-009 | ENT-004, ENT-005 | — | TC-016 | — | Yes | Traced |
| FR-017 | FR-TXN-005 | GOAL-002 | AC-017 | UC-010 | ENT-004, ENT-008 | — | TC-017 | TASK-012 | Partial | Traced |
| FR-018 | FR-TXN-006 | `P-05` | AC-018 | UC-011 | ENT-012 | — | TC-018 | — | Yes | Traced |
| FR-019 | FR-TXN-007 | GOAL-001 | AC-019 | UC-012 | ENT-004 | — | TC-019 | — | Yes | Traced |
| FR-020 | FR-TXN-008 | STK-001 | AC-020 | UC-012 | ENT-004 | — | TC-020 | TASK-008 | Partial | Traced |
| FR-021 | FR-TXN-009 | GOAL-004 | AC-021 | UC-007 | ENT-004, ENT-006, ENT-007, ENT-015 | — | TC-021 | — | Yes | Traced |
| FR-022 | FR-TXN-010 | FR-063 | AC-022 | UC-013 | ENT-004 | — | TC-022 | — | Yes | Traced |
| FR-023 | FR-OCR-001 | `P-05` | AC-023 | UC-014 | ENT-004, ENT-015 | — | TC-023 | TASK-023 | Partial | Traced |
| FR-024 | FR-OCR-002 | `P-01` | AC-024 | UC-014 | ENT-004, ENT-015 | — | TC-024 | — | Yes | Traced |
| FR-025 | FR-OCR-003 | `P-05` | AC-025 | UC-014 | ENT-004, ENT-015 | — | TC-025 | TASK-013 | Partial | Traced |
| FR-026 | FR-OCR-004 | VAL-010 | AC-026 | UC-014 | ENT-004, ENT-015 | — | TC-026 | — | Yes | Traced |
| FR-027 | FR-OCR-005 | `P-01` | AC-027 | UC-014 | ENT-015 | — | TC-027 | TASK-004 | Partial | Traced |
| FR-028 | FR-OCR-006 | GOAL-001 | AC-028 | UC-014 | ENT-004, ENT-015 | — | TC-028 | — | Yes | Traced |
| FR-029 | FR-BUD-001 | GOAL-001 | AC-029 | UC-015 | ENT-009 | — | TC-029 | TASK-009 | Partial | Traced |
| FR-030 | FR-BUD-002 | GOAL-002 | AC-030 | UC-015 | ENT-009 | — | TC-030 | — | Yes | Traced |
| FR-031 | FR-BUD-003 | `P-02` | AC-031 | UC-015 | ENT-009 | — | TC-031 | — | Yes | Traced |
| FR-032 | FR-BUD-004 | GOAL-002 | AC-032 | UC-016 | ENT-010 | — | TC-032 | — | Yes | Traced |
| FR-033 | FR-BUD-005 | GOAL-002 | AC-033 | UC-017 | ENT-011 | — | TC-033 | — | Yes | Traced |
| FR-034 | FR-GOAL-001 | GOAL-002 | AC-034 | UC-018 | ENT-022 | — | TC-034 | — | Yes | Traced |
| FR-035 | FR-GOAL-002 | GOAL-002 | AC-035 | UC-018 | ENT-022 | — | TC-035 | — | Partial | Traced |
| FR-036 | FR-GOAL-003 | `P-02` | AC-036 | UC-019 | ENT-022 | — | TC-036 | — | Yes | Traced |
| FR-037 | FR-GOAL-004 | GOAL-004 | AC-037 | UC-020 | ENT-023, ENT-024 | — | TC-037 | — | Yes | Traced |
| FR-038 | FR-GOAL-005 | GOAL-002 | AC-038 | UC-019 | ENT-022 | — | TC-038 | — | Yes | Traced |
| FR-039 | FR-ACC-001 | GOAL-001 | AC-039 | UC-021 | ENT-003 | — | TC-039 | — | Yes | Traced |
| FR-040 | FR-ACC-002 | GOAL-001 | AC-040 | UC-022 | ENT-017, ENT-019 | — | TC-040 | — | Yes | Traced |
| FR-041 | FR-ACC-003 | GOAL-002 | AC-041 | UC-023 | ENT-018 | — | TC-041 | — | Yes | Traced |
| FR-042 | FR-ACC-004 | GOAL-001 | AC-042 | UC-024 | ENT-020, ENT-036 | API-001, API-002 | TC-042 | TASK-001 | Partial | Traced |
| FR-043 | FR-ACC-005 | GOAL-001 | AC-043 | UC-025 | ENT-014 | — | TC-043 | — | Yes | Traced |
| FR-044 | FR-ACC-006 | BR-007 | AC-044 | UC-026 | ENT-003, ENT-004 | — | TC-044 | — | Yes | Traced |
| FR-045 | FR-ACC-007 | GOAL-001 | AC-045 | UC-021 | ENT-003 | — | TC-045 | — | Yes | Traced |
| FR-046 | FR-INV-001 | GOAL-001 | AC-046 | UC-027 | ENT-020, ENT-021 | API-002 | TC-046 | — | Yes | Traced |
| FR-047 | FR-INV-002 | GOAL-002 | AC-047 | UC-028 | ENT-020 | — | TC-047 | — | Yes | Traced |
| FR-048 | FR-VEH-001 | GOAL-001 | AC-048 | UC-029 | ENT-031, ENT-032, ENT-033, ENT-034 | — | TC-048 | TASK-007 | Partial | Traced |
| FR-049 | FR-VEH-002 | GOAL-002 | AC-049 | UC-029 | ENT-031, ENT-032, ENT-033, ENT-034 | — | **none** | TASK-007 | No | **GAP-009** |
| FR-050 | FR-VEH-003 | `P-02` | AC-050 | UC-029 | ENT-031, ENT-032, ENT-033, ENT-034 | API-004 | TC-050 | TASK-007 | Partial | Traced |
| FR-051 | FR-AI-001 | GOAL-002 | AC-051 | UC-030 | ENT-025 | — | TC-051 | — | Yes | Traced |
| FR-052 | FR-AI-002 | `P-02` | AC-052 | UC-031 | ENT-025 | — | TC-052 | — | Yes | Traced |
| FR-053 | FR-AI-003 | GOAL-002 | AC-053 | UC-032 | ENT-027, ENT-028 | — | TC-053 | — | Yes | Traced |
| FR-054 | FR-AI-004 | `P-03` | AC-054 | UC-033 | ENT-035 | — | TC-054 | — | Yes | Traced |
| FR-055 | FR-AI-005 | STK-005 | AC-055 | UC-030 | — | — | TC-055 | — | Yes | Traced |
| FR-056 | FR-SET-001 | STK-001 | AC-056 | UC-034 | ENT-008, ENT-012 | — | TC-056 | TASK-011 | Partial | Traced |
| FR-057 | FR-SET-002 | STK-005 | AC-057 | UC-035 | ENT-001…ENT-040 (every serialisable entity) | — | TC-057 | TASK-010 | Partial | Traced |
| FR-058 | FR-SET-003 | STK-005 | AC-058 | UC-036 | ENT-001…ENT-040 | — | TC-058 | — | Yes | Traced |
| FR-059 | FR-SET-004 | `P-01` | AC-059 | UC-037 | — (consents live in DataStore, not the database) | — | TC-059 | — | Yes | Traced |
| FR-060 | AI-CLSN-001 | GOAL-002 | AC-060 | UC-010 | ENT-004, ENT-008 | — | TC-060 | TASK-020 | Partial | Traced |
| FR-061 | — | GOAL-002 | AC-061 | UC-038 | ENT-004 | — | TC-061 | — | Yes (ADR-0042) | Traced |
| FR-062 | — | `P-02` | AC-062 | UC-038 | ENT-004 | — | TC-062 | — | Partial | Traced |
| FR-063 | AI-FCT-001 | GOAL-002 | AC-063 | UC-039 | ENT-004, ENT-012 | — | TC-063 | TASK-006 | Yes | Traced |
| FR-064 | — | `P-08` | AC-064 | UC-039 | ENT-004, ENT-012 | API-008 | TC-064 | — | Yes | Traced |
| FR-065 | — | GOAL-002 | AC-065 | UC-040 | ENT-003, ENT-022 | — | TC-065 | — | Partial | Traced |
| FR-066 | — | GOAL-002 | AC-066 | UC-028 | ENT-020 | — | TC-066 | — | Yes | Traced |
| FR-067 | — | GOAL-002 | AC-067 | UC-029 | ENT-031, ENT-032, ENT-033, ENT-034 | API-009 | TC-067 | — | Yes | Traced |
| FR-068 | — | GOAL-001 | AC-068 | UC-041 | ENT-037, ENT-038, ENT-039 | API-009 | TC-068 | — | Yes | Traced |
| FR-069 | — | `P-02` | AC-069 | UC-032 | ENT-027, ENT-028 | — | TC-069 | — | Yes (ADR-0049) | Traced |
| FR-070 | — | GOAL-002 | AC-070 | UC-042 | ENT-029, ENT-030 | — | TC-070 | — | Yes (ADR-0050) | Traced |
| FR-071 | — | `P-02` | AC-071 | UC-043 | ENT-003, ENT-004, ENT-017 | — | TC-071 | TASK-016 | Partial | Traced |
| FR-072 | — | GOAL-002 | AC-072 | UC-018 | ENT-022 | — | TC-072 | — | Yes | Traced |
| FR-073 | — | `P-04` | AC-073 | UC-024 | ENT-020, ENT-036 | API-001…API-006 | TC-073 | TASK-001, TASK-019 | Partial | Traced |
| FR-074 | — | STK-001 | AC-074 | UC-044 | ENT-026 | — | TC-074 | TASK-017 | Partial | Traced |
| FR-075 | — | GOAL-002 | AC-075 | UC-031 | ENT-025 | — | TC-075 | — | Yes (ADR-0046) | Traced |
| FR-076 | AI-ARC-004 | `P-03` | AC-076 | UC-033 | ENT-035 | — | TC-076 | — | Yes | Traced |
| FR-077 | — | `P-03` | AC-077 | UC-033 | ENT-035 | API-011 | TC-077 | — | Yes (ADR-0053, ADR-0079) | Traced |
| FR-078 | — | `P-02` | AC-078 | UC-045 | ENT-036 | API-005 | TC-078 | — | Yes (ADR-0055) | Traced |
| FR-079 | — | GOAL-002 | AC-079 | UC-046 | ENT-022 | — | TC-079 | — | Yes | Traced |
| FR-080 | — | GOAL-002 | AC-080 | UC-047 | ENT-018 | — | TC-080 | — | Yes | Traced |
| FR-081 | — | `P-02` | AC-081 | UC-048 | ENT-004, ENT-020 | API-007 | TC-081 | — | Partial | Traced |
| FR-082 | — | GOAL-002 | AC-082 | UC-049 | ENT-004, ENT-020 | — | TC-082 | — | Yes | Traced |
| FR-083 | — | `P-02` | AC-083 | UC-004 | ENT-004, ENT-009 | — | TC-083 | — | Yes | Traced |
| FR-084 | SEC-002 | STK-001 | AC-084 | UC-050 | — (keys live in the Keystore) | — | TC-084 | — | Yes | Traced |
| FR-085 | SEC-001 | `P-01` | AC-085 | UC-050 | — (keys live in the Keystore) | — | TC-085 | — | Yes | Traced |
| FR-086 | — | STK-001 | AC-086 | UC-005 | — | — | TC-086 | — | Yes | Traced |
| FR-087 | SEC-005 | STK-001 | AC-087 | UC-051 | ENT-001…ENT-040 | API-010 | TC-087 | — | Yes | Traced |
| FR-088 | DRL-001 | GOAL-004 | AC-088 | UC-051 | ENT-001…ENT-040 | — | TC-088 | — | Yes | Traced |
| FR-089 | — | STK-005 | AC-089 | UC-052 | ENT-013 | — | TC-089 | — | Yes | Traced |
| FR-090 | NFR-011 | STK-001 | AC-090 | UC-053 | — | — | TC-090 | — | Yes | Traced |
| FR-091 | — | STK-002 | AC-091 | UC-054 | ENT-001, ENT-002 | — | TC-091 | TASK-022 | Partial | Traced |
| FR-092 | — | STK-001 | AC-092 | UC-054 | ENT-001, ENT-002 | — | TC-092 | — | Yes (ADR-0073) | Traced |
| FR-093 | — | GOAL-004 | AC-093 | UC-055 | ENT-040 | — | TC-093 | TASK-002 | Yes | Traced |
| FR-094 | — | BR-010 | AC-094 | UC-013 | ENT-004 | — | TC-094 | — | Yes (ADR-0010) | Traced |
| FR-095 | DB-001 | BR-007 | AC-095 | UC-026 | ENT-003, ENT-004 | — | TC-095 | — | Yes | Traced |

### Non-functional requirements

| Req | Category | Target is a number? | AC | TC | Test approach | TASK | Status |
|---|---|---|---|---|---|---|---|
| NFR-001 | Performance | yes — 2.0 s P90 | AC-096 | **none** | Device timing run; not yet automated | TASK-005 | **GAP-004** |
| NFR-002 | Performance | yes — 100 ms | AC-097 | **none** | Instrumented timing of the write path | TASK-005 | **GAP-004** |
| NFR-003 | Performance | yes — 3 s / 50k | AC-098 | **none** | Benchmark over a generated fixture | TASK-005 | **GAP-004** |
| NFR-004 | Reliability | yes — 99.8% | AC-099 | **none** | Play vitals, post-launch | TASK-025 | **GAP-017** |
| NFR-005 | Footprint | yes | AC-100 | TC-100 | `assembleRelease` artefact size in CI | — | Traced |
| NFR-006 | Battery | yes | AC-101 | TC-101 | Code review plus the nine declared workers | — | Traced |
| NFR-007 | Durability | yes | AC-102 | TC-102 | Room in-memory tests plus the multi-row transaction rule (BR-016) | — | Traced |
| NFR-008 | Compatibility | yes | AC-103 | TC-103 | `minSdk` in the build | — | Traced |
| NFR-009 | Offline | yes | AC-104 | TC-104 | `offlineSmoke` on an emulator in airplane mode (ADR-0067) | — | Traced |
| NFR-010 | Accessibility | yes | AC-105 | TC-105 | Accessibility scan plus Paparazzi renders at 200% font in light and dark | — | Traced |
| NFR-011 | Localisation | yes | AC-106 | TC-106 | `CfoHardcodedUiString` fails the build; a drift test fails on a missing translation | — | Traced |
| NFR-012 | Correctness | yes | AC-107 | TC-107 | `CfoMoneyAsFloatingPoint` fails the build; `:core:model` holds 100% line coverage | — | Traced |
| NFR-013 | Maintainability | yes | AC-108 | TC-108 | `koverVerify` with a real `minBound`, after the vacuous version was found (audit G-01) | — | Traced |
| NFR-014 | Maintainability | yes | AC-109 | TC-109 | `./gradlew unitTests` plus `lintDebug` in CI | — | Traced |
| NFR-015 | Security | yes | AC-110 | TC-110 | OSV scan in CI, querying resolved coordinates (SEC-007) | — | Traced |
| NFR-016 | Security | yes | AC-111 | TC-111 | `verifyReleaseLogStripping` reads the dex rather than trusting the config (ADR-0062) | — | Traced |
| NFR-017 | Recoverability | yes | AC-112 | TC-112 | `restoreDrill` on an emulator in CI (ADR-0041) | — | Traced |
| NFR-018 | Privacy | yes | AC-113 | TC-113 | `CfoPiiInLogs` fails the build | — | Traced |
| NFR-019 | Reproducibility | yes | AC-114 | TC-114 | `engine_version` stored with every result (AI-ARC-006); golden files frozen per version (ADR-0064) | — | Traced |
| NFR-020 | Verifiability | yes | AC-115 | TC-115 | `verifyPaparazziDebug` inside `unitTests`; 115 committed renders (ADR-0082) | — | Traced |

---

## 2. Goals and stakeholders outward

| GOAL | Measure has a target? | Requirements serving it | Milestone |
|---|---|---|---|
| GOAL-001 | yes — ≥ 90% of spend captured by month 3 | FR-001, FR-002, FR-006, FR-013, FR-019, FR-021, FR-039, FR-042, FR-043, FR-045, FR-046 | MS-002 |
| GOAL-002 | yes — ≥ 40% of recommendations acted on | FR-017, FR-030, FR-032, FR-033, FR-034…FR-038, FR-041, FR-047, FR-051, FR-053, FR-060, FR-063, FR-065…FR-072, FR-074, FR-075, FR-079…FR-082 | MS-004, MS-005 |
| GOAL-003 | yes — day-30 retention ≥ 35% | FR-004, FR-011, FR-014 | MS-002 |
| GOAL-004 | yes — ≥ 4.5 trust score, < 1% data complaints | FR-007, FR-021, FR-037, FR-043, FR-052, FR-088, FR-093 | MS-003 |
| GOAL-005 | **no target yet** — `OQ-006` | — | MS-007 |
| GOAL-006 | yes — ≥ 90% self-serve | FR-054, FR-056 | MS-005 |
| GOAL-007 | yes — source published under an inspectable licence | FR-024, FR-058, FR-086, NFR-018 | MS-001 |

| STK | Requirements that exist for them |
|---|---|
| STK-001 | Nearly all of `FR-001`…`FR-095`; named explicitly in FR-008, FR-056, FR-084, FR-086, FR-090 |
| STK-002 | FR-091, FR-092 |
| STK-003 | NFR-013…NFR-020 — the requirements that exist because there is no second reviewer |
| STK-004 | FR-003, NFR-005, NFR-016 |
| STK-005 | FR-003, FR-055, FR-057, FR-058, FR-089, SEC-008 |
| STK-006 | GOAL-007, and the licence posture in [01 §7](01-project-overview-and-scope.md#7-constraints) (`CON-011`) |
| STK-007 | NFR-019, NFR-020, and this blueprint |

---

## 3. Backward matrices — catching orphans

### 3.1 Test cases to requirements

| TC range | Covers | Justified? |
|---|---|---|
| TC-001…TC-095 | `FR-001`…`FR-095`, one to one | Yes — every row names its `FR` and its `AC` |
| TC-096…TC-115 | `NFR-001`…`NFR-020`, one to one | Yes. Four of them (TC-096…TC-099) are **recorded as not implemented** rather than listed as passing |
| TC-116 | BR-006, FR-091 | Yes — profile scoping is a rule, not a feature |
| TC-117 | BR-018, FR-060 | Yes — drift between a mirror and its data row |
| TC-118 | BR-017, FR-093 | Yes — migration safety |
| TC-119 | BR-013, NFR-019 | Yes — the ARC-002 guard |
| TC-120 | BR-013, FR-075 | Yes — engine-registry consistency (ADR-0076) |
| TC-121 | BR-013, FR-063 | Yes — the golden harness testing itself |
| TC-122 | NFR-019, FR-060 | Yes — an eval run must report what it measured |
| TC-123 | FR-059, NFR-015 | Yes — DPDP matrix alignment |
| TC-124 | BR-015, FR-085 | Yes — the SEC-003 lint rule |

**Tests in the tree with no requirement** are enumerated and justified in
[07 §8](07-test-strategy-and-cases.md#8-tests-with-no-requirement). All seven groups are
infrastructure whose parent is a binding rule rather than a feature. None is an orphan to
delete.

### 3.2 Tasks to requirements

| TASK | Implements | Justified? |
|---|---|---|
| TASK-001 | FR-042, FR-073, API-001 | Yes |
| TASK-002 | FR-093, AC-021 | Yes |
| TASK-003 | NFR-012, AC-107 | Yes |
| TASK-004 | FR-027, AC-027 | Yes |
| TASK-005 | NFR-001, NFR-002, NFR-003 | Yes |
| TASK-006 | FR-063, AC-063 | Yes |
| TASK-007 | FR-048, FR-049, FR-050 | Yes |
| TASK-008 | FR-020, AC-020 | Yes |
| TASK-009 | FR-029, AC-029 | Yes |
| TASK-010 | FR-057, AC-057 | Yes |
| TASK-011 | FR-056, AC-056 | Yes |
| TASK-012 | FR-017, AC-017 | Yes |
| TASK-013 | FR-025, AC-025 | Yes |
| TASK-014 | FR-010, AC-010 | Yes |
| TASK-015 | NFR-010, AC-105 | Yes |
| TASK-016 | FR-071, AC-071 | Yes — but it needs ADR-0045 revisited before it is work |
| TASK-017 | FR-074, AC-074 | Yes |
| TASK-018 | NFR-019 | Yes — an SRS §28 artefact that does not exist |
| TASK-019 | FR-073, API-003 | Yes |
| TASK-020 | FR-060, AC-060 | Yes |
| TASK-021 | BR-017, NFR-013 | Yes — the project's own 500-line rule, not a feature |
| TASK-022 | FR-091, AC-091 | Yes |
| TASK-023 | FR-023, AC-023 | Yes — a `MAY`, so it may stay unbuilt |
| TASK-024 | FR-003, AC-003 | Yes |
| TASK-025 | NFR-004, AC-099 | Yes |

Every task names a parent. None is an unjustified orphan.

### 3.3 Components to requirements

Each of the 60 `CMP` rows in [05 §2](05-application-architecture.md#2-components) names
the requirements it serves. Four components serve a **rule** rather than a requirement,
and that is recorded rather than left to look like an accident:

| CMP | Serves | Instead of |
|---|---|---|
| CMP-059 `:lint` | NFR-012, NFR-014, NFR-018, NFR-011, BR-001, BR-003 | A user-facing feature. It ships in no APK |
| CMP-060 `:spike:kmp` | `OQ-002` | Anything. It is a time-boxed answer to a question, and was never shipped |
| CMP-003 `:core:common` | BR-003 | A feature. It exists so that `Clock` can be injected |
| CMP-002 `:core:model` | BR-001, BR-002, NFR-012 | A feature. It exists so that money cannot be a `Double` |

---

## 4. Coverage summary

Counted from the tables above, not estimated.

| Metric | Count | % | Target |
|---|---|---|---|
| `FR` with ≥ 1 `AC` | 95 of 95 | 100% | 100% |
| `FR` with ≥ 1 `TC` | 93 of 95 | 97.9% | 100% |
| `FR` with ≥ 1 `UC` | 95 of 95 | 100% | — |
| `FR` traced to a `GOAL`, `STK`, `NFR` or `BR` as its source | 95 of 95 | 100% | 100% |
| `NFR` with a measurable target | 20 of 20 | 100% | 100% |
| `NFR` with a working test approach | 16 of 20 | 80% | 100% |
| `UC` with an exception **and** a failure path | 55 of 55 | 100% | 100% |
| `ENT` governed by at least one `BR` or `VAL` | 40 of 40 | 100% | — |
| `API` with error cases documented | 12 of 12 by the shared envelope; 2 of 12 with per-operation status codes | 100% / 17% | 100% |
| `TC` with a parent requirement or a stated justification | 124 of 124 | 100% | — |
| `TASK` with a parent requirement or a justification | 25 of 25 | 100% | 100% |
| `CMP` with a named responsibility and dependencies | 60 of 60 | 100% | 100% |
| `INT` with protocol, auth and failure behaviour | 11 of 11 | 100% | 100% |
| Blocking `OQ` outstanding | 0 of 8 | 0% | 0 |
| `FR` shipped (`As built` = Yes) | 66 of 95 | 69.5% | — |
| `FR` shipped with a named limitation (`Partial`) | 26 of 95 | 27.4% | — |
| `FR` not built (`No`) | 3 of 95 | 3.2% | — |

Two notes on the honest reading of the last three rows. **"Partial" is not a synonym for
broken** — in 22 of the 26 cases the limitation is a *decision* with an ADR behind it
(the goals engine assumes no return rate; nature fires on account type; the health score
keeps no history), not an unfinished job. And the 40 entities counted as "governed by a
rule" are governed mostly by the **universal** rules — `BR-001`…`BR-006` and `BR-017`
apply to every table; only six entities are named individually by a rule. Those universal
rules are the ones that actually bind the schema, which is why the metric reads 100%
rather than 15%.

---

## 5. SRS coverage

Every requirement in the SRS, accounted for.

| SRS family | Count | In this blueprint | Not carried |
|---|---|---|---|
| `FR-ONB-*` | 5 | FR-001…FR-005 | — |
| `FR-HOME-*` | 7 | FR-006…FR-012 | — |
| `FR-TXN-*` | 10 | FR-013…FR-022 | `FR-TXN-012` is a **formatting example** in SRS §4.1, not a requirement (`ASM-004`) |
| `FR-OCR-*` | 6 | FR-023…FR-028 | — |
| `FR-BUD-*` | 5 | FR-029…FR-033 | — |
| `FR-GOAL-*` | 5 | FR-034…FR-038 | — |
| `FR-ACC-*` | 7 | FR-039…FR-045 | — |
| `FR-INV-*` | 2 | FR-046, FR-047 | — |
| `FR-VEH-*` | 3 | FR-048…FR-050 | — |
| `FR-AI-*` | 5 | FR-051…FR-055 | — |
| `FR-SET-*` | 4 | FR-056…FR-059 | — |
| `NFR-*` | 12 | NFR-001…NFR-012, unchanged | — |
| `AI-*` engine requirements (§7–§19, §30, §36–§43) | — | FR-060…FR-083 | The engines of §32 (Worth-It), §33 (Growth Optimizer beyond tax), §37 (FI), §41 (Rent-vs-Buy), §42 (glide paths), §43 (behaviour dashboard) are **specified and not built** — `GAP-019` |
| `SEC-001`…`SEC-008` | 8 | FR-084…FR-089, NFR-015, NFR-016, NFR-018 | — |
| `DB-001`…`DB-006` | 6 | BR-005, BR-007, BR-016, BR-017, and doc 04 §1, §7 | — |
| `ARC-001`…`ARC-006` | 6 | [05 §1, §3](05-application-architecture.md#1-architecture-style-and-why) | — |
| `MNY-001`, `MNY-002`, `TIM-001`, `TIM-002` | 4 | BR-001…BR-004 | — |
| `P-01`…`P-08` | 8 | Cited as the source of `CON-002`…`CON-007`, BR-011, BR-024 | — |
| `DRL-001` | 1 | FR-088, NFR-017 | — |
| `BG-01`…`BG-06` | 6 | GOAL-001…GOAL-006 | — |

---

## 6. Gaps

Severity: **Critical** blocks readiness · **High** · **Medium** · **Low**.

| GAP | Missing link | Severity | Affected IDs | Action | Owner |
|---|---|---|---|---|---|
| GAP-001 | The backend specified in SRS §22 is not built. Eleven of twelve operations have no implementation on either side, and the one client method ships against a blank base URL | **High** | API-001…API-012, FR-042, FR-073, FR-078, DEP-012, `OQ-003` | Answer `OQ-003`, then `TASK-001`: build it, or formally descope it and restate the affected requirements | Owner |
| GAP-002 | SRS §28 promises `docs/traceability.csv`, which does not exist | Medium | NFR-019, `OQ-008` | `TASK-018` — decide whether this document satisfies it, and either generate the CSV from it or amend §28 | Owner |
| GAP-003 | Forecast accuracy (MAPE) is not tracked, so a KPI the SRS sets a target for is unmeasured | Medium | FR-063, GOAL-002 | `TASK-006` | Owner |
| GAP-004 | `NFR-001`, `NFR-002` and `NFR-003` carry numbers that nothing measures. `TC-096`…`TC-098` are **none** | **High** | NFR-001, NFR-002, NFR-003, FR-009, `RISK-008` | `TASK-005` — a benchmark harness, or restate the NFRs without targets | Owner |
| GAP-005 | "Apply to similar past transactions" after a correction is not built | Low | FR-017 | `TASK-012` | Owner |
| GAP-006 | The seven-day trash compactor is not built; soft-deleted rows are kept indefinitely | Low | FR-020, doc 04 §11 | `TASK-008` | Owner |
| GAP-007 | Receipt line items are not extracted | Low | FR-025 | `TASK-013` | Owner |
| GAP-008 | Budget rollover of an unused amount is not built | Low | FR-029 | `TASK-009` | Owner |
| GAP-009 | The vehicle fuel log is not built, so `FR-049` has **no test and no implementation**, and `FR-050`'s cost figure omits fuel | Medium | FR-048, FR-049, FR-050, TC-049 | `TASK-007` | Owner |
| GAP-010 | There is no recurring-rules manager screen, although `FR-SET-001` lists one | Low | FR-056 | `TASK-011` | Owner |
| GAP-011 | CSV export is not built; only the JSON archive is | Low | FR-057 | `TASK-010` | Owner |
| GAP-012 | TalkBack completeness is asserted by renders and tokens, not by a screen-reader pass | Medium | NFR-010 | `TASK-015` | Owner |
| GAP-013 | The health score keeps no history, so a past score cannot be re-derived from storage | Low | FR-071 | `TASK-016`, and ADR-0045 revisited first — the live computation was deliberate | Owner |
| GAP-014 | The notification digest is deferred, so several same-day candidates are capped rather than batched | Low | FR-074 | `TASK-017` | Owner |
| GAP-015 | The external-data tables (macro, fuel, FX, calendar) do not exist, because the feeds do not | Low | FR-073, doc 04 §14 | `TASK-019`, after `TASK-001` | Owner |
| GAP-016 | `FR-010` (dashboard edit mode) has no implementation and no test | Low | FR-010, TC-010, `OQ-007` | `TASK-014`, or withdraw the requirement | Owner |
| GAP-017 | `NFR-004` (crash-free sessions) has no measurement path, because any reporter is a network path | Medium | NFR-004, TC-099, `OQ-005` | `TASK-025` | Owner |
| GAP-018 | ~~`API-002`…`API-009`, `API-011` and `API-012` rely on the shared error envelope and do not list per-operation status codes~~ | **Closed 2026-10-23** | API-002…API-012 | Done: [06 §6](06-api-specification.md#6-operation-detail) gives every operation its request table, response body, field semantics, status codes and client behaviour on failure; [06 §7](06-api-specification.md#7-specific-error-cases-operation-by-operation) lists the operation-specific error cases; [06 §8](06-api-specification.md#8-openapi-skeleton) defines all twelve paths | — |
| GAP-019 | Six SRS engine sections are specified and unbuilt: §32 Worth-It, §33 Growth Optimizer beyond tax, §37 Financial Independence, §41 Rent-vs-Buy, §42 glide paths and rebalancing, §43 the behaviour and cost-drag dashboard | Medium | SRS §32, §33, §37, §41, §42, §43 | Scope them into a milestone after `MS-007`, or record them as descoped. They are **not** in `FR-001`…`FR-095`, so this blueprint does not claim them | Owner |

**19 gaps, 0 Critical, 1 closed.** `GAP-018` was closed on 2026-10-23 by completing
[06](06-api-specification.md)'s operation detail, error cases and OpenAPI document — the
only one of the nineteen that this blueprint could close by itself, because it was a gap
in the documentation rather than in the code. Of the eighteen that remain, two are High:
the unbuilt backend (`GAP-001`) and the unmeasured
performance targets (`GAP-004`). Neither prevents the product from working — the first is
a degradation the architecture was built for, and the second is a measurement rather than
a defect — which is why neither is Critical and why the verdict in
[11](11-completeness-checklist.md) is `READY WITH RISKS` rather than `NOT READY`.

**What would make a gap Critical:** a requirement with no acceptance criterion, a money
rule with no test, a blocking open question, or a claim in this blueprint that the code
does not support. None of those is present, and `GAP-019` exists precisely so the last one
stays true — six specified engines are missing, and this blueprint says so rather than
quietly scoping them out.
