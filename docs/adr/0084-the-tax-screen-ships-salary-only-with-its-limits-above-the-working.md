<!--
  Why:  ADR-0072 §5 kept TaxMode.IS_ENABLED false until a screen met its conditions; turning it on
        is a decision, and CLAUDE.md §5 requires one recorded.
  What: ADR-0084 — the regime comparison ships, scoped to salary and deductions, with what it leaves
        out shown directly under the verdict.
  Result: a reader can see which of ADR-0072's conditions were met, which were narrowed, and why.
  Changelog: 2026-11-29 — Created.
-->

# ADR-0084 — The tax screen ships salary-only, with its limits above the working

**Status:** Accepted · **Date:** 2026-11-29 · **Amends:** [ADR-0072](0072-the-tax-kb-had-no-slabs-and-an-estimate-must-say-what-it-left-out.md) §5 · **SRS:** §38.1 · **Rules:** P-02, P-03, P-07, P-08 · **Issue:** — enhancement (gap report 2026-11-28 §3.3)

## Context

ADR-0072 built AI-TAX and held it back behind `TaxMode.IS_ENABLED = false` until three things were
true: (1) a repository existed, including the FIFO lot matching the engine does not do; (2) a screen
rendered `limitations` as prominently as the figure; (3) a decision was made about whether AI-FHS or
the insight feed consumes the regime comparison.

The market-gap research (`docs/report/2026-11-28-market-gaps.md` §3.3) found the old-vs-new regime
choice is a real, yearly, confusing decision that free calculators answer without showing their
assumptions. The owner chose to build the screen **and turn it on**.

## Decision

1. **Scope v1 to salary and the five old-regime deductions.** No capital gains are entered, so
   condition (1)'s FIFO lot matching is not needed for this screen; it remains required before any
   screen takes realised gains. `TaxRepository` reads the profile clock and passes the engine the
   user's date (TIM-001), and stores nothing.
2. **Condition (2) is met by layout, and a test pins it.** `:feature:tax` renders a "What this
   estimate leaves out" card directly under the verdict and **above** the slab working. It always
   states the fixed scope (salary only; an estimate, not filing advice) and adds each engine
   `TaxLimitation` (surcharge, property gains, HRA as given). `TaxScreenTest` asserts the card comes
   before the working in reading order.
3. **Condition (3) is deferred, not dropped.** Nothing consumes the comparison yet: no health-score
   pillar and no insight. The screen is the only surface.
4. **`TaxMode.IS_ENABLED = true`.** `:app` reads it to offer the tax entries (dashboard Explore,
   Plan tab); setting it false hides them again. `TaxEngineTest` holds the value, so flipping it
   back needs a recorded decision.
5. **An estimate is cleared the moment any input changes**, so a result never sits beside numbers
   that did not produce it.

## Consequences

- Users see a regime comparison with every slab, the rebate, the cess and the break-even, each from
  AI-TAX's versioned KB (P-03), with the rules year on the evidence line (TAX-002).
- The "cess" label names the cess, not its rate: the rate is KB data and changes by Budget.
- Capital gains, FIFO matching and the insight/AI-FHS hook remain open, as ADR-0072 listed.
