---
title: "03 — Business Flows and Use Cases"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: The end-to-end processes the app serves, and every use case with its alternate, exception and failure paths.
---

# 03 — Business Flows and Use Cases

[← Master Blueprint](00-master-blueprint.md) ·
Related: [02 Requirements](02-requirements-and-acceptance-criteria.md) ·
[04 Data](04-data-dictionary-and-database-design.md) ·
[07 Tests](07-test-strategy-and-cases.md)

> **Path naming.** `UC-007-A1` is an alternate path (a different legitimate route),
> `-E1` an exception (the user or their data is wrong), `-F1` a failure (the system or
> a dependency is wrong, with the recovery behaviour stated). A use case with no
> exception and no failure path is incomplete, and none here is left that way.
>
> **Why the failure paths matter more than usual here.** There is no server to retry
> against and no support desk to call. Every failure is handled on the device or it is
> handled by the user losing data, so each `-F` path names what survives.
>
> **How to read a use case.** Each one opens with a header table — actor, the
> requirements it implements, the business rules that bind it, the entities it
> touches, pre- and postconditions, and how often it is expected to run. Then the
> main flow as numbered steps, then one table per path family. The **Branches at**
> column names the main-flow step the path leaves from, so an alternate is anchored
> to a point in the flow rather than floating beside it. The failure table's last
> two columns — **Recovery** and **Data left behind** — are the two questions an
> on-device app with no server has to answer for itself.

---

## 1. Business flows

A flow is a process that crosses screens and usually crosses days. The six the SRS
names (§25.2) are F1–F6; four more were added as the project shipped, because the
code grew paths the SRS never described — consent revocation, erase, chat, and the
release gate itself.

| ID | Flow | SRS | Actors | Trigger | Outcome |
|---|---|---|---|---|---|
| FLOW-001 | Capture to insight | F1 | User, classifier, orchestrator | The user taps the FAB | A transaction exists, classified, and either an insight card is published or silence is the correct answer |
| FLOW-002 | Receipt to transaction | F2 | User, ML Kit, parser | The user opens Scan | A transaction exists with an encrypted image attached, or the flow degraded to manual entry |
| FLOW-003 | Purchase decision | F3 | User, advisor engine | The user opens the Purchase Advisor | A verdict with its full reasoning trace, kept as a record |
| FLOW-004 | Crunch rescue | F4 | Forecast worker, notification gate, user | The nightly refresh finds a crunch day | The user knows about a shortfall nine days out, with its causes |
| FLOW-005 | Monthly ritual | F5 | User, review and budget engines | The first of the month | The closed month is summarised once, and next month's numbers are proposed |
| FLOW-006 | Backup and restore | F6 | User, crypto stack | The user enables backup | An encrypted archive exists off-device, and restores on a fresh phone |
| FLOW-007 | Consent lifecycle | — | User | The user opens the consents dashboard | Every consent's state is visible and revocable, and revoking stops the dependent path at once |
| FLOW-008 | Erase | — | User | The user chooses "erase all data" | The key is destroyed, the files are gone, and anything unreachable is named |
| FLOW-009 | Ask a question | — | User, chat engine, on-device LLM | The user opens Chat | An answer in words, every figure in it produced by an engine and checked |
| FLOW-010 | Release | — | Maintainer | A promotion to `stage` or `main` | A build that passed every gate, or a blocked promotion |

### FLOW-001 — Capture to insight (SRS F1)

- **Trigger:** the user taps the add-transaction FAB.
- **Actors:** User, the classification engine, the insight orchestrator.
- **Systems touched:** Compose UI, `:data:repository`, SQLCipher, the classification /
  stream / nature / budget / insight engines, WorkManager.
- **Outcome:** one transaction row exists, classified with its confidence and evidence,
  and the orchestrator has either published a card or decided correctly to say nothing.
- **Why it is the spine:** every figure in the app derives from `ENT-004`. If this flow
  is slow or lossy, nothing downstream can be right.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | Tap the FAB from any screen | User | Shell, nav graph | `FR-014`, `ARC-001` |
| 2 | Enter the amount on a numeric-first keypad | User | Add-transaction sheet | `FR-013`, `VAL-001` |
| 3 | Accept or change the suggested category | User | Classification read | `FR-017`, `UC-010` |
| 4 | Save — one transaction row, with `source = manual` | System | `:data:repository`, Room | `FR-021`, `UC-007`, `BR-016` |
| 5 | Stage 1 maps merchant to category, attaching confidence and evidence | Classifier | `:domain:engines:classification` | `FR-060`, `BR-013` |
| 6 | Stage 2 scores the stream's variance — FIXED, SEMI_FIXED or VARIABLE | Classifier | Stream engine | `FR-061`, `UC-038` |
| 7 | Nature is assigned from the account type — NEED, WANT, INVESTMENT, ASSET, LIABILITY | Classifier | Nature engine | `FR-062` |
| 8 | The orchestrator is nudged and debounces, so a burst of entries produces one pass | System | Insight orchestrator | `FR-052`, `ADR-0046` |
| 9 | Budget and pace rules evaluate against the month's envelopes | System | Budget engine, `ai/rules` | `FR-031`, `FR-032`, `BR-019` |
| 10 | Results are deduplicated by fingerprint and ranked | System | Insight orchestrator | `ENT-025`, `UC-031` |
| 11 | A card is published, or the pass ends with nothing worth saying | System | Insight feed | `FR-052`, `UC-031-E1` |
| 12 | The dashboard and the widget recompute from local data | System | Home, Glance worker | `FR-006`, `FR-011`, `UC-006` |

**Where it legitimately ends early.** Step 11 producing nothing is a success, not a
failure: the orchestrator exists to decide that most days do not need a card. Step 5
failing leaves the transaction uncategorised and the flow continues — capture must
never depend on inference (`UC-007-F2`).

![Figure 2 — FLOW-001, capture to insight. The two red boxes are where the path legitimately ends without a card.](diagrams/flow-capture.png)

Source: [diagrams/flow-capture.dot](diagrams/flow-capture.dot).

### FLOW-002 — Receipt to transaction (SRS F2)

- **Trigger:** the user opens Scan, from the FAB menu or the receipt tile.
- **Actors:** User, ML Kit text recognition, the receipt parser.
- **Systems touched:** CameraX, ML Kit (on-device), `:domain:engines:receipt`, the
  encrypted attachment store, `:data:repository`.
- **Outcome:** a transaction with its fields filled from the image, the image stored
  encrypted and linked, and no byte of the receipt off the device.
- **Privacy note:** `FR-024` makes this flow a hard offline path. There is no cloud
  OCR fallback and the absence is deliberate, not a missing feature.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | Capture with the camera, or import from the gallery | User | CameraX, SAF | `FR-023` |
| 2 | Recognise text entirely on-device | ML Kit | `:ml:ocr` | `FR-024`, `P-01` |
| 3 | Extract total, date, merchant and best-effort tax and lines, each with a confidence | Parser | Receipt engine | `FR-025` |
| 4 | Review: low-confidence fields are flagged, every field is editable | User | Review screen | `FR-026`, `VAL-010` |
| 5 | Duplicate guard — amount within 1% and date within one day of an existing row | System | Receipt engine | `FR-028`, `UC-014-E2` |
| 6 | Save the transaction and write the encrypted image as one unit | System | Repository, attachment store | `FR-027`, `BR-016`, `ENT-015` |
| 7 | The transaction joins FLOW-001 at step 5 with `source = ocr` | System | Classification | `FR-021`, `FR-060` |

**Where it legitimately ends early.** Step 4 can be abandoned; nothing is written. Step 3
returning nothing useful degrades to manual entry with the image attached, which is still
a complete outcome (`UC-014-F1`).

### FLOW-003 — Purchase decision (SRS F3)

- **Trigger:** the user opens the Purchase Advisor, or converts a wishlist item.
- **Actors:** User, the purchase-advisor engine and every engine it reads.
- **Systems touched:** `:domain:engines:purchase`, forecast, safe-to-spend, goals,
  budget, emergency fund, `ENT-027` and `ENT-028`.
- **Outcome:** a verdict — Comfortable, Stretch or Not now — with every gate's figures
  recorded, so the same question asked next month can be compared with this answer.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | Enter item, price, payment method and urgency | User | Advisor UI | `FR-053`, `VAL-021` |
| 2 | Gates run in a fixed order, each reading one engine | System | Purchase engine | `FR-069`, `P-08` |
| 3 | Each gate reports pass, warn, fail — or "cannot assess", when its input is absent | System | Purchase engine | `UC-032-F1`, `ADR-0049` |
| 4 | One verdict follows from the gate results by a stated rule | System | Purchase engine | `FR-053` |
| 5 | The impact strip shows Safe-to-Spend, the emergency runway and goal ETAs before and after | System | Advisor UI | `P-02` |
| 6 | The trace is stored — one row per gate with the figures it used | System | `ENT-027`, `ENT-028` | `FR-069`, `BR-013` |
| 7 | The user acts: buy, create a goal carrying the price across, or let it go | User | Goals, wishlist | `UC-032-A1`, `P-07` |

**Why the trace is stored and not recomputed.** The engines move. A verdict is only
defensible if the figures it was given are kept with it (`AI-ARC-006`).

### FLOW-004 — Crunch rescue (SRS F4)

- **Trigger:** the nightly insight refresh finds a day in the next 90 where the P50
  liquid balance goes negative.
- **Actors:** the forecast worker, the notification gate, the user.
- **Systems touched:** `:domain:engines:forecast`, the notification engine, WorkManager,
  `ENT-026`, the forecast detail screen.
- **Outcome:** the user learns about a shortfall roughly nine days before it lands,
  with the obligations that cause it named and moves suggested.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | The nightly worker projects 90 days as P10 / P50 / P90 | System | Forecast engine | `FR-063`, `UC-039` |
| 2 | Crunch days are identified and each is attributed to the obligations causing it | System | Forecast engine | `FR-064` |
| 3 | A candidate notification is raised at roughly T−9 | System | Notification engine | `FR-074` |
| 4 | The gate checks type caps, quiet hours and prior claims for that crunch | System | Notification gate, `ENT-026` | `UC-044`, `BR-019` |
| 5 | Delivered, or dropped with the reason recorded | System | WorkManager, notification log | `UC-044-E1` |
| 6 | The user opens the forecast detail and reads the causes | User | Forecast screen | `FR-064`, `P-02` |
| 7 | Suggested moves are offered — never executed | System | Forecast screen | `BR-024`, `P-07` |

**What is not yet evidenced.** Forecast accuracy against actuals is not measured;
`GAP-003` and `ADR-0043` record that the MAPE claim is unbacked, so this flow is
honest about projecting but silent about how well.

### FLOW-005 — Monthly ritual (SRS F5)

- **Trigger:** the first run after a calendar month closes in the profile's time zone.
- **Actors:** User, the budget-review, budget-suggestion, goal and health-score engines.
- **Systems touched:** `ENT-011`, `ENT-009`, `ENT-022`, the review screen.
- **Outcome:** exactly one review card for the closed month, and next month's budget
  numbers proposed rather than imposed.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | The month boundary resolves in the profile's time zone through the injected `Clock` | System | `:core:common` | `TIM-001`, `BR-003` |
| 2 | One review card is minted, keyed by `(profile, month)` | System | Review engine, `ENT-011` | `FR-033`, `UC-017-F1` |
| 3 | Wins and misses per envelope are summarised | System | Budget review | `FR-033` |
| 4 | Next month's numbers are proposed from a three-month median with seasonality | System | Budget suggestion | `FR-030`, `UC-015` |
| 5 | A goal digest reports each goal's movement and ETA change | System | Goals engine | `FR-035`, `UC-018` |
| 6 | The health score's change and the reason it moved are shown | System | Health-score engine | `FR-071`, `UC-043` |
| 7 | The user accepts the proposed numbers, which writes next month's budgets | User | Budget repository | `UC-017-A1`, `BR-016` |

**Why one card and not one per finding.** A month that went badly in six envelopes
would otherwise interrupt six times. The claim key is the month, so the ritual is a
single event (`ADR-0020`).

### FLOW-006 — Backup and restore (SRS F6)

- **Trigger:** the user enables backup in Settings → Data, or restores on a fresh install.
- **Actors:** User, the crypto stack; the maintainer, when it runs as a release gate.
- **Systems touched:** `:sync:backup`, `:core:crypto` (Tink, Argon2id), SAF, the
  whole schema through the archive serialiser.
- **Outcome:** an AES-256-GCM archive the user holds, which rebuilds the profile on a
  different phone — or an explicit, early statement that a lost passphrase means lost data.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | Set a passphrase and acknowledge that it cannot be recovered | User | Backup screen | `FR-087`, `VAL-018` |
| 2 | Argon2id derives the archive key from the passphrase | System | `:core:crypto` | `SEC-005`, `ADR-0040` |
| 3 | The archive is serialised with its schema version and every field name pinned | System | Archive serialiser | `FR-057`, `UC-035-F1` |
| 4 | AES-256-GCM with a unique nonce encrypts it to user-chosen storage | System | `:sync:backup`, SAF | `SEC-005` |
| 5 | On a fresh device: choose the file and enter the passphrase | User | Restore screen | `FR-087` |
| 6 | Decrypt, check the schema version, and replace the profile transactionally | System | Repository | `UC-035-E1`, `BR-016` |
| 7 | Before any promotion to `stage` or `main`, the drill runs on real hardware | Maintainer | `./gradlew restoreDrill` | `FR-088`, `DRL-001` |

**Why the drill is a gate and not a test.** Restore is the one path whose failure is
unrecoverable by definition. A red drill blocks the release (`ADR-0041`).

### FLOW-007 — Consent lifecycle

- **Trigger:** the user opens the consents dashboard, or an optional feature asks for a consent.
- **Actors:** User.
- **Systems touched:** the Proto DataStore consent ledger, `:data:sms`, the market cache,
  `ENT-016`, `ENT-036`, `ENT-013`.
- **Outcome:** every consent's state, purpose and both timestamps are visible, and a
  revocation stops the dependent data path immediately rather than at the next launch.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | Every consent is listed with status, plain-language purpose, grant time and revoke time | System | Consents dashboard | `FR-059`, `BR-014` |
| 2 | Granting writes the record *before* the feature may run; a failed write fails closed | System | DataStore ledger | `UC-037-F1`, `P-01` |
| 3 | The in-app consent — not the OS permission — is the gate | System | Feature entry points | `UC-037-E1` |
| 4 | One tap revokes | User | Consents dashboard | `FR-059` |
| 5 | The dependent path stops at once | System | SMS repository, market worker | `UC-037` |
| 6 | SMS revocation deletes the parsed drafts; market revocation keeps the cached public close | System | `ENT-016`, `ENT-036` | `BR-028`, `ADR-0030` |
| 7 | The grant or revoke lands in the audit log | System | `ENT-013` | `FR-089`, `UC-052` |

**Why the two revocations differ.** A parsed bank alert is a statement about the user;
a gold price is a statement about gold. One is deleted, the other is kept, and the
asymmetry is recorded rather than looking like an oversight.

### FLOW-008 — Erase

- **Trigger:** the user chooses "erase all data" in Settings → Data.
- **Actors:** User.
- **Systems touched:** `:core:crypto` (the Keystore-wrapped database key), the erase
  repository, the attachment store, WorkManager.
- **Outcome:** the ciphertext is unrecoverable from the first irreversible step onward,
  and anything the sweep could not reach is named rather than assumed gone.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | The user chooses erase and reads what it destroys | User | Settings | `FR-058` |
| 2 | Biometric authentication | User | BiometricPrompt | `SEC-002`, `UC-036-E1` |
| 3 | A typed confirmation phrase | User | Erase dialog | `VAL-019` |
| 4 | **The wrapped database key is destroyed first** | System | Keystore, `:core:crypto` | `SEC-006`, `BR-015` |
| 5 | Database files, attachments and caches are removed | System | Erase repository | `FR-058` |
| 6 | Scheduled work is cancelled and the consent ledger is cleared | System | WorkManager, DataStore | `FR-058` |
| 7 | A report names anything unreachable — a file on removable storage, say | System | Erase screen | `UC-036-F1` |

**Why the order is not negotiable.** If the sweep is interrupted after step 4, the data
is already unreadable. Any other order leaves a window in which the files are gone but
readable copies could survive (`ADR-0060`).

### FLOW-009 — Ask a question

- **Trigger:** the user opens Chat and asks something in words.
- **Actors:** User, the chat engine, the on-device LLM, the guardrail.
- **Systems touched:** `:domain:engines:chat`, the tool registry, `:ml:llm`,
  `ai/chat/guardrail.md`, `ENT-035`.
- **Outcome:** an answer in plain language in which every figure was computed by a
  deterministic engine — or an explicit refusal.

| # | Step | Actor | System | IDs |
|---|---|---|---|---|
| 1 | The question is planned into tool calls | System | Chat engine | `FR-054` |
| 2 | Only tools in the registry may run; nothing else is callable | System | Tool registry | `FR-077`, `AI-ARC-004` |
| 3 | Each tool returns an engine result with its provenance | System | Engines | `BR-013` |
| 4 | Figures are rendered to words by the allowlisted renderers | System | Verbaliser | `BR-012`, `ADR-0048` |
| 5 | The model composes a sentence from those rendered words only | On-device LLM | `:ml:llm` | `P-03`, `BR-011` |
| 6 | The guardrail checks every figure in the output against what the engines produced | System | Guardrail | `FR-076`, `AI-ARC-004` |
| 7 | The reply is shown with its tool calls as sources, and stored | System | Chat UI, `ENT-035` | `FR-054`, `P-02` |

**The two ways it ends without prose.** No tool can answer — chat says so and names
what it can answer instead (`UC-033-E1`). Or the model is unavailable or too slow, and
the rendered figures are shown without a sentence wrapped round them (`UC-033-F2`).

### FLOW-010 — Release

- **Trigger:** a promotion PR into `stage` or `main`.
- **Actors:** Maintainer.
- **Systems touched:** Gradle, GitHub Actions, an emulator or device, SonarQube.
- **Outcome:** a build that passed every gate, or a promotion that is blocked with the
  failing gate named.

| # | Step | Gate | Command | IDs |
|---|---|---|---|---|
| 1 | Unit tests across every module, including the pure-Kotlin ones | Build | `./gradlew unitTests` | `NFR-012`, DoD |
| 2 | Coverage floors — 85% engines, 100% money math | Build | `./gradlew koverVerify` | `NFR-012` |
| 3 | ktlint, detekt, Android lint and the six custom detectors | Build | `./gradlew lintDebug :lint` | `NFR-013`, `ARC-002`, `ARC-006` |
| 4 | AI evaluation sets against frozen labelled data | Build | `./gradlew aiEval` | `NFR-019`, `FR-060` |
| 5 | Paparazzi screenshot diff in light, dark and 200% font | Build | `./gradlew verifyPaparazziDebug` | `NFR-010`, `ADR-0082` |
| 6 | Dependency vulnerability scan of what actually ships | Build | OSV gate | `SEC-007` |
| 7 | Offline smoke — every core feature in airplane mode | Device | `./gradlew offlineSmoke` | `P-04`, `NFR-009` |
| 8 | **Backup restore drill on real hardware** | Device | `./gradlew restoreDrill` | `DRL-001`, `FR-088` |
| 9 | SonarQube clean, with the file and ncloc denominator checked | Pre-commit | `./gradlew sonarAnalysis` | `ADR-0081` |

**Which of these actually block.** Steps 1–6 fail the build. Steps 7–9 are
agent-followed and documented as such in `CLAUDE.md` §8.1 and §10 — the repository
says plainly that nothing in Gradle fails because somebody skipped them.

---
## 2. Use-case index

Every use case is declared here once, then detailed in §3.

| UC | Name | Actor | Requirements | Flow |
|---|---|---|---|---|
| UC-001 | Complete onboarding | User | FR-001, FR-003, FR-005 | FLOW-001 |
| UC-002 | Seed the plan with quick setup | User | FR-002 | FLOW-001 |
| UC-003 | Explore in demo mode | User | FR-004 | — |
| UC-004 | Read the dashboard | User | FR-006, FR-007, FR-009, FR-012, FR-083 | FLOW-001 |
| UC-005 | Hide the amounts | User | FR-008, FR-086 | — |
| UC-006 | Glance at the widget | User | FR-011 | — |
| UC-007 | Record a transaction | User | FR-013, FR-014, FR-021 | FLOW-001 |
| UC-008 | Move money between accounts | User | FR-015 | — |
| UC-009 | Split a bill | User | FR-016 | — |
| UC-010 | Categorise, and correct | User, classifier | FR-017, FR-060 | — |
| UC-011 | Confirm a recurring series | User | FR-018 | — |
| UC-012 | Find a transaction | User | FR-019, FR-020 | — |
| UC-013 | Date something in the future | User, scheduler | FR-022, FR-094 | — |
| UC-014 | Scan a receipt | User, ML Kit | FR-023…FR-028, FR-024 | FLOW-002 |
| UC-015 | Set and watch a budget | User | FR-029, FR-030, FR-031 | — |
| UC-016 | Be warned about a budget | System, user | FR-032 | FLOW-005 |
| UC-017 | Review a closed month | User | FR-033 | FLOW-005 |
| UC-018 | Create a goal | User | FR-034, FR-035, FR-072 | — |
| UC-019 | Discover that the goals do not fit | User | FR-036, FR-038 | — |
| UC-020 | Evidence a goal contribution | User | FR-037 | — |
| UC-021 | Keep the accounts | User | FR-039, FR-045 | — |
| UC-022 | Understand a credit card | User | FR-040 | — |
| UC-023 | See what a loan really costs | User | FR-041 | — |
| UC-024 | Value an asset that has a market price | User, market worker | FR-042, FR-073 | — |
| UC-025 | Watch net worth over time | User, snapshot worker | FR-043 | — |
| UC-026 | Reconcile with reality | User, integrity worker | FR-044, FR-095 | — |
| UC-027 | See a holding's real return | User | FR-046 | — |
| UC-028 | Check how the portfolio is spread | User | FR-047, FR-066 | — |
| UC-029 | Know when the vehicle is due | User | FR-048, FR-049, FR-050, FR-067 | — |
| UC-030 | Open the advisor | User | FR-051, FR-055 | — |
| UC-031 | Work the insight feed | User | FR-052, FR-075 | — |
| UC-032 | Ask whether a purchase fits | User | FR-053, FR-069 | FLOW-003 |
| UC-033 | Ask a question in words | User | FR-054, FR-076, FR-077 | FLOW-009 |
| UC-034 | Change a setting | User | FR-056 | — |
| UC-035 | Take the data out, and bring it back | User | FR-057 | FLOW-006 |
| UC-036 | Erase everything | User | FR-058 | FLOW-008 |
| UC-037 | Grant and revoke a consent | User | FR-059 | FLOW-007 |
| UC-038 | Learn what recurs and what a rupee became | System | FR-061, FR-062 | — |
| UC-039 | See the next ninety days | System, user | FR-063, FR-064 | FLOW-004 |
| UC-040 | Size the emergency fund | System, user | FR-065 | — |
| UC-041 | Keep an appliance serviced | User | FR-068 | — |
| UC-042 | Keep a wish out of the ledger | User | FR-070 | — |
| UC-043 | Read the health score | User | FR-071 | — |
| UC-044 | Decide whether to interrupt | System | FR-074 | — |
| UC-045 | Ask whether today is unusual | User | FR-078 | — |
| UC-046 | Send the surplus somewhere | User | FR-079 | — |
| UC-047 | Simulate prepaying a loan | User | FR-080 | — |
| UC-048 | Estimate the tax position | User | FR-081 | — |
| UC-049 | Check whether the cover is enough | User | FR-082 | — |
| UC-050 | Unlock the app | User | FR-084, FR-085 | — |
| UC-051 | Back up, and restore on a new phone | User, maintainer | FR-087, FR-088 | FLOW-006 |
| UC-052 | Leave a record of what was allowed | System | FR-089 | — |
| UC-053 | Use the app in another language | User | FR-090 | — |
| UC-054 | Keep two books on one phone | User | FR-091, FR-092 | — |
| UC-055 | Import a statement | User | FR-093 | — |


---

## 3. Use cases — detail

### UC-001 — Complete onboarding

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-001, FR-003, FR-005 |
| **Business rules** | BR-014, BR-017 |
| **Validation** | VAL-006, VAL-008, VAL-017 |
| **Entities touched** | ENT-001, ENT-002, ENT-003, ENT-013 |
| **Flow** | FLOW-001 |
| **Preconditions** | A fresh install; no profile row exists |
| **Postconditions (success)** | A profile, a security method and one account exist; the SMS decision is recorded whichever way it went |
| **Frequency** | Once per install |

**Main flow**

1. The welcome screen states the privacy pledge: nothing leaves the device without consent (`P-01`).
2. The user names the profile and picks the currency and number format; the profile's time zone is captured here, because every later calendar decision resolves in it (`TIM-001`).
3. The user sets up the app lock — BiometricPrompt class 3 where the hardware allows, a PIN otherwise.
4. The SMS step explains exactly what would be read, shows a worked example, and offers skip with equal weight.
5. The user adds a first account with its opening balance, which is the only balance the app is ever told rather than deriving (`BR-007`).
6. The dashboard opens, within the three minutes `FR-005` allows.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-001-A1 | step 4 | The user skips quick setup | Budgets and the emergency-fund target stay unseeded until set by hand; no envelope is invented |
| UC-001-A2 | step 3 | The device has no biometric hardware or no enrolment | The PIN is the only method offered, and the screen says why rather than showing a disabled control |
| UC-001-A3 | step 1 | The user chooses demo mode instead | `UC-003` runs; no profile is created |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-001-E1 | step 2 | A blank profile name | The step is blocked with the field flagged | VAL-008 |
| UC-001-E2 | step 5 | A missing or non-numeric opening balance | The step is blocked with the field flagged | VAL-006 |
| UC-001-E3 | step 3 | The user denies biometric enrolment mid-flow | The step falls back to a PIN rather than failing the flow | VAL-017 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-001-F1 | Keystore key generation fails | The crypto call returns an error before any row is written | Onboarding stops at the security step with an explicit error | Retry is a clean first run | None — no profile row was written |
| UC-001-F2 | The process dies between steps | Next launch finds no completed profile | Onboarding restarts | Restart from step 1 | None — each step is one transaction |
| UC-001-F3 | StrongBox is absent on the device | The key request falls back at generation time | Nothing visible; the key is still hardware-backed where possible | None needed | A key wrapped by the available Keystore tier |

### UC-002 — Seed the plan with quick setup

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-002 |
| **Business rules** | BR-016, BR-018 |
| **Validation** | VAL-011 |
| **Entities touched** | ENT-009, ENT-022 |
| **Flow** | FLOW-001 |
| **Preconditions** | Onboarding reached the quick-setup step |
| **Postconditions (success)** | Budget rows and an emergency-fund target exist as real rows, not as remembered answers (ADR-0004) |
| **Frequency** | Once per profile |

**Main flow**

1. The user enters monthly income.
2. The user enters rent or EMI.
3. The user enters typical monthly savings.
4. The engine derives an envelope per nature and an emergency-fund target from the named rule rows.
5. Every derived row is written in one transaction.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-002-A1 | step 3 | The user enters income only | The engine seeds what that supports and leaves the rest unset rather than guessing |
| UC-002-A2 | step 5 | A budget already exists for a category | The existing row wins; quick setup never overwrites a figure the user chose |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-002-E1 | step 3 | Savings exceed income | The combination is refused and the screen says which figure to change | VAL-011 |
| UC-002-E2 | step 1 | Income of zero | Seeding is skipped; an envelope derived from zero would be meaningless | VAL-011 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-002-F1 | The write fails part-way | Transaction abort | The user is returned to the step with their figures intact | Retry | None — the seed is one transaction (BR-016) |
| UC-002-F2 | A threshold is hardcoded rather than read from `ai/` | A test asserts the typed mirror matches the data row | None | Build failure before release | None (ADR-0005, ADR-0017) |

### UC-003 — Explore in demo mode

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-004 |
| **Business rules** | BR-005, BR-006 |
| **Validation** | — |
| **Entities touched** | ENT-002, and every profile-scoped table under the demo `profile_id` |
| **Flow** | — |
| **Preconditions** | None — demo mode needs no profile and no security setup |
| **Postconditions (success)** | Demo rows exist under their own `profile_id`; leaving hard-deletes every one of them |
| **Frequency** | Rare — an evaluation path, not a daily one |

**Main flow**

1. The user picks demo mode from the welcome screen.
2. A sample profile with realistic Indian data is generated under a dedicated `profile_id`.
3. Every screen works against it, including the engines and the advisor.
4. Exiting demo mode hard-deletes every demo row — the one place the app does not soft-delete.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-003-A1 | step 3 | The user creates a real profile while demo data exists | The two never mix, because every query is scoped by `profile_id` (BR-006) |
| UC-003-A2 | step 4 | The user re-enters demo mode later | A fresh sample is generated; nothing from the earlier session survives |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-003-E1 | step 3 | The user tries to export from demo mode | Refused — an archive of fictional data would be indistinguishable from their own later | VAL-020 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-003-F1 | The hard delete is interrupted | The demo profile is re-detected on next launch | A prompt to finish clearing the sample | The delete is retried | Demo rows under the demo `profile_id`, which can never be mistaken for real data (ADR-0006) |

### UC-004 — Read the dashboard

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-006, FR-007, FR-009, FR-012, FR-083 |
| **Business rules** | BR-011, BR-013 |
| **Validation** | — |
| **Entities touched** | ENT-003, ENT-004, ENT-009, ENT-014, ENT-022, ENT-025 (all reads) |
| **Flow** | FLOW-001 |
| **Preconditions** | The app is unlocked and one profile is selected |
| **Postconditions (success)** | None — this is a read. The screen's own state is not persisted beyond the card layout |
| **Frequency** | Several times a day; this is the app's front door |

**Main flow**

1. The user opens the app, past the lock gate.
2. Net worth with its 30-day sparkline, from the snapshot series.
3. Safe-to-Spend today, with a "why" link to its inputs.
4. Month-to-date spend against budget.
5. Obligations due in the next 14 days.
6. The top three insights from the feed.
7. Goal progress chips.
8. Any figure taps through to the screen that explains it (`FR-007`).

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-004-A1 | step 2 | A new profile with no history | Every card states what it needs rather than showing a zero |
| UC-004-A2 | step 1 | The user pulls to refresh | Insights recompute; market data refreshes only when online and consented, and carries an "as of" label |
| UC-004-A3 | step 7 | The user reorders or hides cards in edit mode | The layout is stored per profile (`FR-010`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-004-E1 | step 3 | No income is declared, so Safe-to-Spend has no basis | The card names the missing input and links to it, rather than showing ₹0 | — |
| UC-004-E2 | step 5 | No obligations in the window | The card says the next 14 days are clear, which is information, not an empty state | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-004-F1 | An engine throws | A typed `Result` at the repository boundary | That one card renders an error state; the rest of the dashboard still draws | Pull to refresh | None |
| UC-004-F2 | The database cannot be opened because the app is locked | The lock gate is checked before the database provider builds | The user is sent to the lock screen | Unlock | None (ADR-0003) |
| UC-004-F3 | The dashboard exceeds the 500 ms budget on a mid-range device | A macrobenchmark against `NFR-001` | Slower first paint | Profiling; cards render independently so no card blocks another | None |

### UC-005 — Hide the amounts

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-008, FR-086 |
| **Business rules** | BR-014 |
| **Validation** | — |
| **Entities touched** | None — the state lives in Proto DataStore |
| **Flow** | — |
| **Preconditions** | Any screen showing a monetary figure |
| **Postconditions (success)** | Every amount in the app and in the widget is masked, and the state persists for the session |
| **Frequency** | Situational — in public, on a shared screen |

**Main flow**

1. The user taps the eye control.
2. Every amount becomes a fixed-width mask, so the width itself leaks nothing about the magnitude.
3. `FLAG_SECURE` is set, blocking screenshots and the recents thumbnail.
4. The widget masks too, because it renders from the same state.
5. The state persists for the session.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-005-A1 | step 3 | The user has deliberately enabled the screenshot setting | The `FLAG_SECURE` guard relaxes only while that setting is on |
| UC-005-A2 | step 5 | The app is backgrounded and returns | The mask survives; it is a session state, not a per-screen one |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-005-E1 | step 2 | A screen renders a figure without going through the masked formatter | The figure would leak; a screenshot test over every screen is what catches it (ADR-0082) | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-005-F1 | The blur state cannot be read from DataStore | The read returns an error | The app fails **closed** — masked | Retry on next read | None; showing amounts by accident is the worse error (ADR-0022) |

### UC-006 — Glance at the widget

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-011 |
| **Business rules** | — |
| **Validation** | — |
| **Entities touched** | None at render time — Glance state only |
| **Flow** | — |
| **Preconditions** | The widget is placed on the home screen |
| **Postconditions (success)** | None — a read |
| **Frequency** | Passive; every time the user looks at their home screen |

**Main flow**

1. The widget sits on the home screen.
2. A worker computes Safe-to-Spend and net worth and writes them into Glance state.
3. The widget renders from that state, with no database access on the render path.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-006-A1 | step 3 | The privacy blur is on | The widget shows masks (`UC-005`) |
| UC-006-A2 | step 2 | The worker has not run since the last change | The widget shows the last computed figures; staleness is bounded by the worker's cadence |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-006-E1 | step 3 | No figure has ever been computed | The widget shows its empty state rather than a zero | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-006-F1 | The app is locked, so the encrypted database would throw | The render path never touches Room | The widget still renders from Glance state | None needed | None (ADR-0024) |
| UC-006-F2 | The worker is deferred by Doze | The written state's timestamp is older than the cadence | Figures are slightly stale | The next worker run | None |

### UC-007 — Record a transaction

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-013, FR-014, FR-021 |
| **Business rules** | BR-001, BR-003, BR-013 |
| **Validation** | VAL-001, VAL-002, VAL-003 |
| **Entities touched** | ENT-004, ENT-008, ENT-005, ENT-006, ENT-007, ENT-015 |
| **Flow** | FLOW-001 |
| **Preconditions** | At least one account exists |
| **Postconditions (success)** | One transaction row, classified, with `source` recorded and its provenance attached |
| **Frequency** | The most frequent write in the app — several times a day |

**Main flow**

1. The user taps the FAB from any screen.
2. The amount is entered on a numeric-first keypad, in `Long` paise throughout (`MNY-001`).
3. A suggested category is accepted.
4. Save writes one row with `source = manual`.
5. Classification runs on the saved row.
6. The insight orchestrator is nudged and debounces.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-007-A1 | step 3 | The user expands splits, tags, a note or an attachment | The extra rows are written with the parent in one transaction (`UC-009`, BR-016) |
| UC-007-A2 | step 2 | The user picks income or transfer instead of expense | Type is derived from the leg, never supplied (`UC-008`, BR-009) |
| UC-007-A3 | step 2 | The user dates the transaction ahead | It is excluded from actuals and included in the forecast (`UC-013`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-007-E1 | step 2 | A zero or empty amount | Save is refused with the field flagged | VAL-001 |
| UC-007-E2 | step 1 | No account exists yet | The flow offers to create one rather than dead-ending | VAL-003 |
| UC-007-E3 | step 2 | A date outside the accepted range | Save is refused and the range is stated | VAL-002 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-007-F1 | The insert fails | The repository returns a typed error | The sheet stays open with the values intact and the error is shown | Retry from the open sheet | None |
| UC-007-F2 | Classification throws after the row is saved | The classification call is separate from the insert | The transaction appears uncategorised | The user categorises, or a later pass does | A valid, uncategorised transaction — capture never depends on inference |
| UC-007-F3 | A `Double` is introduced into the amount path | `CfoMoneyAsFloatingPoint` | None | Build failure before release | None (ADR-0001) |

### UC-008 — Move money between accounts

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-015 |
| **Business rules** | BR-009, BR-016 |
| **Validation** | VAL-005 |
| **Entities touched** | ENT-004 (two rows sharing a `transfer_id`), ENT-003 |
| **Flow** | — |
| **Preconditions** | Two distinct accounts exist |
| **Postconditions (success)** | Exactly two transaction rows share one `transfer_id`; both balances move; neither leg can exist alone |
| **Frequency** | Weekly to monthly for most users |

**Main flow**

1. The user picks transfer in the add sheet.
2. Source, destination and amount are entered.
3. Save writes two legs sharing one `transfer_id` inside one transaction.
4. Both account balances move, each derived from its own transactions.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-008-A1 | step 3 | The destination is a goal's funding account | Evidenced goal progress advances (`UC-020`) |
| UC-008-A2 | step 2 | The transfer is dated ahead | Both legs carry the same date, so neither side posts early (`UC-013-E1`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-008-E1 | step 2 | Source equals destination | Refused | VAL-005 |
| UC-008-E2 | step 2 | One side is an archived account | Refused, with the archive offered for reactivation | VAL-003 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-008-F1 | The second leg fails to write | Transaction abort | "Could not record the transfer" with the values intact | Retry | None — a one-legged transfer is unrepresentable (BR-016) |
| UC-008-F2 | One leg is deleted by a later bug or an import | The nightly integrity job finds the orphan | The discrepancy is raised as an adjustment prompt | The delete path removes both by `transfer_id`; the job raises what slipped through | An orphan leg, named rather than silent (`FR-095`) |

### UC-009 — Split a bill

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-016 |
| **Business rules** | BR-001, BR-008 |
| **Validation** | VAL-004 |
| **Entities touched** | ENT-005, ENT-004, ENT-008 |
| **Flow** | — |
| **Preconditions** | A transaction being created or edited |
| **Postconditions (success)** | N split lines whose amounts sum **exactly** to the parent, each with its own category |
| **Frequency** | Occasional — a shared bill, a mixed basket |

**Main flow**

1. The user expands splits on a transaction.
2. Lines are added, each with its own category.
3. The remainder is distributed largest-remainder, not `HALF_EVEN` per line.
4. The lines sum exactly to the parent amount, with no drift.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-009-A1 | step 2 | The user splits by percentage | The engine converts to paise and still makes the lines sum exactly |
| UC-009-A2 | step 2 | The user removes a line after entering several | The remainder is redistributed; the sum identity still holds |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-009-E1 | step 4 | The lines do not sum to the parent | Save is refused with the difference named | VAL-004 |
| UC-009-E2 | step 2 | A line with no category | Allowed — a line without a category is still a line; the parent's category does not silently fill it | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-009-F1 | A rounding path produces a one-paisa drift | A property test asserts the sum identity over generated inputs | None | Build failure before release | None (ADR-0009) |
| UC-009-F2 | The lines write but the parent update fails | Transaction abort | The split is not saved | Retry | None (BR-016) |

### UC-010 — Categorise, and correct

| | |
|---|---|
| **Actor** | User, the classification engine |
| **Implements** | FR-017, FR-060 |
| **Business rules** | BR-018, and `P-02` |
| **Validation** | VAL-009 |
| **Entities touched** | ENT-004, ENT-008 |
| **Flow** | FLOW-001 |
| **Preconditions** | A saved transaction |
| **Postconditions (success)** | The transaction carries a category, a confidence and the evidence that produced it; a correction is remembered for that merchant |
| **Frequency** | Once per transaction, so as often as UC-007 |

**Main flow**

1. A transaction is saved.
2. Stage 1 maps the merchant to a category from the knowledge base.
3. A confidence and the evidence — which rule or mapping fired — are attached.
4. The user accepts or corrects.
5. A correction is remembered for that merchant and offered against similar past transactions.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-010-A1 | step 2 | The merchant is unknown | The lower tier fires on the description, with a lower confidence stated |
| UC-010-A2 | step 5 | The user accepts the offer to apply the correction backwards | Similar past transactions are recategorised in one undoable batch (`FR-020`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-010-E1 | step 2 | No tier matches | The transaction stays uncategorised and is shown as such — an invented category is worse than none | — |
| UC-010-E2 | step 4 | The user corrects to a category that does not exist | The category is created first, with its name validated | VAL-009 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-010-F1 | The knowledge base and its typed mirror disagree | `ClassificationKbDriftTest` | None | Build failure before release | None — the two can never diverge in a shipped binary (ADR-0014) |
| UC-010-F2 | Accuracy falls below the frozen set's 92% floor | `./gradlew aiEval` | None | The merge is blocked | None (`NFR-019`) |

### UC-011 — Confirm a recurring series

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-018 |
| **Business rules** | BR-018, and `P-07` |
| **Validation** | — |
| **Entities touched** | ENT-012, ENT-004 |
| **Flow** | — |
| **Preconditions** | Two or more transactions matching on merchant, amount and cadence |
| **Postconditions (success)** | A `recurring_rule` row exists with its cadence and next due date — created only by confirmation, never automatically |
| **Frequency** | A handful of times in the first months, then rarely |

**Main flow**

1. Two or more similar transactions match on merchant, amount and cadence.
2. A series is proposed, with the evidence that produced it.
3. The user confirms, edits or dismisses.
4. A `recurring_rule` row is created on confirmation.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-011-A1 | step 3 | The user edits the cadence before confirming | The edited cadence is stored, not the detected one |
| UC-011-A2 | step 3 | The user dismisses | Nothing is written, and the same series is not re-proposed from the same evidence |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-011-E1 | step 2 | The amount varies beyond tolerance | The proposal states the range rather than a single figure | — |
| UC-011-E2 | step 2 | The cadence is irregular | No series is proposed; a false series would mislead the forecast | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-011-F1 | The detector proposes a duplicate of an existing rule | The rule's identity is checked before proposing | Nothing is shown | None needed | None |
| UC-011-F2 | The recurring-rules manager that `FR-056` names does not exist | Traced in `GAP-010` | A confirmed rule cannot be edited from Settings | Edit through the proposal path | A rule the user cannot reach to change (`GAP-010`) |

### UC-012 — Find a transaction

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-019, FR-020 |
| **Business rules** | BR-005, BR-006 |
| **Validation** | — |
| **Entities touched** | ENT-004, ENT-006, ENT-007, ENT-008, ENT-003 (all reads, plus soft-delete writes) |
| **Flow** | — |
| **Preconditions** | Transactions exist |
| **Postconditions (success)** | None for a search; a bulk edit writes categories, tags or soft deletes with an undo window |
| **Frequency** | Weekly, and whenever a figure is questioned |

**Main flow**

1. Search by payee, note, amount or tag.
2. Filter by date, account, category, type or amount range.
3. Results group by day with per-day totals.
4. Paging loads more on scroll.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-012-A1 | step 3 | The user multi-selects | Bulk recategorise, retag or delete with an undo snackbar and a seven-day soft delete |
| UC-012-A2 | step 2 | The user arrives from a dashboard figure | The filters arrive pre-set to the figure's scope, so the list explains the number (`FR-007`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-012-E1 | step 3 | No results | The empty state names which filter excluded everything | — |
| UC-012-E2 | step 2 | An amount range with the bounds reversed | The bounds are swapped rather than returning nothing | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-012-F1 | A paging query fails mid-scroll | The paging source reports an error | The list keeps what it has and shows a retry rather than clearing | Retry the page | None |
| UC-012-F2 | A query omits its profile scope | `ProfileScopingTest` | None | Build failure before release | None (BR-006) |

### UC-013 — Date something in the future

| | |
|---|---|
| **Actor** | User, the posting worker |
| **Implements** | FR-022, FR-094 |
| **Business rules** | BR-010 |
| **Validation** | VAL-002 |
| **Entities touched** | ENT-004 |
| **Flow** | — |
| **Preconditions** | A transaction being created |
| **Postconditions (success)** | The row exists, is excluded from actuals until its date, is included in the forecast, and counts as actual on its day whether or not a worker ran |
| **Frequency** | Monthly — rent, EMIs, known bills |

**Main flow**

1. The user dates a transaction ahead.
2. It is excluded from actuals and included in the forecast.
3. On its day it counts as actual, decided by the date rather than by a posting event.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-013-A1 | step 1 | The user back-dates instead | The net-worth series recomputes the affected days rather than leaving a step (ADR-0012) |
| UC-013-A2 | step 2 | The future-dated row is edited before its date | The forecast recomputes; nothing has posted, so nothing has to be reversed |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-013-E1 | step 1 | A future-dated transfer | Both legs carry the same date, so neither side posts early | VAL-005 |
| UC-013-E2 | step 1 | A date far beyond the forecast horizon | Accepted and stored, but excluded from the 90-day projection, which says so | VAL-002 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-013-F1 | The posting worker never runs — the device was off for a week | Nothing to detect | Figures are correct anyway | None needed | None: correctness is decided by the date, and the worker only updates derived state (ADR-0010) |
| UC-013-F2 | The device time zone changes while a row sits on the boundary | The month resolves through the profile time zone, not the device's | The row stays in the month the user meant | None needed | None (`TIM-001`) |

### UC-014 — Scan a receipt

| | |
|---|---|
| **Actor** | User, ML Kit |
| **Implements** | FR-023, FR-024, FR-025, FR-026, FR-027, FR-028 |
| **Business rules** | BR-016, and `P-01` |
| **Validation** | VAL-010 |
| **Entities touched** | ENT-004, ENT-015 |
| **Flow** | FLOW-002 |
| **Preconditions** | Camera permission, or a gallery image |
| **Postconditions (success)** | One transaction with `source = ocr` and, unless the user removed it, one encrypted attachment linked by content hash |
| **Frequency** | Daily for users who keep paper receipts |

**Main flow**

1. Capture with the camera, or import from the gallery.
2. On-device text recognition, with nothing leaving the device.
3. Total, date, merchant and best-effort tax and line items are extracted, each with a confidence.
4. The user reviews and corrects; low-confidence fields are flagged.
5. The duplicate guard checks amount within 1% and date within one day.
6. Save writes the transaction and the encrypted image as one unit.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-014-A1 | step 1 | The user imports from the gallery rather than the camera | The same pipeline runs; the source is still recorded as OCR |
| UC-014-A2 | step 6 | The user deletes the image after saving | The transaction is kept and the attachment row is soft-deleted (`FR-027`) |
| UC-014-A3 | step 1 | A multi-page receipt | Pages may be stitched before recognition (`FR-023`, MAY) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-014-E1 | step 4 | No amount or no date was found | Save is refused and the field is flagged | VAL-010 |
| UC-014-E2 | step 5 | A duplicate is detected | A merge is offered instead of creating a second row | — |
| UC-014-E3 | step 1 | Camera permission is denied | Gallery import remains available; the flow does not dead-end | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-014-F1 | Recognition fails on a crumpled receipt | Confidences at or near zero | Every field is editable, so the flow degrades to manual entry | Type the fields | A valid transaction with the image attached |
| UC-014-F2 | The attachment write fails | Transaction abort | Nothing is saved | Retry | None — a receipt row never points at a blob that is not there |
| UC-014-F3 | A blob survives with no row pointing at it | The orphan-blob case is unhandled | Disk use grows silently | Manual clear | An orphan encrypted blob — recorded as `RISK-009`, not fixed (ADR-0078) |

### UC-015 — Set and watch a budget

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-029, FR-030, FR-031 |
| **Business rules** | BR-018, BR-019 |
| **Validation** | VAL-011 |
| **Entities touched** | ENT-009, ENT-008, ENT-004 |
| **Flow** | — |
| **Preconditions** | At least one category |
| **Postconditions (success)** | One budget row per category per month, with its nature, and optionally a rollover of the unused amount |
| **Frequency** | Monthly, and once at setup |

**Main flow**

1. Pick a category and a month.
2. Accept the suggestion, or type a figure.
3. The screen shows spent, remaining, the daily pace against safe pace, and the projected end-of-month figure.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-015-A1 | step 2 | The user accepts all suggestions at once | One tap per category, written in one batch |
| UC-015-A2 | step 1 | A category group rather than a single category | The envelope covers the group, and the children roll into it (`FR-029`) |
| UC-015-A3 | step 3 | Rollover is enabled | The unused amount carries into the next month's envelope |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-015-E1 | step 1 | A budget already exists for that category and month | Refused by a unique index, with the existing one offered for editing | VAL-011 |
| UC-015-E2 | step 2 | A negative or zero envelope | Refused | VAL-011 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-015-F1 | Fewer than three months of history, so a median is not meaningful | The suggestion engine counts closed months first | The suggestion is withheld and says why | Set the figure by hand | None — nothing is extrapolated from one month |
| UC-015-F2 | The projection assumes an even daily pace that the user does not follow | Visible in the projected figure versus the outcome | The projection is labelled a projection | None needed | None |

### UC-016 — Be warned about a budget

| | |
|---|---|
| **Actor** | The alert worker, then the user |
| **Implements** | FR-032, FR-074 |
| **Business rules** | BR-019 |
| **Validation** | — |
| **Entities touched** | ENT-010, ENT-009, ENT-026 |
| **Flow** | FLOW-005 |
| **Preconditions** | A budget exists for the current month, with spend against it |
| **Postconditions (success)** | One alert per band per month, claimed in `budget_alert` so it cannot repeat |
| **Frequency** | At most twice per budget per month — 80% and 100% |

**Main flow**

1. The alert worker runs.
2. Spend crosses 80% of the envelope.
3. The notification gate checks caps, quiet hours and prior claims.
4. One warning is delivered, and the band is claimed.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-016-A1 | step 2 | Spend crosses 100% later in the same month | A second, different alert fires once, under its own band claim |
| UC-016-A2 | step 2 | The projected overshoot exceeds 10% before the 20th | A pace alert fires, which is a third distinct type (`FR-032`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-016-E1 | step 3 | The band was already claimed this month | Nothing is delivered | — |
| UC-016-E2 | step 3 | The crossing happens inside quiet hours | A non-critical alert waits rather than firing (`UC-044-E1`) | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-016-F1 | The worker is skipped by Doze for a day | The claim is keyed by band and month | The alert fires late rather than twice or never | The next worker run | A claim row recording when it actually fired |
| UC-016-F2 | Two worker runs overlap | The claim is written in the same transaction as the delivery decision | One alert | None needed | One claim row |

### UC-017 — Review a closed month

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-033 |
| **Business rules** | BR-018 |
| **Validation** | — |
| **Entities touched** | ENT-011, ENT-009, ENT-004 |
| **Flow** | FLOW-005 |
| **Preconditions** | A month has closed in the profile's time zone |
| **Postconditions (success)** | Exactly one review row for `(profile, month)`, and optionally next month's budget rows |
| **Frequency** | Monthly |

**Main flow**

1. The month closes.
2. One review card is minted, keyed by profile and month.
3. Wins and misses per envelope are summarised.
4. Next month's numbers are proposed.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-017-A1 | step 4 | The user accepts the proposed numbers | Next month's budgets are written in one transaction |
| UC-017-A2 | step 2 | The user opens the app weeks after the month closed | The card is minted on first run after the boundary, not on the first of the month exactly |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-017-E1 | step 3 | The month had no spend | The card says so rather than reporting a perfect score | — |
| UC-017-E2 | step 3 | No budgets existed for the month | The card reports the spend and says there was nothing to measure it against | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-017-F1 | The card is minted twice by two worker runs | The `(profile, month)` unique key | One card | None needed | One row — a second mint is impossible (ADR-0020) |
| UC-017-F2 | Six envelopes went badly and each would interrupt | One card covers the whole month by design | One interruption | None needed | One row |

### UC-018 — Create a goal

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-034, FR-035, FR-072 |
| **Business rules** | BR-018, and `P-02` |
| **Validation** | VAL-012 |
| **Entities touched** | ENT-022, ENT-024, ENT-003 |
| **Flow** | — |
| **Preconditions** | A profile exists; the emergency fund is a system goal and is always present |
| **Postconditions (success)** | A goal row with target, optional date, priority and funding accounts, plus a computed required monthly contribution |
| **Frequency** | A few times a year |

**Main flow**

1. Pick a type — emergency fund, purchase, travel, home down-payment, education, retirement, debt payoff or custom.
2. Enter the target amount and, optionally, a target date.
3. Set the priority and the funding accounts.
4. The engine computes the required monthly contribution and the ETA.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-018-A1 | step 2 | An open-ended goal with no date | The engine reports an ETA from the current contribution rather than a required monthly |
| UC-018-A2 | step 1 | The goal comes from a purchase verdict | The price is carried across from the trace (`UC-032-A1`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-018-E1 | step 2 | A target date in the past | Refused | VAL-012 |
| UC-018-E2 | step 2 | A target of zero | Refused | VAL-012 |
| UC-018-E3 | step 3 | No funding account chosen | Allowed; progress can then only be declared, not evidenced (`UC-020-A1`) | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-018-F1 | The user expects compounding on the target | The engine assumes **no** rate of return, because no rate exists anywhere in `ai/` | The screen states the assumption | None needed | None (ADR-0033) |
| UC-018-F2 | The required monthly exceeds any plausible surplus | Feasibility runs against the forecast | The infeasibility is reported with three levers (`UC-019`) | Change date, target or contribution | A goal the app says does not fit |

### UC-019 — Discover that the goals do not fit

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-036, FR-038 |
| **Business rules** | BR-023 |
| **Validation** | — |
| **Entities touched** | ENT-022, ENT-023 (reads), the forecast engine's output |
| **Flow** | — |
| **Preconditions** | Two or more goals with required contributions, and a forecast surplus to test them against |
| **Postconditions (success)** | None stored — the split is derived; what changes is what the user decides |
| **Frequency** | Whenever a goal is added or re-prioritised |

**Main flow**

1. Combined required contributions exceed the forecast surplus.
2. Feasibility reports the gap.
3. The waterfall ranks the goals and splits the surplus.
4. Three levers are offered per goal — extend the date, reduce the target, increase the contribution.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-019-A1 | step 3 | The user re-prioritises | The split recomputes from the new ranking |
| UC-019-A2 | step 4 | The user takes a lever on one goal | Only that goal changes; the others keep their plans |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-019-E1 | step 1 | The surplus is negative | The screen says the shortfall is in the budget, not in the goals, and links there | — |
| UC-019-E2 | step 1 | Only one goal exists | No conflict; feasibility still reports whether that one fits | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-019-F1 | The forecast has too little history to produce a surplus | The forecast reports insufficient history | An observed P50 is substituted and labelled as such | More history | None (ADR-0035) |
| UC-019-F2 | The goal split and the surplus waterfall could disagree about the same rupee | The ranking is the base and the goal split consumes it, in that order | One consistent figure | None needed | None (ADR-0038) |

### UC-020 — Evidence a goal contribution

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-037 |
| **Business rules** | BR-027 |
| **Validation** | — |
| **Entities touched** | ENT-023, ENT-022, ENT-004 |
| **Flow** | — |
| **Preconditions** | A goal, and a transaction in one of its funding accounts |
| **Postconditions (success)** | A contribution row linked to the transaction; evidenced and declared progress are stored and shown separately |
| **Frequency** | Monthly per funded goal |

**Main flow**

1. A transaction lands in a funding account.
2. The user links it to a goal.
3. Evidenced progress rises.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-020-A1 | step 2 | The user declares progress with no transaction | It is stored separately and shown separately — the two are never merged |
| UC-020-A2 | step 1 | The transaction is a transfer into the funding account | The destination leg is what evidences the contribution (`UC-008-A1`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-020-E1 | step 2 | The linked transaction is later deleted | The contribution is removed with it and progress falls back | — |
| UC-020-E2 | step 2 | The transaction is already linked to another goal | Refused; one transaction evidences one goal | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-020-F1 | Evidenced and declared progress disagree | They are never summed into one figure | Both are shown, so the disagreement is visible | The user reconciles | Two honest figures rather than one invented one (ADR-0036) |

### UC-021 — Keep the accounts

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-039, FR-045 |
| **Business rules** | BR-006, BR-007 |
| **Validation** | VAL-007, VAL-008 |
| **Entities touched** | ENT-003, ENT-017, ENT-018, ENT-031 |
| **Flow** | — |
| **Preconditions** | A profile exists |
| **Postconditions (success)** | An account of one of the eleven types, with its opening balance; archiving keeps history and leaves active totals |
| **Frequency** | A handful at setup, then rarely |

**Main flow**

1. The user creates an account of any of the eleven types — bank, cash, credit card, loan, investment, gold, crypto, property, vehicle, receivable, payable.
2. It appears under its section with a subtotal.
3. Editing and archiving are available from the account screen.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-021-A1 | step 3 | The user archives a closed account | History stays readable and the balance leaves active totals (`FR-045`) |
| UC-021-A2 | step 1 | The type is credit card or loan | A one-to-one terms row is created, keyed by `account_id` (`UC-022`, `UC-023`) |
| UC-021-A3 | step 1 | The type is vehicle | A vehicle profile may be attached, or may exist without an account (`UC-029`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-021-E1 | step 1 | A duplicate account name within one profile | Refused by a unique index | VAL-008 |
| UC-021-E2 | step 1 | An unrecognised type | Refused at the UI, which offers only the eleven | VAL-007 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-021-F1 | An unknown `type` string arrives from an archive written by a newer version | The column carries no CHECK constraint, so the row loads | The UI shows it as an unrecognised type rather than crashing | Import refuses an archive whose schema version it cannot read | A loadable row with a type the UI names as unknown (VAL-020) |
| UC-021-F2 | A stored balance drifts from the ledger | The nightly integrity job | An adjustment prompt | `UC-026` | A derived balance that is still the truth (DB-001) |

### UC-022 — Understand a credit card

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-040 |
| **Business rules** | BR-002, BR-020 |
| **Validation** | VAL-013 |
| **Entities touched** | ENT-017, ENT-019, ENT-003, ENT-004 |
| **Flow** | — |
| **Preconditions** | A credit-card account |
| **Postconditions (success)** | The cycle, the unbilled amount, utilisation and the due date are derivable; at most one reminder per statement cycle is claimed |
| **Frequency** | Monthly per card |

**Main flow**

1. Limit, statement day and due day are entered.
2. The engine derives the current cycle, the unbilled amount, utilisation and the due date.
3. Utilisation feeds the health score (`UC-043`).

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-022-A1 | step 2 | A statement is due in this cycle | A reminder is raised, claimed once per cycle in `card_alert` |
| UC-022-A2 | step 2 | The card is paid in full before the due date | The reminder is satisfied and not repeated |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-022-E1 | step 1 | A statement day of 31 in a 30-day month | The cycle resolves to the month's last day rather than failing | VAL-013 |
| UC-022-E2 | step 1 | A due day earlier in the month than the statement day | Accepted — the due date falls in the following month, which is how cards work | VAL-013 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-022-F1 | A cycle straddles two calendar months, so a month-keyed reminder would fire twice | The claim is keyed by `cycle_start_iso_date`, not by month | One reminder | None needed | One claim row (ADR-0025) |
| UC-022-F2 | Utilisation computed in floating point would drift | Amounts are `Long` paise and the ratio is basis points | Exact figures | None needed | None (BR-001, BR-002) |

### UC-023 — See what a loan really costs

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-041 |
| **Business rules** | BR-002, BR-026 |
| **Validation** | VAL-014 |
| **Entities touched** | ENT-018, ENT-003 |
| **Flow** | — |
| **Preconditions** | A loan account with its five terms |
| **Postconditions (success)** | None stored — the schedule is derived on every read, so a stale copy cannot exist |
| **Frequency** | Monthly, and whenever a prepayment is considered |

**Main flow**

1. Principal, rate in basis points, EMI and tenure are entered.
2. The engine derives the amortisation schedule on read.
3. The principal and interest split per instalment and the payoff date are shown.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-023-A1 | step 3 | The user runs the prepayment simulator | It uses this same engine's arithmetic, minting nothing of its own (`UC-047`) |
| UC-023-A2 | step 1 | The rate is revised mid-loan | The schedule re-derives; there is nothing stored to migrate |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-023-E1 | step 2 | An EMI below the monthly interest | The engine says the loan never closes at that EMI rather than looping | VAL-014 |
| UC-023-E2 | step 1 | A tenure of zero or a negative principal | Refused | VAL-014 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-023-F1 | A rate edit would make an earlier stored schedule wrong | There is no stored schedule | Correct figures | None needed | None — five columns, derived every time (ADR-0026) |
| UC-023-F2 | Rounding in the per-instalment split would not sum to the principal | A property test asserts the identity | None | Build failure before release | None |

### UC-024 — Value an asset that has a market price

| | |
|---|---|
| **Actor** | User, the market worker |
| **Implements** | FR-042, FR-073 |
| **Business rules** | BR-028, and `P-04` |
| **Validation** | VAL-015 |
| **Entities touched** | ENT-020, ENT-036, ENT-003 |
| **Flow** | — |
| **Preconditions** | A holding with units; a price observation from the user or the cache |
| **Postconditions (success)** | Value, cost and gain are derivable, with the price's observation date carried so staleness can be labelled |
| **Frequency** | Daily when consented and online; otherwise whenever the user types a price |

**Main flow**

1. A holding carries units and an observed unit price with its date.
2. Value, cost and gain are derived.
3. When online and consented, the price worker refreshes the daily close into the cache.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-024-A1 | step 1 | The user enters the price by hand | The observation date is theirs, and the staleness label uses it |
| UC-024-A2 | step 3 | The device is offline | The cached close is used and labelled "as of <date>" (`FR-012`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-024-E1 | step 2 | No price has ever been observed | The holding is excluded from the allocation denominator and reported as missing coverage, never counted as ₹0 | — |
| UC-024-E2 | step 1 | Units or price of zero | Refused | VAL-015 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-024-F1 | There is no configured host and no certificate pins, which is how the client ships | No socket is opened at all | Every priced screen runs off the cache or reports coverage | Type prices by hand | The cache as it stands (ADR-0030, `GAP-001`) |
| UC-024-F2 | The user revokes MARKET_DATA | The consent gate | Fetching stops; the cached public price is deliberately kept | Re-grant | The cached close — a gold price is a fact about gold, not an inference about the user (BR-028) |

### UC-025 — Watch net worth over time

| | |
|---|---|
| **Actor** | User, the snapshot worker |
| **Implements** | FR-043 |
| **Business rules** | BR-004, BR-007 |
| **Validation** | — |
| **Entities touched** | ENT-014, ENT-003, ENT-004 |
| **Flow** | — |
| **Preconditions** | At least one account |
| **Postconditions (success)** | One immutable snapshot row per date, keyed by date so a second worker run updates rather than duplicates |
| **Frequency** | Nightly, automatically |

**Main flow**

1. The nightly worker writes one snapshot per day.
2. Assets minus liabilities, from the derived balances.
3. The chart ranges over 1M / 6M / 1Y / All.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-025-A1 | step 1 | The user back-dates a transaction | The series recomputes the affected days rather than leaving a step in the chart (ADR-0012) |
| UC-025-A2 | step 3 | The history is shorter than the chosen range | The chart shows what exists and says the range is partial |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-025-E1 | step 1 | A day was missed because the device was off | The chart interpolates nothing and the gap is visible | — |
| UC-025-E2 | step 2 | Liabilities exceed assets | A negative net worth is shown as it is | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-025-F1 | Two snapshots are written for one date by two worker runs | The date is the claim key | One row | None needed | One row — the second write is an update |
| UC-025-F2 | A price-less holding would make the snapshot understate assets | Coverage is reported rather than assumed | The snapshot is drawn with the coverage it had | Supply prices | A snapshot that is honest about what it could value (`UC-024-E1`) |

### UC-026 — Reconcile with reality

| | |
|---|---|
| **Actor** | User, the integrity worker |
| **Implements** | FR-044, FR-095 |
| **Business rules** | BR-007 |
| **Validation** | — |
| **Entities touched** | ENT-003, ENT-004 |
| **Flow** | — |
| **Preconditions** | An account whose derived balance can be compared with a real one |
| **Postconditions (success)** | An adjustment transaction exists; no historical row was edited and no balance was silently mutated |
| **Frequency** | Monthly, or whenever the integrity job raises a discrepancy |

**Main flow**

1. The user enters the real balance from their bank or their wallet.
2. The difference against the derived balance is computed.
3. An adjustment transaction is posted for the difference.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-026-A1 | step 1 | The nightly integrity job finds the discrepancy first | It prompts for the adjustment rather than making one |
| UC-026-A2 | step 3 | The user would rather find the missing transaction | The adjustment is optional; the discrepancy stays visible until resolved |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-026-E1 | step 2 | The difference is zero | Nothing is posted; the screen says the account already agrees | — |
| UC-026-E2 | step 1 | The account is archived | Reconciliation is refused; an archived account has no live balance to agree with | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-026-F1 | A stored balance has drifted from the ledger | The integrity job compares the two | The adjustment restores agreement without editing history | Post the adjustment | A cached column corrected against the derived truth (ADR-0007, DB-001) |
| UC-026-F2 | The adjustment itself is miscategorised and distorts spend analysis | Adjustments carry their own source and are visible as adjustments | Analysis can exclude them | Recategorise | An adjustment that is labelled as one |

### UC-027 — See a holding's real return

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-046 |
| **Business rules** | BR-001, BR-002, BR-013 |
| **Validation** | VAL-015 |
| **Entities touched** | ENT-021, ENT-020 |
| **Flow** | — |
| **Preconditions** | At least one dated lot |
| **Postconditions (success)** | None stored — absolute gain and XIRR are derived, and the same lots always produce the same rate |
| **Frequency** | Monthly, or whenever the portfolio is reviewed |

**Main flow**

1. Lots are recorded with their dates, which is what makes a money-weighted return computable at all.
2. Absolute gain is derived.
3. XIRR is computed by bisection over the daily growth factor.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-027-A1 | step 3 | A single-lot holding | XIRR still answers, and matches the simple annualised figure |
| UC-027-A2 | step 1 | A sell lot is recorded | It enters the cash-flow series with the opposite sign |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-027-E1 | step 3 | All cash flows have the same sign, so no rate exists | The engine reports that rather than returning a number | — |
| UC-027-E2 | step 1 | A lot dated in the future | Refused | VAL-015 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-027-F1 | A naive solver diverges on a large early outflow | A fixed 128 bisections over a literal bracket, with no early exit | The same lots always produce the same rate | None needed | None — reproducible six months from now too (ADR-0028, `AI-ARC-006`) |
| UC-027-F2 | A price-less holding has no current value to measure the return against | Coverage is reported | The return is withheld for that holding | Supply a price | None |

### UC-028 — Check how the portfolio is spread

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-047, FR-066 |
| **Business rules** | BR-021, and `P-02` |
| **Validation** | — |
| **Entities touched** | ENT-020, ENT-003, ENT-036 |
| **Flow** | — |
| **Preconditions** | At least one holding in an investable account |
| **Postconditions (success)** | None stored — allocation and concentration are derived, and a breach cites the rule id and version that fired |
| **Frequency** | Monthly |

**Main flow**

1. The investable accounts form the denominator — deliberately not net worth.
2. Allocation by asset class is computed.
3. Concentration is tested against the rulebook row.
4. A breach cites the rule id and its version in the evidence.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-028-A1 | step 2 | Coverage is partial | The figure is reported with the share of the portfolio that carries a price |
| UC-028-A2 | step 3 | No rule fires | The allocation is still shown; silence from the rulebook is a result |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-028-E1 | step 1 | The portfolio is empty | The screen asks for a holding rather than drawing an empty donut | — |
| UC-028-E2 | step 1 | One holding is the whole portfolio | Concentration is 100%, reported plainly, not softened | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-028-F1 | Including net worth in the denominator would put nearly every user permanently past the 70% line | The denominator is the investable accounts only, by decision | The rule stays meaningful | None needed | None (ADR-0029) |
| UC-028-F2 | An unpriced holding counted as ₹0 would understate concentration | It is excluded and reported as missing coverage | Honest partial coverage | Supply a price | None (`UC-024-E1`) |

### UC-029 — Know when the vehicle is due

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-048, FR-049, FR-050, FR-067 |
| **Business rules** | BR-018 |
| **Validation** | VAL-016 |
| **Entities touched** | ENT-031, ENT-032, ENT-033, ENT-034 |
| **Flow** | — |
| **Preconditions** | A vehicle profile |
| **Postconditions (success)** | A predicted next-service date with a cost range, and renewals on a timeline |
| **Frequency** | Odometer entries monthly; services a few times a year |

**Main flow**

1. The vehicle profile, odometer readings and service history are recorded.
2. Theil–Sen regression over the personal usage index predicts the next service date.
3. A cost range comes from the knowledge base.
4. Renewals — insurance, PUC — appear on a timeline.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-029-A1 | step 2 | A new vehicle with one odometer reading | The class default interval is used, and labelled a default rather than a personal trend |
| UC-029-A2 | step 4 | A renewal is near | It joins the obligations the dashboard shows for the next 14 days (`FR-006`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-029-E1 | step 1 | An odometer reading lower than an earlier one | Refused | VAL-016 |
| UC-029-E2 | step 2 | Readings too sparse for a regression | The class default is used and said to be a default | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-029-F1 | No local service price exists | The knowledge base has no row for the class | A range from the knowledge base, or no quote at all | Record a real service cost | None — it never invents a price (ADR-0052) |
| UC-029-F2 | The fuel log that `FR-049` depends on does not exist | Traced in `GAP-009` | Mileage anomalies are not detected at all | Not available in v1 | A stated gap, not a silent one |

### UC-030 — Open the advisor

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-051, FR-055 |
| **Business rules** | BR-025, and `P-02` |
| **Validation** | — |
| **Entities touched** | ENT-025 (read), plus every engine the signals read |
| **Flow** | — |
| **Preconditions** | The app is unlocked |
| **Postconditions (success)** | None — a read. The disclaimer is shown on every path out of this hub |
| **Frequency** | Weekly |

**Main flow**

1. The health score with its band and the reason it moved.
2. Signal chips drill down into each contribution.
3. The insight feed.
4. The tool grid — purchase advisor, simulators, chat.
5. The disclaimer in the footer: informational, not regulated investment advice.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-030-A1 | step 1 | A sparse profile | The score is reweighted over the signals that exist, and says which it could not read |
| UC-030-A2 | step 4 | The user opens a simulator | It shares the engines rather than re-implementing their arithmetic (`UC-047-F1`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-030-E1 | step 3 | No insight is currently worth showing | The feed says so rather than padding itself | — |
| UC-030-E2 | step 1 | Only one signal is available | The score says so and the band is withheld (`UC-043-E1`) | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-030-F1 | A signal engine fails | The signal returns an error rather than a zero | The score reweights over the rest and names the missing signal | Retry | None — a failed signal is never scored zero (ADR-0045) |
| UC-030-F2 | An output reaches the user without the disclaimer | Asserted by test on the advisor surfaces | None | Build failure before release | None (BR-025) |

### UC-031 — Work the insight feed

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-052, FR-075 |
| **Business rules** | BR-013, and `P-02` |
| **Validation** | — |
| **Entities touched** | ENT-025 |
| **Flow** | FLOW-001 |
| **Preconditions** | At least one engine has published a result |
| **Postconditions (success)** | Each card's state — acted, snoozed, dismissed — is stored against its fingerprint |
| **Frequency** | Daily |

**Main flow**

1. Engines publish results, each with provenance.
2. The orchestrator deduplicates by fingerprint and ranks.
3. Cards show the finding, its evidence, a confidence and at most one action.
4. The user acts, snoozes or dismisses.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-031-A1 | step 4 | A dismissed insight's condition changes materially | It returns under a new fingerprint, rather than being suppressed forever |
| UC-031-A2 | step 3 | Several cards are equally ranked | The order is still deterministic, because ranking is a pure function of the results |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-031-E1 | step 2 | Two engines produce the same finding | The duplicate is collapsed, not shown twice | — |
| UC-031-E2 | step 3 | An engine offers two actions | Only one reaches the card; a card with two actions is a decision the user has not been helped with | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-031-F1 | The ranking is not reproducible across runs | A golden test pins the order | A stable feed | Build failure before release | None (ADR-0046) |
| UC-031-F2 | A card is published with no evidence | `BR-013` requires provenance on every result | The card could not be built | Build failure before release | None |

![Figure 5 — The lifecycle of an insight (ENT-025). The two transitions that are deliberately absent are named in the note.|full](diagrams/state-insight.png)

Source: [diagrams/state-insight.dot](diagrams/state-insight.dot).

### UC-032 — Ask whether a purchase fits

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-053, FR-069 |
| **Business rules** | BR-024, `P-02`, `P-07` |
| **Validation** | VAL-021 |
| **Entities touched** | ENT-027, ENT-028, ENT-029 |
| **Flow** | FLOW-003 |
| **Preconditions** | The app is unlocked; the gates read whatever engines have data |
| **Postconditions (success)** | A verdict, and a trace with one row per gate carrying the figures that gate used |
| **Frequency** | A few times a month |

**Main flow**

1. Item, price, payment method and urgency are entered.
2. The gates run in a fixed order.
3. Each gate reports pass, warn or fail.
4. One verdict follows — Comfortable, Stretch or Not now.
5. The impact strip shows the before and after.
6. The trace is stored.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-032-A1 | step 4 | The verdict is "Not now" | The user creates a goal from it instead, carrying the price across (`UC-018-A2`) |
| UC-032-A2 | step 1 | The question comes from a wishlist item | The interview answers are reused rather than asked again (`UC-042`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-032-E1 | step 1 | A price of zero or an empty item | Refused | VAL-021 |
| UC-032-E2 | step 1 | A price far beyond net worth | Still assessed; the verdict is the answer, not a refusal to answer | VAL-021 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-032-F1 | A gate's input is missing — no forecast yet | The gate reports "cannot assess" | The verdict states which gate abstained rather than passing silently | More history | A trace recording the abstention (ADR-0049) |
| UC-032-F2 | The engines move, making an old verdict unexplainable | The trace stores the figures, not a recomputation | An old verdict still reads correctly | None needed | The trace as it was (`AI-ARC-006`) |

### UC-033 — Ask a question in words

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-054, FR-076, FR-077 |
| **Business rules** | BR-011, BR-012 |
| **Validation** | VAL-022 |
| **Entities touched** | ENT-035 |
| **Flow** | FLOW-009 |
| **Preconditions** | The app is unlocked; the on-device model is present |
| **Postconditions (success)** | A stored message pair, with the tool calls that produced every figure in the answer |
| **Frequency** | Occasional, and rising with trust |

**Main flow**

1. The question is planned into tool calls.
2. Only registry tools run.
3. Engine figures are rendered to words by allowlisted renderers.
4. The model composes a sentence from those words.
5. The guardrail checks every figure in the output.
6. The reply is shown with its sources.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-033-A1 | step 2 | The question needs several tools | Each call is listed under the reply |
| UC-033-A2 | step 6 | The user asks a follow-up | The prior turn is context; the figures are fetched again rather than remembered |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-033-E1 | step 1 | No tool can answer | Chat says so and offers what it can answer instead — it does not guess | VAL-022 |
| UC-033-E2 | step 1 | An empty or abusive question | Refused at validation | VAL-022 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-033-F1 | The model emits a figure no engine produced | The numeric guardrail, before display | The sentence is refused | Re-ask | None — and the refusal rate is measured against a frozen set with an absolute threshold (ADR-0048, ADR-0054) |
| UC-033-F2 | The on-device model is unavailable or too slow | A timeout on the generation call | The rendered figures are shown without prose, which is still an answer | Retry later | A stored answer without a sentence |

### UC-034 — Change a setting

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-056 |
| **Business rules** | BR-014 |
| **Validation** | — |
| **Entities touched** | None — Proto DataStore |
| **Flow** | — |
| **Preconditions** | The app is unlocked |
| **Postconditions (success)** | The preference is written to Proto DataStore and takes effect immediately |
| **Frequency** | Rare after setup |

**Main flow**

1. Settings lists its groups — profile and household, categories, notifications and quiet hours, security, data, consents, about.
2. The user changes a preference.
3. It is written to Proto DataStore and takes effect immediately, with no restart.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-034-A1 | step 2 | The user changes the language | The app re-renders in it (`UC-053`) |
| UC-034-A2 | step 2 | The user changes the auto-lock timeout | It applies to the next idle period, not retroactively (`UC-050`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-034-E1 | step 1 | The user looks for the recurring-rules manager that `FR-056` names | It is not built | — (`GAP-010`) |
| UC-034-E2 | step 1 | The user looks for household settings | Household mode is off by a constant in v1 (`UC-054-E1`) | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-034-F1 | A DataStore write fails | The write returns an error | The toggle reverts visibly rather than showing a state that was not saved | Retry | None |
| UC-034-F2 | SharedPreferences is used instead of DataStore | Banned by project rule and caught in review | None | Build or review failure | None |

### UC-035 — Take the data out, and bring it back

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-057 |
| **Business rules** | BR-005, BR-016 |
| **Validation** | VAL-020 |
| **Entities touched** | Every profile-scoped entity; `ENT-013` is deliberately excluded |
| **Flow** | FLOW-006 |
| **Preconditions** | A profile with data; storage the user can write to |
| **Postconditions (success)** | A JSON archive declaring its schema version, which round-trips losslessly into a fresh install |
| **Frequency** | Occasional — a new phone, or an audit of one's own data |

**Main flow**

1. Export writes a JSON archive of the serialised entities.
2. The archive declares its schema version.
3. Import on another install replaces the profile's data transactionally.
4. Every field returns, because every field name is pinned by test.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-035-A1 | step 1 | The user exports for inspection rather than transfer | The archive is plain JSON and readable without the app |
| UC-035-A2 | step 1 | The user wants the encrypted form instead | That is backup, not export (`UC-051`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-035-E1 | step 3 | The archive was written by a newer version | The import is refused rather than partially applied | VAL-020 |
| UC-035-E2 | step 1 | The user expects CSVs alongside the JSON, as `FR-057` says | Only JSON exists | — (`GAP-011`) |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-035-F1 | A property is renamed in code, silently changing the archive format | `ArchiveFormatTest` pins every field name | None | Build failure before release | None (ADR-0023) |
| UC-035-F2 | Import is interrupted | Transaction abort | The profile is either the old one or the new one | Retry | None — never a merge of both (BR-016) |

### UC-036 — Erase everything

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-058 |
| **Business rules** | BR-015 |
| **Validation** | VAL-019 |
| **Entities touched** | All of them, and the Keystore-wrapped key before any of them |
| **Flow** | FLOW-008 |
| **Preconditions** | The app is unlocked; biometric is available |
| **Postconditions (success)** | The key is destroyed, the files are gone, scheduled work is cancelled, and anything unreachable is named |
| **Frequency** | Once, if ever |

**Main flow**

1. The user chooses erase and reads what it destroys.
2. Biometric authentication.
3. A typed confirmation.
4. The wrapped key is destroyed — first, deliberately.
5. Files are removed and work is cancelled.
6. A report names anything it could not reach.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-036-A1 | step 3 | The user cancels at the typed confirmation | Nothing is touched |
| UC-036-A2 | step 6 | The user wants a copy first | Export or backup is offered before the destructive step, not after |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-036-E1 | step 2 | Biometric fails | The erase does not proceed to the key | VAL-019 |
| UC-036-E2 | step 3 | The typed phrase does not match | Refused | VAL-019 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-036-F1 | The file sweep is interrupted after the key is gone | Next launch finds ciphertext with no key | The app starts as a fresh install | Nothing to recover | Unreadable ciphertext — which is why the key goes first (ADR-0060, `SEC-006`) |
| UC-036-F2 | A file on removable storage cannot be reached | The sweep reports what it could not delete | The report names it | Delete it by hand | A named, unreachable file |

### UC-037 — Grant and revoke a consent

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-059 |
| **Business rules** | BR-014, BR-028, and `P-01` |
| **Validation** | — |
| **Entities touched** | ENT-016, ENT-036, ENT-013; the ledger itself is DataStore |
| **Flow** | FLOW-007 |
| **Preconditions** | The app is unlocked |
| **Postconditions (success)** | A consent record with both timestamps; the dependent data path is running or stopped to match |
| **Frequency** | A few times, then rarely |

**Main flow**

1. Every consent is listed with its status, its plain-language purpose, and when it was granted or revoked.
2. One tap revokes.
3. The dependent path stops at once.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-037-A1 | step 3 | The consent is SMS | The parsed drafts are deleted |
| UC-037-A2 | step 3 | The consent is market data | The cached public price is kept (BR-028) |
| UC-037-A3 | step 2 | The user re-grants later | A new grant timestamp is recorded; the earlier revoke is not overwritten |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-037-E1 | step 1 | The OS permission is granted but the in-app consent is not | The in-app consent is the gate, and the feature stays off | — |
| UC-037-E2 | step 1 | The OS permission was revoked outside the app | The consent is shown as unusable, with the reason | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-037-F1 | A consent record cannot be written | The write returns an error | The grant fails **closed** — the feature stays off | Retry | None; a feature running without a record is the failure that matters |
| UC-037-F2 | A feature reads data before checking the consent | Asserted at the feature's entry point | None | Build or review failure | None (`P-01`) |

### UC-038 — Learn what recurs and what a rupee became

| | |
|---|---|
| **Actor** | The classification engine |
| **Implements** | FR-061, FR-062 |
| **Business rules** | BR-018 |
| **Validation** | — |
| **Entities touched** | ENT-004, ENT-008, ENT-003 |
| **Flow** | FLOW-001 |
| **Preconditions** | Enough history for a stream to have a variance at all |
| **Postconditions (success)** | Each stream carries FIXED, SEMI_FIXED or VARIABLE, and each transaction a nature — NEED, WANT, INVESTMENT, ASSET, LIABILITY |
| **Frequency** | On every transaction, and on every classification pass |

**Main flow**

1. Stage 2 scores each expense stream's variance.
2. FIXED, SEMI_FIXED or VARIABLE is assigned.
3. Nature is assigned from the account type.
4. Both feed Safe-to-Spend and the emergency-fund target.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-038-A1 | step 3 | The user overrides a nature | The override is stored and the inference is not; a user statement outranks a heuristic |
| UC-038-A2 | step 2 | A stream's variance changes over months | The classification moves with it, and the forecast follows |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-038-E1 | step 2 | Too little history for a stream | It is left unclassified rather than guessed | — |
| UC-038-E2 | step 3 | The account type does not imply a nature | The transaction is left without one rather than defaulted to WANT | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-038-F1 | Nature inferred from account type understates true discretionary spend | A known limitation, stated in the ADR | Safe-to-Spend may read generously | The user overrides natures | A documented limitation rather than a hidden one (ADR-0016) |

### UC-039 — See the next ninety days

| | |
|---|---|
| **Actor** | The forecast worker, then the user |
| **Implements** | FR-063, FR-064 |
| **Business rules** | BR-013, and `P-08` |
| **Validation** | — |
| **Entities touched** | ENT-004, ENT-012, ENT-003 (reads) |
| **Flow** | FLOW-004 |
| **Preconditions** | At least a month of history, and confirmed schedules to project |
| **Postconditions (success)** | P10 / P50 / P90 paths and a list of crunch days, each attributed to its causes |
| **Frequency** | Nightly |

**Main flow**

1. Confirmed schedules and fixed streams are projected.
2. Seasonality adjusts the monthly factor.
3. P10, P50 and P90 paths are produced.
4. Crunch days are listed with their causes.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-039-A1 | step 4 | The user opens a crunch day | The obligations that caused it are listed, with suggested moves |
| UC-039-A2 | step 1 | A future-dated transaction exists | It is included in the projection and excluded from actuals (`UC-013`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-039-E1 | step 1 | Under a month of history | The forecast declines to project 90 days and says what it needs | — |
| UC-039-E2 | step 4 | No crunch day in the window | That is reported as the result, not as an empty list | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-039-F1 | Forecast accuracy is not measured against actuals | Traced in `GAP-003` and ADR-0043 | The forecast runs; no accuracy claim is made | Deferred to a later milestone | An unevidenced accuracy claim, named as such |
| UC-039-F2 | Two runs produce different paths from the same data | Seeded determinism tests | Identical paths | Build failure before release | None (`P-08`) |

### UC-040 — Size the emergency fund

| | |
|---|---|
| **Actor** | The engine, then the user |
| **Implements** | FR-065 |
| **Business rules** | BR-022 |
| **Validation** | — |
| **Entities touched** | ENT-004, ENT-009, ENT-003, ENT-022 |
| **Flow** | — |
| **Preconditions** | At least one closed month, or a quick-setup envelope to stand in |
| **Postconditions (success)** | A target, a runway in months, and a coaching line — each stating what it was computed from |
| **Frequency** | Monthly |

**Main flow**

1. Essentials are the median of closed months' NEED spend.
2. A multiplier comes from `RULE-EMF-MULT`.
3. A target, a runway in months and a coaching line are produced.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-040-A1 | step 1 | No closed month yet | The quick-setup envelope stands in, and is labelled as the substitute it is |
| UC-040-A2 | step 3 | The target is already met | The coach says so and the surplus moves to the next stage (`UC-046`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-040-E1 | step 3 | Liquid balances are zero | The runway is zero months and the coach names the first step | — |
| UC-040-E2 | step 1 | NEED spend is zero across every closed month | The target is withheld; a multiplier on zero is not a target | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-040-F1 | Three of SRS §10.1's five multiplier terms have no field anywhere in the app | Their absence is asserted by a test rather than defaulted | The output names what it did not consider | Add the fields in a later version | An honest partial computation (ADR-0034) |

### UC-041 — Keep an appliance serviced

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-068 |
| **Business rules** | BR-018 |
| **Validation** | — |
| **Entities touched** | ENT-037, ENT-038, ENT-039 |
| **Flow** | — |
| **Preconditions** | An appliance with a class and a purchase date |
| **Postconditions (success)** | A next-service date, consumable due dates and a warranty state — each derived from a dated event, not from an assumption |
| **Frequency** | A few times a year per appliance |

**Main flow**

1. The appliance, its class and its purchase date are recorded.
2. Next service, consumables and warranty state are derived.
3. A running cost is estimated where a basis exists.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-041-A1 | step 2 | A consumable is replaced | The next due date moves from the replacement, not from the purchase |
| UC-041-A2 | step 2 | The warranty has expired | The state says so, and a service cost is no longer assumed covered |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-041-E1 | step 1 | An unknown appliance class | The generic interval is used and labelled generic | — |
| UC-041-E2 | step 1 | A purchase date in the future | Refused | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-041-F1 | No running-cost basis exists for the class | The knowledge base has no row | The figure is withheld rather than estimated from nothing | Record real costs | None (ADR-0070) |

### UC-042 — Keep a wish out of the ledger

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-070 |
| **Business rules** | `P-07` |
| **Validation** | — |
| **Entities touched** | ENT-029, ENT-030, ENT-027 |
| **Flow** | — |
| **Preconditions** | The app is unlocked |
| **Postconditions (success)** | A wish with its interview answers and a ladder position — and no transaction, because a wish is not a purchase |
| **Frequency** | Occasional |

**Main flow**

1. A wish is added to the buy list.
2. The interview adapts its questions to the answers already given.
3. A ladder orders the wishes.
4. Nothing is removed automatically.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-042-A1 | step 4 | A wish becomes a purchase | The user converts it, and the trace links the two (`ENT-029.last_trace_id`) |
| UC-042-A2 | step 3 | A wish's price changes | The ladder reorders; the wish stays |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-042-E1 | step 2 | The interview is abandoned part-way | The answers given are kept and the wish stays incomplete rather than being discarded | — |
| UC-042-E2 | step 1 | A duplicate wish | Allowed; two people in a household may want the same thing | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-042-F1 | A ladder rebuild would drop a wish whose score fell | Removal is never automatic, by decision | The wish stays | The user removes it | The wish (ADR-0050) |

### UC-043 — Read the health score

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-071 |
| **Business rules** | BR-013, and `P-02` |
| **Validation** | — |
| **Entities touched** | Reads across ENT-003, ENT-004, ENT-009, ENT-017, ENT-020, ENT-022 |
| **Flow** | — |
| **Preconditions** | At least one signal has an input |
| **Postconditions (success)** | None stored — the score is always computed live from current data |
| **Frequency** | Weekly |

**Main flow**

1. Six live signals are computed.
2. Weights are normalised over the signals that are actually present.
3. A 0–1000 score and a band are produced.
4. Each signal's contribution and the strongest lever are shown.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-043-A1 | step 4 | The user opens a signal | The inputs behind it are shown (`P-02`) |
| UC-043-A2 | step 3 | The score moved since last month | The reason it moved is named, not just the delta |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-043-E1 | step 2 | Only one signal is available | The score says so and the band is withheld rather than implying a complete assessment | — |
| UC-043-E2 | step 2 | No signal is available | No score is produced | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-043-F1 | There is no snapshots table, so a historical score is not re-derivable from storage | Traced in `GAP-013` | The score is always live, which is stated rather than implied | Deferred | No history to audit (ADR-0045) |
| UC-043-F2 | A failing signal scored zero would read as a bad score rather than a missing one | Signals return errors, not zeros | The weight redistributes and the gap is named | Retry | None (`UC-030-F1`) |

### UC-044 — Decide whether to interrupt

| | |
|---|---|
| **Actor** | The notification gate |
| **Implements** | FR-074 |
| **Business rules** | BR-019, BR-020 |
| **Validation** | — |
| **Entities touched** | ENT-026, ENT-010, ENT-019 |
| **Flow** | FLOW-004 |
| **Preconditions** | A candidate notification from any engine |
| **Postconditions (success)** | A delivery recorded under its claim key, or a drop with the reason |
| **Frequency** | Several candidates a day; far fewer deliveries |

**Main flow**

1. A candidate notification arrives.
2. The gate checks type caps, quiet hours and prior claims.
3. It is delivered or dropped, and either way the decision is recorded.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-044-A1 | step 2 | A critical crunch alert | It outranks the cap and is delivered |
| UC-044-A2 | step 3 | The same candidate recurs tomorrow | The claim suppresses it; the condition has not changed |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-044-E1 | step 2 | Inside quiet hours | Non-critical candidates wait rather than queueing up to fire at once | — |
| UC-044-E2 | step 2 | Notifications are disabled at the OS level | Nothing is delivered; the decision is still recorded | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-044-F1 | Several engines fire on one day and would each notify | One gate sees them all | The day has a ceiling | None needed | A log of what was dropped (ADR-0047) |
| UC-044-F2 | The digest that would batch a day's findings is not built | Traced in `GAP-014` | Several separate notifications instead of one summary | Deferred | A stated gap |

### UC-045 — Ask whether today is unusual

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-078 |
| **Business rules** | BR-028, and `P-02` |
| **Validation** | — |
| **Entities touched** | ENT-036 |
| **Flow** | — |
| **Preconditions** | Cached daily closes, which require a configured host and a granted consent |
| **Postconditions (success)** | A verdict with a measured hit rate, and an explicit list of what could not be measured |
| **Frequency** | Occasional |

**Main flow**

1. Cached daily closes are read.
2. Each signal scores what it can measure.
3. A verdict is produced with its measured hit rate.
4. What cannot be measured is stated.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-045-A1 | step 3 | An all-in verdict would overstate confidence | A tranche policy is suggested instead |
| UC-045-A2 | step 1 | The cache is stale but non-empty | The verdict carries the "as of" date |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-045-E1 | step 2 | Too little history for a backtest | The signal reports "not measurable yet" rather than an unbacked score | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-045-F1 | No price history at all, because the market-data proxy does not exist | The cache is empty and no host is configured | The screen explains that it needs market data and a consent, and offers nothing in the meantime | Host the proxy, or descope it (`OQ-003`) | None (`GAP-001`, ADR-0055) |

### UC-046 — Send the surplus somewhere

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-079 |
| **Business rules** | BR-018, BR-023 |
| **Validation** | — |
| **Entities touched** | Reads across ENT-004, ENT-009, ENT-022, ENT-018 |
| **Flow** | — |
| **Preconditions** | A computable monthly surplus, and the order-of-operations data file |
| **Postconditions (success)** | None stored — each stage reports what it consumed, and the remainder is named |
| **Frequency** | Monthly |

**Main flow**

1. The monthly surplus is computed.
2. It flows down the eight stages of the order of operations.
3. Each stage reports what it consumed.
4. The remainder is named.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-046-A1 | step 2 | A goal's required monthly competes with a stage | The ranking is the base and the goal split consumes it, in that order (ADR-0038) |
| UC-046-A2 | step 4 | The remainder is substantial | The last stage names it rather than absorbing it silently |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-046-E1 | step 1 | The surplus is zero or negative | The waterfall stops at stage one and says what has to change | — |
| UC-046-E2 | step 2 | A stage has no applicable target — no loan, say | It is skipped and reported as skipped | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-046-F1 | The order-of-operations data file is missing or malformed | The engine validates it before running | The engine refuses to run | Fix the data row | None — hardcoding the order would be exactly the defect `CLAUDE.md` §6 forbids |

### UC-047 — Simulate prepaying a loan

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-080 |
| **Business rules** | BR-026, and `P-08` |
| **Validation** | VAL-014 |
| **Entities touched** | ENT-018 (read) |
| **Flow** | — |
| **Preconditions** | A loan account |
| **Postconditions (success)** | None stored — a comparison that states its assumptions |
| **Frequency** | Occasional |

**Main flow**

1. The user enters a lump sum and an assumed rate of return.
2. Both branches — prepay, or invest — are computed from the loan engine's own arithmetic.
3. The comparison states its assumptions, including that the assumed return is the user's.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-047-A1 | step 1 | Several debts rather than one | The debt-payoff simulator orders them instead of comparing one against investing |
| UC-047-A2 | step 1 | No assumed return is given | The prepay branch is shown alone, with the interest saved |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-047-E1 | step 1 | No loan exists | The simulator asks for one rather than modelling a hypothetical | VAL-014 |
| UC-047-E2 | step 1 | A lump sum larger than the outstanding principal | The loan closes and the surplus is reported as surplus | VAL-014 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-047-F1 | A second implementation of amortisation would drift from the loan screen's | The simulators share the engine and mint nothing of their own | Consistent figures | Build or review failure | None (ADR-0051) |

### UC-048 — Estimate the tax position

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-081 |
| **Business rules** | BR-018, BR-025 |
| **Validation** | — |
| **Entities touched** | Reads across ENT-004, ENT-020, ENT-021 |
| **Flow** | — |
| **Preconditions** | Income and deduction inputs, from data or from the user |
| **Postconditions (success)** | An estimate under both regimes, naming every component it did not estimate |
| **Frequency** | Annually, and around a large capital event |

**Main flow**

1. Income and deductions are read.
2. Both regimes are computed.
3. Capital gains follow the post-23-July-2024 rules.
4. The output names what it did not estimate.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-048-A1 | step 1 | The user supplies a figure the app does not hold | The estimate updates from it |
| UC-048-A2 | step 2 | One regime is clearly better | That is stated, with the margin, not just the winner |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-048-E1 | step 1 | A required input is missing | That component is excluded and listed as excluded | — |
| UC-048-E2 | step 3 | A holding has no lots, so a gain cannot be computed | It is excluded and named | VAL-015 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-048-F1 | The tax knowledge base had no slab table when the engine landed | The engine states what it left out | An estimate with named exclusions | Populate the data rows | A partial estimate rather than last year's slabs presented as this year's (ADR-0072) |

### UC-049 — Check whether the cover is enough

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-082 |
| **Business rules** | BR-025, and `P-07` |
| **Validation** | — |
| **Entities touched** | Reads across ENT-004, ENT-003, ENT-022 |
| **Flow** | — |
| **Preconditions** | Declared cover, dependants and income — all user-supplied |
| **Postconditions (success)** | A term gap and a health gap, with the larger of two readings reported |
| **Frequency** | Annually |

**Main flow**

1. Declared cover, dependants and income are read.
2. Term and health gaps are computed.
3. The gap reported is the larger of two readings, because understating a gap is the costlier error.
4. An endowment policy sold as insurance is flagged for what it is.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-049-A1 | step 2 | No dependants | The term requirement falls and the health gap dominates |
| UC-049-A2 | step 4 | The policy mix is sound | That is said, rather than leaving silence to be read as approval |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-049-E1 | step 1 | No policy is recorded | The gap is the whole requirement, and the screen says it is based on nothing declared | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-049-F1 | The engine could recommend surrendering a policy, which is regulated advice | It reports the gap and the cost of the mismatch, and never recommends a surrender | No regulated advice | None needed | None (ADR-0071, BR-025) |

### UC-050 — Unlock the app

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-084, FR-085 |
| **Business rules** | BR-015, and `P-01` |
| **Validation** | VAL-017 |
| **Entities touched** | ENT-013; the key itself is in the Keystore |
| **Flow** | — |
| **Preconditions** | A cold start, or an idle timeout |
| **Postconditions (success)** | A session flag is set, and only then may the encrypted database provider build |
| **Frequency** | Several times a day |

**Main flow**

1. A cold start, or the idle timeout expires.
2. BiometricPrompt class 3.
3. On success a session flag is set and the database provider may build.
4. The app opens on the screen the user left.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-050-A1 | step 2 | No biometric hardware or enrolment | The PIN is used |
| UC-050-A2 | step 1 | The user disabled the lock in settings | The gate passes through, and the state is read from one source of truth |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-050-E1 | step 2 | Five wrong PINs | A 30-second lockout that doubles | VAL-017 |
| UC-050-E2 | step 2 | The user cancels the prompt | The app stays locked; there is no path past the gate | VAL-017 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-050-F1 | A disabled lock and an unlock racing each other crashed an earlier build | Reproduced as issue 2.8 and now covered by a test | No crash | The gate is a single source of truth for lock state | None |
| UC-050-F2 | The Keystore key is invalidated by a biometric re-enrolment | The unwrap fails with a specific error | The key rotates without losing the database | Automatic rotation | The database, intact (ADR-0057) |

### UC-051 — Back up, and restore on a new phone

| | |
|---|---|
| **Actor** | User; the maintainer, when it runs as a gate |
| **Implements** | FR-087, FR-088 |
| **Business rules** | BR-015, BR-016 |
| **Validation** | VAL-018 |
| **Entities touched** | Every profile-scoped entity, through the archive |
| **Flow** | FLOW-006 |
| **Preconditions** | A profile with data; storage the user can write to |
| **Postconditions (success)** | An AES-256-GCM archive that restores on a fresh device, or an explicit statement that a lost passphrase means lost data |
| **Frequency** | On a schedule the user chooses; the drill runs before every promotion |

**Main flow**

1. The user sets a passphrase and acknowledges irrecoverability.
2. Argon2id derives a key from it.
3. AES-256-GCM encrypts the archive to user-chosen storage.
4. On a new device, restore decrypts and replaces.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-051-A1 | step 4 | The maintainer runs the drill on an emulator as a release gate | The same path, exercised as `./gradlew restoreDrill` |
| UC-051-A2 | step 3 | The user changes the passphrase | A new archive is written; old archives still need the old passphrase |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-051-E1 | step 4 | A wrong passphrase | The restore fails closed with no partial write | VAL-018 |
| UC-051-E2 | step 4 | Restoring into a different profile | Refused | — (ADR-0040) |
| UC-051-E3 | step 1 | A weak passphrase | Refused, with the requirement stated | VAL-018 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-051-F1 | The passphrase is lost | Nothing can detect it | The data is unrecoverable, which the recovery screen states **in advance** | None — by design | An archive nobody can open |
| UC-051-F2 | A restore regression ships | The drill runs on real hardware before every promotion | A blocked release | Fix before promoting | None (ADR-0041, `DRL-001`) |

### UC-052 — Leave a record of what was allowed

| | |
|---|---|
| **Actor** | The system |
| **Implements** | FR-089 |
| **Business rules** | BR-005 |
| **Validation** | — |
| **Entities touched** | ENT-013 |
| **Flow** | FLOW-007 |
| **Preconditions** | A security-relevant event — a consent change, an unlock failure, an erase, a key rotation |
| **Postconditions (success)** | An append-only row, readable in the app and excluded from the export |
| **Frequency** | Whenever such an event occurs |

**Main flow**

1. A security-relevant event occurs.
2. A row lands in `audit_log`, append-only.
3. It is readable in the app and excluded from the export.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-052-A1 | step 3 | The user reads the record in settings | They see what the app did and when |
| UC-052-A2 | step 2 | An erase runs | The log goes with everything else; it is not preserved across an erase |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-052-E1 | step 2 | An event arrives with no profile context | The table carries no `profile_id` by design, so it is still recorded | — |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-052-F1 | Including the log in the export would leak events across profiles, since it cannot be scoped | Export-excluded by decision | The archive omits it | None needed | A log that stays on the device (ADR-0023) |

### UC-053 — Use the app in another language

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-090 |
| **Business rules** | NFR-011 |
| **Validation** | — |
| **Entities touched** | None |
| **Flow** | — |
| **Preconditions** | The app is installed |
| **Postconditions (success)** | Every string renders in the chosen language, and numbers keep Indian grouping |
| **Frequency** | Once, usually |

**Main flow**

1. The user picks English, Hindi, Kannada or Tamil.
2. Every string re-renders.
3. Numbers keep Indian digit grouping — ₹1,23,456.78.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-053-A1 | step 1 | The device locale already matches | No choice is needed |
| UC-053-A2 | step 3 | The language changes but the currency does not | Grouping stays Indian, because it follows the format, not the language |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-053-E1 | step 2 | A string is missing a translation | The build fails before release rather than falling back silently | — (ADR-0056) |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-053-F1 | A hardcoded string bypasses the resource system | `CfoHardcodedUiString` in `:feature:*` | None | Build failure before release | None |
| UC-053-F2 | A translation is longer than the layout allows | Paparazzi screenshot tests in each locale | A clipped or wrapped label | Fix the layout | None |

### UC-054 — Keep two books on one phone

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-091, FR-092 |
| **Business rules** | BR-006 |
| **Validation** | — |
| **Entities touched** | ENT-002, ENT-001, and every profile-scoped table |
| **Flow** | — |
| **Preconditions** | One profile exists |
| **Postconditions (success)** | A second profile whose rows never appear in the first's queries |
| **Frequency** | Rare — a household member, or a business book |

**Main flow**

1. A second profile is created.
2. Every query is scoped by `profile_id`.
3. Household aggregates compose per-profile reads rather than widening a query.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-054-A1 | step 2 | The user switches profiles | No data crosses, and the lock state is not bypassed |
| UC-054-A2 | step 3 | Only one profile exists | The household row still exists above it, so the aggregation path needs no special case |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-054-E1 | step 3 | Household mode is off by a constant in v1 | The aggregate view is not reachable | — (ADR-0069) |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-054-F1 | A query that forgot its profile scope would leak one member's rows into another's screen | `ProfileScopingTest` | None | Build failure before release | None (BR-006) |

### UC-055 — Import a statement

| | |
|---|---|
| **Actor** | User |
| **Implements** | FR-093 |
| **Business rules** | BR-005, BR-016 |
| **Validation** | VAL-020 |
| **Entities touched** | ENT-040, ENT-004 |
| **Flow** | — |
| **Preconditions** | A file the user chose, and an account to import into |
| **Postconditions (success)** | One batch row carrying statement-grade provenance, and rows each pointing at it, so a later wipe can be verified rather than trusted |
| **Frequency** | Monthly, for users who import |

**Main flow**

1. A file is chosen.
2. A batch row records the source, the time and the provenance.
3. Rows are created inside one transaction, each pointing at the batch.

**Alternate flows**

| ID | Branches at | Condition | Behaviour |
|---|---|---|---|
| UC-055-A1 | step 3 | The user wipes a batch | Every row it created is removed, and the removal is verified rather than assumed (ADR-0078) |
| UC-055-A2 | step 3 | A row duplicates an existing transaction | The duplicate guard offers a merge (`UC-014-E2`) |

**Exception flows**

| ID | Branches at | Condition | Behaviour | Validation |
|---|---|---|---|---|
| UC-055-E1 | step 3 | A malformed row | The batch reports which lines it refused instead of failing whole | VAL-020 |
| UC-055-E2 | step 1 | An unsupported file format | Refused, with the supported formats named | VAL-020 |

**Failure flows**

| ID | Failure | Detection | User-visible behaviour | Recovery | Data left behind |
|---|---|---|---|---|---|
| UC-055-F1 | An interrupted import leaves rows with no batch | The batch is written first, inside the same transaction | Nothing partial | Retry | None — orphan rows cannot exist |
| UC-055-F2 | A wipe believes it removed rows it did not | The removal is counted and verified | The count is reported | Retry the wipe | A verified result rather than a trusted one (ADR-0078) |

---

## 4. Coverage of the use-case set

| Measure | Count |
|---|---|
| Use cases | 55 |
| With at least one alternate path | 55 |
| With at least one exception path | 55 |
| With at least one failure path | 55 |
| Alternate paths in total | 117 |
| Exception paths in total | 107 |
| Failure paths in total | 100 |
| Requirements referenced by at least one use case | 95 of 95 `FR` |

**The use cases with no server to fall back on.** Six describe a path whose failure
cannot be retried against anything: `UC-024` (no market host exists), `UC-033` (the
model is on the device or nowhere), `UC-035` and `UC-051` (the archive is the user's
to keep), `UC-036` (erase is irreversible by design), `UC-045` (no price history at
all). Each one's failure table names what survives, which is the only remedy available
when there is nothing to retry against (`P-04`).

**Where a failure is a build failure.** Thirteen of the 100 failure paths end in
"build failure before release" rather than in a user-visible state. That is the intended shape: a
lint rule, a property test or a golden file is cheaper than a recovery screen, and
`07-test-strategy-and-cases.md` names the test that enforces each one.
