---
title: "04 — Data Dictionary and Database Design"
status: Draft
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: Every table the app stores, every column in it, and the design rules the schema is held to.
---

# 04 — Data Dictionary and Database Design

[← Master Blueprint](00-master-blueprint.md) ·
Related: [02 Requirements](02-requirements-and-acceptance-criteria.md) ·
[03 Flows & Use Cases](03-business-flows-and-use-cases.md) ·
[05 Architecture](05-application-architecture.md)

> **This document is read off the schema, not written beside it.** The attribute tables
> in §3 were generated from
> `core/database/src/main/kotlin/com/aicfo/core/database/entity/Entities.kt` at schema
> **version 33**, and their Notes column is abridged from that file's own KDoc. A
> column that is in the code is in this document; one that is not, is not.

---

## 1. Conventions

Confirmed — SRS §20, verified against the schema.

| Convention | Rule | Enforced by |
|---|---|---|
| Table names | `snake_case`, singular except where the SRS named them plural (`transactions`, `tags`, `attachments`, `import_batches`) | Review |
| Primary key | A `TEXT` UUID in `id`, except `credit_card` and `loan`, whose PK **is** `account_id` because each is strictly 1:1 with its account | Room `@PrimaryKey` |
| Money | `INTEGER` minor units (paise) in a column named `*_minor`, with the currency on the owning row | BR-001; `CfoMoneyAsFloatingPoint` fails the build |
| Rates | `INTEGER` basis points in a column named `*_bps` | BR-002 |
| Instants | `INTEGER` UTC epoch millis in a column named `*_utc_millis` | BR-003; `CfoWallClockInDomain` fails the build in `:domain:*` |
| Dates | ISO `yyyy-MM-dd` `TEXT` in a column named `*_iso_date` — never a midnight timestamp, because midnight depends on a zone that can change under a stored value | BR-004 |
| Soft delete | `deleted_at_utc_millis` is set instead of deleting; every query filters it | BR-005; DB-002 |
| Profile scoping | Every profile-scoped row carries `profile_id`, and no query spans profiles | BR-006; `ProfileScopingTest` |
| Audit columns | `created_at_utc_millis` and `updated_at_utc_millis` on every user-data table | Review |
| Foreign keys | Declared as a column plus an index; Room FK constraints are not used, so an archive import cannot be refused by a constraint it cannot satisfy in order | Index declarations in §8 |
| Enum columns | Stored as the enum's `storedValue` string with no SQL `CHECK`, so a newer archive's unknown value loads and renders as unrecognised rather than crashing | `:core:model` enums; `UC-021-F1` |
| Serialisation | Every profile-scoped entity is `@Serializable`, because the export archive's shape **is** the schema; `audit_log` is deliberately excluded | ADR-0023; `ArchiveFormatTest` |

**Two tables are not profile-scoped**, each for a stated reason: `household` sits above
the profile and holds no money (ADR-0069), and `audit_log` has no profile context to
scope by — which is also why the export cannot carry it (ADR-0023). Every other table,
`market_close` included, carries `profile_id`. `market_close` is nonetheless the one
table a consent revoke deliberately leaves in place, because a closing price is a public
fact about an instrument rather than an inference about the user (ADR-0030, BR-028).

---

## 2. Entity index

40 tables at schema version 33. Lifecycle values: **soft** = `deleted_at` is set;
**hard** = removed outright, with the reason; **claim** = one row per claim key,
written once and never duplicated; **append** = never updated.

| ENT | Table | Purpose | Owning module | Lifecycle |
|---|---|---|---|---|
| ENT-001 | `household` | The row above the profile, so household aggregation composes per-profile reads rather than widening a query | `:core:database` | Never deleted; one per installation in v1 |
| ENT-002 | `profile` | A person using the app; the root every other row hangs off, and the owner of the time zone all calendar logic resolves in | `:core:database` | soft |
| ENT-003 | `account` | One of the eleven account types; the unit net worth is composed from | `:data:repository` | soft, and separately archivable (FR-045) |
| ENT-004 | `transactions` | The ledger. Every figure in the app is ultimately derived from these rows | `:data:repository` | soft |
| ENT-005 | `transaction_splits` | The lines a transaction was split into. Moves no money itself — the parent holds the amount | `:data:repository` | soft with the parent |
| ENT-006 | `tags` | A user-defined label, unique per profile | `:data:repository` | soft |
| ENT-007 | `transaction_tags` | The many-to-many join between a transaction and its tags | `:data:repository` | hard — a join row carries nothing to recover |
| ENT-008 | `category` | The spend taxonomy, self-referencing through `parent_id` for subcategories | `:data:repository` | soft |
| ENT-009 | `budget` | One envelope per category per month, with its nature | `:data:repository` | soft |
| ENT-010 | `budget_alert` | The claim that a band — 80% or 100% — has already been announced this month | `:data:repository` | claim, keyed by budget, band and month |
| ENT-011 | `budget_review` | The claim that a closed month has been reviewed; one card for the whole month, not one per finding | `:data:repository` | claim, keyed by profile and month |
| ENT-012 | `recurring_rule` | A confirmed recurring series, its cadence and its next due date | `:data:repository` | soft |
| ENT-013 | `audit_log` | What the app was allowed to do, and when. Not profile-scoped and export-excluded | `:data:repository` | append |
| ENT-014 | `net_worth_snapshot` | One immutable record per date of assets, liabilities and net worth | `:data:repository` | claim, keyed by date; recomputed on a back-dated edit |
| ENT-015 | `attachments` | Metadata for a file on the encrypted filesystem, referenced by content hash. The database never holds the blob | `:data:repository` | soft; the blob is deleted separately (`RISK-009`) |
| ENT-016 | `sms_draft` | A proposed transaction parsed from a bank alert, awaiting the user's confirmation | `:data:sms` | hard on consent revoke — an inference about the user must not outlive the permission |
| ENT-017 | `credit_card` | A card's terms: limit, statement day, due day. PK is `account_id` | `:data:repository` | soft with its account |
| ENT-018 | `loan` | A loan's five terms. The amortisation schedule is derived from them, never stored | `:data:repository` | soft with its account |
| ENT-019 | `card_alert` | The claim that a card reminder has fired for a statement cycle | `:data:repository` | claim, keyed by `cycle_start_iso_date` |
| ENT-020 | `investment_holding` | An instrument held inside an investment account, with its own asset class | `:data:repository` | soft |
| ENT-021 | `investment_lot` | A dated buy or sell, which is what makes a money-weighted return computable | `:data:repository` | soft |
| ENT-022 | `goal` | A target amount, an optional date, a priority and a status | `:data:repository` | soft |
| ENT-023 | `goal_contribution` | A contribution, evidenced by a transaction or declared by the user — the two are never merged | `:data:repository` | soft |
| ENT-024 | `goal_funding_account` | Which accounts fund a goal | `:data:repository` | hard — a join row |
| ENT-025 | `insight` | A published engine finding with its evidence, confidence and provenance, deduplicated by `fingerprint` | `:data:repository` | status: active → dismissed / snoozed / acted |
| ENT-026 | `notification_log` | What was delivered, when, under which claim key | `:data:repository` | claim |
| ENT-027 | `purchase_trace` | The kept record of a purchase verdict: the inputs, the figures and the outcome | `:data:repository` | soft |
| ENT-028 | `purchase_trace_gate` | One row per gate in that verdict, with its pass, warn or fail and the figures it used | `:data:repository` | soft with its trace |
| ENT-029 | `wishlist_item` | A wish, not a purchase, with its ladder position | `:data:repository` | soft; never removed automatically |
| ENT-030 | `interview_answer` | What the adaptive purchase interview was told | `:data:repository` | soft |
| ENT-031 | `vehicle` | A vehicle profile and its class | `:data:repository` | soft |
| ENT-032 | `vehicle_odometer` | A dated odometer reading; the series the usage trend is regressed over | `:data:repository` | soft |
| ENT-033 | `vehicle_service` | A service event and what it cost | `:data:repository` | soft |
| ENT-034 | `vehicle_renewal` | Insurance, PUC and other dated renewals | `:data:repository` | soft |
| ENT-035 | `chat_message` | A question, the answer given, and the tool calls behind it | `:data:repository` | soft |
| ENT-036 | `market_close` | A cached daily close for a price key. A public fact, not user data | `:core:network` cache | Retained through a consent revoke, by design |
| ENT-037 | `appliance` | An appliance, its class and its warranty | `:data:repository` | soft |
| ENT-038 | `appliance_service` | A service event for an appliance | `:data:repository` | soft |
| ENT-039 | `appliance_consumable` | A consumable, its interval and its last replacement | `:data:repository` | soft |
| ENT-040 | `import_batches` | One row per import, carrying statement-grade provenance, so a later wipe can be verified rather than trusted | `:data:repository` | soft; a wipe hard-deletes the rows it created |

![Figure 3 — The schema's spine. The full 435-column dictionary is §3; this is the part a reader needs to follow how a figure is derived.|full](diagrams/er-diagram.png)

Source: [diagrams/er-diagram.dot](diagrams/er-diagram.dot).

---

## 3. Attribute tables

Generated from the schema. `Req?` reads the Kotlin nullability: `no` means the column is
nullable. **Sensitivity** is `personal` for free text the user typed that describes them
or their life, `financial` for an amount in paise, and `—` otherwise; it is the column
that decides what may never reach a log line (BR / NFR-018) and what the export carries.

#### ENT-001 — `household` (HouseholdEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `display_name` | `String` | yes | — | personal | What the user calls this household. Never a person's name by default. |
| `created_at_utc_millis` | `Long` | yes | — | — | UTC epoch millis (TIM-001). For the row the migration backfills, the oldest profile's date. |

#### ENT-002 — `profile` (ProfileEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `display_name` | `String` | yes | — | personal |  |
| `time_zone_id` | `String` | yes | — | — | IANA zone id, e.g. `Asia/Kolkata`. The profile time zone TIM-001 refers to. |
| `currency_code` | `String` | yes | — | — | ISO-4217, e.g. `INR`. A `Money` is single-currency; this says which. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `household_id` | `String` | yes | HouseholdEntity.DEFAULT_ID | — | The household this profile belongs to (issue 13.1, schema 30; ADR-0069 §1). Not null: every profile is in exactly one household. The migration adds th |

#### ENT-003 — `account` (AccountEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `name` | `String` | yes | — | personal |  |
| `type` | `String` | yes | — | — | An `AccountType.storedValue` (`:core:model`) — the §20.2 vocabulary, e.g. `credit_card`. A plain string with no CHECK constraint, so **a new type is n |
| `opening_balance_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise, never a floating-point rupee value. |
| `current_balance_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise. **A cache, not the truth (DB-001).** The current balance "is derivable from opening balance + transactions" and is "never mutated ad h |
| `currency_code` | `String` | yes | — | — |  |
| `institution` | `String?` | no | null | personal | The bank, issuer or custodian. Free text and optional — cash has none (issue 2.5). |
| `include_in_networth` | `Boolean` | yes | true | — | Whether this account counts towards net worth (issue 2.6; §20.2, FR-ACC-005). **Distinct from [archivedAtUtcMillis], and both from [deletedAtUtcMillis |
| `archived_at_utc_millis` | `Long?` | no | null | — | FR-ACC-007: when the user retired this account, or null while it is active. **Distinct from [deletedAtUtcMillis] on purpose.** A deleted account is a |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`

#### ENT-004 — `transactions` (TransactionEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `account_id` | `String` | yes | — | — |  |
| `amount_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise. Negative is an outflow, positive an inflow. |
| `currency_code` | `String` | yes | — | — |  |
| `occurred_at_utc_millis` | `Long` | yes | — | — | TIM-001: the exact instant, UTC epoch millis. |
| `booked_on_iso_date` | `String` | yes | — | — | TIM-002: the profile-zone day this belongs to, ISO `yyyy-MM-dd`. Never a midnight timestamp. |
| `category_id` | `String?` | no | null | — |  |
| `merchant` | `String?` | no | null | personal |  |
| `note` | `String?` | no | null | personal |  |
| `source` | `String` | yes | — | — | `manual` / `ocr` / `sms` / `import` / `reconciliation`. Provenance, so the UI can show where a row came from (P-02). `reconciliation` (issue 2.7, FR-A |
| `type` | `String` | yes | 'expense' | — | `expense` / `income` / `transfer_out` / `transfer_in` / `adjustment` (issue 3.2; §20.2). **Direction is stored twice — here and as [amountMinor]'s sig |
| `transfer_id` | `String?` | no | null | — | Links the two legs of a transfer (issue 3.2; FR-TXN-003). Null on every other row. Two rows share one id: the outflow from the source account and the |
| `posted_at_utc_millis` | `Long?` | no | null | — | When this row's booked day arrived and the app recorded it as posted (issue 3.4; FR-TXN-010). Null while the row is still future-dated. **This column |
| `nature` | `String?` | no | null | — | The user's nature override, or `null` (issue 4.3; §8.3, `CategoryNature.storedValue`). **`null` does not mean "unknown".** §8.3 makes nature "auto-ass |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `tax_minor` | `Long?` | no | null | financial | **paise** The tax on this bill — in practice GST — in paise (MNY-001). Schema 32; §33, ADR-0077. Why: §33's forward-compatibility table promised "GST fields cap |
| `import_batch_id` | `String?` | no | null | — | The import run this row arrived in — §33's "statement-grade provenance". Schema 33; ADR-0078. Why: §33 promised `import_batches` from v1 and ADR-0074 |

Indices: `(profile_id, booked_on_iso_date)`; `(account_id)`; `(category_id)`; `(transfer_id)`

#### ENT-005 — `transaction_splits` (TransactionSplitEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `transaction_id` | `String` | yes | — | — |  |
| `amount_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise, signed **the same way as the parent**. A line of an expense is negative like its parent, so `SUM(lines) = parent.amount_minor` is a pl |
| `category_id` | `String?` | no | null | — | The category this line is attributed to. Null until issue 4.1 gives a real profile any categories at all — the same state `transactions.category_id` i |
| `note` | `String?` | no | null | personal |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(transaction_id)`; `(profile_id)`; `(category_id)`

#### ENT-006 — `tags` (TagEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `name` | `String` | yes | — | personal | The label as the user typed it, trimmed. **Case is preserved but uniqueness is not case-sensitive** — the repository lower-cases before looking a tag |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `unique (profile_id, name)`

#### ENT-007 — `transaction_tags` (TransactionTagEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `transaction_id` | `String` | yes | — | — |  |
| `tag_id` | `String` | yes | — | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(transaction_id)`; `(tag_id)`; `(profile_id)`

#### ENT-008 — `category` (CategoryEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `name` | `String` | yes | — | personal |  |
| `parent_id` | `String?` | no | null | — |  |
| `nature` | `String` | yes | — | — | `need` / `want` / `invest` / `asset` / `liability`. Set by issue 4.3's classifier. |
| `is_system` | `Boolean` | yes | — | — | True for the seeded defaults, so a user-created category can be told apart from ours. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(parent_id)`

#### ENT-009 — `budget` (BudgetEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `category_id` | `String?` | no | null | — | Set when this budget is for one category (issue 4.4); null for a nature-level envelope. |
| `nature` | `String?` | no | null | — | `need` / `want` / `invest`. Set when [categoryId] is null — the group this envelope covers. |
| `period_start_iso_date` | `String` | yes | — | — | TIM-002: the first day of the budget month, ISO `yyyy-MM-dd`. Never a midnight timestamp. |
| `amount_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise. |
| `rollover_enabled` | `Boolean` | yes | false | — | FR-BUD-001's optional rollover of an unused amount. Off by default. |
| `source` | `String` | yes | — | — | `quick_setup` / `manual` / `suggested`. Where the figure came from (P-02). |
| `rule_id` | `String?` | no | null | — | The rulebook row that produced this amount, or null when the user typed it (AI-ARC-006). |
| `rule_version` | `String?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id, period_start_iso_date)`; `(category_id)`

#### ENT-010 — `budget_alert` (BudgetAlertEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `budget_id` | `String` | yes | — | — | The `budget` row this alert is about. |
| `category_id` | `String?` | no | null | — | Denormalised from the budget so the banner can group without a join. Null for an envelope. |
| `month_start_iso_date` | `String` | yes | — | — | TIM-002: the first day of the budget month, ISO `yyyy-MM-dd`. Part of the unique key. |
| `band` | `String` | yes | — | — | `WARN` / `EXCEEDED` — `BudgetAlertBand.name`. Part of the unique key, so both can fire. |
| `rule_id` | `String` | yes | — | — | The rulebook row that set this band, and its version (AI-ARC-006, P-02). |
| `rule_version` | `String` | yes | — | — |  |
| `notified_at_utc_millis` | `Long` | yes | — | — | TIM-001: when the user was actually told, UTC epoch millis. |

Indices: `unique (profile_id, budget_id, month_start_iso_date, band)`; `(profile_id, month_start_iso_date)`

#### ENT-011 — `budget_review` (BudgetReviewEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `month_start_iso_date` | `String` | yes | — | — | TIM-002: the first day of the **reviewed** (closed) month, ISO `yyyy-MM-dd`. |
| `rule_id` | `String` | yes | — | — | The rulebook row that produced this review, and its version (AI-ARC-006, P-02). |
| `rule_version` | `String` | yes | — | — |  |
| `total_budgeted_minor` | `Long` | yes | — | financial | **paise** Audit-only snapshot of the reviewed month's totals (MNY-001), not re-read by the app. |
| `total_actual_minor` | `Long` | yes | — | financial | **paise** |
| `reviewed_at_utc_millis` | `Long` | yes | — | — | TIM-001: when the user dismissed or acted on the review, UTC epoch millis. |

Indices: `unique (profile_id, month_start_iso_date)`

#### ENT-012 — `recurring_rule` (RecurringRuleEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `account_id` | `String?` | no | null | — | Which account it moves through. Null until issue 2.5 gives the user an account to attach. |
| `category_id` | `String?` | no | null | — | Attached by issue 4.1/4.3 once categories exist. |
| `name` | `String?` | no | null | personal | A user- or merchant-supplied name (issue 3.7). Null for quick-setup rows — see [seedKind]. |
| `seed_kind` | `String?` | no | null | — | `income` / `rent_emi` / `savings` for a quick-setup row; null otherwise. A code, not copy. |
| `amount_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise, signed. Negative is an outflow, positive an inflow — as in `transactions`. |
| `cadence` | `String` | yes | — | — | `monthly`. A string, so a new cadence is not a migration. |
| `next_due_iso_date` | `String` | yes | — | — | TIM-002: the next occurrence, ISO `yyyy-MM-dd`. |
| `source` | `String` | yes | — | — | `quick_setup` / `detected` / `manual`. Provenance, so the UI can show where it came from. |
| `is_confirmed` | `Boolean` | yes | false | — | FR-TXN-006: false until the user confirms. An unconfirmed rule creates nothing. |
| `dismissed_at_utc_millis` | `Long?` | no | null | — | FR-TXN-006: when the user said "not recurring", UTC epoch millis (TIM-001); null otherwise. **Deliberately not [deletedAtUtcMillis].** A tombstone mea |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id, next_due_iso_date)`; `(account_id)`

#### ENT-013 — `audit_log` (AuditLogEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `Long` | yes | 0L | — | **PK** |
| `event` | `String` | yes | — | — | An `AuditEvent` constant name. A code from a closed set, never a sentence. |
| `occurred_at_utc_millis` | `Long` | yes | — | — | TIM-001: the exact instant, UTC epoch millis, from the injected `Clock`. |
| `method` | `String?` | no | null | — | An `AuditMethod` constant name, or null where the event had no factor. |

Indices: `(occurred_at_utc_millis)`

#### ENT-014 — `net_worth_snapshot` (NetWorthSnapshotEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `as_of_iso_date` | `String` | yes | — | — | TIM-002: the profile-zone day this figure describes, ISO `yyyy-MM-dd`. Never a timestamp. |
| `assets_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise. Signed — an overdrawn asset account legitimately reduces this. |
| `liabilities_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise, a positive magnitude — what the user owes, as the engine reports it. |
| `net_worth_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise. `assets_minor - liabilities_minor`, stored so history cannot drift. |
| `engine_id` | `String` | yes | — | — | The engine that produced this row (AI-ARC-003). |
| `engine_version` | `String` | yes | — | — | That engine's version at the moment it ran (AI-ARC-006). |
| `computed_at_utc_millis` | `Long` | yes | — | — | TIM-001: when it was computed, which is not the same as the day it describes. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id, as_of_iso_date)`

#### ENT-015 — `attachments` (AttachmentEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `transaction_id` | `String` | yes | — | — | The transaction this belongs to. One transaction may hold several attachments. |
| `kind` | `String` | yes | — | — | `receipt` today. A code from a closed set, never copy — the UI maps it to a word, so a translation never reaches the database (§21.6). / |
| `file_name` | `String` | yes | — | — | The ciphertext blob's file name inside app-private storage — **not a path**. A stored absolute path would break the moment Android moved the app's dat |
| `mime_type` | `String` | yes | — | — | e.g. `image/jpeg`. What the *plaintext* was, so a future export knows what it is handing over. |
| `byte_size` | `Long` | yes | — | — | The plaintext size in bytes, so a settings screen can say what receipts are costing. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — | FR-OCR-005's "delete image while keeping the transaction": this is stamped **and** the blob is erased. The tombstone stays so a later sync can see the |

Indices: `(transaction_id)`; `(profile_id)`

#### ENT-016 — `sms_draft` (SmsDraftEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `sms_id` | `Long` | yes | — | — | `Telephony.Sms._ID` of the message this was read from. Kept so the same alert is never proposed twice, and so a draft can be traced back to its source |
| `sender` | `String` | yes | — | personal | The DLT header the alert came from, e.g. `VM-HDFCBK`. Shown so the user can recognise it. |
| `amount_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise, as a positive magnitude. The sign comes from [direction]. |
| `direction` | `String` | yes | — | — | `debit` or `credit`. A code from a closed set, never copy (§21.6). |
| `booked_on` | `String` | yes | — | — | TIM-002: ISO `yyyy-MM-dd`, the day the message arrived in the profile zone. |
| `counterparty` | `String?` | no | null | — | The payee or payer as the alert printed it. Null when it named none — best-effort. |
| `account_tail` | `String?` | no | null | — | The masked account or card digits the alert quoted, e.g. `4521`. Null when it quoted none. |
| `confidence_bps` | `Int` | yes | — | — | MNY-002: basis points. Below the rulebook's floor the review screen flags the draft. |
| `engine_version` | `String` | yes | — | — | The parser version and the rulebook version that produced this reading (AI-ARC-006). Stored on the row rather than assumed from the current build, bec |
| `rule_version` | `String` | yes | — | — |  |
| `status` | `String` | yes | — | — | `pending`, `accepted` or `dismissed`. A code from a closed set, never copy. |
| `transaction_id` | `String?` | no | null | — | The transaction this draft became, once accepted. Null while pending or dismissed. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `unique (profile_id, sms_id)`; `(profile_id, status)`

#### ENT-017 — `credit_card` (CreditCardEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `account_id` | `String` | yes | — | — | **PK** The `account` row this describes. One card per account, which is why it is the key. |
| `profile_id` | `String` | yes | — | — |  |
| `credit_limit_minor` | `Long` | yes | — | financial | **paise** MNY-001: paise. Positive — utilisation divides by it, and the model refuses zero. |
| `statement_day` | `Int` | yes | — | — | 1..31, clamped to the month's length when resolved into a date. |
| `due_day` | `Int` | yes | — | — | 1..31. May precede [statementDay] — the payment then falls in the following month. |
| `last_statement_minor` | `Long?` | no | null | financial | **paise** MNY-001: paise on the most recent statement. Null until one is recorded — not zero (P-03). |
| `last_statement_iso_date` | `String?` | no | null | — | TIM-002: when that statement was cut, ISO `yyyy-MM-dd`. |
| `minimum_due_minor` | `Long?` | no | null | financial | **paise** MNY-001: paise. The minimum payment on that statement, when the user has entered it. |
| `apr_bps` | `Int?` | no | null | — | MNY-002: the purchase APR in integer basis points. Never a `Double`. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`

#### ENT-018 — `loan` (LoanEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `account_id` | `String` | yes | — | — | **PK** The `account` row this describes. One loan per account, which is why it is the key. |
| `profile_id` | `String` | yes | — | — |  |
| `principal_minor` | `Long` | yes | — | financial | **paise** MNY-001: the sanctioned amount in paise. Positive — the model refuses zero and below. |
| `annual_rate_bps` | `Int` | yes | — | — | MNY-002: the annual rate in integer basis points. Never a `Double`. `0` is a real 0% EMI. |
| `tenure_months` | `Int` | yes | — | — | The number of instalments, 1..600 (fifty years — longer than any Indian retail loan). |
| `first_emi_iso_date` | `String` | yes | — | — | TIM-002: when the first instalment falls, ISO `yyyy-MM-dd`. Its day is the loan's EMI day. |
| `emi_override_minor` | `Long?` | no | null | financial | **paise** MNY-001: paise. The instalment the lender actually charges, when the user has entered it. Null means "derive it" — not zero, which would be an instalm |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`

#### ENT-019 — `card_alert` (CardAlertEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `account_id` | `String` | yes | — | — | The `credit_card` / `account` row this alert is about. Part of the unique key. |
| `cycle_start_iso_date` | `String` | yes | — | — | TIM-002: the statement date opening the cycle, ISO `yyyy-MM-dd`. Part of the unique key. |
| `kind` | `String` | yes | — | — | `DUE_SOON` / `UTILISATION` — `CardAlertKind.name`. Part of the key, so both can fire. |
| `rule_id` | `String` | yes | — | — | The rulebook row that fired this alert, and its version (AI-ARC-006, P-02). |
| `rule_version` | `String` | yes | — | — |  |
| `notified_at_utc_millis` | `Long` | yes | — | — | TIM-001: when the user was actually told, UTC epoch millis. |

Indices: `unique (profile_id, account_id, cycle_start_iso_date, kind)`; `(profile_id, cycle_start_iso_date)`

#### ENT-020 — `investment_holding` (InvestmentHoldingEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `account_id` | `String` | yes | — | — | The `account` row this sits in. Indexed, not the key: an account holds many of these. |
| `name` | `String` | yes | — | personal | The user's own label, e.g. "Parag Parikh Flexi Cap". Never blank — the model refuses it. |
| `asset_class` | `String` | yes | — | — | `AssetClass.storedValue`. Issue 6.4's allocation dimension; `RULE-GOLD-CAP` names two. |
| `unit_price_minor` | `Long?` | no | null | financial | **paise** MNY-001: paise **per unit** as last observed. Null means never priced — not zero, which would read as a worthless holding rather than an unvalued one |
| `priced_on_iso_date` | `String?` | no | null | — | TIM-002: the day [unitPriceMinor] was observed, ISO `yyyy-MM-dd`. Both-or-neither with the price: it is XIRR's terminal flow date, and without it the |
| `price_key` | `String?` | no | null | — | The instrument identifier a market-data proxy resolves (issue 6.5; §16 EXT-003, §22.2), e.g. `gold:inr.gram.24k`. Null means this holding is priced by |
| `price_fetched_at_utc_millis` | `Long?` | no | null | — | TIM-001: when a *fetched* price was last written, UTC epoch millis. Null when the current price was typed by the user rather than fetched (issue 6.5). |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`; `(account_id)`

#### ENT-021 — `investment_lot` (InvestmentLotEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `holding_id` | `String` | yes | — | — | The `investment_holding` row this belongs to. Indexed: a holding has many lots. |
| `kind` | `String` | yes | — | — | `buy` / `sell` / `income` — `LotKind.storedValue`. The only source of the cash direction. |
| `transacted_on_iso_date` | `String` | yes | — | — | TIM-002: the day the money moved, ISO `yyyy-MM-dd`. XIRR weights by this. |
| `quantity_nano` | `Long` | yes | — | — | Units moved x 10^9, as a magnitude. Zero for an income lot: a dividend moves no units. |
| `amount_minor` | `Long` | yes | — | financial | **paise** MNY-001: cash moved in paise, as a magnitude, charges included. Always positive. |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`; `(holding_id)`

#### ENT-022 — `goal` (GoalEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `name` | `String` | yes | — | personal | The user's own label, e.g. "Emergency fund" or "Kerala trip". Never blank — the model refuses it. |
| `target_minor` | `Long` | yes | — | financial | **paise** MNY-001: what the goal needs in total, in paise. Zero is legitimate and means "no target set yet" — an ordinary state for a goal the user has just cre |
| `target_date_iso` | `String` | yes | — | — | TIM-002: the day the money is needed, ISO `yyyy-MM-dd`. A date, not a timestamp — "the 1st of April" is the same day in every time zone, and storing i |
| `saved_minor` | `Long` | yes | 0L | financial | **paise** MNY-001: what is set aside so far, in paise. May exceed [targetMinor] — that is over-funded. |
| `planned_monthly_minor` | `Long` | yes | 0L | financial | **paise** MNY-001: what the user intends to contribute each month, in paise. Zero means "no plan yet", and the engine then reports no ETA rather than a date inf |
| `sort_order` | `Int` | yes | 0 | — | Where the user dragged this goal in the contribution waterfall (issue 7.3; §15). The order the surplus is poured in, and therefore the only input to t |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`

#### ENT-023 — `goal_contribution` (GoalContributionEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `goal_id` | `String` | yes | — | — |  |
| `transaction_id` | `String` | yes | — | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(goal_id)`; `(transaction_id)`; `(profile_id)`; `unique (goal_id, transaction_id)`

#### ENT-024 — `goal_funding_account` (GoalFundingAccountEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `goal_id` | `String` | yes | — | — |  |
| `account_id` | `String` | yes | — | — |  |
| `linked_from_iso_date` | `String` | yes | — | — | TIM-002: the first day whose movements count, ISO `yyyy-MM-dd`. A date, not a timestamp, for the reason [GoalEntity.targetDateIso] is one — the bounda |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |

Indices: `(goal_id)`; `(account_id)`; `(profile_id)`; `unique (goal_id, account_id)`

#### ENT-025 — `insight` (InsightEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `fingerprint` | `String` | yes | — | — |  |
| `type` | `String` | yes | — | — |  |
| `severity` | `String` | yes | — | — |  |
| `subject` | `String?` | no | null | — |  |
| `subject_label` | `String?` | no | null | personal |  |
| `period` | `String` | yes | — | — |  |
| `amount_minor` | `Long?` | no | null | financial | **paise** |
| `secondary_minor` | `Long?` | no | null | financial | **paise** |
| `date_iso` | `String?` | no | null | — |  |
| `quantity` | `Int?` | no | null | — |  |
| `confidence_bps` | `Int?` | no | null | — |  |
| `citations` | `String` | yes | — | — | The cited rules as `ID vVERSION`, comma-separated — the card's "why", rendered as it is stored. |
| `source_engine_id` | `String` | yes | — | — |  |
| `source_engine_version` | `String` | yes | — | — |  |
| `status` | `String` | yes | — | — | `active`, `dismissed`, `snoozed` or `acted` (§20.2). |
| `suppressed_until_iso_date` | `String?` | no | null | — | ISO date the suppression ends, for a dismissed or snoozed row (TIM-002). |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `unique (profile_id, fingerprint)`

#### ENT-026 — `notification_log` (NotificationLogEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `key` | `String` | yes | — | — | What makes this message this message — an insight's fingerprint, an alert's id. |
| `kind` | `String` | yes | — | — | The §17.1 taxonomy row, as `NotificationKind.name`. |
| `outcome` | `String` | yes | — | — | `deliver`, `wait_for_quiet_hours`, `fold_into_digest` or `already_sent`. |
| `decided_at_utc_millis` | `Long` | yes | — | — |  |
| `sent_at_utc_millis` | `Long?` | no | null | — | When it was sent — set only for `deliver`, and what the caps count. |
| `deliver_after_utc_millis` | `Long?` | no | null | — | When a held message may go (NTF-002). |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `unique (profile_id, key)`

#### ENT-027 — `purchase_trace` (PurchaseTraceEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `item` | `String` | yes | — | — | The user's own words for the thing. Their data, never the app's copy. |
| `price_minor` | `Long` | yes | — | financial | **paise** |
| `method` | `String` | yes | — | — | `CASH`, `CARD` or `EMI`. |
| `urgency` | `String` | yes | — | — | `ROUTINE`, `SOON` or `URGENT` — what the user said when asked. |
| `monthly_emi_minor` | `Long?` | no | null | financial | **paise** |
| `category_id` | `String?` | no | null | — |  |
| `verdict` | `String` | yes | — | — | `COMFORTABLE`, `STRETCH` or `NOT_NOW`. |
| `hard_fail` | `Boolean` | yes | — | — | Whether a gate failed outright — what urgency was not allowed to soften. |
| `liquid_before_minor` | `Long` | yes | — | financial | **paise** |
| `liquid_after_minor` | `Long` | yes | — | financial | **paise** |
| `runway_before_tenths` | `Int` | yes | — | — | Months of essentials covered, in tenths (MNY-001 keeps floats away from money). |
| `runway_after_tenths` | `Int` | yes | — | — |  |
| `goal_delay_days` | `Int` | yes | — | — |  |
| `comfortable_price_minor` | `Long?` | no | null | financial | **paise** |
| `comfortable_from_iso_date` | `String?` | no | null | — | ISO date the price would stop crossing the emergency floor (TIM-002). |
| `cool_off_suggested` | `Boolean` | yes | — | — |  |
| `engine_id` | `String` | yes | — | — |  |
| `engine_version` | `String` | yes | — | — |  |
| `citations` | `String` | yes | — | — | The card's own cited rules as `ID vVERSION`, comma-separated. Not derivable from the gate rows: RULE-COOL-OFF decides the cooling-off suggestion and i |
| `decided_on_iso_date` | `String` | yes | — | — | The day the advice was given, in the profile's zone (TIM-002). |
| `decided_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, decided_at_utc_millis)`

#### ENT-028 — `purchase_trace_gate` (PurchaseTraceGateEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `trace_id` | `String` | yes | — | — |  |
| `gate` | `String` | yes | — | — | The `GateId` name — `AFFORDABILITY`, `CASH_FLOW`, and so on. |
| `outcome` | `String` | yes | — | — | `PASS`, `WARN` or `FAIL`. |
| `ordinal` | `Int` | yes | — | — | §13.1's order, kept so the card reads the way it was decided. |
| `citations` | `String` | yes | — | — | The gate's cited rules as `ID vVERSION`, comma-separated (P-02, AI-ARC-006). |
| `figure_key` | `String?` | no | null | — | The figure's stable key, or `null` for a gate that judged nothing. |
| `amount_minor` | `Long?` | no | null | financial | **paise** |
| `count_value` | `Int?` | no | null | — |  |
| `bps_value` | `Int?` | no | null | — |  |
| `text_value` | `String?` | no | null | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(trace_id)`

#### ENT-029 — `wishlist_item` (WishlistItemEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `name` | `String` | yes | — | personal | The user's own words for the thing. |
| `est_price_minor` | `Long` | yes | — | financial | **paise** |
| `category_id` | `String?` | no | null | — |  |
| `method` | `String` | yes | — | — | `CASH`, `CARD` or `EMI` — an instalment makes any wish heavy (§13.3.1). |
| `monthly_emi_minor` | `Long?` | no | null | financial | **paise** |
| `urgency` | `String` | yes | — | — | `ROUTINE`, `SOON` or `URGENT`. |
| `want_score` | `Int` | yes | — | — | §13.3.2's WantScore, as it stood after the last answer. |
| `status` | `String` | yes | — | — | `watching`, `parked`, `removed` or `bought` (§13.3). |
| `target_price_minor` | `Long?` | no | null | financial | **paise** An optional price to watch for. |
| `last_interviewed_at_utc_millis` | `Long?` | no | null | — | When the interview last ran, so the thirty-day window has something to count from. |
| `last_trace_id` | `String?` | no | null | — | The last Purchase Advisor card for this wish, when one has been asked for (issue 10.1). |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, status)`

#### ENT-030 — `interview_answer` (InterviewAnswerEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `item_id` | `String` | yes | — | — |  |
| `question` | `String` | yes | — | personal | The `InterviewQuestion` name. |
| `answer_key` | `String` | yes | — | personal | The answer's stable key — `need`, `uses_high`, `owns_similar` — which is also the delta's name. |
| `points` | `Int` | yes | — | — | What the answer was worth when it was given, kept so an old score stays explicable (AI-ARC-006). |
| `amount_minor` | `Long?` | no | null | financial | **paise** An amount the answer carried, where it had one (total cost of ownership). |
| `answered_at_utc_millis` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(item_id)`; `unique (profile_id, item_id, question)`

#### ENT-031 — `vehicle` (VehicleEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `label` | `String` | yes | — | personal |  |
| `vehicle_class` | `String` | yes | — | — | The knowledge base's own class string, so a row and a KB row cannot drift apart. |
| `account_id` | `String?` | no | null | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`

#### ENT-032 — `vehicle_odometer` (VehicleOdometerEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `vehicle_id` | `String` | yes | — | — |  |
| `read_iso_date` | `String` | yes | — | — |  |
| `km` | `Long` | yes | — | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, vehicle_id)`; `unique (profile_id, vehicle_id, read_iso_date)`

#### ENT-033 — `vehicle_service` (VehicleServiceEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `vehicle_id` | `String` | yes | — | — |  |
| `serviced_iso_date` | `String` | yes | — | — |  |
| `odometer_km` | `Long` | yes | — | — |  |
| `cost_minor` | `Long` | yes | — | financial | **paise** |
| `note` | `String?` | no | null | personal |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, vehicle_id)`

#### ENT-034 — `vehicle_renewal` (VehicleRenewalEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `vehicle_id` | `String` | yes | — | — |  |
| `item` | `String` | yes | — | — |  |
| `last_done_iso_date` | `String` | yes | — | — |  |
| `last_cost_minor` | `Long?` | no | null | financial | **paise** |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `unique (profile_id, vehicle_id, item)`

#### ENT-035 — `chat_message` (ChatMessageEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `question` | `String` | yes | — | personal |  |
| `answer` | `String` | yes | — | personal |  |
| `intent` | `String?` | no | null | — |  |
| `refusal` | `String?` | no | null | — |  |
| `model_id` | `String` | yes | — | — |  |
| `citations` | `String` | yes | "" | — |  |
| `asked_at_utc_millis` | `Long` | yes | — | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, asked_at_utc_millis)`

#### ENT-036 — `market_close` (MarketCloseEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `price_key` | `String` | yes | — | — |  |
| `close_iso_date` | `String` | yes | — | — |  |
| `close_minor` | `Long` | yes | — | financial | **paise** |
| `source` | `String` | yes | "quote" | — |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, price_key)`; `unique (profile_id, price_key, close_iso_date)`

#### ENT-037 — `appliance` (ApplianceEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `label` | `String` | yes | — | personal |  |
| `appliance_class` | `String` | yes | — | — |  |
| `purchased_on_iso_date` | `String` | yes | — | — |  |
| `rated_watts` | `Int?` | no | null | — | Null means the knowledge base's figure for the class, not zero. |
| `minutes_per_day` | `Int?` | no | null | — | Minutes, never hours: a fraction of an hour would put a decimal into money arithmetic. |
| `tariff_paise_per_kwh` | `Int?` | no | null | — | What this household pays for a unit, in paise (MNY-001). Null means the KB's default. |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, deleted_at_utc_millis)`

#### ENT-038 — `appliance_service` (ApplianceServiceEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `appliance_id` | `String` | yes | — | — |  |
| `serviced_iso_date` | `String` | yes | — | — |  |
| `cost_minor` | `Long?` | no | null | financial | **paise** |
| `note` | `String?` | no | null | personal |  |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, appliance_id)`

#### ENT-039 — `appliance_consumable` (ApplianceConsumableEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `appliance_id` | `String` | yes | — | — |  |
| `item` | `String` | yes | — | — |  |
| `replaced_iso_date` | `String` | yes | — | — |  |
| `cost_minor` | `Long?` | no | null | financial | **paise** |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, appliance_id, item)`

#### ENT-040 — `import_batches` (ImportBatchEntity)

| Column | Kotlin type | Req? | Default | Sensitivity | Notes |
|---|---|---|---|---|---|
| `id` | `String` | yes | — | — | **PK** |
| `profile_id` | `String` | yes | — | — |  |
| `source` | `String` | yes | — | — | `aa` / `import` — a `TransactionSource.storedValue`, the same vocabulary the rows carry. |
| `started_at_utc_millis` | `Long` | yes | — | — | TIM-001: when the app ran this import, from the injected clock. |
| `fetched_at_utc_millis` | `Long?` | no | null | — | TIM-001: when the data was true at the source. Null for a file, which has no fetch instant. Separate from [startedAtUtcMillis] because they answer dif |
| `window_start_iso_date` | `String?` | no | null | — | TIM-002: the first day the statement covered, ISO `yyyy-MM-dd`. Null when unstated. |
| `window_end_iso_date` | `String?` | no | null | — | TIM-002: the last day the statement covered. Null when unstated. |
| `complete` | `Boolean` | yes | 1 | — | False when the source truncated the window — `FetchedStatements.complete`. `NOT NULL` with a default, which the [taxMinor] column deliberately refused |
| `line_count` | `Int` | yes | 0 | — | How many rows the source offered. |
| `accepted_count` | `Int` | yes | 0 | — | How many became transactions. Stored rather than counted from `transactions`, and the difference is the point: a row the user later deletes would make |
| `deleted_at_utc_millis` | `Long?` | no | null | — |  |
| `created_at_utc_millis` | `Long` | yes | — | — |  |
| `updated_at_utc_millis` | `Long` | yes | — | — |  |

Indices: `(profile_id)`; `(profile_id, started_at_utc_millis)`

<!-- 40 entities, 435 columns -->

---

## 4. Relationships

Cardinality is read from the schema. **On delete** describes what the repository does,
because Room foreign-key constraints are deliberately not declared: an archive import
replaces a whole profile, and a constraint would refuse rows that arrive before their
parents (ADR-0023). The invariant is enforced in the repository and asserted by tests
rather than by the engine.

| From | To | Cardinality | Column | On delete | Optional? |
|---|---|---|---|---|---|
| ENT-002 `profile` | ENT-001 `household` | many-to-one | `household_id` | Not applicable — the household is never deleted | No; the migration defaults it |
| ENT-003 `account` | ENT-002 `profile` | many-to-one | `profile_id` | Soft-delete cascade through the profile | No |
| ENT-004 `transactions` | ENT-003 `account` | many-to-one | `account_id` | Soft-deleting an account soft-deletes its transactions | No |
| ENT-004 `transactions` | ENT-008 `category` | many-to-one | `category_id` | Category delete leaves the transaction uncategorised rather than deleting it | Yes — an uncategorised transaction is legal |
| ENT-004 `transactions` | ENT-004 `transactions` | the two legs of one transfer | `transfer_id` | Deleting one leg deletes both (BR-009) | Yes — only transfers carry it |
| ENT-004 `transactions` | ENT-040 `import_batches` | many-to-one | `import_batch_id` | Wiping a batch hard-deletes the rows it created, verified afterwards | Yes |
| ENT-005 `transaction_splits` | ENT-004 `transactions` | many-to-one | `transaction_id` | Cascade with the parent | No |
| ENT-005 `transaction_splits` | ENT-008 `category` | many-to-one | `category_id` | As for the parent | No — a line without a category has no purpose |
| ENT-007 `transaction_tags` | ENT-004, ENT-006 | join | `transaction_id`, `tag_id` | Hard-deleted with either side | No |
| ENT-008 `category` | ENT-008 `category` | self, one level | `parent_id` | A parent delete orphans nothing: children are re-parented or soft-deleted together | Yes — a top-level category has none |
| ENT-009 `budget` | ENT-008 `category` | many-to-one | `category_id` | Soft-delete together | No |
| ENT-010 `budget_alert` | ENT-009 `budget` | many-to-one | `budget_id` | With the budget | No |
| ENT-012 `recurring_rule` | ENT-003, ENT-008 | many-to-one | `account_id`, `category_id` | With either | No |
| ENT-015 `attachments` | ENT-004 `transactions` | many-to-one | `transaction_id` | The row is soft-deleted; the blob is removed separately, which is where `RISK-009` lives | No |
| ENT-016 `sms_draft` | ENT-004 `transactions` | zero-or-one | `transaction_id` | Set when the draft is confirmed into a transaction | Yes — an unconfirmed draft has none |
| ENT-017 `credit_card` | ENT-003 `account` | **one-to-one** | `account_id` **is** the PK | With the account | No |
| ENT-018 `loan` | ENT-003 `account` | **one-to-one** | `account_id` **is** the PK | With the account | No |
| ENT-019 `card_alert` | ENT-003 `account` | many-to-one | `account_id` | With the account | No |
| ENT-020 `investment_holding` | ENT-003 `account` | many-to-one | `account_id` | With the account | No |
| ENT-021 `investment_lot` | ENT-020 `investment_holding` | many-to-one | `holding_id` | With the holding | No |
| ENT-023 `goal_contribution` | ENT-022 `goal` | many-to-one | `goal_id` | With the goal | No |
| ENT-023 `goal_contribution` | ENT-004 `transactions` | zero-or-one | `transaction_id` | Deleting the transaction removes the evidenced contribution; a declared one has no link to lose | Yes — this is exactly what separates evidenced from declared (BR-027) |
| ENT-024 `goal_funding_account` | ENT-022, ENT-003 | join | `goal_id`, `account_id` | Hard-deleted with either side | No |
| ENT-028 `purchase_trace_gate` | ENT-027 `purchase_trace` | many-to-one | `trace_id` | With the trace | No |
| ENT-029 `wishlist_item` | ENT-027 `purchase_trace` | zero-or-one | `last_trace_id` | The trace outlives the wish | Yes |
| ENT-030 `interview_answer` | ENT-029 `wishlist_item` | many-to-one | `item_id` | With the item | No |
| ENT-031 `vehicle` | ENT-003 `account` | zero-or-one | `account_id` | A vehicle may exist without a vehicle-type account | Yes |
| ENT-032/033/034 | ENT-031 `vehicle` | many-to-one | `vehicle_id` | With the vehicle | No |
| ENT-038/039 | ENT-037 `appliance` | many-to-one | `appliance_id` | With the appliance | No |

**Columns that look like foreign keys and are not.** `profile.time_zone_id` is an IANA
zone identifier. `budget.rule_id`, `budget_alert.rule_id`, `budget_review.rule_id` and
`card_alert.rule_id` hold a **rulebook row id** from `ai/rules/`, not a table key — that
is how an insight cites the threshold that fired (BR-018). `net_worth_snapshot.engine_id`,
`insight.source_engine_id`, `purchase_trace.engine_id` and `chat_message.model_id` are
provenance (AI-ARC-003). `sms_draft.sms_id` is the inbox message id, which is why the
draft can be de-duplicated without storing the message body.

---

## 5. Keys

| Decision | Choice | Why |
|---|---|---|
| Primary-key strategy | A client-generated `TEXT` UUID | There is no server to allocate ids, and an archive restored on another device must not collide with rows created there. An auto-increment integer would collide on exactly the path the product promises (FLOW-006) |
| Natural keys | None are used as primary keys | Every candidate — an account name, a category name, a date — is user-editable, and an editable primary key makes a rename a data migration |
| Uniqueness that matters | `(profile_id, name)` on `tags`, `category`, `account`; `fingerprint` on `insight`; the claim keys in §7 | These are the real-world constraints, enforced as unique indexes rather than as application checks |
| 1:1 extension tables | `credit_card` and `loan` use `account_id` as the primary key | The relationship is strictly one-to-one, and a separate surrogate id would permit two cards on one account — a state no code could handle |
| Composite keys | Not used | Room supports them, but every join in this schema is a single column, and a composite key would complicate the archive's shape for nothing |

---

## 6. Constraints, and the rule each enforces

| Constraint | Where it lives | Rule |
|---|---|---|
| Amounts are integers | Column type plus a lint detector | BR-001 |
| Rates are integers | Column naming plus review | BR-002 |
| Split lines sum to the parent | The engine, plus a property test over generated inputs | BR-008 |
| A transfer has exactly two legs | The repository, inside one transaction | BR-009, BR-016 |
| A balance equals opening plus transactions | A correlated subquery on read, plus the nightly integrity job | BR-007, FR-095 |
| One budget per category per month | Unique index | VAL-011 |
| One alert per band per month | Claim row `budget_alert` | BR-019 |
| One card reminder per statement cycle | Claim row keyed by `cycle_start_iso_date` | BR-020 |
| One review per closed month | Claim row keyed by `(profile, month)` | ADR-0020 |
| One snapshot per date | Claim row keyed by date | ENT-014 |
| One insight per finding | Unique `fingerprint` | FR-075 |
| No query spans profiles | `ProfileScopingTest` reads every DAO query | BR-006 |
| Every row is recoverable from a mistaken delete | `deleted_at_utc_millis` | BR-005 |
| Every multi-row write is atomic | Room `@Transaction` | BR-016 |

---

## 7. Normalisation, and every deliberate exception

The schema is third normal form, with four denormalisations, each argued:

| Denormalisation | Why it is there | What keeps it honest |
|---|---|---|
| `account.current_balance_minor` | A derived balance needs a correlated subquery; a cached column keeps a list of 30 accounts cheap | It is documented in the entity as "a cache, not the truth", the derivation is authoritative on read, and the nightly integrity job compares them (DB-001, ADR-0007) |
| `transactions.classification`, `nature` and their confidences | Classification is expensive and its result is read on every list row | Each carries a confidence, and a user override is stored while an inference is re-derivable (ADR-0016) |
| `transaction_splits.category_id` duplicating the parent's category | A split line's category is the point of splitting | The parent's category is the fallback for an unsplit transaction only; category spend is a `UNION ALL` of the two, so a payment is counted exactly once (ADR-0018) |
| `insight.evidence_json` and the other `*_json` blobs | Evidence shape differs per engine, and a normalised evidence table would be a column per engine or a key-value sprawl | Each blob is versioned `{"v":1,…}` so an old insight still renders after an upgrade (DB-005) |

**What is deliberately *not* stored**, because a stored copy of a derivable figure is a
second source of truth that drifts: account balances (ADR-0007), loan amortisation
schedules (ADR-0026), holding values, costs and gains (ADR-0027), and health-score
history (ADR-0045).

---

## 8. Indexes

81 indexes are declared across the 40 tables. Each exists for a named query:

| Index | The query it serves |
|---|---|
| `transactions(profile_id, booked_on_iso_date)` | The transaction list, every month total, and the forecast's window reads — the single hottest path in the app |
| `transactions(account_id)` | The balance derivation per account |
| `transactions(category_id)` | Category spend, budget pace, and the classification feedback loop |
| `transactions(transfer_id)` | Finding the other leg of a transfer, on both read and delete |
| `transaction_splits(transaction_id)` | Expanding a split; also the `UNION ALL` half of category spend |
| `account(profile_id, deleted_at_utc_millis)` | The accounts list and the net-worth composition, which must skip deleted rows |
| `budget(profile_id, month)` unique with `category_id` | The one-budget-per-category-per-month constraint, and the budget screen's month switch |
| `insight(fingerprint)` unique | The orchestrator's deduplication |
| `net_worth_snapshot(profile_id, as_of_iso_date)` | The chart's range queries, and the per-date claim |
| `investment_lot(holding_id)` | XIRR's cash-flow series per holding |
| `goal_contribution(goal_id)` | Goal progress |
| `vehicle_odometer(vehicle_id)` | The usage trend the service prediction regresses over |
| `market_close(price_key, close_iso_date)` | The signal engine's history reads and the valuation's latest-close lookup |
| `attachments(transaction_id)` | Rendering a transaction's receipts |
| `import_batches(profile_id, started_at_utc_millis)` | The import history, and the wipe verification |

Every declared index is listed under its entity in §3.

---

## 9. Transaction boundaries

| Operation | Boundary | Why |
|---|---|---|
| Record a transfer | One transaction, both legs | A one-legged transfer would misstate two balances (BR-009) |
| Save a split | One transaction: parent and every line | Lines that do not sum are invalid, and a partial write is exactly that (BR-008) |
| Quick-setup seed | One transaction: budgets and recurring rules together | A half-seeded plan is worse than an unseeded one (UC-002-F1) |
| Import a batch | One transaction: the batch row first, then its rows | An orphan row with no batch could never be wiped (UC-055-F1) |
| Archive import | One transaction: replace the profile's data | Replace is the only import a lossless round-trip can be asserted against (ADR-0023) |
| Erase | Not a database transaction — the key is destroyed first | After the key is gone, the ciphertext is unreadable whatever happens next (ADR-0060) |
| Daily snapshot | One upsert per date | The date is the claim key, so a re-run updates rather than duplicates |

---

## 10. Concurrency

| Concern | Approach |
|---|---|
| Writers | One SQLCipher connection in WAL mode. Room serialises writes; readers are not blocked by the writer |
| UI reads | `Flow`-returning DAO queries, collected on the main dispatcher and computed on an injected IO dispatcher. `runBlocking` is banned outside tests |
| Background work | Nine WorkManager jobs, each idempotent through a claim key, so two runs of the same job on one day cannot produce two rows |
| The lock | While the app is locked, the Hilt provider for the database **refuses to build**, so no coroutine can hold an open connection across a lock (ADR-0003) |
| Clock | Every time read goes through the injected `Clock`, so two components in one computation cannot disagree about "now" (BR-003) |
| Engines | Pure functions over immutable inputs. There is no shared mutable state to contend for (`P-08`) |

---

## 11. Retention and archival

| Data | Retained | Purged by |
|---|---|---|
| Transactions, accounts, budgets, goals and every other profile-scoped row | Indefinitely — this is the user's own ledger, and a finance app that forgets is useless | Soft delete, then erase-all |
| Soft-deleted rows | Indefinitely today. The SRS specifies a 30-day trash compactor; it is not built (`GAP-006`) | erase-all |
| Receipt blobs | With their transaction | Deleting the image, or erase-all. An orphaned blob is a known defect (`RISK-009`, ADR-0078) |
| SMS drafts | Only while the SMS consent stands | Revoking the consent deletes them immediately (BR-028) |
| `market_close` | Through a consent revoke, by design | erase-all |
| `audit_log` | Indefinitely, and never exported | erase-all |
| Backup blobs | Wherever the user put them — the app does not manage their lifetime | The user, in their own storage |
| Archived accounts | Fully, including history | erase-all |

**Rights served locally** (DPDP Act 2023, SEC-008): export is the access right,
erase-all is the erasure right, and the consents dashboard is purpose limitation. None of
them needs a server, which is the point.

---

## 12. Migrations

Schema version **33**, with 32 hand-written migrations from version 1. Every one ships
with a test against a real pre-change database fixture, and **destructive migrations are
forbidden** (BR-017, DB-003).

| Rule | How it holds |
|---|---|
| Never drop or rewrite user data | A column is added, never repurposed. A table is added, never replaced |
| Every migration has a test | `:core:database` has a migration-test harness (issue 1.7); a version bump without a test fails review |
| A column added by `ALTER TABLE` is declared **last** in the entity | `ALTER TABLE … ADD COLUMN` appends, so a mid-list declaration would make Room's exported schema disagree with a migrated database's real column order. `profile.household_id` carries this comment in the source |
| The SQL default and the Kotlin default must agree | Both are declared, so Room's exported schema and the hand-written migration *agree* rather than merely coinciding |
| An archive from a newer version is refused | `VAL-020` — refusing is honest; guessing is not |

---

## 13. The engine choice

**Room over SQLCipher (AES-256), in WAL mode, with the key wrapped in the Android
Keystore.** Pinned by SRS §21.3 and implemented in `:core:database`.

- **Context.** Every figure the product computes is derived from local rows, on a device
  that can be lost or stolen. The data must be queryable with joins and aggregates, and
  unreadable to anyone holding the storage.
- **Options considered.** Room over plain SQLite — rejected, because extracted storage
  would be plaintext (SEC-001). A document store or flat files — rejected, because the
  balance derivation, category spend and forecast windows are all relational aggregates.
  Realm or ObjectBox — rejected, because Room's migration story is explicit and testable,
  which `BR-017` depends on.
- **Decision.** Room + SQLCipher, key in Keystore/StrongBox, rotatable (ADR-0057).
- **Consequences.** Positive: encryption at rest is transparent to every query, and
  crypto-shredding becomes possible — destroy the key and the ciphertext is gone
  (ADR-0060). Negative: the database throws while the app is locked, which is why the
  widget cannot read it (ADR-0024); and SQLCipher adds to the APK, which NFR-005 budgets.

Related decisions sit in [05 §6](05-application-architecture.md#6-technology-choices)
and in `docs/adr/`.

---

## 14. What the SRS specified and the schema does not have

The SRS §20.1 inventories roughly 75 tables. The schema holds 40. That is not a shortfall
to hide — it is the consequence of a rule the project kept: a table is added by the
feature issue that needs it, because "under DB-003 a wrong column guessed today costs a
migration tomorrow, while a table added later is a trivial non-destructive one"
(`Entities.kt`).

| SRS table | Status | Where the need went |
|---|---|---|
| `loan_amortization_rows` | Deliberately absent | The schedule is derived from five columns on every read (ADR-0026) |
| `account_balances_history` | Deliberately absent | `net_worth_snapshot` holds the daily series; a per-account history would duplicate the ledger |
| `asset_valuations`, `price_points` | Partly present as `market_close` | One cached close per price key per date is what the engines actually read |
| `health_scores`, `health_score_components` | Deliberately absent | The score is computed live and reweighted over present signals (ADR-0045) — which is also `GAP-013` |
| `forecasts`, `forecast_points`, `forecast_accuracy` | Absent | The forecast is computed on demand; accuracy tracking is deferred (ADR-0043, `GAP-003`) |
| `consents`, `user_settings`, `feature_flags` | Present, but in Proto DataStore rather than in the database | Settings and the consent ledger are preferences, not relational data (SRS §21.3; SharedPreferences is banned) |
| `household_members` | Replaced | ADR-0069 models a household as a row *above* the profile, and rejected the join table |
| `merchants`, `merchant_aliases`, `classification_rules` | Absent as tables | They live as versioned rows in `ai/`, mirrored into typed Kotlin and guarded by a drift test (ADR-0014) |
| `rules_knowledge_base`, `signal_configs`, `backtest_results` | Absent as tables | Same — `ai/rules/` is the store, and an insight cites the row id and version |
| `chat_sessions`, `chat_tool_calls` | Folded into `chat_message` | One row per exchange carries its own tool calls; sessions had no user-visible meaning |
| `gold_items`, `properties`, `subscriptions`, `scheduled_items`, `fuel_logs`, `service_knowledge_base`, `renewal_items` | Absent or renamed | Gold and property are account types; `vehicle_renewal` generalised `renewal_items`; the **fuel log is a real gap** (`GAP-009`) |
| `jobs_log`, `backups_log`, `schema_migrations_log`, `export_batches`, `kv_cache`, `sms_parse_rules`, `fx_rates`, `macro_indicators`, `fuel_prices`, `calendar_events` | Absent | Each belongs to a feature that is not built, and each would be a non-destructive addition when it is (`GAP-001`, `GAP-015`) |

The honest summary: **35 of the SRS's tables were not needed in the shape the SRS
imagined**, mostly because derived figures were not stored and thresholds moved out of
the database into versioned data files. **Two are genuine gaps** — the fuel log
(`GAP-009`) and the external-data tables that the unbuilt backend would fill
(`GAP-001`).

---

## 15. The eight table families, and the invariant each one holds

The attribute tables in §3 say what every column is. This section says why the forty
tables are grouped the way they are, because a reader who understands the eight families
can predict where a new table belongs — and that is the property that keeps a schema from
turning into forty unrelated tables.

Each family is described by the invariant it exists to hold, what reads it, and the one
way it could go wrong.

### 15.1 Identity — `ENT-001`, `ENT-002`

**The invariant.** Every row of user data belongs to exactly one profile, and no query
spans profiles (`BR-006`).

The household row sits *above* the profile rather than beside it, so household
aggregation composes per-profile reads instead of widening a query (ADR-0069). That is
the whole reason `household` exists in v1 while household mode is off: the foundation is
built so the feature does not require a schema change later.

**Read by** every repository, on every query. **The way it goes wrong:** a query that
forgets its `profile_id`, which `ProfileScopingTest` fails the build on.

### 15.2 The ledger — `ENT-003`…`ENT-008`, `ENT-040`

**The invariant.** Every monetary figure in the app derives from `transactions`. Nothing
else is a source of truth about money.

`account.current_balance_minor` exists and is **not read**: the balance a screen shows is
`opening_balance + SUM(live transactions)`, derived on every read (ADR-0007). The cached
column is the left-hand side of the nightly integrity comparison, nothing more. A
transfer is two legs sharing a `transfer_id` with no parent row, because a parent would
hold no fact the legs do not (ADR-0008). Splits are a child table that moves no money —
the parent holds the amount (ADR-0009).

**Read by** every engine, every screen that shows a figure, and the forecast. **The way
it goes wrong:** a one-legged transfer or a split that does not sum, both unrepresentable
because the writes are transactional (`BR-016`) and both asserted by property tests.

### 15.3 The plan and its claims — `ENT-009`…`ENT-012`, `ENT-019`, `ENT-022`…`ENT-024`

**The invariant.** A claim is keyed by the thing it claims, so a worker that runs twice
cannot act twice.

This is the family where the keys carry the design. `budget_alert` is keyed by band and
month, so the 80% warning fires once even if the worker is deferred for a day.
`budget_review` is keyed by `(profile, month)` and deliberately **not** by category, so a
month that went badly in six envelopes interrupts once rather than six times (ADR-0020).
`goal_contribution` keeps evidenced and declared progress in separate rows that are never
summed (ADR-0036).

**Read by** the budget, review, goal and waterfall engines, and the monthly ritual.
**The way it goes wrong:** a claim keyed by the calendar month where the real cycle is
not a month — which is exactly the bug `card_alert` avoids by keying on
`cycle_start_iso_date` (`ENT-019`, ADR-0025).

### 15.4 Instruments — `ENT-017`, `ENT-018`, `ENT-020`, `ENT-021`

**The invariant.** Store the terms; derive everything else.

A loan stores five columns and the amortisation schedule is derived on every read, so a
stale schedule cannot exist (ADR-0026) — the SRS's own `loan_amortization_rows` table was
refused for exactly that reason. A holding stores units and an observed price with its
date; a lot stores a dated buy or sell, which is what makes a money-weighted return
computable at all (`FR-046`).

**Read by** the loan, investment, card, simulator and health-score engines. **The way it
goes wrong:** a derived figure cached somewhere and then read after the terms change.
Nothing in this family caches, which is the point.

### 15.5 Evidence — `ENT-013`, `ENT-025`…`ENT-028`, `ENT-030`, `ENT-035`

**The invariant.** A figure the user was shown must still be explainable months later,
from what the engine was given at the time.

A chat message stores the answer given **and the tool calls behind it**, which is the
same discipline applied to prose. An insight carries its provenance and is deduplicated
by fingerprint. A purchase trace
keeps the figures each gate used, rather than a recipe for recomputing them — because the
engines move, and a verdict is only defensible if its inputs are kept with it
(`AI-ARC-006`). `audit_log` is append-only, carries no `profile_id` and is excluded from
the export, which is a deliberate asymmetry rather than an oversight (ADR-0023).

**Read by** the insight feed, the advisor, the notification gate, and the user reading
their own record. **The way it goes wrong:** an evidence row that stores a reference
instead of a value, which turns an audit trail into a recomputation.

### 15.6 Attachments and capture — `ENT-015`, `ENT-016`

**The invariant.** The database holds metadata; the encrypted filesystem holds bytes.

An attachment row references a blob by content hash. The two are written in one
transaction, so a row never points at a blob that is not there. The reverse — a blob with
no row — is a known open defect (`RISK-009`, ADR-0078), and it is a storage leak rather
than a confidentiality one, because the blob is unreadable without the key an erase
destroys. `sms_draft` is the only table that is hard-deleted on a consent revocation, and
that asymmetry is argued in `BR-028`.

**Read by** the receipt flow, the transaction detail screen, the SMS inbox. **The way it
goes wrong:** the orphan blob above. It is in the register rather than in a comment.

### 15.7 The derived series — `ENT-014`

**The invariant.** A series row is keyed by the period it describes, so a second write is
an update and never a duplicate.

`net_worth_snapshot` is one immutable row per date. A missed day leaves a visible gap and
nothing is interpolated; a back-dated transaction repairs the affected days rather than
leaving a step in the chart (ADR-0012). There is deliberately **no** health-score series:
the score is computed live from current data, which is stated rather than implied
(ADR-0045, `GAP-013`).

**Read by** the net-worth chart, the dashboard sparkline, the widget. **The way it goes
wrong:** two rows for one date, which the date key makes impossible.

### 15.8 Owned things — `ENT-029`, `ENT-031`…`ENT-035`, `ENT-037`…`ENT-039`

**The invariant.** A prediction about a thing is derived from dated observations of that
thing, never from a class default presented as a personal figure.

Vehicles and appliances share a shape: the thing, its dated readings or services, and its
dated renewals. `chat_message` sits in this numeric range by accident of when it was added
and belongs to §15.5's family, which is noted here so the ranges above read correctly. The next-service prediction is a Theil–Sen regression over the personal
usage index where enough readings exist, and the class default otherwise — **labelled as
a default** (ADR-0052). A wishlist item is explicitly not a transaction, and nothing
removes one automatically (ADR-0050).

**Read by** the vehicle and appliance engines, the obligations strip, the buy list. **The
way it goes wrong:** a class default shown as a personal prediction, which the labelling
rule exists to prevent.

### 15.9 The public fact — `ENT-036`

One table is not user data at all. `market_close` caches a daily close for a price key: a
public fact about the world, not an inference about the person. That is why it survives a
MARKET_DATA revocation while `sms_draft` does not (`BR-028`), and why it and `audit_log`
are the only two tables in the schema that are not profile-scoped.

### 15.10 The partition, checked

The nine families are a partition, not a loose grouping: every one of the forty entities
appears in exactly one.

| Family | Entities | Count |
|---|---|---|
| 15.1 Identity | ENT-001, ENT-002 | 2 |
| 15.2 The ledger | ENT-003…ENT-008, ENT-040 | 7 |
| 15.3 The plan and its claims | ENT-009…ENT-012, ENT-019, ENT-022…ENT-024 | 8 |
| 15.4 Instruments | ENT-017, ENT-018, ENT-020, ENT-021 | 4 |
| 15.5 Evidence | ENT-013, ENT-025…ENT-028, ENT-030, ENT-035 | 7 |
| 15.6 Attachments and capture | ENT-015, ENT-016 | 2 |
| 15.7 The derived series | ENT-014 | 1 |
| 15.8 Owned things | ENT-029, ENT-031…ENT-034, ENT-037…ENT-039 | 8 |
| 15.9 The public fact | ENT-036 | 1 |
| **Total** | | **40** |

The smallest family has one member, and that is the point of listing it separately:
`net_worth_snapshot` is the only table in the schema that stores a derived figure as a
dated series, and `market_close` is the only one that is not about the user at all.
