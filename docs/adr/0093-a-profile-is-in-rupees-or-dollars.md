<!--
  Why:  CLAUDE.md §5 — P-06 says v1 is India-only, and this lets a profile be in US dollars.
  What: ADR-0093 — the currency is chosen at setup, drawn everywhere, and never converted.
  Result: a reader can see what a dollar profile gets, what it does without, and why.
  Changelog: 2026-12-26 — Created.
-->

# ADR-0093 — A profile is in rupees or in dollars

**Status:** Accepted · **Date:** 2026-12-26 · **Deviates from:** P-06 (India only) · **Extends:** [ADR-0022](0022-privacy-blur-masks-text-and-sets-flag-secure.md) · **SRS:** FR-ONB-001, FR-SET-001 · **Rules:** MNY-001, P-03, AI-ARC-004

## Context

A US version is planned, and the first step is showing dollars: `$1,234.56`, with commas in threes.
Settings, profiles and accounts already stored a currency code, but `MoneyFormatter` wrote ₹ whatever
it said.

A different sign is the small part. Some rulebook amounts are rupee amounts: a ₹5,000 forecast
buffer, a ₹50,000 starter fund, the price of a car service. Drawn with a `$`, each becomes a figure
nobody chose.

## Decision

1. **`AppCurrency` is the closed set**, `INR` and `USD`: sign, minor-unit name and digit grouping.
2. **The formatter takes the currency and has no default.** A forgotten currency does not compile.
3. **It is chosen at setup and cannot be changed later.** Nothing is converted. Existing profiles stay
   in rupees. The demo is always in rupees, because its figures are.
4. **Screens read it from `LocalCurrency`**, provided once, beside the hide-amounts switch. Work outside
   a screen (notifications, widget, chat) reads it from settings.
5. **A rupee reference amount applies to rupee profiles only.** In dollars:

   | Amount | Rupees | Dollars |
   |---|---|---|
   | Forecast crunch buffer | ₹5,000 | none; a crunch is a balance below zero |
   | Starter fund cap | ₹50,000 | none; one month of essentials, or "can't size this step" |
   | Budget rounding | ₹100 | $1 |
   | Car and appliance service prices | knowledge base | the date only, until the household's own bills give a price |

6. **The guardrail accepts one currency.** `$500` for ₹500 is refused, and so is `$1.5 million`.
7. **A restored backup sets the currency**, so $500 does not come back as ₹500.

## Consequences

- Rupee profiles see the same figures as before.
- The forecast has a sentence that names its buffer; in dollars it names `$0.00` until one is chosen.
- SMS reading, tax and the market signals are still India-only, and a dollar profile still sees them.

## Alternatives considered

**A switch in Settings.** Rejected: it would relabel every stored amount without changing it.

**Convert at an exchange rate.** Rejected: it needs the network (P-04) and rewrites what the user typed.

**Reuse the rupee amounts in dollars, or pick round ones.** Rejected: P-03. A dollar buffer and starter
fund need a source and a decision.
