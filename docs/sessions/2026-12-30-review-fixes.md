# 2026-12-30 — Fixes from the whole-app review

Budgets have their own file: [budgets continue](2026-12-30-budgets-continue.md).

## 1. Decisions this session

- **A new import keeps the direction the bank gave it.** Only the name and category are learned from an earlier
  edit. Amends [ADR-0086](../adr/0086-a-payee-edit-renames-the-ledger-and-the-bank-spelling-stays-on-the-row.md).

## 2. Stack

No new dependency, no database change.

## 3. How it works now

- **Refunds.** `withLearnedEdit` no longer touches the amount. `FLOW.md` §2.35 is updated. The new refund test
  fails on the old code.
  On the emulator, a payee renamed to Amazon at -1,299 kept that row, and its refund arrived as +1,299 under Amazon.
