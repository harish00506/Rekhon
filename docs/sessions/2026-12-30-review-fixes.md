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

## 4. Bills, EMIs and rent (fixes 7 to 9)

- **Decision:** [ADR-0097](../adr/0097-every-monthly-payment-leaves-safe-to-spend-once.md). No new dependency, no
  database change. `RULE-STS` 1.1, rulebook 1.29.0.
- **How it works:** `MonthCommitmentsSource` gives each payment one term; `FLOW.md` §2.1 has the path.
  `RentRepository` and `RentCard` ask about the typed rent.
- **Checked by hand:** `MonthCommitmentsTest` takes a household through its second month. Every amount in it was
  worked out on paper first. Each of eight rules was then broken in turn, and a test failed each time. Two tests
  had to be made stronger for that.
- **Changed on purpose:** `BillRepositoryTest` expected both the old and the new rent until the user stopped one.

**Seen on the emulator, airplane mode, fixes 7 to 9.** A new profile with income 80,000 and rent 25,000 typed at
setup read 60,000, with the rent question on Home. After counting it as rent on day 1:

| Day | Safe to spend | Working |
|---|---|---|
| 1 Jan 2027, rent due | 35,000 | bills due 25,000, savings 16,000, buffer 4,000 |
| 31 Jan 2027, no payment recorded | 60,000 | the date has passed, so it is not held back (ADR-0097) |
| 1 Feb 2027, second month | 35,000 | bills due 25,000 again |
| 1 Feb 2027, rent recorded as paid | 35,000 | already spent 25,000, taken off once |

No crash. Not seen on the device: a loan's EMI line, and moving the day slider. Tests cover the EMI line.

## 5. EMI advice on the real income (fix 10)

- **Decision:** [ADR-0098](../adr/0098-an-unknown-income-is-not-an-income-of-zero.md). No new dependency, no
  database change. `AI-PA` 1.1.
- **How it works:** `HealthSignals.typicalIncome` and `fixedPayments` are read apart from the health signal, which
  is empty for a household with nothing fixed. `FLOW.md` §2.13 is updated.
- **Found on the way:** rent was taken off twice, as a fixed payment and as a need. A loan was missed in the first
  month. Both have a test. Three rules were broken in turn, and a test failed each time.
- **Seen on the emulator, airplane mode:** income 80,000, a phone at 30,000 on a 3,000 EMI: "Comfortable", all
  seven checks passed, EMIs at 3% of income. No crash.
- **Not seen on the device:** the "I do not know your income yet" sentence. Home has no "Can I afford this?"
  button without a plan. `AdvisorScreenTest` covers it.
