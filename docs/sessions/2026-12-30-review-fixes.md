# 2026-12-30 — Fixes from the whole-app review

Budgets have their own file: [budgets continue](2026-12-30-budgets-continue.md).

## 1. Decisions this session

- **A new import keeps the direction the bank gave it.** Only the name and category are learned from an earlier
  edit. Amends [ADR-0086](../adr/0086-a-payee-edit-renames-the-ledger-and-the-bank-spelling-stays-on-the-row.md).
- **The forecast recognises transfers by the app's own type names.** It looked for "transfer", which no row holds.
  The review said this cost ₹88,000 over 90 days. Measured on four patterns of saving it was under ₹600,
  because the forecast already damps rare large payments.
- **Two tax limits were missing**, both read on the Income Tax Department's sites before the change:
  [ADR-0096](../adr/0096-two-tax-limits-the-knowledge-base-left-out.md).
- **A month past its plan says so.** The engine ships a headline below zero, and Home only looked for a separate
  shortfall line, so it still said "Yours to spend".

## 2. Stack

No new dependency, no database change.

## 3. How it works now

- **Refunds.** `withLearnedEdit` no longer touches the amount. `FLOW.md` §2.35 is updated. The new refund test
  fails on the old code.
  On the emulator, a payee renamed to Amazon at -1,299 kept that row, and its refund arrived as +1,299 under Amazon.
- **Forecast.** `movesLiquidMoney` reads the types from `TransactionType`. The old transfer test checked only the
  typical day, so it passed with the fault in place; it now checks the 90-day total, and fails on the old code.
  On the emulator, ₹20,000 moved from bank to cash left the lowest expected balance unchanged.
- **Tax.** `TaxMath.rebate` holds the new regime's tax to the income above ₹12 lakh, and `SlabTaxEngine` caps
  home-loan interest from the knowledge base. The oracle, a separate Python program, agrees on both examples:
  ₹10,400 on ₹12,85,000, and ₹2,80,800 against ₹1,92,400 on ₹20 lakh with ₹5 lakh of interest.
- **Overspent.** `SafeToSpend.shortfall()` also reads a headline below zero. The test figure now comes from the
  real engine; the hand-written one had a shape the shipped rules never produce.
