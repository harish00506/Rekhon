<!--
  Why:  CLAUDE.md §5 — it changes how every balance is derived, and what an edit to one does.
  What: ADR-0092 — the typed balance is today's, the day is stored, and a later change is an adjustment.
  Result: a reader can see why an older transaction no longer moves a new account's balance.
  Changelog: 2026-12-24 — Created. 2026-12-25 — The day can be chosen for a new account.
             2026-12-25 — "Nothing recorded yet" counts rows; the rules are proved in `proofs/Cfo.lean`.
-->

# ADR-0092 — The balance you type is what the account holds now

**Status:** Accepted · **Date:** 2026-12-24 · **Extends:** [ADR-0007](0007-account-balances-derived-not-stored.md) · **SRS:** FR-ACC-001, FR-ACC-006, FR-ONB-001 · **Rules:** DB-001, DB-003, MNY-001, TIM-002, P-02

## Context

The account editor asked for an "Opening balance": what the account held when tracking began. The
owner asked for the amount in the bank account now, which is the figure a person can look up.

A new label alone would have been wrong. Every live transaction was added to the typed amount, and the
first SMS scan reads back to the start of the year. Type ₹50,000 today, accept last week's ₹2,000
alert, and the app showed ₹48,000 for an account that holds ₹50,000.

## Decision

1. **The field asks for the current balance**, or what is owed now, in the editor and in onboarding.
2. **The day it was typed is stored** in `account.balance_stated_on_iso_date` (schema 37). A transaction
   dated before that day is already inside the amount, so it does not move the balance. The day is
   today unless the user picks an earlier one for a new account (2026-12-25), because the figure at
   hand may be from last week's statement. A later day is never stored.
3. **The balance on day D** is the typed amount, plus everything dated up to D, minus everything dated
   before the typed day. For an earlier D this gives back what the account held then, so net-worth
   history improves as old transactions arrive.
4. **Editing shows the current balance.** With nothing recorded, a change corrects the amount in place.
   Otherwise the difference is posted as an adjustment, because FR-ACC-006 forbids a silent change.
5. **An untouched amount is not sent.** A transaction can arrive while the form is open, and saving a
   new name must not undo it. Clearing the field on an existing account is not an answer either.

## Consequences

- **Accounts created before schema 37 keep their balances exactly.** They have no stored day, so every
  transaction still counts. The demo's accounts are the same.
- **The day is the unit, not the minute.** Money spent earlier on the day the balance was typed, and
  recorded afterwards, is subtracted again. An SMS draft carries only a date, so a finer rule would
  look exact without being so. "Correct balance", or an edit of the balance, corrects it.
- `findEarliestStaleDay` also looks backwards from such a transaction, because it changes the days
  before it.

## Alternatives considered

**Only change the label.** Rejected: the first SMS scan would make it untrue.

**Lower the typed amount each time an older transaction is added.** Rejected: every path that writes,
edits, deletes or restores a transaction would have to remember to do it.

**Set the day on existing accounts from `created_at`.** Rejected: it would move balances the user may
already have corrected by hand.
