# 2026-12-30 — Fixes from the whole-app review

Budgets have their own file: [budgets continue](2026-12-30-budgets-continue.md).

## 1. Decisions this session

- **A new import keeps the direction the bank gave it.** Only the name and category are learned from an earlier
  edit. Amends [ADR-0086](../adr/0086-a-payee-edit-renames-the-ledger-and-the-bank-spelling-stays-on-the-row.md).
- **The forecast recognises transfers by the app's own type names.** It looked for "transfer", which no row holds.
  The review said this cost ₹88,000 over 90 days. Measured on four patterns of saving it was under ₹600,
  because the forecast already damps rare large payments.

## 2. Stack

No new dependency, no database change.

## 3. How it works now

- **Refunds.** `withLearnedEdit` no longer touches the amount. `FLOW.md` §2.35 is updated. The new refund test
  fails on the old code.
  On the emulator, a payee renamed to Amazon at -1,299 kept that row, and its refund arrived as +1,299 under Amazon.
- **Forecast.** `movesLiquidMoney` reads the types from `TransactionType`. The old transfer test checked only the
  typical day, so it passed with the fault in place; it now checks the 90-day total, and fails on the old code.
  On the emulator, ₹20,000 moved from bank to cash left the lowest expected balance unchanged.
