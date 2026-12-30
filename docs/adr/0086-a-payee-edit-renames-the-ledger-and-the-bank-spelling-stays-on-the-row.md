<!--
  Why:  SRS §20.1 lists `merchants` and `merchant_aliases` tables, and this change keeps a payee's
        original spelling on `transactions` instead. A deviation from the SRS needs a recorded
        decision (CLAUDE.md §5).
  What: ADR-0086 — editing a payee renames every row with that name, the recurring rules follow,
        and the bank's spelling stays in `transactions.merchant_raw` so the next import is renamed.
        Also the 28-day recharge cycle in the recurring detector.
  Result: a reader can see why there is no alias table yet, and what would make one worth building.
  Changelog: 2026-12-20 — Created.
             2026-12-30 — Amended: a new import keeps the bank's direction.
-->

# ADR-0086 — A payee edit renames the ledger, and the bank's spelling stays on the row

**Status:** Accepted · **Date:** 2026-12-20 · **SRS:** §5.3 FR-TXN-005, FR-TXN-006; §20.1 · **Rules:** P-02, P-07, P-08, DB-003, AI-ARC-006 · **Schema:** 34

## Context

A bank SMS names a payee the way the bank spells it — `playstore@ybl`, `JIO PREPAID`. The owner
asked to rename one ("playstore@… is a recurring expense on the 25th; if I change it to Claude, the
rest should all change to Claude"), to set its type and category, and for a 28-day recharge series
to follow the same way.

There was no edit at all: the transaction sheet was read-only. FR-TXN-005 already requires that a
user correction "offer 'apply to similar past transactions'". The recurring detector groups by
`LOWER(TRIM(merchant))`, and `recurring_rule.id` is derived from the name (`recurringRuleId`), so a
rename that touched one row would split a series in two and orphan its rule.

The detector knew weekly, monthly and yearly. A 28-day gap is inside the monthly tolerance (30 ± 4),
so a prepaid recharge was called monthly and its next due date drifted two or three days a month.

## Decision

1. **An edit means the payee, not the row.** Saving renames every live row on the profile whose
   `LOWER(TRIM(merchant))` matches the edited row's, in one Room transaction. The sheet says how many
   rows that is before Save (P-02). Category and type are sent only if the user changed them, so a
   rename alone never flattens a payee's categories.
2. **The bank's spelling stays on the row: `transactions.merchant_raw`** (schema 34, nullable, no
   default — DB-003 additive). It is written once with `COALESCE(merchant_raw, merchant)` and never
   again, so a second rename keeps the spelling the next SMS will carry. `TransactionRepository.create`
   looks up the most recently edited row with that raw spelling and gives the new row its name. An
   automatic draft (SMS, import, OCR) also takes the category and type. A hand-typed draft keeps its
   own; the learned category only fills a blank.
3. **No `merchants` / `merchant_aliases` table yet.** SRS §20.1 lists both. An alias table would be a
   second copy of what the ledger already says, and it would need its own wipe, archive and restore
   paths. The last table added (`import_batches`, ADR-0078) found that kind of path missed in sixteen
   places. On the row, the wipe, the backup and the demo exit carry it with no change. Build the
   tables when a payee needs data of its own (a logo, a website, a merchant-level category rule that
   outlives its rows).
4. **Recurring rules follow the rename.** Rules named after the old payee are re-keyed to the new
   name's id, the old row is deleted, and `REPLACE` merges onto a rule that already has the new name.
   Dismissed rules move too, or the detector would propose the series again.
5. **Type is expense or income only, and changing it flips the sign.** Transfer legs, split parents
   and adjustments keep their type, sign and category; they are still renamed. The sheet warns that
   changing the type moves the balance.
6. **`Cadence.EVERY_28_DAYS`** (RULE-RECUR-DETECT 1.1, tolerance 1 day, detector 1.1). A series is
   28-day when every gap is 28 ± 1, there are at least two gaps, and the dates are not one calendar
   month apart. The month test keeps a bill on the 25th monthly across February (gap exactly 28).
   The two-gap minimum keeps a monthly subscription that came a day early (29 days, two payments)
   monthly; the golden ledger's Netflix caught this on the first run. The forecast projects it with
   `plusDays(28)`.

## Amendment, 2026-12-30: a new import never learns its direction

Decision 2 gave an automatic draft the learned **type** as well. A shop is paid and also pays back, so a
₹1,299 refund from a renamed shop was saved as ₹1,299 spent. The bank's message says which way the money
went, so an import now takes the name and the category only. Decision 5 is unchanged: changing the type of
one row still changes the payee's other rows. Whether it should is a question for the owner.

## Consequences

- If every edited row is deleted, the edit is forgotten, and the next import arrives under the bank's
  spelling. That is acceptable for v1: the user is one rename away, and the sheet says so.
- Matching uses SQLite `LOWER`, which folds ASCII only; Kotlin's `lowercase()` folds all scripts. A
  payee name in Devanagari that differs only by case is impossible, so this is moot for Indian
  scripts, but a Latin name with accents could match differently in the two places. The recurring
  detector and the nature overrides already have the same split.
- Two recharges 28 days apart are still proposed as monthly; the third makes it 28-day. A confirmed
  monthly rule keeps the cadence the user confirmed.
- Engine version bumps: recurring detector 1.0 → 1.1, RULE-RECUR-DETECT 1.0 → 1.1, `rules-kb.json`
  1.25.0 → 1.26.0 (every `RULEBOOK_VERSION` raised; no other mirrored row changed).
- Not verified on a device: no emulator was available. `migrate33To34` is written and compiles, but
  it has not run.
