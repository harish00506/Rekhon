<!--
  Why:  ADR-0072 says the 87A rebate is a cliff, and the knowledge base gave home-loan interest no limit.
  What: ADR-0096 — marginal relief just above ₹12 lakh, and ₹2 lakh of home-loan interest at most.
  Result: a reader can see where both limits were read, and what is still not modelled.
  Changelog: 2026-12-30 — Created.
-->

# ADR-0096 — Two tax limits the knowledge base left out

**Status:** Accepted · **Date:** 2026-12-30 · **Amends:** [ADR-0072](0072-the-tax-kb-had-no-slabs-and-an-estimate-must-say-what-it-left-out.md) · **SRS:** §38.1, TAX-002

## Context

A salary of ₹12,85,000 was estimated at ₹63,960 of tax, and the engine's notes called the jump at
₹12 lakh "the law". Home-loan interest was taken in full, so ₹5 lakh of it at ₹20 lakh of salary made the
old regime win. Both answers were wrong.

## Decision

1. **The new regime has marginal relief.** Above ₹12 lakh taxable, tax before cess is never more than the
   income above ₹12 lakh. ₹12,85,000 of salary pays ₹10,400. The old regime has no such relief.
2. **Home-loan interest counts up to ₹2 lakh in the old regime**, for a home lived in or let out.
3. **Both are rows in the knowledge base** (1.2), mirrored in `TaxKnowledge` and held by the drift test.
   `fy_rules_version` stays, because the law did not move. The engine is 1.1, because figures do.

Read on 2026-12-30:

- [Income Tax Department, rebate under section 87A for F.Y. 2025-26](https://wm.incometaxindia.gov.in/w/what-is-rebate-under-section-87a-for-f.y-2025-26-and-who-can-claim-it-): the relief, and that the rebate comes before cess.
- [Income Tax portal, salaried individuals for A.Y. 2026-27](https://www.incometax.gov.in/iec/foportal/help/individual/return-applicable-1): the ₹2 lakh limits.

## Consequences

- The break-even is searched through HRA, the one deduction that still has no cap here.
- Not modelled: a repair loan or one from before April 1999 (₹30,000), the let-out loss carried forward, and
  let-out interest against rent in the new regime.
- The parameters are for F.Y. 2025-26. The year that began in April 2026 needs its own file.

## Alternatives considered

**Keep the jump and warn about it.** Rejected: the figure itself was wrong by up to ₹50,000.
